package com.omerta.rootforge.data.repository

import com.omerta.rootforge.data.model.FlashMode
import com.omerta.rootforge.data.model.UsbDeviceType

/** Real, known VID mappings for the chipsets/vendors this toolkit targets. */
object UsbVendorTable {
    const val VID_SAMSUNG = 0x04E8
    const val VID_GOOGLE = 0x18D1
    const val VID_QUALCOMM = 0x05C6
    const val VID_MEDIATEK = 0x0E8D

    fun classify(vendorId: Int): Pair<UsbDeviceType, FlashMode> = when (vendorId) {
        VID_SAMSUNG -> UsbDeviceType.ANDROID_DOWNLOAD to FlashMode.DOWNLOAD
        VID_GOOGLE -> UsbDeviceType.ANDROID_FASTBOOT to FlashMode.FASTBOOT
        VID_QUALCOMM -> UsbDeviceType.ANDROID_EDL to FlashMode.EDL
        VID_MEDIATEK -> UsbDeviceType.ANDROID_MTK_BROM to FlashMode.MTK_BROM
        else -> UsbDeviceType.UNKNOWN to FlashMode.NORMAL
    }

    fun manufacturerName(vendorId: Int): String? = when (vendorId) {
        VID_SAMSUNG -> "Samsung Electronics"
        VID_GOOGLE -> "Google Inc."
        VID_QUALCOMM -> "Qualcomm Incorporated"
        VID_MEDIATEK -> "MediaTek Inc."
        else -> null
    }
}
