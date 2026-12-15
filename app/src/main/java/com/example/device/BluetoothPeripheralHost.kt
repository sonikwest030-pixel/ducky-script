package com.example.device

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import com.example.domain.model.ConnectedPeripheralClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

private const val TAG = "BtPeripheralHost"

/**
 * Hosts a real BLE Peripheral (GATT Server with HID-over-GATT 0x1812 service + Advertising)
 * so external devices can discover and connect TO this phone under the configured name (e.g. "keyboard_28").
 */
class BluetoothPeripheralHost(
    private val context: Context,
    private val bluetoothManager: BluetoothManager?,
    private val hasConnectPerm: () -> Boolean,
    private val hasAdvertisePerm: () -> Boolean
) {
    companion object {
        val UUID_HID_SERVICE: UUID = UUID.fromString("00001812-0000-1000-8000-00805f9b34fb")
        val UUID_HID_INFO: UUID = UUID.fromString("00002a4a-0000-1000-8000-00805f9b34fb")
        val UUID_HID_REPORT_MAP: UUID = UUID.fromString("00002a4b-0000-1000-8000-00805f9b34fb")
        val UUID_HID_CONTROL_POINT: UUID = UUID.fromString("00002a4c-0000-1000-8000-00805f9b34fb")
        val UUID_HID_REPORT: UUID = UUID.fromString("00002a4d-0000-1000-8000-00805f9b34fb")
        val UUID_PROTOCOL_MODE: UUID = UUID.fromString("00002a4e-0000-1000-8000-00805f9b34fb")
        val UUID_CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        val UUID_REPORT_REFERENCE: UUID = UUID.fromString("00002908-0000-1000-8000-00805f9b34fb")
    }

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _isGattServerOpen = MutableStateFlow(false)
    val isGattServerOpen: StateFlow<Boolean> = _isGattServerOpen.asStateFlow()

    private val _gattClients = MutableStateFlow<List<ConnectedPeripheralClient>>(emptyList())
    val gattClients: StateFlow<List<ConnectedPeripheralClient>> = _gattClients.asStateFlow()

    private val _peripheralStatus = MutableStateFlow("")
    val peripheralStatus: StateFlow<String> = _peripheralStatus.asStateFlow()

    private var advertiser: BluetoothLeAdvertiser? = null
    private var gattServer: BluetoothGattServer? = null
    private var keyboardReportChar: BluetoothGattCharacteristic? = null
    private var mouseReportChar: BluetoothGattCharacteristic? = null
    private var consumerReportChar: BluetoothGattCharacteristic? = null
    private var absPointerReportChar: BluetoothGattCharacteristic? = null
    private val connectedDevices = linkedMapOf<String, BluetoothDevice>()
    private val subscribedAddresses = linkedSetOf<String>()
    private var previousAdapterName: String? = null
    private var currentReportValue: ByteArray = HidKeymap.RELEASE_REPORT

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            _isAdvertising.value = true
            _peripheralStatus.value = "BLE-вещание активно (устройства видят точку)"
        }

        override fun onStartFailure(errorCode: Int) {
            _isAdvertising.value = false
            val reason = when (errorCode) {
                ADVERTISE_FAILED_DATA_TOO_LARGE -> "слишком длинное имя/данные BLE"
                ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "нет свободных BLE-слотов"
                ADVERTISE_FAILED_ALREADY_STARTED -> "вещание уже запущено"
                ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "BLE Peripheral не поддерживается оборудованием"
                else -> "код ошибки $errorCode"
            }
            _peripheralStatus.value = "BLE-вещание не запущено: $reason"
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(device: BluetoothDevice?, status: Int, newState: Int) {
            val dev = device ?: return
            val addr = dev.address ?: return
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                connectedDevices[addr] = dev
                refreshClientList()
                val devName = if (hasConnectPerm()) dev.name ?: addr else addr
                _peripheralStatus.value = "Внешнее устройство подключилось по BLE: $devName"
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                connectedDevices.remove(addr)
                subscribedAddresses.remove(addr)
                refreshClientList()
                _peripheralStatus.value = "Внешнее BLE-устройство отключилось ($addr)"
            }
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicReadRequest(
            device: BluetoothDevice?,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic?
        ) {
            if (!hasConnectPerm() || device == null || characteristic == null) return
            val data = when (characteristic.uuid) {
                UUID_HID_INFO -> byteArrayOf(0x11, 0x01, 0x00, 0x03) // HID v1.11, remote wake, normally connectable
                UUID_HID_REPORT_MAP -> HidKeymap.KEYBOARD_REPORT_DESCRIPTOR
                UUID_PROTOCOL_MODE -> byteArrayOf(0x01) // Report Protocol Mode
                UUID_HID_REPORT -> currentReportValue
                else -> byteArrayOf(0x00)
            }
            val slice = if (offset < data.size) data.copyOfRange(offset, data.size) else ByteArray(0)
            gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice?,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic?,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (!hasConnectPerm() || device == null) return
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorReadRequest(
            device: BluetoothDevice?,
            requestId: Int,
            offset: Int,
            descriptor: BluetoothGattDescriptor?
        ) {
            if (!hasConnectPerm() || device == null || descriptor == null) return
            val value = when (descriptor.uuid) {
                UUID_REPORT_REFERENCE -> when (descriptor.characteristic) {
                    mouseReportChar -> byteArrayOf(HidKeymap.REPORT_ID_MOUSE.toByte(), 0x01)
                    consumerReportChar -> byteArrayOf(HidKeymap.REPORT_ID_CONSUMER.toByte(), 0x01)
                    absPointerReportChar -> byteArrayOf(HidKeymap.REPORT_ID_ABSOLUTE_POINTER.toByte(), 0x01)
                    else -> byteArrayOf(HidKeymap.REPORT_ID_KEYBOARD.toByte(), 0x01)
                }
                else -> if (device.address in subscribedAddresses) {
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                } else {
                    BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                }
            }
            val slice = if (offset < value.size) value.copyOfRange(offset, value.size) else ByteArray(0)
            gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorWriteRequest(
            device: BluetoothDevice?,
            requestId: Int,
            descriptor: BluetoothGattDescriptor?,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (!hasConnectPerm() || device == null || descriptor == null) return
            if (descriptor.uuid == UUID_CCCD) {
                val enabled = value != null && value.contentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                if (enabled) {
                    subscribedAddresses.add(device.address)
                } else {
                    subscribedAddresses.remove(device.address)
                }
                refreshClientList()
            }
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun start(adapter: BluetoothAdapter, broadcastName: String): Pair<Boolean, String> {
        stop(adapter)

        if (!hasConnectPerm() || !hasAdvertisePerm()) {
            return false to ""
        }

        // 1. Set Bluetooth Adapter local name to broadcastName (e.g. "keyboard_28")
        var nameApplied = false
        var actualName = adapter.name.orEmpty()
        if (actualName != broadcastName) {
            previousAdapterName = actualName
            nameApplied = try {
                adapter.setName(broadcastName)
            } catch (e: SecurityException) {
                Log.w(TAG, "Cannot rename adapter", e)
                false
            }
            actualName = adapter.name.orEmpty()
        } else {
            nameApplied = true
        }

        // 2. Open BLE GATT Server with standard HID-over-GATT Service (0x1812)
        try {
            val server = bluetoothManager?.openGattServer(context, gattServerCallback)
            if (server != null) {
                val hidService = BluetoothGattService(
                    UUID_HID_SERVICE,
                    BluetoothGattService.SERVICE_TYPE_PRIMARY
                )

                val hidInfoChar = BluetoothGattCharacteristic(
                    UUID_HID_INFO,
                    BluetoothGattCharacteristic.PROPERTY_READ,
                    BluetoothGattCharacteristic.PERMISSION_READ
                )
                val reportMapChar = BluetoothGattCharacteristic(
                    UUID_HID_REPORT_MAP,
                    BluetoothGattCharacteristic.PROPERTY_READ,
                    BluetoothGattCharacteristic.PERMISSION_READ
                )
                val protocolModeChar = BluetoothGattCharacteristic(
                    UUID_PROTOCOL_MODE,
                    BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
                    BluetoothGattCharacteristic.PERMISSION_READ or BluetoothGattCharacteristic.PERMISSION_WRITE
                )
                val controlPointChar = BluetoothGattCharacteristic(
                    UUID_HID_CONTROL_POINT,
                    BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
                    BluetoothGattCharacteristic.PERMISSION_WRITE
                )
                fun buildInputReportChar(): BluetoothGattCharacteristic =
                    BluetoothGattCharacteristic(
                        UUID_HID_REPORT,
                        BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                        BluetoothGattCharacteristic.PERMISSION_READ
                    ).apply {
                        addDescriptor(
                            BluetoothGattDescriptor(
                                UUID_CCCD,
                                BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
                            )
                        )
                        addDescriptor(
                            BluetoothGattDescriptor(
                                UUID_REPORT_REFERENCE,
                                BluetoothGattDescriptor.PERMISSION_READ
                            )
                        )
                    }

                val kbdChar = buildInputReportChar()
                val msChar = buildInputReportChar()
                val consChar = buildInputReportChar()
                val absChar = buildInputReportChar()

                hidService.addCharacteristic(hidInfoChar)
                hidService.addCharacteristic(reportMapChar)
                hidService.addCharacteristic(protocolModeChar)
                hidService.addCharacteristic(controlPointChar)
                hidService.addCharacteristic(kbdChar)
                hidService.addCharacteristic(msChar)
                hidService.addCharacteristic(consChar)
                hidService.addCharacteristic(absChar)

                server.addService(hidService)
                gattServer = server
                keyboardReportChar = kbdChar
                mouseReportChar = msChar
                consumerReportChar = consChar
                absPointerReportChar = absChar
                _isGattServerOpen.value = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open GATT server", e)
            _isGattServerOpen.value = false
            _peripheralStatus.value = "Ошибка GATT-сервера: ${e.localizedMessage}"
        }

        // 3. Start BLE Advertising (0x1812 in primary packet, device name in scan response)
        val leAdv = adapter.bluetoothLeAdvertiser
        if (leAdv != null && adapter.isMultipleAdvertisementSupported) {
            advertiser = leAdv
            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(true)
                .setTimeout(0)
                .build()

            val advData = AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .addServiceUuid(ParcelUuid(UUID_HID_SERVICE))
                .build()

            val scanResponse = AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .build()

            try {
                leAdv.startAdvertising(settings, advData, scanResponse, advertiseCallback)
            } catch (e: Exception) {
                Log.e(TAG, "startAdvertising failed", e)
                _peripheralStatus.value = "BLE-вещание недоступно: ${e.localizedMessage}"
            }
        } else {
            _peripheralStatus.value =
                "BLE-вещание не поддерживается этим адаптером; доступно подключение по классическому Bluetooth HID"
        }

        return nameApplied to actualName
    }

    @SuppressLint("MissingPermission")
    fun sendReportToBleClients(
        report: ByteArray,
        reportId: Int = HidKeymap.REPORT_ID_KEYBOARD
    ): Result<Int> {
        val server = gattServer
            ?: return Result.failure(IllegalStateException("GATT-сервер не запущен"))
        val char = when (reportId) {
            HidKeymap.REPORT_ID_MOUSE -> mouseReportChar
            HidKeymap.REPORT_ID_CONSUMER -> consumerReportChar
            HidKeymap.REPORT_ID_ABSOLUTE_POINTER -> absPointerReportChar
            else -> keyboardReportChar
        } ?: return Result.failure(IllegalStateException("Характеристика HID Report #$reportId отсутствует"))
        if (!hasConnectPerm()) {
            return Result.failure(IllegalStateException("Нет разрешения BLUETOOTH_CONNECT"))
        }

        val targets = connectedDevices.values.filter { it.address in subscribedAddresses }
        if (targets.isEmpty()) {
            return Result.failure(IllegalStateException("Нет BLE-клиентов, подписанных на HID-отчёты"))
        }

        currentReportValue = report
        var sentCount = 0
        for (dev in targets) {
            val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                server.notifyCharacteristicChanged(dev, char, false, report) == BluetoothGatt.GATT_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                run {
                    char.value = report
                    server.notifyCharacteristicChanged(dev, char, false)
                }
            }
            if (ok) sentCount++
        }
        return if (sentCount > 0) {
            Result.success(sentCount)
        } else {
            Result.failure(IllegalStateException("Не удалось отправить BLE HID уведомление"))
        }
    }

    fun hasSubscribedBleClients(): Boolean =
        connectedDevices.keys.any { it in subscribedAddresses }

    @SuppressLint("MissingPermission")
    fun stop(adapter: BluetoothAdapter?) {
        try {
            if (hasAdvertisePerm()) {
                advertiser?.stopAdvertising(advertiseCallback)
            }
        } catch (e: Exception) {
            Log.w(TAG, "stopAdvertising error", e)
        } finally {
            advertiser = null
            _isAdvertising.value = false
        }

        try {
            if (hasConnectPerm()) {
                gattServer?.close()
            }
        } catch (e: Exception) {
            Log.w(TAG, "gattServer close error", e)
        } finally {
            gattServer = null
            keyboardReportChar = null
            mouseReportChar = null
            consumerReportChar = null
            absPointerReportChar = null
            connectedDevices.clear()
            subscribedAddresses.clear()
            _gattClients.value = emptyList()
            _isGattServerOpen.value = false
        }

        previousAdapterName?.let { oldName ->
            if (oldName.isNotBlank() && adapter != null && hasConnectPerm()) {
                try {
                    adapter.setName(oldName)
                } catch (_: Exception) {
                }
            }
            previousAdapterName = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun refreshClientList() {
        _gattClients.value = connectedDevices.values.map { dev ->
            val name = if (hasConnectPerm()) dev.name?.takeIf { it.isNotBlank() } else null
            ConnectedPeripheralClient(
                name = name ?: "BLE-клиент ${dev.address}",
                address = dev.address,
                channel = "BLE GATT",
                subscribedToHidReports = dev.address in subscribedAddresses
            )
        }
    }
}
