package com.example.device

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.domain.model.BluetoothBroadcastState
import com.example.domain.model.BluetoothDeviceItem
import com.example.domain.model.ConnectedPeripheralClient
import com.example.domain.model.ConnectionTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private const val TAG = "BluetoothDeviceMgr"

class BluetoothDeviceManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _devices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val devices: StateFlow<List<BluetoothDeviceItem>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusMessage = MutableStateFlow("Точка Bluetooth готова к запуску")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _connectedName = MutableStateFlow<String?>(null)
    val connectedName: StateFlow<String?> = _connectedName.asStateFlow()

    private val _connectedAddress = MutableStateFlow<String?>(null)
    val connectedAddress: StateFlow<String?> = _connectedAddress.asStateFlow()

    private val _connectedTransport = MutableStateFlow(ConnectionTransport.NONE)
    val connectedTransport: StateFlow<ConnectionTransport> = _connectedTransport.asStateFlow()

    private val _hidProfileAvailable = MutableStateFlow(false)
    val hidProfileAvailable: StateFlow<Boolean> = _hidProfileAvailable.asStateFlow()

    private val _hidAppRegistered = MutableStateFlow(false)
    val hidAppRegistered: StateFlow<Boolean> = _hidAppRegistered.asStateFlow()

    private val _broadcastName = MutableStateFlow("keyboard_28")
    private val _isBroadcasting = MutableStateFlow(false)
    private val _adapterNameApplied = MutableStateFlow(false)
    private val _actualAdapterName = MutableStateFlow("")
    private val _connectedHidClient = MutableStateFlow<ConnectedPeripheralClient?>(null)
    private val _broadcastDetailOverride = MutableStateFlow<String?>(null)

    private val peripheralHost = BluetoothPeripheralHost(
        context = context,
        bluetoothManager = bluetoothManager,
        hasConnectPerm = ::hasConnectPermission,
        hasAdvertisePerm = ::hasAdvertisePermission
    )

    private val _broadcastState = MutableStateFlow(BluetoothBroadcastState())
    val broadcastState: StateFlow<BluetoothBroadcastState> = _broadcastState.asStateFlow()

    private var leScanner: BluetoothLeScanner? = null
    private var activeGatt: BluetoothGatt? = null
    private var hidDeviceProxy: BluetoothHidDevice? = null
    private var connectedHidHost: BluetoothDevice? = null
    private val hidExecutor = Executors.newSingleThreadExecutor()
    private val discoveredMap = LinkedHashMap<String, BluetoothDeviceItem>()
    private var receiverRegistered = false

    init {
        scope.launch {
            combine(
                _broadcastName,
                _isBroadcasting,
                peripheralHost.isAdvertising,
                peripheralHost.isGattServerOpen,
                _hidAppRegistered
            ) { name, active, adv, gattOpen, hidReg ->
                Triple(name, active, Triple(adv, gattOpen, hidReg))
            }.combine(
                combine(
                    peripheralHost.gattClients,
                    _connectedHidClient,
                    peripheralHost.peripheralStatus,
                    _broadcastDetailOverride
                ) { gattClients, hidClient, pStatus, overrideMsg ->
                    Pair(gattClients to hidClient, pStatus to overrideMsg)
                }
            ) { left, right ->
                val (name, active, flags) = left
                val (adv, gattOpen, hidReg) = flags
                val (clientsPair, statusPair) = right
                val (gattClients, hidClient) = clientsPair
                val (pStatus, overrideMsg) = statusPair
                val allClients = buildList {
                    if (hidClient != null) add(hidClient)
                    addAll(gattClients)
                }
                val detail = when {
                    !active && !overrideMsg.isNullOrBlank() -> overrideMsg
                    !active -> "Точка «$name» остановлена"
                    allClients.isNotEmpty() -> "Подключено устройств к «$name»: ${allClients.size}"
                    pStatus.isNotBlank() -> pStatus
                    else -> "Точка «$name» активна — ожидание входящих подключений..."
                }
                BluetoothBroadcastState(
                    broadcastName = name,
                    isBroadcasting = active,
                    isBleAdvertising = adv,
                    isGattServerOpen = gattOpen,
                    isHidProfileRegistered = hidReg,
                    adapterNameApplied = _adapterNameApplied.value,
                    actualAdapterName = _actualAdapterName.value,
                    statusDetail = detail,
                    connectedClients = allClients
                )
            }.collect { state ->
                _broadcastState.value = state
            }
        }
    }

    private val classicDiscoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!hasConnectPermission()) return
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = extractBtDevice(intent) ?: return
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
                        .takeIf { it != Short.MIN_VALUE }?.toInt()
                    addOrUpdateDevice(device, rssi, isBleHint = false)
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractBtDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private val bleScanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            val device = result?.device ?: return
            if (!hasConnectPermission()) return
            addOrUpdateDevice(device, result.rssi, isBleHint = true)
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
            _statusMessage.value = "Ошибка BLE-сканирования (код $errorCode)"
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                val name = if (hasConnectPermission()) gatt?.device?.name else null
                _connectedName.value = name ?: gatt?.device?.address ?: "BLE-устройство"
                _connectedAddress.value = gatt?.device?.address
                _connectedTransport.value = ConnectionTransport.BLE_GATT
                _statusMessage.value = "Подключено по BLE GATT: ${_connectedName.value}"
                if (hasConnectPermission()) gatt?.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (_connectedTransport.value == ConnectionTransport.BLE_GATT) {
                    _connectedName.value = null
                    _connectedAddress.value = null
                    _connectedTransport.value = ConnectionTransport.NONE
                }
                _statusMessage.value = "BLE GATT соединение закрыто (статус $status)"
                gatt?.close()
                if (activeGatt == gatt) activeGatt = null
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val count = gatt?.services?.size ?: 0
                _statusMessage.value = "BLE GATT подключён (сервисов: $count)"
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            _hidAppRegistered.value = registered
            if (registered && pluggedDevice != null && hasConnectPermission()) {
                onHidHostConnected(pluggedDevice)
            } else if (!registered) {
                _connectedHidClient.value = null
                _statusMessage.value = "Регистрация HID-профиля снята системой"
            }
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            if (!hasConnectPermission()) return
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (device != null) onHidHostConnected(device)
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    connectedHidHost = null
                    _connectedHidClient.value = null
                    if (_connectedTransport.value == ConnectionTransport.BLUETOOTH_HID) {
                        _connectedName.value = null
                        _connectedAddress.value = null
                        _connectedTransport.value = ConnectionTransport.NONE
                    }
                    _statusMessage.value = "Внешнее устройство отключилось от Bluetooth HID"
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun onHidHostConnected(device: BluetoothDevice) {
        val hostName = device.name?.takeIf { it.isNotBlank() } ?: device.address
        connectedHidHost = device
        _connectedHidClient.value = ConnectedPeripheralClient(
            name = hostName,
            address = device.address,
            channel = "Bluetooth HID",
            subscribedToHidReports = true
        )
        _connectedName.value = hostName
        _connectedAddress.value = device.address
        _connectedTransport.value = ConnectionTransport.BLUETOOTH_HID
        _statusMessage.value = "К точке «${_broadcastName.value}» подключился клиент: $hostName"
    }

    private val hidServiceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.HID_DEVICE && proxy is BluetoothHidDevice) {
                hidDeviceProxy = proxy
                _hidProfileAvailable.value = true
                registerHidProfileWithName(_broadcastName.value)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDeviceProxy = null
                _hidAppRegistered.value = false
                _hidProfileAvailable.value = false
                _connectedHidClient.value = null
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidProfileWithName(deviceName: String) {
        val proxy = hidDeviceProxy ?: return
        if (!hasConnectPermission()) return
        try {
            if (_hidAppRegistered.value) {
                proxy.unregisterApp()
            }
            val sdp = BluetoothHidDeviceAppSdpSettings(
                deviceName,
                "Virtual Keyboard, Mouse & Remote ($deviceName)",
                "DuckyScript Studio",
                BluetoothHidDevice.SUBCLASS1_COMBO,
                HidKeymap.COMPOSITE_REPORT_DESCRIPTOR
            )
            val qos = BluetoothHidDeviceAppQosSettings(
                BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                800, 9, 0, 11250, BluetoothHidDeviceAppQosSettings.MAX
            )
            proxy.registerApp(sdp, null, qos, hidExecutor, hidCallback)
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing BT permission during HID registerApp", e)
        } catch (e: Exception) {
            Log.e(TAG, "HID registerApp failed", e)
        }
    }

    fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    fun hasAllPermissions(): Boolean = requiredRuntimePermissions().all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasScanPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun hasConnectPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    private fun hasAdvertisePermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    fun hasBluetoothHardware(): Boolean = bluetoothAdapter != null
    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true
    fun hasBleFeature(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    fun isBleMultipleAdvertisementSupported(): Boolean =
        bluetoothAdapter?.isMultipleAdvertisementSupported == true

    fun register() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            ContextCompat.registerReceiver(
                context,
                classicDiscoveryReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }
        initHidProfileIfPermitted()
    }

    fun initHidProfileIfPermitted() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled || !hasConnectPermission()) return
        if (hidDeviceProxy == null) {
            try {
                val supported = adapter.getProfileProxy(
                    context,
                    hidServiceListener,
                    BluetoothProfile.HID_DEVICE
                )
                if (!supported) _hidProfileAvailable.value = false
            } catch (e: Exception) {
                Log.w(TAG, "Bluetooth HID profile proxy unavailable", e)
                _hidProfileAvailable.value = false
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startBluetoothBroadcast(name: String = "keyboard_28") {
        val cleanName = name.trim().ifBlank { "keyboard_28" }
        _broadcastName.value = cleanName

        val adapter = bluetoothAdapter
        if (adapter == null) {
            val msg = "Bluetooth-адаптер отсутствует на данном устройстве"
            _broadcastDetailOverride.value = msg
            _statusMessage.value = msg
            return
        }
        if (!adapter.isEnabled) {
            val msg = "Включите Bluetooth в настройках системы перед запуском точки"
            _broadcastDetailOverride.value = msg
            _statusMessage.value = msg
            return
        }
        if (!hasAllPermissions()) {
            val msg = "Требуются разрешения Bluetooth (Подключение и Вещание)"
            _broadcastDetailOverride.value = msg
            _statusMessage.value = msg
            return
        }

        _broadcastDetailOverride.value = null
        initHidProfileIfPermitted()
        registerHidProfileWithName(cleanName)

        val (applied, actualName) = peripheralHost.start(adapter, cleanName)
        _adapterNameApplied.value = applied
        _actualAdapterName.value = actualName
        _isBroadcasting.value = true
        _statusMessage.value = if (applied) {
            "Точка Bluetooth «$cleanName» запущена и готова к входящим подключениям"
        } else {
            "Точка запущена (текущее системное имя: «$actualName»; прошивка не дала сменить имя автоматически)"
        }
    }

    fun stopBluetoothBroadcast() {
        peripheralHost.stop(bluetoothAdapter)
        _isBroadcasting.value = false
        _adapterNameApplied.value = false
        _actualAdapterName.value = ""
        _broadcastDetailOverride.value = null
        _statusMessage.value = "Раздача точки Bluetooth «${_broadcastName.value}» остановлена"
    }

    fun createDiscoverableIntent(durationSeconds: Int = 300): Intent {
        return Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, durationSeconds.coerceIn(30, 3600))
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _statusMessage.value = "Bluetooth-адаптер отсутствует на данном устройстве"
            return
        }
        if (!adapter.isEnabled) {
            _statusMessage.value = "Bluetooth выключен. Включите Bluetooth в настройках системы"
            return
        }
        if (!hasAllPermissions()) {
            _statusMessage.value = "Требуются разрешения Bluetooth для поиска устройств"
            return
        }

        initHidProfileIfPermitted()
        discoveredMap.clear()

        try {
            adapter.bondedDevices?.forEach { bonded ->
                addOrUpdateDevice(bonded, rssi = null, isBleHint = false)
            }
        } catch (e: SecurityException) {
            _statusMessage.value = "Нет разрешения BLUETOOTH_CONNECT"
            return
        }

        _isScanning.value = true
        _statusMessage.value = "Поиск Bluetooth и BLE устройств..."

        if (hasBleFeature() && hasScanPermission()) {
            leScanner = adapter.bluetoothLeScanner
            try {
                leScanner?.startScan(bleScanCallback)
            } catch (e: Exception) {
                Log.w(TAG, "BLE scan failed", e)
            }
        }

        try {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            adapter.startDiscovery()
        } catch (e: Exception) {
            Log.w(TAG, "Classic BT discovery failed", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        _isScanning.value = false
        try {
            if (hasScanPermission()) {
                leScanner?.stopScan(bleScanCallback)
                bluetoothAdapter?.cancelDiscovery()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping BT scan", e)
        }
        _statusMessage.value = if (discoveredMap.isEmpty()) {
            "Доступные Bluetooth-устройства не найдены"
        } else {
            "Найдено устройств: ${discoveredMap.size}"
        }
    }

    @SuppressLint("MissingPermission")
    fun connectDevice(address: String, preferHid: Boolean) {
        val adapter = bluetoothAdapter ?: return
        if (!hasConnectPermission()) {
            _statusMessage.value = "Нет разрешения BLUETOOTH_CONNECT"
            return
        }
        stopScan()

        val device = try {
            adapter.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            _statusMessage.value = "Некорректный MAC-адрес устройства"
            return
        }

        if (preferHid) {
            val hid = hidDeviceProxy
            if (hid != null && _hidAppRegistered.value) {
                try {
                    val initiated = hid.connect(device)
                    _statusMessage.value = if (initiated) {
                        "Подключение Bluetooth HID к ${device.name ?: address}..."
                    } else {
                        "Не удалось инициировать HID-соединение"
                    }
                    return
                } catch (e: Exception) {
                    _statusMessage.value = "Ошибка HID-подключения: ${e.localizedMessage}"
                }
            }
        }

        try {
            activeGatt?.close()
            activeGatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            _statusMessage.value = "Подключение к ${device.name ?: address} по BLE GATT..."
        } catch (e: Exception) {
            _statusMessage.value = "Ошибка BLE-подключения: ${e.localizedMessage}"
        }
    }

    @SuppressLint("MissingPermission")
    fun sendHidKeyReport(modifier: Byte, keyCode: Byte): Result<Unit> {
        val pressReport = HidKeymap.buildReport(modifier, keyCode)
        val hid = hidDeviceProxy
        val host = connectedHidHost
        if (hid != null && host != null && hasConnectPermission()) {
            val pressOk = hid.sendReport(host, HidKeymap.REPORT_ID_KEYBOARD, pressReport)
            val releaseOk = hid.sendReport(host, HidKeymap.REPORT_ID_KEYBOARD, HidKeymap.RELEASE_REPORT)
            if (pressOk && releaseOk) return Result.success(Unit)
        }

        if (peripheralHost.hasSubscribedBleClients()) {
            peripheralHost.sendReportToBleClients(pressReport, HidKeymap.REPORT_ID_KEYBOARD).getOrThrow()
            peripheralHost.sendReportToBleClients(HidKeymap.RELEASE_REPORT, HidKeymap.REPORT_ID_KEYBOARD).getOrThrow()
            return Result.success(Unit)
        }

        return Result.failure(
            IllegalStateException("Ни один внешний клиент (Bluetooth HID или BLE GATT) не подключён к точке")
        )
    }

    @SuppressLint("MissingPermission")
    fun sendHidMouseMove(dx: Int, dy: Int, buttons: Byte = HidKeymap.MOUSE_NONE, wheel: Int = 0): Result<Unit> {
        val report = HidKeymap.buildMouseReport(buttons, dx, dy, wheel)
        val hid = hidDeviceProxy
        val host = connectedHidHost
        if (hid != null && host != null && hasConnectPermission()) {
            if (hid.sendReport(host, HidKeymap.REPORT_ID_MOUSE, report)) return Result.success(Unit)
        }
        if (peripheralHost.hasSubscribedBleClients()) {
            peripheralHost.sendReportToBleClients(report, HidKeymap.REPORT_ID_MOUSE).getOrThrow()
            return Result.success(Unit)
        }
        return Result.failure(
            IllegalStateException("Подключите ПК, ТВ или телефон к «${_broadcastName.value}» по Bluetooth HID")
        )
    }

    @SuppressLint("MissingPermission")
    fun sendHidMouseClick(buttonMask: Byte = HidKeymap.MOUSE_LEFT): Result<Unit> {
        val press = HidKeymap.buildMouseReport(buttonMask, 0, 0, 0)
        val release = HidKeymap.MOUSE_RELEASE_REPORT
        val hid = hidDeviceProxy
        val host = connectedHidHost
        if (hid != null && host != null && hasConnectPermission()) {
            val p = hid.sendReport(host, HidKeymap.REPORT_ID_MOUSE, press)
            val r = hid.sendReport(host, HidKeymap.REPORT_ID_MOUSE, release)
            if (p && r) return Result.success(Unit)
        }
        if (peripheralHost.hasSubscribedBleClients()) {
            peripheralHost.sendReportToBleClients(press, HidKeymap.REPORT_ID_MOUSE).getOrThrow()
            peripheralHost.sendReportToBleClients(release, HidKeymap.REPORT_ID_MOUSE).getOrThrow()
            return Result.success(Unit)
        }
        return Result.failure(
            IllegalStateException("Подключите ПК, ТВ или телефон к «${_broadcastName.value}» по Bluetooth HID")
        )
    }

    @SuppressLint("MissingPermission")
    fun sendHidConsumerKey(usage: Int): Result<Unit> {
        val press = HidKeymap.buildConsumerReport(usage)
        val release = HidKeymap.CONSUMER_RELEASE_REPORT
        val hid = hidDeviceProxy
        val host = connectedHidHost
        if (hid != null && host != null && hasConnectPermission()) {
            val p = hid.sendReport(host, HidKeymap.REPORT_ID_CONSUMER, press)
            val r = hid.sendReport(host, HidKeymap.REPORT_ID_CONSUMER, release)
            if (p && r) return Result.success(Unit)
        }
        if (peripheralHost.hasSubscribedBleClients()) {
            peripheralHost.sendReportToBleClients(press, HidKeymap.REPORT_ID_CONSUMER).getOrThrow()
            peripheralHost.sendReportToBleClients(release, HidKeymap.REPORT_ID_CONSUMER).getOrThrow()
            return Result.success(Unit)
        }
        return Result.failure(
            IllegalStateException("Подключите ПК, ТВ или телефон к «${_broadcastName.value}» по Bluetooth HID")
        )
    }

    @SuppressLint("MissingPermission")
    fun sendHidAbsolutePointer(
        normX: Float,
        normY: Float,
        buttons: Byte = HidKeymap.MOUSE_NONE
    ): Result<Unit> {
        val report = HidKeymap.buildAbsolutePointerReport(buttons, normX, normY)
        val hid = hidDeviceProxy
        val host = connectedHidHost
        if (hid != null && host != null && hasConnectPermission()) {
            if (hid.sendReport(host, HidKeymap.REPORT_ID_ABSOLUTE_POINTER, report)) {
                return Result.success(Unit)
            }
        }
        if (peripheralHost.hasSubscribedBleClients()) {
            peripheralHost.sendReportToBleClients(report, HidKeymap.REPORT_ID_ABSOLUTE_POINTER).getOrThrow()
            return Result.success(Unit)
        }
        return Result.failure(
            IllegalStateException("Подключите ПК или телефон к «${_broadcastName.value}» по Bluetooth HID")
        )
    }

    suspend fun sendHidAbsoluteTap(
        normX: Float,
        normY: Float,
        buttonMask: Byte = HidKeymap.MOUSE_LEFT
    ): Result<Unit> {
        val press = sendHidAbsolutePointer(normX, normY, buttonMask)
        if (press.isFailure) return press
        kotlinx.coroutines.delay(25L)
        return sendHidAbsolutePointer(normX, normY, HidKeymap.MOUSE_NONE)
    }

    enum class HidTextMappingMode {
        STANDARD_ASCII,
        RUSSIAN_JCUKEN,
        TRANSLITERATE
    }

    suspend fun sendHidText(
        text: String,
        pressEnter: Boolean = false,
        mappingMode: HidTextMappingMode = HidTextMappingMode.STANDARD_ASCII
    ): Result<Unit> {
        val processed = when (mappingMode) {
            HidTextMappingMode.TRANSLITERATE -> HidKeymap.transliterateToAscii(text)
            else -> text
        }
        for (ch in processed) {
            val pair = when (mappingMode) {
                HidTextMappingMode.RUSSIAN_JCUKEN -> HidKeymap.charToHidPairRussianLayout(ch)
                else -> HidKeymap.charToHidPair(ch)
            } ?: continue
            val res = sendHidKeyReport(pair.first, pair.second)
            if (res.isFailure) return res
            kotlinx.coroutines.delay(14L)
        }
        if (pressEnter) {
            val enterCode = HidKeymap.keyNameToUsage("ENTER") ?: return Result.success(Unit)
            return sendHidKeyReport(HidKeymap.MOD_NONE, enterCode)
        }
        return Result.success(Unit)
    }

    suspend fun sendHidBackspaceCount(count: Int): Result<Unit> {
        val bsCode = HidKeymap.keyNameToUsage("BACKSPACE") ?: return Result.success(Unit)
        repeat(count.coerceIn(0, 64)) {
            val res = sendHidKeyReport(HidKeymap.MOD_NONE, bsCode)
            if (res.isFailure) return res
            kotlinx.coroutines.delay(12L)
        }
        return Result.success(Unit)
    }

    fun getAdapterForRfcomm(): BluetoothAdapter? = bluetoothAdapter
    fun hasRfcommConnectPermission(): Boolean = hasConnectPermission()

    fun isHidReadyForReports(): Boolean =
        (hidDeviceProxy != null && connectedHidHost != null &&
            _connectedTransport.value == ConnectionTransport.BLUETOOTH_HID) ||
            peripheralHost.hasSubscribedBleClients()

    @SuppressLint("MissingPermission")
    fun disconnect() {
        try {
            if (hasConnectPermission()) {
                activeGatt?.disconnect()
                activeGatt?.close()
                connectedHidHost?.let { host ->
                    hidDeviceProxy?.disconnect(host)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error disconnecting Bluetooth", e)
        } finally {
            activeGatt = null
            connectedHidHost = null
            _connectedHidClient.value = null
            _connectedName.value = null
            _connectedAddress.value = null
            _connectedTransport.value = ConnectionTransport.NONE
            _statusMessage.value = "Bluetooth-соединение отключено"
        }
    }

    @SuppressLint("MissingPermission")
    fun unregister() {
        stopScan()
        stopBluetoothBroadcast()
        disconnect()
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(classicDiscoveryReceiver)
            } catch (_: IllegalArgumentException) {
            }
            receiverRegistered = false
        }
        try {
            hidDeviceProxy?.let { proxy ->
                if (hasConnectPermission()) proxy.unregisterApp()
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error closing HID proxy", e)
        }
        hidDeviceProxy = null
        hidExecutor.shutdownNow()
    }

    @SuppressLint("MissingPermission")
    private fun addOrUpdateDevice(device: BluetoothDevice, rssi: Int?, isBleHint: Boolean) {
        val address = device.address ?: return
        val name = device.name?.takeIf { it.isNotBlank() } ?: "Устройство $address"
        val isBle = isBleHint ||
            device.type == BluetoothDevice.DEVICE_TYPE_LE ||
            device.type == BluetoothDevice.DEVICE_TYPE_DUAL
        val isBonded = device.bondState == BluetoothDevice.BOND_BONDED
        val typeLabel = when (device.type) {
            BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
            BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual / BLE"
            BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic / HID"
            else -> if (isBleHint) "BLE" else "Bluetooth"
        }

        val item = BluetoothDeviceItem(
            name = name,
            address = address,
            rssi = rssi ?: discoveredMap[address]?.rssi,
            isBonded = isBonded,
            isBle = isBle,
            supportsHidProfile = _hidAppRegistered.value && isBonded,
            typeLabel = typeLabel
        )
        discoveredMap[address] = item
        _devices.value = discoveredMap.values.sortedWith(
            compareByDescending<BluetoothDeviceItem> { it.isBonded }
                .thenByDescending { it.rssi ?: Int.MIN_VALUE }
        )
    }
}
