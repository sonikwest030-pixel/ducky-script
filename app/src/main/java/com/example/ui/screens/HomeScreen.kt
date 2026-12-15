package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.store.CuratedStoreCatalog
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.ConnectionTransport
import com.example.domain.model.HardwareCapabilities
import com.example.ui.components.AnimatedCyberLogo
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class HomeModuleCard(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    connectedDevice: ConnectedDeviceInfo,
    capabilities: HardwareCapabilities,
    projectCount: Int,
    historyCount: Int,
    onOpenUsb: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenRemote: () -> Unit,
    onOpenLiveType: () -> Unit,
    onOpenWebPortal: () -> Unit,
    onOpenSettings: () -> Unit,
    isExpandedWidth: Boolean
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val modules = listOf(
        HomeModuleCard(
            title = "USB OTG",
            subtitle = if (capabilities.hasUsbHostFeature) "Поиск и подключение" else "Не поддерживается",
            icon = Icons.Filled.Usb,
            accent = NeonCyan,
            testTag = "home_usb_card",
            onClick = onOpenUsb
        ),
        HomeModuleCard(
            title = "Bluetooth / BLE",
            subtitle = if (capabilities.hasBluetoothAdapter) "Точка keyboard_28 / BLE" else "Адаптер не найден",
            icon = Icons.Filled.Bluetooth,
            accent = NeonViolet,
            testTag = "home_bluetooth_card",
            onClick = onOpenBluetooth
        ),
        HomeModuleCard(
            title = "Редактор кода",
            subtitle = "Ducky, Python, JS, JSON",
            icon = Icons.Filled.Code,
            accent = NeonCyan,
            testTag = "home_editor_card",
            onClick = onOpenEditor
        ),
        HomeModuleCard(
            title = "ИИ-помощник",
            subtitle = "Генерация и проверка",
            icon = Icons.Filled.AutoAwesome,
            accent = NeonViolet,
            testTag = "home_ai_card",
            onClick = onOpenAi
        ),
        HomeModuleCard(
            title = "Мои проекты",
            subtitle = "Сохранено: $projectCount",
            icon = Icons.Filled.FolderOpen,
            accent = NeonGreen,
            testTag = "home_projects_card",
            onClick = onOpenProjects
        ),
        HomeModuleCard(
            title = "История запусков",
            subtitle = "Записей: $historyCount",
            icon = Icons.Filled.History,
            accent = NeonCyan,
            testTag = "home_history_card",
            onClick = onOpenHistory
        ),
        HomeModuleCard(
            title = "Экран и пульт",
            subtitle = "ПК, ТВ и телефон по BT",
            icon = Icons.Filled.DesktopWindows,
            accent = NeonCyan,
            testTag = "home_remote_card",
            onClick = onOpenRemote
        ),
        HomeModuleCard(
            title = "Живой ввод",
            subtitle = "Печать на другом устройстве",
            icon = Icons.Filled.Keyboard,
            accent = NeonGreen,
            testTag = "home_live_type_card",
            onClick = onOpenLiveType
        ),
        HomeModuleCard(
            title = "Веб-портал",
            subtitle = "Сайт: файлы, экран и доступ",
            icon = Icons.Filled.Language,
            accent = NeonCyan,
            testTag = "home_web_portal_card",
            onClick = onOpenWebPortal
        ),
        HomeModuleCard(
            title = "Магазин скриптов",
            subtitle = "${CuratedStoreCatalog.scripts.size}+ скриптов и сообщество",
            icon = Icons.Filled.Storefront,
            accent = NeonViolet,
            testTag = "home_store_card",
            onClick = onOpenStore
        ),
        HomeModuleCard(
            title = "Справочник команд",
            subtitle = "DuckyScript и примеры",
            icon = Icons.Filled.MenuBook,
            accent = NeonCyan,
            testTag = "home_library_card",
            onClick = onOpenLibrary
        ),
        HomeModuleCard(
            title = "Настройки",
            subtitle = "Gemini API и среда",
            icon = Icons.Filled.Settings,
            accent = TextSecondary,
            testTag = "home_settings_card",
            onClick = onOpenSettings
        )
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (isExpandedWidth) 4 else 2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + slideInVertically { -20 }
            ) {
                CyberCard(
                    borderColor = NeonCyan.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedCyberLogo()
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DuckyScript Studio",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Среда разработки и безопасной автоматизации",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConnectionStatusPill(
                            connectedDevice = connectedDevice,
                            onClick = {
                                when (connectedDevice.transport) {
                                    ConnectionTransport.BLE_PERIPHERAL_SERVER,
                                    ConnectionTransport.BLUETOOTH_HID,
                                    ConnectionTransport.BLE_GATT -> onOpenBluetooth()
                                    else -> onOpenUsb()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onOpenUsb,
                            modifier = Modifier.testTag("home_connect_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = CyberObsidian
                            )
                        ) {
                            Text("Подключить", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(modules, key = { it.title }) { item ->
            CyberCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(item.testTag),
                borderColor = item.accent.copy(alpha = 0.35f),
                onClick = item.onClick
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CyberCard(
                borderColor = NeonGreen.copy(alpha = 0.3f)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Безопасность",
                        tint = NeonGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Контроль безопасности и совместимость",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Работа без ROOT (${capabilities.androidVersionLabel}). Каждый запуск требует подтверждения плана действий, а Python и JS исполняются строго внутри изолированной песочницы приложения.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
