package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.TvBrand
import com.example.model.TvDevice

@Entity(tableName = "tv_devices")
data class TvDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val ipAddress: String,
    val port: Int,
    val macAddress: String = "",
    val bluetoothAddress: String = "",
    val brandName: String,
    val pairingToken: String = "",
    val modelName: String = "",
    val isIrFallbackEnabled: Boolean = false,
    val lastConnectedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): TvDevice {
        val brand = runCatching { TvBrand.valueOf(brandName) }.getOrDefault(TvBrand.ROKU)
        return TvDevice(
            id = id,
            name = name,
            ipAddress = ipAddress,
            port = port,
            macAddress = macAddress,
            bluetoothAddress = bluetoothAddress,
            brand = brand,
            pairingToken = pairingToken,
            modelName = modelName,
            isIrFallbackEnabled = isIrFallbackEnabled,
            lastConnectedAt = lastConnectedAt
        )
    }

    companion object {
        fun fromDomain(device: TvDevice): TvDeviceEntity = TvDeviceEntity(
            id = device.id,
            name = device.name,
            ipAddress = device.ipAddress,
            port = device.port,
            macAddress = device.macAddress,
            bluetoothAddress = device.bluetoothAddress,
            brandName = device.brand.name,
            pairingToken = device.pairingToken,
            modelName = device.modelName,
            isIrFallbackEnabled = device.isIrFallbackEnabled,
            lastConnectedAt = device.lastConnectedAt
        )
    }
}

@Entity(tableName = "favorite_channels")
data class FavoriteChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val channelNumber: String,
    val createdAt: Long = System.currentTimeMillis()
)
