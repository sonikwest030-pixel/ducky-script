package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.device.BluetoothDeviceManager.HidTextMappingMode
import com.example.device.DeviceConnectionCoordinator
import com.example.device.HidKeymap
import com.example.device.WebPortalState
import com.example.domain.model.ConnectedDeviceInfo
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

private sealed interface LiveTypeOp {
    data class TypeChars(val text: String, val mode: HidTextMappingMode, val pressEnter: Boolean = false) : LiveTypeOp
    data class Backspaces(val count: Int) : LiveTypeOp
}

private data class QuickMacroKey(
    val label: String,
    val mod: String,
    val key: String
)

@Composable
fun LiveTypeScreen(
    coordinator: DeviceConnectionCoordinator,
    connectedDevice: ConnectedDeviceInfo,
    portalState: WebPortalState,
    onOpenBluetooth: () -> Unit,
    onOpenWebPortal: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val btManager = coordinator.bluetoothManager
    val portalServer = coordinator.webPortalServer
    val scope = rememberCoroutineScope()

    var liveInputText by remember { mutableStateOf(portalState.liveSyncedText) }
    var lastSentShadow by remember { mutableStateOf(portalState.liveSyncedText) }
    var realtimeKeystrokeSync by remember { mutableStateOf(true) }
    var mappingMode by remember { mutableStateOf(HidTextMappingMode.RUSSIAN_JCUKEN) }
    var sentCharsCount by remember { mutableIntStateOf(0) }
    var sentHistory by remember {
        mutableStateOf(
            listOf(
                "Привет! Пишу прямо с телефона",
                "Открой браузер и перейди на сайт",
                "Готово, проверяй экран!"
            )
        )
    }

    val isHidActive = connectedDevice.isConnected && connectedDevice.canSendHidReports
    val opQueue = remember { Channel<LiveTypeOp>(Channel.UNLIMITED) }

    // Ordered queue worker guarantees keystrokes never interleave during fast typing
    LaunchedEffect(Unit) {
        for (op in opQueue) {
            if (!btManager.isHidReadyForReports()) continue
            when (op) {
                is LiveTypeOp.TypeChars -> {
                    btManager.sendHidText(op.text, pressEnter = op.pressEnter, mappingMode = op.mode)
                }
                is LiveTypeOp.Backspaces -> {
                    btManager.sendHidBackspaceCount(op.count)
                }
            }
        }
    }

    // Keep synced with external edits coming from approved Web Portal visitors
    LaunchedEffect(portalState.liveSyncedText) {
        if (portalState.liveSyncedText != liveInputText) {
            liveInputText = portalState.liveSyncedText
            lastSentShadow = portalState.liveSyncedText
        }
    }

    fun handleLiveTextChanged(newText: String) {
        val prev = lastSentShadow
        liveInputText = newText
        portalServer.updateLiveSyncedText(newText)

        if (realtimeKeystrokeSync && newText != prev) {
            when {
                newText.startsWith(prev) -> {
                    val added = newText.substring(prev.length)
                    if (added.isNotEmpty()) {
                        sentCharsCount += added.length
                        if (isHidActive) {
                            opQueue.trySend(LiveTypeOp.TypeChars(added, mappingMode))
                        }
                    }
                }
                prev.startsWith(newText) -> {
                    val deletedCount = prev.length - newText.length
                    if (deletedCount in 1..32 && isHidActive) {
                        opQueue.trySend(LiveTypeOp.Backspaces(deletedCount))
                    }
                }
                else -> {
                    // Replace delta using common prefix
                    var common = 0
                    while (common < prev.length && common < newText.length && prev[common] == newText[common]) {
                        common++
                    }
                    val toDelete = (prev.length - common).coerceAtMost(24)
                    val toAdd = newText.substring(common)
                    if (isHidActive) {
                        if (toDelete > 0) opQueue.trySend(LiveTypeOp.Backspaces(toDelete))
                        if (toAdd.isNotEmpty()) opQueue.trySend(LiveTypeOp.TypeChars(toAdd, mappingMode))
                    }
                    sentCharsCount += toAdd.length
                }
            }
            lastSentShadow = newText
        } else {
            lastSentShadow = newText
        }
    }

    val quickMacros = remember {
        listOf(
            QuickMacroKey("Ctrl+C", "CTRL", "c"),
            QuickMacroKey("Ctrl+V", "CTRL", "v"),
            QuickMacroKey("Ctrl+Z", "CTRL", "z"),
            QuickMacroKey("Ctrl+A", "CTRL", "a"),
            QuickMacroKey("Alt+Tab", "ALT", "TAB"),
            QuickMacroKey("Win+D", "GUI", "d"),
            QuickMacroKey("Win+R", "GUI", "r")
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_type_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Connection & Broadcast Sync Header
        item {
            CyberCard(
                borderColor = if (isHidActive || portalState.isRunning) NeonGreen.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = "Живой ввод",
                            tint = NeonCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Живой ввод на другое устройство",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append(if (isHidActive) "BT HID: ${connectedDevice.name}" else "BT HID: не подключён")
                                    append(" • ")
                                    append(if (portalState.isRunning) "Веб-синхр: активна" else "Веб-сайт: выкл.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isHidActive || portalState.isRunning) NeonGreen else NeonAmber
                            )
                        }
                    }
                    Surface(
                        color = CyberObsidian,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyberBorder)
                    ) {
                        Text(
                            text = "$sentCharsCount симв.",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!isHidActive) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenBluetooth,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.BluetoothConnected, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Подключить BT")
                        }
                        OutlinedButton(
                            onClick = onOpenWebPortal,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Открыть сайт")
                        }
                    }
                }
            }
        }

        // 2. Main Real-Time Typing Box & Mode Toggles
        item {
            CyberCard(borderColor = NeonCyan.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Мгновенная печать по буквам",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (realtimeKeystrokeSync) {
                                "Каждая буква и Backspace сразу печатаются у получателя"
                            } else {
                                "Пакетный режим: отправка всей фразы по кнопке"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = realtimeKeystrokeSync,
                        onCheckedChange = { realtimeKeystrokeSync = it },
                        modifier = Modifier.testTag("live_type_realtime_toggle"),
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = mappingMode == HidTextMappingMode.RUSSIAN_JCUKEN,
                        onClick = { mappingMode = HidTextMappingMode.RUSSIAN_JCUKEN },
                        label = { Text("RU (ЙЦУКЕН → HID)") },
                        modifier = Modifier.testTag("live_type_ru_layout"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen.copy(alpha = 0.22f),
                            selectedLabelColor = NeonGreen
                        )
                    )
                    FilterChip(
                        selected = mappingMode == HidTextMappingMode.STANDARD_ASCII,
                        onClick = { mappingMode = HidTextMappingMode.STANDARD_ASCII },
                        label = { Text("EN / Код") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                    FilterChip(
                        selected = mappingMode == HidTextMappingMode.TRANSLITERATE,
                        onClick = { mappingMode = HidTextMappingMode.TRANSLITERATE },
                        label = { Text("Транслит") },
                        modifier = Modifier.testTag("live_type_translit"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonViolet.copy(alpha = 0.22f),
                            selectedLabelColor = NeonViolet
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = liveInputText,
                    onValueChange = ::handleLiveTextChanged,
                    placeholder = {
                        Text(
                            "Начните печатать здесь — текст сразу напишется на подключённом ПК / телефоне и на веб-портале...",
                            color = TextMuted
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_type_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val txt = liveInputText.trim()
                            if (txt.isEmpty()) {
                                HidKeymap.keyNameToUsage("ENTER")?.let { code ->
                                    btManager.sendHidKeyReport(HidKeymap.MOD_NONE, code)
                                }
                            } else {
                                if (!sentHistory.contains(txt)) {
                                    sentHistory = (listOf(txt) + sentHistory).take(8)
                                }
                                portalServer.updateLiveSyncedText(txt)
                                if (realtimeKeystrokeSync) {
                                    HidKeymap.keyNameToUsage("ENTER")?.let { code ->
                                        btManager.sendHidKeyReport(HidKeymap.MOD_NONE, code)
                                    }
                                    onNotify("Отправлен Enter (+ синхронизация текста)")
                                } else {
                                    sentCharsCount += txt.length
                                    opQueue.trySend(LiveTypeOp.TypeChars(txt, mappingMode, pressEnter = true))
                                    onNotify("Текст отправлен получателю")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_type_send_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (realtimeKeystrokeSync) "Enter" else "Напечатать + Enter", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isBlank()) {
                                onNotify("Буфер обмена пуст")
                            } else {
                                val next = if (liveInputText.isEmpty()) clip else "$liveInputText $clip"
                                handleLiveTextChanged(next)
                            }
                        },
                        modifier = Modifier.testTag("live_type_paste_button")
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = "Вставить из буфера", modifier = Modifier.size(17.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            liveInputText = ""
                            lastSentShadow = ""
                            portalServer.updateLiveSyncedText("")
                        },
                        modifier = Modifier.testTag("live_type_clear_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Очистить поле", modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        // 3. Extra Creative Tools ("от себя"): Quick Macro Hotkeys & One-Tap Keys
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.55f)) {
                Text(
                    text = "Быстрые клавиши и горячие комбинации",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(onClick = {
                        HidKeymap.keyNameToUsage("BACKSPACE")?.let { code ->
                            btManager.sendHidKeyReport(HidKeymap.MOD_NONE, code)
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(onClick = {
                        HidKeymap.keyNameToUsage("ENTER")?.let { code ->
                            btManager.sendHidKeyReport(HidKeymap.MOD_NONE, code)
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = "Enter", modifier = Modifier.size(16.dp))
                    }
                    quickMacros.forEach { macro ->
                        AssistChip(
                            onClick = {
                                val (mod, key) = HidKeymap.parseDuckyShortcut(macro.mod, macro.key)
                                val res = btManager.sendHidKeyReport(mod, key)
                                if (res.isFailure) {
                                    onNotify("Подключите устройство по Bluetooth HID для отправки ${macro.label}")
                                }
                            },
                            label = { Text(macro.label, fontFamily = JetBrainsMonoFontFamily) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = CyberPanelDark,
                                labelColor = NeonCyan
                            )
                        )
                    }
                }
            }
        }

        // 4. Quick One-Tap Phrases ("добавь от себя")
        item {
            Text(
                text = "Быстрые фразы (отправка в 1 нажатие)",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary
            )
        }

        items(sentHistory, key = { it }) { phrase ->
            CyberCard(
                borderColor = CyberBorder,
                onClick = {
                    handleLiveTextChanged(
                        if (liveInputText.isEmpty()) phrase else "$liveInputText\n$phrase"
                    )
                    scope.launch {
                        if (isHidActive && !realtimeKeystrokeSync) {
                            opQueue.trySend(LiveTypeOp.TypeChars(phrase, mappingMode, pressEnter = true))
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = phrase,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Add, contentDescription = "Вставить фразу", tint = NeonCyan)
                }
            }
        }
    }
}
