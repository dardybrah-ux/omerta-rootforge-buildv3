package com.omerta.rootforge.data.repository

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.os.Build
import com.omerta.rootforge.data.model.UsbConnectionState
import com.omerta.rootforge.data.model.UsbDeviceInfo
import com.omerta.rootforge.data.model.UsbInterfaceInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rebuilt from the original UsbRepository, which was already the one genuinely real
 * piece of device I/O in the app (real UsbManager enumeration, real permission
 * requests, real openDevice calls). The only change here is removing
 * getSimulatedDevices() — the 3 hardcoded fake Samsung/Pixel/Qualcomm entries the
 * OTG screen was silently blending in with real hardware.
 */
@Singleton
class UsbRepository @Inject constructor(@ApplicationContext private val context: Context) {

    companion object {
        const val ACTION_USB_DEVICE_ATTACHED = "android.hardware.usb.action.USB_DEVICE_ATTACHED"
        const val ACTION_USB_DEVICE_DETACHED = "android.hardware.usb.action.USB_DEVICE_DETACHED"
        const val ACTION_USB_PERMISSION = "com.omerta.rootforge.USB_PERMISSION"
    }

    private val usbManager: UsbManager? = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    fun isUsbHostSupported(): Boolean =
        context.packageManager.hasSystemFeature("android.hardware.usb.host")

    fun getConnectedDevices(): List<UsbDeviceInfo> {
        val manager = usbManager ?: return emptyList()
        return manager.deviceList.values.map { mapUsbDevice(manager, it) }
    }

    fun requestPermission(device: UsbDeviceInfo) {
        val manager = usbManager ?: return
        val usbDevice = manager.deviceList.values.firstOrNull { it.deviceId.toString() == device.deviceId } ?: return
        val intent = Intent(ACTION_USB_PERMISSION).setPackage(context.packageName)
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        else PendingIntent.FLAG_UPDATE_CURRENT
        manager.requestPermission(usbDevice, PendingIntent.getBroadcast(context, 0, intent, flags))
    }

    fun hasPermission(device: UsbDeviceInfo): Boolean {
        val manager = usbManager ?: return false
        val usbDevice = manager.deviceList.values.firstOrNull { it.deviceId.toString() == device.deviceId } ?: return false
        return manager.hasPermission(usbDevice)
    }

    fun openConnection(device: UsbDeviceInfo): UsbDeviceConnection? {
        val manager = usbManager ?: return null
        val usbDevice = manager.deviceList.values.firstOrNull { it.deviceId.toString() == device.deviceId } ?: return null
        if (!manager.hasPermission(usbDevice)) return null
        return manager.openDevice(usbDevice)
    }

    private fun mapUsbDevice(manager: UsbManager, device: UsbDevice): UsbDeviceInfo {
        val (deviceType, flashMode) = UsbVendorTable.classify(device.vendorId)
        val hasPermission = manager.hasPermission(device)
        val interfaces = (0 until device.interfaceCount).map { i ->
            val iface = device.getInterface(i)
            UsbInterfaceInfo(
                interfaceClass = iface.interfaceClass,
                interfaceSubclass = iface.interfaceSubclass,
                interfaceProtocolHex = "0x%02X".format(iface.interfaceProtocol),
                endpointCount = iface.endpointCount,
            )
        }
        return UsbDeviceInfo(
            deviceId = device.deviceId.toString(),
            vendorId = device.vendorId,
            productId = device.productId,
            manufacturerName = device.manufacturerName ?: UsbVendorTable.manufacturerName(device.vendorId),
            deviceName = device.productName ?: device.deviceName,
            devicePath = device.deviceName,
            manufacturer = device.manufacturerName ?: UsbVendorTable.manufacturerName(device.vendorId),
            serialNumber = if (hasPermission) device.serialNumber else null, // serial requires permission on API 29+
            deviceClassHex = "0x%02X".format(device.deviceClass),
            deviceSubclassHex = "0x%02X".format(device.deviceSubclass),
            deviceProtocolHex = "0x%02X".format(device.deviceProtocol),
            interfaceCount = device.interfaceCount,
            endpointCount = interfaces.sumOf { it.endpointCount },
            hasPermission = hasPermission,
            deviceType = deviceType,
            connectionState = if (hasPermission) UsbConnectionState.PERMISSION_GRANTED else UsbConnectionState.CONNECTED,
            suggestedFlashMode = flashMode,
            interfaces = interfaces,
        )
    }

    fun createUsbReceiver(onDeviceChanged: () -> Unit): BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_USB_DEVICE_ATTACHED, ACTION_USB_DEVICE_DETACHED, ACTION_USB_PERMISSION -> onDeviceChanged()
            }
        }
    }

    fun getUsbIntentFilter(): IntentFilter = IntentFilter().apply {
        addAction(ACTION_USB_DEVICE_ATTACHED)
        addAction(ACTION_USB_DEVICE_DETACHED)
        addAction(ACTION_USB_PERMISSION)
    }
}
