package com.example.device

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.domain.model.UsbDeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "UsbOtgManager"

class UsbOtgManager(private val context: Context) {

    private val usbManager: UsbManager? =
        context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private val actionUsbPermission = "${context.packageName}.USB_PERMISSION"

    private val _devices = MutableStateFlow<List<UsbDeviceInfo>>(emptyList())
    val devices: StateFlow<List<UsbDeviceInfo>> = _devices.asStateFlow()

    private val _activeUsbDevice = MutableStateFlow<UsbDeviceInfo?>(null)
    val activeUsbDevice: StateFlow<UsbDeviceInfo?> = _activeUsbDevice.asStateFlow()

    private val _statusMessage = MutableStateFlow("Сканирование USB OTG не выполнялось")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var activeConnection: UsbDeviceConnection? = null
    private var activeInterface: UsbInterface? = null
    private var activeOutEndpoint: UsbEndpoint? = null
    private var activeRawDevice: UsbDevice? = null
    private var isReceiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                actionUsbPermission -> {
                    val device = extractUsbDevice(intent)
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    refreshDevices()
                    if (granted && device != null) {
                        connectToDevice(device)
                    } else {
                        _statusMessage.value = "Разрешение на доступ к USB-устройству отклонено пользователем"
                    }
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    refreshDevices()
                    _statusMessage.value = "Обнаружено новое USB OTG-устройство"
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val detached = extractUsbDevice(intent)
                    if (detached != null && detached.deviceId == activeRawDevice?.deviceId) {
                        disconnect()
                        _statusMessage.value = "Подключённое USB-устройство отключено"
                    }
                    refreshDevices()
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractUsbDevice(intent: Intent): UsbDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
    }

    fun hasUsbHostSupport(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)

    fun register() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(actionUsbPermission)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(
            context,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        isReceiverRegistered = true
        refreshDevices()
    }

