package com.omerta.rootforge.data.model

enum class UsbDeviceType { ANDROID_ADB, ANDROID_FASTBOOT, ANDROID_DOWNLOAD, ANDROID_EDL, ANDROID_MTK_BROM, UNKNOWN }
enum class UsbConnectionState { CONNECTED, PERMISSION_REQUESTED, PERMISSION_GRANTED, PERMISSION_DENIED, DISCONNECTED }
enum class FlashMode { NORMAL, DOWNLOAD, FASTBOOT, EDL, MTK_BROM, RECOVERY }

data class UsbInterfaceInfo(
    val interfaceClass: Int,
    val interfaceSubclass: Int,
    val interfaceProtocolHex: String,
    val endpointCount: Int,
)

data class UsbDeviceInfo(
    val deviceId: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturerName: String?,
    val deviceName: String,
    val devicePath: String?,
    val manufacturer: String?,
    val serialNumber: String?,
    val deviceClassHex: String,
    val deviceSubclassHex: String,
    val deviceProtocolHex: String,
    val interfaceCount: Int,
    val endpointCount: Int,
    val hasPermission: Boolean,
    val deviceType: UsbDeviceType,
    val connectionState: UsbConnectionState,
    val suggestedFlashMode: FlashMode,
    val interfaces: List<UsbInterfaceInfo> = emptyList(),
)
