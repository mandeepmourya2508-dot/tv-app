package com.example.data.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Xml
import androidx.annotation.RequiresApi
import com.example.model.DiscoveredTv
import com.example.model.TvBrand
import java.io.StringReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser

class TvDiscoveryManager(context: Context) {

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val resolveMutex = Mutex()
    private val nsdExecutor = Executors.newCachedThreadPool()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(1200, TimeUnit.MILLISECONDS)
        .readTimeout(1200, TimeUnit.MILLISECONDS)
        .build()

    fun isWifiCurrentlyConnected(): Boolean {
        val cm = connectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun observeWifiConnectivity(): Flow<Boolean> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        trySend(isWifiCurrentlyConnected())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isWifiCurrentlyConnected())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            }

            override fun onLost(network: Network) {
                trySend(isWifiCurrentlyConnected())
            }
        }

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        runCatching { cm.registerNetworkCallback(request, callback) }
            .onFailure { trySend(isWifiCurrentlyConnected()) }

        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    fun discoverTvs(durationMs: Long = 6000L): Flow<List<DiscoveredTv>> = channelFlow {
        val found = ConcurrentHashMap<String, DiscoveredTv>()
        val multicastLock = runCatching {
            wifiManager?.createMulticastLock("tv_remote_mdns_ssdp")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

        val activeDiscoveryListeners = mutableListOf<NsdManager.DiscoveryListener>()
        val activeInfoCallbacks = mutableListOf<Any>()

        fun addFound(discovered: DiscoveredTv) {
            val existing = found.values.firstOrNull {
                it.ipAddress == discovered.ipAddress && it.brand == discovered.brand
            }
            if (existing == null || (existing.modelName.isBlank() && discovered.modelName.isNotBlank())) {
                found[discovered.uniqueKey] = discovered
                val deduplicated = found.values
                    .distinctBy { "${it.ipAddress}_${it.brand.name}" }
                    .sortedBy { it.name.lowercase() }
                trySend(deduplicated)
            }
        }

        try {
            coroutineScope {
                // 1. Concurrent mDNS / NSD discovery across Smart TV service types
                val serviceTypes = listOf(
                    "_androidtvremote2._tcp.",
                    "_googlecast._tcp.",
                    "_roku._tcp.",
                    "_ecp._tcp.",
                    "_samsungmsf._tcp.",
                    "_smartview._tcp.",
                    "_webos._tcp.",
                    "_sony._tcp.",
                    "_airplay._tcp."
                )

                serviceTypes.forEach { serviceType ->
                    val listener = createNsdDiscoveryListener(
                        serviceType = serviceType,
                        scopeLauncher = { block -> launch(Dispatchers.IO) { block() } },
                        onCallbackRegistered = { cb -> activeInfoCallbacks.add(cb) },
                        onFound = { discovered -> addFound(discovered) },
                        onLost = { serviceName ->
                            found.entries.removeIf {
                                it.value.serviceType == serviceType &&
                                    it.value.name.equals(serviceName, ignoreCase = true)
                            }
                            trySend(
                                found.values
                                    .distinctBy { "${it.ipAddress}_${it.brand.name}" }
                                    .sortedBy { it.name.lowercase() }
                            )
                        }
                    )
                    runCatching {
                        nsdManager?.discoverServices(
                            serviceType,
                            NsdManager.PROTOCOL_DNS_SD,
                            listener
                        )
                        activeDiscoveryListeners.add(listener)
                    }
                }

                // 2. Concurrent SSDP UDP Multicast discovery (Roku, LG webOS, Samsung, Sony, DIAL)
                launch(Dispatchers.IO) {
                    runSsdpScan(durationMs) { discovered -> addFound(discovered) }
                }

                // 3. Active Subnet TCP Port Probe (finds TVs even when router blocks multicast/mDNS)
                launch(Dispatchers.IO) {
                    runSubnetPortScan { discovered -> addFound(discovered) }
                }

                delay(durationMs)
            }
        } finally {
            activeDiscoveryListeners.forEach { listener ->
                runCatching { nsdManager?.stopServiceDiscovery(listener) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                activeInfoCallbacks.forEach { cb ->
                    if (cb is NsdManager.ServiceInfoCallback) {
                        runCatching { nsdManager?.unregisterServiceInfoCallback(cb) }
                    }
                }
            }
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
        trySend(
            found.values
                .distinctBy { "${it.ipAddress}_${it.brand.name}" }
                .sortedBy { it.name.lowercase() }
        )
    }

    suspend fun probeSingleIp(ip: String): DiscoveredTv? = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isBlank()) return@withContext null

        // Check Roku 8060
        if (isTcpPortOpen(cleanIp, 8060, 450)) {
            val meta = fetchXmlMetadata("http://$cleanIp:8060/query/device-info")
            return@withContext DiscoveredTv(
                uniqueKey = "probe_${cleanIp}_ROKU",
                name = meta?.friendlyName?.ifBlank { "Roku TV" } ?: "Roku TV",
                ipAddress = cleanIp,
                port = 8060,
                brand = TvBrand.ROKU,
                modelName = meta?.modelName.orEmpty(),
                discoverySource = "Direct IP Probe",
                serviceType = "roku:ecp"
            )
        }
        // Check Samsung 8001
        if (isTcpPortOpen(cleanIp, 8001, 450)) {
            val info = fetchSamsungRestInfo(cleanIp, 8001)
            return@withContext DiscoveredTv(
                uniqueKey = "probe_${cleanIp}_SAMSUNG",
                name = info?.first?.ifBlank { "Samsung Smart TV" } ?: "Samsung Smart TV",
                ipAddress = cleanIp,
                port = 8001,
                brand = TvBrand.SAMSUNG,
                modelName = info?.second.orEmpty(),
                discoverySource = "Direct IP Probe",
                serviceType = "tizen:8001"
            )
        }
        // Check LG webOS 3000
        if (isTcpPortOpen(cleanIp, 3000, 450)) {
            return@withContext DiscoveredTv(
                uniqueKey = "probe_${cleanIp}_LG_WEBOS",
                name = "LG webOS TV",
                ipAddress = cleanIp,
                port = 3000,
                brand = TvBrand.LG_WEBOS,
                discoverySource = "Direct IP Probe",
                serviceType = "webos:3000"
            )
        }
        // Check Android TV 6466
        if (isTcpPortOpen(cleanIp, 6466, 450)) {
            return@withContext DiscoveredTv(
                uniqueKey = "probe_${cleanIp}_ANDROID_TV",
                name = "Android / Google TV",
                ipAddress = cleanIp,
                port = 6466,
                brand = TvBrand.ANDROID_TV,
                discoverySource = "Direct IP Probe",
                serviceType = "androidtv:6466"
            )
        }
        // Check Sony Bravia port 80
        if (isTcpPortOpen(cleanIp, 80, 400) && probeSonyBraviaSystem(cleanIp)) {
            return@withContext DiscoveredTv(
                uniqueKey = "probe_${cleanIp}_SONY_BRAVIA",
                name = "Sony Bravia TV",
                ipAddress = cleanIp,
                port = 80,
                brand = TvBrand.SONY_BRAVIA,
                discoverySource = "Direct IP Probe",
                serviceType = "sony:ircc"
            )
        }
        null
    }

    private suspend fun runSubnetPortScan(onFound: (DiscoveredTv) -> Unit) = coroutineScope {
        val localIp = findLocalWifiIpv4Address() ?: return@coroutineScope
        val parts = localIp.split(".")
        if (parts.size != 4) return@coroutineScope
        val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        val selfLastOctet = parts[3].toIntOrNull() ?: -1

        val semaphore = Semaphore(36)
        for (octet in 1..254) {
            if (octet == selfLastOctet) continue
            val host = "$prefix.$octet"
            launch(Dispatchers.IO) {
                semaphore.withPermit {
                    // Check Roku ECP 8060
                    if (isTcpPortOpen(host, 8060, 260)) {
                        val meta = fetchXmlMetadata("http://$host:8060/query/device-info")
                        onFound(
                            DiscoveredTv(
                                uniqueKey = "lan_${host}_ROKU",
                                name = meta?.friendlyName?.ifBlank { "Roku TV" } ?: "Roku TV",
                                ipAddress = host,
                                port = 8060,
                                brand = TvBrand.ROKU,
                                modelName = meta?.modelName.orEmpty(),
                                discoverySource = "Wi-Fi LAN Scan",
                                serviceType = "port:8060"
                            )
                        )
                    }
                    // Check Samsung Tizen 8001
                    if (isTcpPortOpen(host, 8001, 260)) {
                        val info = fetchSamsungRestInfo(host, 8001)
                        onFound(
                            DiscoveredTv(
                                uniqueKey = "lan_${host}_SAMSUNG",
                                name = info?.first?.ifBlank { "Samsung Smart TV" } ?: "Samsung Smart TV",
                                ipAddress = host,
                                port = 8001,
                                brand = TvBrand.SAMSUNG,
                                modelName = info?.second.orEmpty(),
                                discoverySource = "Wi-Fi LAN Scan",
                                serviceType = "port:8001"
                            )
                        )
                    }
                    // Check LG webOS 3000
                    if (isTcpPortOpen(host, 3000, 260)) {
                        onFound(
                            DiscoveredTv(
                                uniqueKey = "lan_${host}_LG_WEBOS",
                                name = "LG webOS TV",
                                ipAddress = host,
                                port = 3000,
                                brand = TvBrand.LG_WEBOS,
                                discoverySource = "Wi-Fi LAN Scan",
                                serviceType = "port:3000"
                            )
                        )
                    }
                    // Check Android TV Remote 6466
                    if (isTcpPortOpen(host, 6466, 260)) {
                        onFound(
                            DiscoveredTv(
                                uniqueKey = "lan_${host}_ANDROID_TV",
                                name = "Android / Google TV",
                                ipAddress = host,
                                port = 6466,
                                brand = TvBrand.ANDROID_TV,
                                discoverySource = "Wi-Fi LAN Scan",
                                serviceType = "port:6466"
                            )
                        )
                    }
                    // Check Sony Bravia 80
                    if (isTcpPortOpen(host, 80, 220) && probeSonyBraviaSystem(host)) {
                        onFound(
                            DiscoveredTv(
                                uniqueKey = "lan_${host}_SONY_BRAVIA",
                                name = "Sony Bravia TV",
                                ipAddress = host,
                                port = 80,
                                brand = TvBrand.SONY_BRAVIA,
                                discoverySource = "Wi-Fi LAN Scan",
                                serviceType = "port:80"
                            )
                        )
                    }
                }
            }
        }
    }

    private fun findLocalWifiIpv4Address(): String? {
        runCatching {
            val cm = connectivityManager
            val network = cm?.activeNetwork
            val linkProps = if (network != null) cm.getLinkProperties(network) else null
            val addr = linkProps?.linkAddresses
                ?.map { it.address }
                ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress }
            if (addr != null) return addr.hostAddress
        }
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }

    private fun isTcpPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    private fun fetchSamsungRestInfo(ip: String, port: Int): Pair<String, String>? {
        return runCatching {
            val req = Request.Builder().url("http://$ip:$port/api/v2/").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val device = json.optJSONObject("device") ?: return null
                val name = device.optString("name", "Samsung Smart TV")
                val model = device.optString("modelName", "")
                name to model
            }
        }.getOrNull()
    }

    private fun probeSonyBraviaSystem(ip: String): Boolean {
        return runCatching {
            val body = """{"method":"getSystemInformation","params":[],"id":1,"version":"1.0"}"""
            val req = Request.Builder()
                .url("http://$ip/sony/system")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                resp.isSuccessful || resp.code == 401 || resp.code == 403
            }
        }.getOrDefault(false)
    }

    private fun createNsdDiscoveryListener(
        serviceType: String,
        scopeLauncher: (suspend () -> Unit) -> Unit,
        onCallbackRegistered: (Any) -> Unit,
        onFound: (DiscoveredTv) -> Unit,
        onLost: (String) -> Unit
    ): NsdManager.DiscoveryListener {
        return object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    registerModernInfoCallback(
                        serviceInfo = serviceInfo,
                        serviceType = serviceType,
                        onCallbackRegistered = onCallbackRegistered,
                        onFound = onFound
                    )
                } else {
                    scopeLauncher {
                        resolveLegacyService(serviceInfo)?.let { resolved ->
                            mapNsdServiceToTv(serviceType, resolved)?.let(onFound)
                        }
                    }
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                if (serviceInfo.serviceName.isNotBlank()) {
                    onLost(serviceInfo.serviceName)
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {}

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { nsdManager?.stopServiceDiscovery(this) }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { nsdManager?.stopServiceDiscovery(this) }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun registerModernInfoCallback(
        serviceInfo: NsdServiceInfo,
        serviceType: String,
        onCallbackRegistered: (Any) -> Unit,
        onFound: (DiscoveredTv) -> Unit
    ) {
        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {}

            override fun onServiceUpdated(updatedInfo: NsdServiceInfo) {
                mapNsdServiceToTv(serviceType, updatedInfo)?.let(onFound)
            }

            override fun onServiceLost() {}

            override fun onServiceInfoCallbackUnregistered() {}
        }
        onCallbackRegistered(callback)
        runCatching {
            nsdManager?.registerServiceInfoCallback(serviceInfo, nsdExecutor, callback)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveLegacyService(serviceInfo: NsdServiceInfo): NsdServiceInfo? {
        return resolveMutex.withLock {
            val deferred = CompletableDeferred<NsdServiceInfo?>()
            runCatching {
                nsdManager?.resolveService(
                    serviceInfo,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            if (!deferred.isCompleted) deferred.complete(null)
                        }

                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            if (!deferred.isCompleted) deferred.complete(resolved)
                        }
                    }
                )
            }.onFailure {
                if (!deferred.isCompleted) deferred.complete(null)
            }
            withTimeoutOrNull(2200L) { deferred.await() }
        }
    }

    @Suppress("DEPRECATION")
    private fun mapNsdServiceToTv(serviceType: String, resolved: NsdServiceInfo): DiscoveredTv? {
        val hostAddress = pickBestIpv4Address(resolved) ?: return null
        val attrs = parseTxtAttributes(resolved)
        val friendlyFromTxt = attrs["fn"] ?: attrs["name"] ?: attrs["friendlyname"] ?: ""
        val modelFromTxt = attrs["md"] ?: attrs["model"] ?: ""
        val manufacturerFromTxt = attrs["manufacturer"] ?: attrs["mf"] ?: ""

        val rawName = friendlyFromTxt.ifBlank { resolved.serviceName }.trim()
        val combinedHints = "$serviceType $rawName $modelFromTxt $manufacturerFromTxt".lowercase()

        if (serviceType.contains("googlecast") && isAudioOnlyCastDevice(modelFromTxt, attrs["ca"])) {
            return null
        }

        val brand = when {
            serviceType.contains("roku") || serviceType.contains("ecp") ||
                combinedHints.contains("roku") -> TvBrand.ROKU
            serviceType.contains("samsung") || serviceType.contains("smartview") ||
                combinedHints.contains("samsung") || combinedHints.contains("tizen") -> TvBrand.SAMSUNG
            serviceType.contains("webos") || combinedHints.contains("lge") ||
                combinedHints.contains("webos") || combinedHints.contains("lg ") -> TvBrand.LG_WEBOS
            serviceType.contains("sony") || combinedHints.contains("sony") ||
                combinedHints.contains("bravia") -> TvBrand.SONY_BRAVIA
            serviceType.contains("androidtv") || serviceType.contains("googlecast") -> TvBrand.ANDROID_TV
            serviceType.contains("airplay") -> when {
                combinedHints.contains("lg") -> TvBrand.LG_WEBOS
                combinedHints.contains("samsung") -> TvBrand.SAMSUNG
                combinedHints.contains("sony") || combinedHints.contains("bravia") -> TvBrand.SONY_BRAVIA
                combinedHints.contains("roku") -> TvBrand.ROKU
                else -> TvBrand.ANDROID_TV
            }
            else -> TvBrand.ANDROID_TV
        }

        val resolvedPort = when {
            brand == TvBrand.ROKU && resolved.port <= 0 -> TvBrand.ROKU.defaultPort
            brand == TvBrand.SAMSUNG -> TvBrand.SAMSUNG.defaultPort
            brand == TvBrand.LG_WEBOS -> TvBrand.LG_WEBOS.defaultPort
            brand == TvBrand.SONY_BRAVIA -> TvBrand.SONY_BRAVIA.defaultPort
            resolved.port > 0 -> resolved.port
            else -> brand.defaultPort
        }

        return DiscoveredTv(
            uniqueKey = "mdns_${hostAddress}_${brand.name}",
            name = rawName.ifBlank { brand.displayName },
            ipAddress = hostAddress,
            port = resolvedPort,
            brand = brand,
            modelName = modelFromTxt,
            discoverySource = "mDNS / NSD",
            serviceType = serviceType.trimEnd('.')
        )
    }

    @Suppress("DEPRECATION")
    private fun pickBestIpv4Address(info: NsdServiceInfo): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ipv4 = info.hostAddresses.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            if (ipv4 != null) return ipv4.hostAddress
            val fallback = info.hostAddresses.firstOrNull { !it.isLoopbackAddress }
            if (fallback != null) return fallback.hostAddress?.substringBefore('%')
        }
        val legacyHost = info.host ?: return null
        return if (!legacyHost.isLoopbackAddress) {
            legacyHost.hostAddress?.substringBefore('%')
        } else {
            null
        }
    }

    private fun parseTxtAttributes(info: NsdServiceInfo): Map<String, String> {
        return runCatching {
            info.attributes.mapNotNull { (key, bytes) ->
                val value = bytes?.toString(Charsets.UTF_8)?.trim()
                if (!value.isNullOrEmpty()) key.lowercase() to value else null
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun isAudioOnlyCastDevice(model: String, capabilitiesMask: String?): Boolean {
        val m = model.lowercase()
        if (m.contains("home mini") || m.contains("nest mini") ||
            m.contains("nest audio") || m.contains("chromecast audio")
        ) {
            return true
        }
        val capInt = capabilitiesMask?.toIntOrNull()
        return capInt != null && (capInt and 1) == 0
    }

    private fun runSsdpScan(durationMs: Long, onFound: (DiscoveredTv) -> Unit) {
        val searchTargets = listOf(
            "roku:ecp",
            "urn:lge-com:service:webos-second-screen:1",
            "urn:dial-multiscreen-org:service:dial:1",
            "urn:schemas-upnp-org:device:MediaRenderer:1",
            "ssdp:all"
        )

        runCatching {
            DatagramSocket().use { socket ->
                socket.soTimeout = 700
                socket.broadcast = true
                val multicastAddr = InetAddress.getByName("239.255.255.250")

                for (st in searchTargets) {
                    val query = buildString {
                        append("M-SEARCH * HTTP/1.1\r\n")
                        append("HOST: 239.255.255.250:1900\r\n")
                        append("MAN: \"ssdp:discover\"\r\n")
                        append("MX: 2\r\n")
                        append("ST: $st\r\n")
                        append("\r\n")
                    }.toByteArray()
                    val packet = DatagramPacket(query, query.size, multicastAddr, 1900)
                    runCatching { socket.send(packet) }
                }

                val deadline = System.currentTimeMillis() + durationMs
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    val recv = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(recv)
                        val responseText = String(recv.data, 0, recv.length)
                        val ip = recv.address.hostAddress ?: continue
                        val parsed = parseSsdpResponse(ip, responseText)
                        if (parsed != null) {
                            onFound(parsed)
                        }
                    } catch (_: SocketTimeoutException) {
                        // Continue waiting until deadline
                    }
                }
            }
        }
    }

    private fun parseSsdpResponse(ip: String, raw: String): DiscoveredTv? {
        val headers = mutableMapOf<String, String>()
        raw.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val k = line.substring(0, idx).trim().lowercase()
                val v = line.substring(idx + 1).trim()
                headers[k] = v
            }
        }

        val st = headers["st"].orEmpty().lowercase()
        val server = headers["server"].orEmpty().lowercase()
        val usn = headers["usn"].orEmpty().lowercase()
        val location = headers["location"].orEmpty()

        val looksLikeTv = st.contains("roku") ||
            st.contains("webos") ||
            st.contains("dial") ||
            st.contains("mediarenderer") ||
            server.contains("roku") ||
            server.contains("webos") ||
            server.contains("samsung") ||
            server.contains("sony") ||
            server.contains("bravia") ||
            usn.contains("samsung") ||
            usn.contains("lge")

        if (!looksLikeTv) return null

        val xmlMeta = if (location.startsWith("http://")) fetchXmlMetadata(location) else null
        val combined = "$server $st $usn ${xmlMeta?.manufacturer.orEmpty()} ${xmlMeta?.friendlyName.orEmpty()}".lowercase()

        val brand = when {
            combined.contains("roku") -> TvBrand.ROKU
            combined.contains("lge") || combined.contains("webos") -> TvBrand.LG_WEBOS
            combined.contains("samsung") || combined.contains("tizen") -> TvBrand.SAMSUNG
            combined.contains("sony") || combined.contains("bravia") -> TvBrand.SONY_BRAVIA
            combined.contains("android") || combined.contains("google") -> TvBrand.ANDROID_TV
            else -> return null
        }

        val defaultPort = brand.defaultPort
        val name = xmlMeta?.friendlyName?.ifBlank { brand.displayName } ?: brand.displayName
        return DiscoveredTv(
            uniqueKey = "ssdp_${ip}_${brand.name}",
            name = name,
            ipAddress = ip,
            port = defaultPort,
            brand = brand,
            modelName = xmlMeta?.modelName.orEmpty(),
            discoverySource = "Wi-Fi SSDP",
            serviceType = headers["st"].orEmpty()
        )
    }

    private data class UpnpMetadata(
        val friendlyName: String = "",
        val manufacturer: String = "",
        val modelName: String = ""
    )

    private fun fetchXmlMetadata(url: String): UpnpMetadata? = runCatching {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val xml = resp.body?.string().orEmpty()
            var friendlyName = ""
            var manufacturer = ""
            var modelName = ""
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var tag = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> tag = parser.name
                    XmlPullParser.TEXT -> {
                        val txt = parser.text?.trim().orEmpty()
                        when (tag) {
                            "friendlyName", "friendly-device-name", "user-device-name" ->
                                if (friendlyName.isEmpty()) friendlyName = txt
                            "manufacturer" -> if (manufacturer.isEmpty()) manufacturer = txt
                            "modelName", "model-name" -> if (modelName.isEmpty()) modelName = txt
                        }
                    }
                    XmlPullParser.END_TAG -> tag = ""
                }
                event = parser.next()
            }
            UpnpMetadata(friendlyName, manufacturer, modelName)
        }
    }.getOrNull()
}
