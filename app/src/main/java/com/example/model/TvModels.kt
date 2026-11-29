package com.example.model

enum class TvBrand(
    val displayName: String,
    val defaultPort: Int,
    val transportLabel: String
) {
    ROKU("Roku TV", 8060, "Wi-Fi ECP"),
    SAMSUNG("Samsung Smart TV", 8001, "Wi-Fi Tizen WS"),
    LG_WEBOS("LG webOS TV", 3000, "Wi-Fi SSAP"),
    SONY_BRAVIA("Sony Bravia", 80, "Wi-Fi IRCC"),
    ANDROID_TV("Android / Google TV", 6466, "Wi-Fi / Cast"),
    BLUETOOTH_TV("Bluetooth TV (HID)", 0, "Bluetooth HID"),
    IR_UNIVERSAL("Infrared Blaster", 0, "Hardware IR");

    val isIrOnly: Boolean
        get() = this == IR_UNIVERSAL

    val isBluetooth: Boolean
        get() = this == BLUETOOTH_TV
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    PAIRING_REQUIRED,
    CONNECTED,
    IR_READY,
    ERROR
}

enum class RemoteControlMode {
    DPAD,
    TOUCHPAD,
    KEYBOARD,
    NUMPAD
}

enum class RemoteCommand {
    POWER,
    VOLUME_UP,
    VOLUME_DOWN,
    MUTE,
    CHANNEL_UP,
    CHANNEL_DOWN,
    SCROLL_UP,
    SCROLL_DOWN,
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    DPAD_OK,
    BACK,
    HOME,
    MENU,
    INFO,
    INPUT_SOURCE,
    INPUT_HDMI_1,
    INPUT_HDMI_2,
    INPUT_HDMI_3,
    INPUT_TV,
    PLAY_PAUSE,
    REWIND,
    FAST_FORWARD,
    PREVIOUS,
    NEXT,
    SEARCH,
    NUM_0,
    NUM_1,
    NUM_2,
    NUM_3,
    NUM_4,
    NUM_5,
    NUM_6,
    NUM_7,
    NUM_8,
    NUM_9,
    DASH,
    ENTER
}

data class TvDevice(
    val id: Long = 0L,
    val name: String,
    val ipAddress: String,
    val port: Int,
    val macAddress: String = "",
    val bluetoothAddress: String = "",
    val brand: TvBrand,
    val pairingToken: String = "",
    val modelName: String = "",
    val isIrFallbackEnabled: Boolean = false,
    val lastConnectedAt: Long = System.currentTimeMillis()
)

data class DiscoveredTv(
    val uniqueKey: String,
    val name: String,
    val ipAddress: String,
    val port: Int,
    val brand: TvBrand,
    val modelName: String = "",
    val discoverySource: String,
    val serviceType: String = ""
)

data class BluetoothTvCandidate(
    val address: String,
    val name: String,
    val isPaired: Boolean,
    val isTvOrMediaDevice: Boolean
)

data class TvAppShortcut(
    val id: String,
    val name: String,
    val rokuAppId: String = "",
    val webOsAppId: String = "",
    val samsungAppId: String = "",
    val category: String = "Streaming",
    val isFromTv: Boolean = false
)

enum class IrBrandProfile(val displayName: String) {
    SAMSUNG("Samsung"),
    LG("LG"),
    SONY("Sony"),
    ROKU("Roku / TCL"),
    VIZIO("Vizio"),
    HISENSE("Hisense"),
    PHILIPS("Philips"),
    PANASONIC("Panasonic"),
    XIAOMI("Xiaomi / Mi TV")
}
