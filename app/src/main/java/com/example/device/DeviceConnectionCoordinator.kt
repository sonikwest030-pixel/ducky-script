package com.example.device

import android.content.Context
import android.os.Build
import com.example.domain.model.BluetoothBroadcastState
import com.example.domain.model.BluetoothDeviceItem
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.ConnectionTransport
import com.example.domain.model.HardwareCapabilities
import com.example.domain.model.UsbDeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DeviceConnectionCoordinator(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val usbManager = UsbOtgManager(context)
    val bluetoothManager = BluetoothDeviceManager(context)
    val screenReceiver = PcScreenReceiver(bluetoothManager)

    lateinit var webPortalServer: LocalWebPortalServer
        private set

    private val _connectedDevice = MutableStateFlow(ConnectedDeviceInfo())
    val connectedDevice: StateFlow<ConnectedDeviceInfo> = _connectedDevice.asStateFlow()

    private val _capabilities = MutableStateFlow(readCapabilities())
    val capabilities: StateFlow<HardwareCapabilities> = _capabilities.asStateFlow()

    val usbDevices: StateFlow<List<UsbDeviceInfo>> = usbManager.devices
    val bluetoothDevices: StateFlow<List<BluetoothDeviceItem>> = bluetoothManager.devices
    val isBluetoothScanning: StateFlow<Boolean> = bluetoothManager.isScanning
    val bluetoothBroadcastState: StateFlow<BluetoothBroadcastState> = bluetoothManager.broadcastState
    val screenStreamState: StateFlow<ScreenStreamState> = screenReceiver.streamState
    val webPortalState: StateFlow<WebPortalState>

    init {
        webPortalServer = LocalWebPortalServer(
            context = context.applicationContext,
            onControlTouch = { nx, ny, _ ->
                if (bluetoothManager.isHidReadyForReports()) {
                    scope.launch { bluetoothManager.sendHidAbsoluteTap(nx, ny) }
                }
            },
            onControlText = { txt ->
                val cur = webPortalServer.state.value.liveSyncedText
                val next = if (cur.isEmpty()) txt else "$cur\n$txt"
                webPortalServer.updateLiveSyncedText(next)
                if (bluetoothManager.isHidReadyForReports()) {
                    scope.launch {
                        bluetoothManager.sendHidText(txt, pressEnter = false)
                    }
                }
            },
            onControlKey = { keyName ->
                if (bluetoothManager.isHidReadyForReports()) {
                    when (keyName) {
                        "VOL_UP" -> bluetoothManager.sendHidConsumerKey(HidKeymap.CONSUMER_VOLUME_UP)
                        "VOL_DOWN" -> bluetoothManager.sendHidConsumerKey(HidKeymap.CONSUMER_VOLUME_DOWN)
                        "PLAY_PAUSE" -> bluetoothManager.sendHidConsumerKey(HidKeymap.CONSUMER_PLAY_PAUSE)
                        else -> HidKeymap.keyNameToUsage(keyName)?.let { code ->
                            bluetoothManager.sendHidKeyReport(HidKeymap.MOD_NONE, code)
                        }
                    }
                }
            }
        )
        webPortalState = webPortalServer.state

        usbManager.register()
        bluetoothManager.register()
        screenReceiver.startReceivers()

        scope.launch {
            combine(
                usbManager.activeUsbDevice,
                bluetoothManager.connectedTransport,
                bluetoothManager.connectedName,
                bluetoothManager.connectedAddress,
                bluetoothManager.broadcastState
            ) { usb, btTransport, btName, btAddr, broadcast ->
                val peripheralClient = broadcast.connectedClients.firstOrNull()
                when {
                    usb != null -> ConnectedDeviceInfo(
                        transport = ConnectionTransport.USB_OTG,
                        name = usb.productName,
                        identifier = "VID:${usb.vendorId.toString(16).uppercase()} PID:${usb.productId.toString(16).uppercase()}",
                        statusMessage = "Подключено USB OTG: ${usb.productName}",
                        isConnected = true,
                        canSendHidReports = false,
                        canSendSerialBytes = usbManager.canTransmitBytes()
                    )

                    btTransport != ConnectionTransport.NONE && btName != null -> ConnectedDeviceInfo(
                        transport = btTransport,
                        name = btName,
                        identifier = btAddr ?: "",
                        statusMessage = "Подключено (${btTransport.label}): $btName",
                        isConnected = true,
                        canSendHidReports = bluetoothManager.isHidReadyForReports(),
                        canSendSerialBytes = false
                    )

                    peripheralClient != null -> ConnectedDeviceInfo(
                        transport = ConnectionTransport.BLE_PERIPHERAL_SERVER,
                        name = "${broadcast.broadcastName} ← ${peripheralClient.name}",
                        identifier = peripheralClient.address,
                        statusMessage = "Клиент подключён к точке «${broadcast.broadcastName}»",
                        isConnected = true,
                        canSendHidReports = peripheralClient.subscribedToHidReports,
                        canSendSerialBytes = false
                    )

                    broadcast.isBroadcasting -> ConnectedDeviceInfo(
                        transport = ConnectionTransport.BLE_PERIPHERAL_SERVER,
                        name = "${broadcast.broadcastName} (ожидание)",
                        identifier = "HID/BLE",
                        statusMessage = "Точка «${broadcast.broadcastName}» активна — ожидание подключения",
                        isConnected = false,
                        canSendHidReports = false,
                        canSendSerialBytes = false
                    )

                    else -> ConnectedDeviceInfo(
                        transport = ConnectionTransport.NONE,
                        name = "",
                        identifier = "",
                        statusMessage = "Устройство не подключено",
                        isConnected = false
                    )
                }
            }.collect { info ->
                _connectedDevice.value = info
                _capabilities.value = readCapabilities()
            }
        }
    }

    fun refreshCapabilities() {
        _capabilities.value = readCapabilities()
    }

    fun disconnectAll() {
        usbManager.disconnect()
        bluetoothManager.stopBluetoothBroadcast()
        bluetoothManager.disconnect()
        screenReceiver.clearScreenFrame()
    }

    fun release() {
        webPortalServer.release()
        screenReceiver.stopReceivers()
        usbManager.unregister()
        bluetoothManager.unregister()
    }

    private fun readCapabilities(): HardwareCapabilities {
        return HardwareCapabilities(
            hasUsbHostFeature = usbManager.hasUsbHostSupport(),
            hasBluetoothAdapter = bluetoothManager.hasBluetoothHardware(),
            isBluetoothEnabled = bluetoothManager.isBluetoothEnabled(),
            hasBleSupport = bluetoothManager.hasBleFeature(),
            isBleMultipleAdvertisementSupported = bluetoothManager.isBleMultipleAdvertisementSupported(),
            isHidDeviceProfileSupported = bluetoothManager.hidProfileAvailable.value,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }
}