    fun unregister() {
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(usbReceiver)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "USB receiver already unregistered", e)
            }
            isReceiverRegistered = false
        }
        disconnect()
    }

    fun refreshDevices() {
        val manager = usbManager
        if (manager == null || !hasUsbHostSupport()) {
            _devices.value = emptyList()
            _statusMessage.value = "USB Host (OTG) не поддерживается данным устройством"
            return
        }

        val list = manager.deviceList.values.map { device -> toDeviceInfo(manager, device) }
        _devices.value = list
        _statusMessage.value = if (list.isEmpty()) {
            "Совместимые USB OTG-устройства не обнаружены"
        } else {
            "Найдено USB-устройств: ${list.size}"
        }
    }

    fun requestConnect(deviceId: Int) {
        val manager = usbManager ?: run {
            _statusMessage.value = "Сервис UsbManager недоступен"
            return
        }
        val device = manager.deviceList.values.firstOrNull { it.deviceId == deviceId } ?: run {
            _statusMessage.value = "USB-устройство больше не подключено"
            refreshDevices()
            return
        }

        if (manager.hasPermission(device)) {
            connectToDevice(device)
        } else {
            val permissionIntent = PendingIntent.getBroadcast(
                context,
                device.deviceId,
                Intent(actionUsbPermission).setPackage(context.packageName),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            _statusMessage.value = "Запрос разрешения на доступ к ${device.productName ?: device.deviceName}..."
            manager.requestPermission(device, permissionIntent)
        }
    }

    private fun connectToDevice(device: UsbDevice) {
        val manager = usbManager ?: return
        disconnect()

        val compatibleInterface = findCompatibleInterface(device)
        if (compatibleInterface == null) {
            _statusMessage.value =
                "Устройство обнаружено, но не содержит поддерживаемого интерфейса CDC/Serial/HID/Vendor"
            return
        }

        val connection = manager.openDevice(device)
        if (connection == null) {
            _statusMessage.value = "Не удалось открыть USB-соединение с устройством"
            return
        }

        if (!connection.claimInterface(compatibleInterface, true)) {
            connection.close()
            _statusMessage.value = "Не удалось занять USB-интерфейс (устройство занято системой)"
            return
        }

        var outEndpoint: UsbEndpoint? = null
        for (i in 0 until compatibleInterface.endpointCount) {
            val ep = compatibleInterface.getEndpoint(i)
            if (ep.direction == UsbConstants.USB_DIR_OUT &&
                (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK ||
                    ep.type == UsbConstants.USB_ENDPOINT_XFER_INT)
            ) {
                outEndpoint = ep
                break
            }
        }

        activeConnection = connection
        activeInterface = compatibleInterface
        activeOutEndpoint = outEndpoint
        activeRawDevice = device

        val info = toDeviceInfo(manager, device)
        _activeUsbDevice.value = info
        _statusMessage.value = if (outEndpoint != null) {
            "Подключено по USB OTG: ${info.productName} (канал передачи готов)"
        } else {
            "Подключено по USB OTG: ${info.productName} (только контрольный канал)"
        }
    }

    fun sendBytes(payload: ByteArray): Result<Int> {
        val connection = activeConnection
            ?: return Result.failure(IllegalStateException("USB OTG устройство не подключено"))
        val endpoint = activeOutEndpoint
            ?: return Result.failure(
                IllegalStateException("У подключённого USB-устройства отсутствует OUT endpoint для записи")
            )

        val transferred = connection.bulkTransfer(endpoint, payload, payload.size, 1500)
        return if (transferred >= 0) {
            Result.success(transferred)
        } else {
            Result.failure(IllegalStateException("Ошибка USB bulkTransfer (код $transferred)"))
        }
    }

    fun canTransmitBytes(): Boolean = activeConnection != null && activeOutEndpoint != null

    fun disconnect() {
        try {
            activeInterface?.let { iface ->
                activeConnection?.releaseInterface(iface)
            }
            activeConnection?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing USB connection", e)
        } finally {
            activeConnection = null
            activeInterface = null
            activeOutEndpoint = null
            activeRawDevice = null
            _activeUsbDevice.value = null
            _statusMessage.value = "USB-устройство отключено"
        }
    }

    private fun findCompatibleInterface(device: UsbDevice): UsbInterface? {
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.interfaceClass == UsbConstants.USB_CLASS_CDC_DATA ||
                iface.interfaceClass == UsbConstants.USB_CLASS_COMM ||
                iface.interfaceClass == UsbConstants.USB_CLASS_HID ||
                iface.interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC
            ) {
                return iface
            }
        }
        return null
    }

    private fun toDeviceInfo(manager: UsbManager, device: UsbDevice): UsbDeviceInfo {
        val classes = (0 until device.interfaceCount).map { idx ->
            usbClassLabel(device.getInterface(idx).interfaceClass)
        }.distinct()
        val compatIface = findCompatibleInterface(device)
        val compatReason = if (compatIface != null) {
            "Совместим: ${usbClassLabel(compatIface.interfaceClass)}"
        } else {
            "Несовместимый класс интерфейса (${classes.joinToString()})"
        }
        val vidHex = device.vendorId.toString(16).uppercase().padStart(4, '0')
        val pidHex = device.productId.toString(16).uppercase().padStart(4, '0')
        return UsbDeviceInfo(
            deviceId = device.deviceId,
            deviceName = device.deviceName,
            productName = device.productName?.takeIf { it.isNotBlank() }
                ?: "USB-устройство ($vidHex:$pidHex)",
            manufacturerName = device.manufacturerName?.takeIf { it.isNotBlank() }
                ?: "Производитель не указан",
            vendorId = device.vendorId,
            productId = device.productId,
            interfaceCount = device.interfaceCount,
            interfaceSummary = classes.ifEmpty { listOf("Нет интерфейсов") }.joinToString(", "),
            isCompatible = compatIface != null,
            compatibilityReason = compatReason,
            hasPermission = manager.hasPermission(device)
        )
    }

    private fun usbClassLabel(usbClass: Int): String = when (usbClass) {
        UsbConstants.USB_CLASS_COMM -> "CDC Control"
        UsbConstants.USB_CLASS_CDC_DATA -> "CDC Serial Data"
        UsbConstants.USB_CLASS_HID -> "HID"
        UsbConstants.USB_CLASS_MASS_STORAGE -> "Mass Storage"
        UsbConstants.USB_CLASS_VENDOR_SPEC -> "Vendor Serial/Bridge"
        else -> "Class $usbClass"
    }
}
