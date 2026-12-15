package com.example.domain.model

enum class ConnectionTransport(val label: String) {
    NONE("Не подключено (изолированная среда)"),
    USB_OTG("USB OTG"),
    BLE_GATT("Bluetooth LE (GATT)"),
    BLUETOOTH_HID("Bluetooth HID (клавиатура)"),
    BLE_PERIPHERAL_SERVER("Точка Bluetooth (BLE HID Server)")
}

data class UsbDeviceInfo(
    val deviceId: Int,
    val deviceName: String,
    val productName: String,
    val manufacturerName: String,
    val vendorId: Int,
    val productId: Int,
    val interfaceCount: Int,
    val interfaceSummary: String,
    val isCompatible: Boolean,
    val compatibilityReason: String,
    val hasPermission: Boolean
)

data class BluetoothDeviceItem(
    val name: String,
    val address: String,
    val rssi: Int?,
    val isBonded: Boolean,
    val isBle: Boolean,
    val supportsHidProfile: Boolean,
    val typeLabel: String
)

data class ConnectedPeripheralClient(
    val name: String,
    val address: String,
    val channel: String,
    val subscribedToHidReports: Boolean = false
)

data class BluetoothBroadcastState(
    val broadcastName: String = "keyboard_28",
    val isBroadcasting: Boolean = false,
    val isBleAdvertising: Boolean = false,
    val isGattServerOpen: Boolean = false,
    val isHidProfileRegistered: Boolean = false,
    val adapterNameApplied: Boolean = false,
    val actualAdapterName: String = "",
    val statusDetail: String = "Точка Bluetooth не запущена",
    val connectedClients: List<ConnectedPeripheralClient> = emptyList()
)

data class ConnectedDeviceInfo(
    val transport: ConnectionTransport = ConnectionTransport.NONE,
    val name: String = "",
    val identifier: String = "",
    val statusMessage: String = "Устройство не подключено",
    val isConnected: Boolean = false,
    val canSendHidReports: Boolean = false,
    val canSendSerialBytes: Boolean = false
)

data class HardwareCapabilities(
    val hasUsbHostFeature: Boolean,
    val hasBluetoothAdapter: Boolean,
    val isBluetoothEnabled: Boolean,
    val hasBleSupport: Boolean,
    val isBleMultipleAdvertisementSupported: Boolean,
    val isHidDeviceProfileSupported: Boolean,
    val androidVersionLabel: String
)
