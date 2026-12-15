package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AiProviderMode
import com.example.data.local.StudioSettings
import com.example.domain.model.CommandCategory
import com.example.domain.model.DuckyCommandLibrary
import com.example.domain.model.HardwareCapabilities
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SyntaxColors
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    onInsertSnippet: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CommandCategory?>(null) }

    val commands = remember(searchQuery, selectedCategory) {
        DuckyCommandLibrary.commands.filter { doc ->
            (selectedCategory == null || doc.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    doc.command.contains(searchQuery, ignoreCase = true) ||
                    doc.description.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.45f)) {
                Text(
                    text = "Справочник команд DuckyScript",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Описание синтаксиса, правила безопасного применения и готовые примеры.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Поиск команды (DELAY, STRING, GUI...)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Все") }
                    )
                    CommandCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.title) }
                        )
                    }
                }
            }
        }

        items(commands, key = { it.command }) { doc ->
            CyberCard(borderColor = NeonCyan.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.command,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SyntaxColors.CommandBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = doc.syntax,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonViolet
                        )
                    }
                    OutlinedButton(
                        onClick = { onInsertSnippet(doc.safeExample) },
                        modifier = Modifier.testTag("insert_cmd_${doc.command}")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Вставить")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = doc.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = CyberObsidian,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberBorder)
                ) {
                    Text(
                        text = doc.safeExample,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SyntaxColors.StringGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = doc.safetyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonAmber
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    capabilities: HardwareCapabilities,
    onSetAiMode: (AiProviderMode) -> Unit,
    onSetCustomApiKey: (String) -> Unit,
    onSetCustomModel: (String) -> Unit,
    onSetFontSize: (Int) -> Unit,
    onSetTabSize: (Int) -> Unit,
    onSetAutoIndent: (Boolean) -> Unit,
    onSetAutoCloseBrackets: (Boolean) -> Unit,
    onSetRequireConfirmation: (Boolean) -> Unit,
    onSetStrictSecurity: (Boolean) -> Unit,
    onNotify: (String) -> Unit
) {
    var apiKeyDraft by remember(settings.customGeminiApiKey) { mutableStateOf(settings.customGeminiApiKey) }
    var modelDraft by remember(settings.customGeminiModel) { mutableStateOf(settings.customGeminiModel) }
    var showKey by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = NeonViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ИИ-помощник и API-ключ Gemini",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.aiProviderMode == AiProviderMode.FIREBASE_AI_LOGIC,
                        onClick = { onSetAiMode(AiProviderMode.FIREBASE_AI_LOGIC) }
                    )
                    Column {
                        Text(
                            text = "Встроенный ИИ (Firebase AI Logic)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Работает сразу без ввода API-ключа",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonGreen
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.aiProviderMode == AiProviderMode.CUSTOM_GEMINI_KEY,
                        onClick = { onSetAiMode(AiProviderMode.CUSTOM_GEMINI_KEY) }
                    )
                    Column {
                        Text(
                            text = "Свой API-ключ Gemini",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Использовать собственный ключ из Google AI Studio",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text("API-ключ Gemini (опционально)") },
                    placeholder = { Text("AIza...") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Показать или скрыть ключ"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_api_key_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    label = { Text("Модель для своего ключа") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("gemini-3.5-flash-lite", "gemini-3.8-flash").forEach { preset ->
                        FilterChip(
                            selected = modelDraft.trim() == preset,
                            onClick = { modelDraft = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSetCustomApiKey(apiKeyDraft)
                        onSetCustomModel(modelDraft.ifBlank { "gemini-3.5-flash-lite" })
                        onNotify("Настройки Gemini сохранены")
                    },
                    modifier = Modifier.testTag("save_gemini_settings_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberObsidian
                    )
                ) {
                    Text("Сохранить параметры ИИ")
                }
            }
        }

        item {
            CyberCard(borderColor = NeonCyan.copy(alpha = 0.4f)) {
                Text(
                    text = "Редактор кода",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Размер шрифта: ${settings.editorFontSizeSp} sp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Slider(
                    value = settings.editorFontSizeSp.toFloat(),
                    onValueChange = { onSetFontSize(it.toInt()) },
                    valueRange = 11f..22f,
                    steps = 10
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Отступ (пробелов): ${settings.tabSize}", color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4, 8).forEach { size ->
                            FilterChip(
                                selected = settings.tabSize == size,
                                onClick = { onSetTabSize(size) },
                                label = { Text("$size") }
                            )
                        }
                    }
                }

                SettingSwitchRow(
                    title = "Автоматические отступы",
                    subtitle = "Сохранять отступ при переходе на новую строку",
                    checked = settings.autoIndent,
                    onCheckedChange = onSetAutoIndent
                )
                SettingSwitchRow(
                    title = "Автозакрытие скобок и кавычек",
                    subtitle = "Автоматически добавлять (), [], {}, \"\"",
                    checked = settings.autoCloseBrackets,
                    onCheckedChange = onSetAutoCloseBrackets
                )
            }
        }

        item {
            CyberCard(borderColor = NeonGreen.copy(alpha = 0.4f)) {
                Text(
                    text = "Безопасность выполнения",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "Подтверждать запуск скрипта",
                    subtitle = "Показывать полный план действий перед выполнением",
                    checked = settings.requireRunConfirmation,
                    onCheckedChange = onSetRequireConfirmation
                )
                SettingSwitchRow(
                    title = "Строгий фильтр опасных команд",
                    subtitle = "Блокировать разрушительные и скрытые команды",
                    checked = settings.strictSecurityScanner,
                    onCheckedChange = onSetStrictSecurity
                )
            }
        }

        item {
            CyberCard {
                Text(
                    text = "Диагностика устройства",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = buildString {
                        appendLine("• Система: ${capabilities.androidVersionLabel}")
                        appendLine("• Работа без ROOT: Да")
                        appendLine("• USB OTG (Host): ${if (capabilities.hasUsbHostFeature) "Поддерживается" else "Не поддерживается"}")
                        appendLine("• Bluetooth-адаптер: ${if (capabilities.hasBluetoothAdapter) "Есть" else "Отсутствует"}")
                        appendLine("• Bluetooth LE (BLE): ${if (capabilities.hasBleSupport) "Поддерживается" else "Не поддерживается"}")
                        append("• Профиль Bluetooth HID: ${if (capabilities.isHidDeviceProfileSupported) "Доступен" else "Не активен / не поддерживается"}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
