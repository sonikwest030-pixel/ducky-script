package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.device.DeviceConnectionCoordinator
import com.example.domain.model.BluetoothBroadcastState
import com.example.domain.model.BluetoothDeviceItem
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.HardwareCapabilities
import com.example.domain.model.UsbDeviceInfo
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DevicesScreen(
    initialTab: Int,
    coordinator: DeviceConnectionCoordinator,
    connectedDevice: ConnectedDeviceInfo,
    capabilities: HardwareCapabilities,
    usbDevices: List<UsbDeviceInfo>,
    bluetoothDevices: List<BluetoothDeviceItem>,
    isBluetoothScanning: Boolean,
    broadcastState: BluetoothBroadcastState,
    usbStatusMessage: String,
    bluetoothStatusMessage: String,
    hidProfileAvailable: Boolean,
    hidAppRegistered: Boolean,
    onOpenRemote: () -> Unit = {}
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var hasBtPermissions by remember {
        mutableStateOf(coordinator.bluetoothManager.hasAllPermissions())
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasBtPermissions = results.values.all { it }
        if (hasBtPermissions) {
            coordinator.bluetoothManager.initHidProfileIfPermitted()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CyberPanelDark,
            contentColor = NeonCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("devices_usb_tab"),
                text = { Text("USB OTG") },
                icon = { Icon(Icons.Filled.Usb, contentDescription = "USB OTG") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("devices_bt_tab"),
                text = { Text("Bluetooth / Точка") },
                icon = { Icon(Icons.Filled.Bluetooth, contentDescription = "Bluetooth") }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (connectedDevice.isConnected) {
                item {
                    CyberCard(borderColor = NeonGreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Активное подключение",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonGreen
                                )
                                Text(
                                    text = connectedDevice.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${connectedDevice.transport.label} • ${connectedDevice.identifier}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextSecondary
                                )
                            }
                            Button(
                                onClick = { coordinator.disconnectAll() },
                                modifier = Modifier.testTag("disconnect_active_device_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCrimson,
                                    contentColor = TextPrimary
                                )
                            ) {
                                Icon(Icons.Filled.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Отключить")
                            }
                        }
                        if (connectedDevice.canSendHidReports) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onOpenRemote,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("devices_open_remote_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = CyberObsidian
                                )
                            ) {
                                Icon(Icons.Filled.DesktopWindows, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Открыть экран ПК и сенсорное управление", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    CyberCard(borderColor = NeonCyan.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "USB Host / OTG",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (capabilities.hasUsbHostFeature) {
                                        "Аппаратный режим USB Host поддерживается"
                                    } else {
                                        "USB Host (OTG) не заявлен системой устройства"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (capabilities.hasUsbHostFeature) NeonGreen else NeonAmber
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = usbStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    coordinator.usbManager.refreshDevices()
                                    coordinator.refreshCapabilities()
                                },
                                modifier = Modifier.testTag("usb_scan_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = CyberObsidian
                                )
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Поиск")
                            }
                        }
                    }
                }

                if (usbDevices.isEmpty()) {
                    item {
                        CyberCard {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "USB-устройства не обнаружены",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Подключите совместимый USB OTG-адаптер, отладочную плату или программатор (CDC/Serial/HID/Vendor) и нажмите «Поиск». Фиктивные устройства не отображаются.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(usbDevices, key = { it.deviceId }) { usb ->
                        CyberCard(
                            borderColor = if (usb.isCompatible) NeonCyan.copy(alpha = 0.5f) else NeonAmber.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = usb.productName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${usb.manufacturerName} • ${usb.deviceName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "VID: 0x${usb.vendorId.toString(16).uppercase().padStart(4, '0')}  PID: 0x${usb.productId.toString(16).uppercase().padStart(4, '0')}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                            Text(
                                text = "Интерфейсы (${usb.interfaceCount}): ${usb.interfaceSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (usb.isCompatible) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (usb.isCompatible) NeonGreen else NeonAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = usb.compatibilityReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (usb.isCompatible) NeonGreen else NeonAmber
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { coordinator.usbManager.requestConnect(usb.deviceId) },
                                    enabled = usb.isCompatible,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonCyan,
                                        contentColor = CyberObsidian
                                    )
                                ) {
                                    Text(if (usb.hasPermission) "Подключить" else "Запросить доступ")
                                }
                                if (connectedDevice.isConnected && connectedDevice.name == usb.productName) {
                                    OutlinedButton(onClick = { coordinator.usbManager.disconnect() }) {
                                        Text("Отключить")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Primary Bluetooth Mode: Broadcast Point "keyboard_28"
                item {
                    BluetoothBroadcastCard(
                        coordinator = coordinator,
                        broadcastState = broadcastState,
                        capabilities = capabilities,
                        hasBtPermissions = hasBtPermissions,
                        onRequestPermissions = {
                            btPermissionLauncher.launch(
                                coordinator.bluetoothManager.requiredRuntimePermissions()
                            )
                        }
                    )
                }

                // Secondary: Client scan (optional)
                item {
                    CyberCard(borderColor = CyberBorder) {
                        Text(
                            text = "Поиск внешних устройств (режим клиента)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Адаптер: ${if (capabilities.hasBluetoothAdapter) "Есть" else "Нет"} • Включён: ${if (capabilities.isBluetoothEnabled) "Да" else "Нет"} • HID: ${if (hidAppRegistered) "Готов" else if (hidProfileAvailable) "Доступен" else "Недоступен"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bluetoothStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (hasBtPermissions) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (isBluetoothScanning) coordinator.bluetoothManager.stopScan()
                                        else coordinator.bluetoothManager.startScan()
                                    },
                                    modifier = Modifier.testTag("bt_scan_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BluetoothSearching,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBluetoothScanning) "Остановить поиск" else "Найти устройства")
                                }
                                if (isBluetoothScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = NeonCyan,
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }
                }

                items(bluetoothDevices, key = { it.address }) { bt ->
                    CyberCard(
                        borderColor = if (bt.isBonded) NeonViolet.copy(alpha = 0.6f) else CyberBorder
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bt.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${bt.address} • ${bt.typeLabel}${if (bt.isBonded) " • Сопряжено" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextSecondary
                                )
                            }
                            if (bt.rssi != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.SignalCellularAlt,
                                        contentDescription = "Сигнал RSSI",
                                        tint = signalColor(bt.rssi),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${bt.rssi} dBm",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = signalColor(bt.rssi),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (bt.isBle) {
                                Button(
                                    onClick = {
                                        coordinator.bluetoothManager.connectDevice(
                                            bt.address,
                                            preferHid = false
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonCyan,
                                        contentColor = CyberObsidian
                                    )
                                ) {
                                    Text("BLE GATT")
                                }
                            }
                            if (bt.isBonded && hidAppRegistered) {
                                Button(
                                    onClick = {
                                        coordinator.bluetoothManager.connectDevice(
                                            bt.address,
                                            preferHid = true
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonViolet,
                                        contentColor = TextPrimary
                                    )
                                ) {
                                    Text("Bluetooth HID")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun signalColor(rssi: Int) = when {
    rssi >= -60 -> NeonGreen
    rssi >= -80 -> NeonCyan
    else -> NeonAmber
}
