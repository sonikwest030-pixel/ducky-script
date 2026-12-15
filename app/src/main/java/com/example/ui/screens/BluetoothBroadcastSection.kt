package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.device.DeviceConnectionCoordinator
import com.example.domain.model.BluetoothBroadcastState
import com.example.domain.model.HardwareCapabilities
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberObsidian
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
fun BluetoothBroadcastCard(
    coordinator: DeviceConnectionCoordinator,
    broadcastState: BluetoothBroadcastState,
    capabilities: HardwareCapabilities,
    hasBtPermissions: Boolean,
    onRequestPermissions: () -> Unit
) {
    var nameInput by remember(broadcastState.broadcastName) {
        mutableStateOf(broadcastState.broadcastName)
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        coordinator.refreshCapabilities()
    }

    CyberCard(
        borderColor = if (broadcastState.isBroadcasting) NeonGreen else NeonViolet.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.BroadcastOnPersonal,
                    contentDescription = "Точка Bluetooth",
                    tint = if (broadcastState.isBroadcasting) NeonGreen else NeonViolet,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Точка Bluetooth (Сервер / HID)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Другие устройства находят и подключаются к вам",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Имя точки Bluetooth") },
            placeholder = { Text("keyboard_28") },
            singleLine = true,
            enabled = !broadcastState.isBroadcasting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bt_broadcast_name_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusBadgeChip(
                label = "BLE-вещание",
                active = broadcastState.isBleAdvertising,
                activeColor = NeonGreen
            )
            StatusBadgeChip(
                label = "GATT HID 0x1812",
                active = broadcastState.isGattServerOpen,
                activeColor = NeonCyan
            )
            StatusBadgeChip(
                label = "Classic HID",
                active = broadcastState.isHidProfileRegistered,
                activeColor = NeonViolet
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = broadcastState.statusDetail,
            style = MaterialTheme.typography.bodySmall,
            color = if (broadcastState.isBroadcasting) NeonGreen else TextSecondary
        )
        if (broadcastState.isBroadcasting && broadcastState.actualAdapterName.isNotBlank()) {
            Text(
                text = "Системное имя Bluetooth: ${broadcastState.actualAdapterName}",
                style = MaterialTheme.typography.labelMedium,
                color = if (broadcastState.adapterNameApplied) NeonCyan else NeonAmber
            )
        }
        if (!capabilities.isBleMultipleAdvertisementSupported && capabilities.hasBluetoothAdapter) {
            Text(
                text = "Примечание: адаптер не поддерживает BLE Peripheral Advertising — используйте кнопку «Сделать видимым» и профиль Classic HID.",
                style = MaterialTheme.typography.bodySmall,
                color = NeonAmber
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!hasBtPermissions) {
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier.testTag("bt_broadcast_permission_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonViolet,
                    contentColor = TextPrimary
                )
            ) {
                Text("Разрешить раздачу Bluetooth")
            }
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!broadcastState.isBroadcasting) {
                    Button(
                        onClick = {
                            val targetName = nameInput.trim().ifBlank { "keyboard_28" }
                            nameInput = targetName
                            coordinator.bluetoothManager.startBluetoothBroadcast(targetName)
                        },
                        modifier = Modifier.testTag("bt_start_broadcast_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(
                            Icons.Filled.BroadcastOnPersonal,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Раздавать «${nameInput.ifBlank { "keyboard_28" }}»", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { coordinator.bluetoothManager.stopBluetoothBroadcast() },
                        modifier = Modifier.testTag("bt_stop_broadcast_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCrimson,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Остановить точку")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val intent: Intent = coordinator.bluetoothManager.createDiscoverableIntent(300)
                        discoverableLauncher.launch(intent)
                    },
                    modifier = Modifier.testTag("bt_discoverable_button")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Видимость 5 мин")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Подключённые к вам устройства (${broadcastState.connectedClients.size}):",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (broadcastState.connectedClients.isEmpty()) {
            Text(
                text = if (broadcastState.isBroadcasting) {
                    "Пока никто не подключился. Откройте поиск Bluetooth на ПК или другом устройстве, выберите «${broadcastState.broadcastName}» и выполните сопряжение."
                } else {
                    "Запустите раздачу, чтобы внешние устройства могли подключиться к «${nameInput.ifBlank { "keyboard_28" }}»."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                broadcastState.connectedClients.forEach { client ->
                    Surface(
                        color = NeonGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.BluetoothConnected,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = client.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${client.address} • ${client.channel}${if (client.subscribedToHidReports) " • HID-ввод активен" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = NeonGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadgeChip(
    label: String,
    active: Boolean,
    activeColor: Color
) {
    Surface(
        color = (if (active) activeColor else TextMuted).copy(alpha = 0.14f),
        border = BorderStroke(1.dp, if (active) activeColor else com.example.ui.theme.CyberBorder),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = if (active) "● $label" else "○ $label",
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else TextMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
