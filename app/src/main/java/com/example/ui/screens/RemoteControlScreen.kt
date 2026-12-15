package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.device.DeviceConnectionCoordinator
import com.example.device.HidKeymap
import com.example.device.PcScreenReceiver
import com.example.device.ScreenStreamState
import com.example.domain.model.BluetoothBroadcastState
import com.example.domain.model.ConnectedDeviceInfo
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class RemoteTargetMode(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    PC("ПК", Icons.Filled.DesktopWindows, "remote_mode_pc"),
    TV("Телевизор", Icons.Filled.Tv, "remote_mode_tv"),
    PHONE("Телефон", Icons.Filled.Smartphone, "remote_mode_phone")
}

private enum class TouchControlMode(val label: String) {
    DIRECT_SCREEN("Прямое касание экрана"),
    RELATIVE_TOUCHPAD("Тачпад")
}

@Composable
fun RemoteControlScreen(
    coordinator: DeviceConnectionCoordinator,
    connectedDevice: ConnectedDeviceInfo,
    broadcastState: BluetoothBroadcastState,
    screenStreamState: ScreenStreamState,
    onOpenBluetoothSettings: () -> Unit,
    onNotify: (String) -> Unit
) {
    val btManager = coordinator.bluetoothManager
    val screenReceiver = coordinator.screenReceiver
    val scope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var targetMode by remember { mutableStateOf(RemoteTargetMode.PC) }
    var touchMode by remember { mutableStateOf(TouchControlMode.DIRECT_SCREEN) }
    var holdLeftDrag by remember { mutableStateOf(false) }
    var lastActionText by remember { mutableStateOf("Ожидание команд управления") }
    var cursorNormX by remember { mutableFloatStateOf(0.5f) }
    var cursorNormY by remember { mutableFloatStateOf(0.5f) }
    var sensitivity by remember { mutableFloatStateOf(1.4f) }
    var liveTextInput by remember { mutableStateOf("") }
    var autoPressEnter by remember { mutableStateOf(true) }

    var showLaunchScreenConfirm by remember { mutableStateOf(false) }
    var showAgentCodeDialog by remember { mutableStateOf(false) }
    var isFullscreenScreen by remember { mutableStateOf(false) }
    var isLaunchingAgent by remember { mutableStateOf(false) }

    // Optional outbound URL WebView fallback
    var showStreamConfig by remember { mutableStateOf(false) }
    var streamUrlInput by remember { mutableStateOf("") }
    var activeStreamUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        screenReceiver.startReceivers()
        screenReceiver.refreshLocalIp()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            btManager.startBluetoothBroadcast("keyboard_28")
            screenReceiver.startReceivers()
        } else {
            onNotify("Для работы Bluetooth-экрана и пульта keyboard_28 требуются разрешения Bluetooth")
        }
    }

    fun reportResult(actionLabel: String, result: Result<Unit>) {
        if (result.isSuccess) {
            lastActionText = actionLabel
        } else {
            val msg = result.exceptionOrNull()?.localizedMessage
                ?: "Подключите ПК, ТВ или телефон к «keyboard_28» по Bluetooth HID"
            lastActionText = "Нет связи: $actionLabel"
            onNotify(msg)
        }
    }

    fun sendKey(cmd: String, arg: String, label: String) {
        val (mod, key) = HidKeymap.parseDuckyShortcut(cmd, arg)
        reportResult(label, btManager.sendHidKeyReport(mod, key))
    }

    fun sendSingleKey(keyName: String, label: String = keyName) {
        val code = HidKeymap.keyNameToUsage(keyName) ?: return
        reportResult(label, btManager.sendHidKeyReport(HidKeymap.MOD_NONE, code))
    }

    fun sendConsumer(usage: Int, label: String) {
        reportResult(label, btManager.sendHidConsumerKey(usage))
    }

    fun launchPcScreenStreamerOverBluetooth() {
        val ip = screenReceiver.refreshLocalIp()
        if (ip.isBlank()) {
            onNotify("Не удалось определить локальный IP телефона — проверьте Wi-Fi/точку доступа или используйте Bluetooth SPP")
            return
        }
        val oneLiner = PcScreenReceiver.buildHidLaunchOneLiner(ip, screenStreamState.listenPort)
        isLaunchingAgent = true
        scope.launch {
            try {
                val r1 = btManager.sendHidKeyReport(
                    HidKeymap.MOD_LGUI,
                    HidKeymap.keyNameToUsage("r") ?: 0x15
                )
                if (r1.isFailure) {
                    reportResult("Запуск экрана ПК", r1)
                    return@launch
                }
                delay(650)
                val r2 = btManager.sendHidText("powershell", pressEnter = true)
                if (r2.isFailure) {
                    reportResult("Открытие PowerShell", r2)
                    return@launch
                }
                delay(1400)
                val r3 = btManager.sendHidText(oneLiner, pressEnter = true)
                reportResult("Запуск трансляции экрана ПК", r3)
                if (r3.isSuccess) {
                    onNotify("Команда трансляции отправлена на ПК! Ожидаем первый кадр...")
                }
            } finally {
                isLaunchingAgent = false
            }
        }
    }

    val isHidActive = connectedDevice.isConnected && connectedDevice.canSendHidReports
    val phoneIp = screenStreamState.phoneIpAddress

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("remote_control_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Bluetooth & Live Screen Status Card
        item {
            CyberCard(
                borderColor = when {
                    screenStreamState.isReceivingFrames -> NeonGreen
                    isHidActive -> NeonCyan.copy(alpha = 0.7f)
                    else -> NeonViolet.copy(alpha = 0.55f)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isHidActive) Icons.Filled.BluetoothConnected else Icons.Filled.BluetoothSearching,
                            contentDescription = "Статус Bluetooth-пульта",
                            tint = if (isHidActive) NeonGreen else NeonCyan,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    screenStreamState.isReceivingFrames && isHidActive ->
                                        "Экран ПК и сенсор: ${connectedDevice.name}"
                                    isHidActive ->
                                        "Bluetooth подключён: ${connectedDevice.name}"
                                    broadcastState.isBroadcasting ->
                                        "Точка «${broadcastState.broadcastName}» ждёт подключения"
                                    else ->
                                        "Bluetooth не подключён"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    screenStreamState.isReceivingFrames -> screenStreamState.statusMessage
                                    isHidActive -> "${connectedDevice.transport.label} • ${connectedDevice.identifier}"
                                    else -> broadcastState.statusDetail
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (screenStreamState.isReceivingFrames || isHidActive) NeonGreen else TextSecondary
                            )
                        }
                    }
                }

                if (!isHidActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!broadcastState.isBroadcasting) {
                            Button(
                                onClick = {
                                    if (btManager.hasAllPermissions()) {
                                        btManager.startBluetoothBroadcast("keyboard_28")
                                        screenReceiver.startReceivers()
                                    } else {
                                        permissionLauncher.launch(btManager.requiredRuntimePermissions())
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("remote_start_broadcast_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = CyberObsidian
                                )
                            ) {
                                Text("Запустить keyboard_28", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenBluetoothSettings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("remote_open_bt_button")
                        ) {
                            Text("Настройка Bluetooth")
                        }
                    }
                }
            }
        }

        // 2. Device Type Switcher (PC / Smart TV / Phone)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RemoteTargetMode.entries.forEach { mode ->
                    FilterChip(
                        selected = targetMode == mode,
                        onClick = { targetMode = mode },
                        leadingIcon = {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = mode.title,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(mode.title, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag(mode.testTag),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            selectedLeadingIconColor = NeonCyan
                        )
                    )
                }
            }
        }

        // 3. REAL COMPUTER SCREEN VIEWPORT + DIRECT TOUCH CONTROL
        item {
            CyberCard(borderColor = NeonCyan.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = targetMode.icon,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (screenStreamState.isReceivingFrames) {
                                    "Настоящий экран (${screenStreamState.frameWidth}×${screenStreamState.frameHeight}, ${screenStreamState.fps} FPS)"
                                } else {
                                    "Экран и сенсор (${targetMode.title})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lastActionText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (isHidActive) NeonGreen else NeonAmber
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { isFullscreenScreen = true },
                            modifier = Modifier.testTag("remote_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Полный экран",
                                tint = NeonCyan
                            )
                        }
                        IconButton(
                            onClick = { showStreamConfig = !showStreamConfig },
                            modifier = Modifier.testTag("remote_wifi_stream_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cast,
                                contentDescription = "Настройки трансляции экрана",
                                tint = NeonViolet
                            )
                        }
                    }
                }

                // Touch interaction mode chips (Absolute Touch vs Relative Touchpad + Hold Drag)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = touchMode == TouchControlMode.DIRECT_SCREEN,
                        onClick = { touchMode = TouchControlMode.DIRECT_SCREEN },
                        label = { Text("Прямое касание") },
                        modifier = Modifier.testTag("remote_touch_mode_abs"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen.copy(alpha = 0.22f),
                            selectedLabelColor = NeonGreen
                        )
                    )
                    FilterChip(
                        selected = touchMode == TouchControlMode.RELATIVE_TOUCHPAD,
                        onClick = { touchMode = TouchControlMode.RELATIVE_TOUCHPAD },
                        label = { Text("Тачпад") },
                        modifier = Modifier.testTag("remote_touch_mode_rel"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                    FilterChip(
                        selected = holdLeftDrag,
                        onClick = { holdLeftDrag = !holdLeftDrag },
                        label = { Text("Перетаскивание") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonAmber.copy(alpha = 0.22f),
                            selectedLabelColor = NeonAmber
                        )
                    )
                }

                // Stream connection helper / Custom Web URL / Bluetooth SPP / HID Launch
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isHidActive) {
                                showLaunchScreenConfirm = true
                            } else {
                                showAgentCodeDialog = true
                            }
                        },
                        enabled = !isLaunchingAgent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remote_launch_screen_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLaunchingAgent) {
                                "Запуск..."
                            } else if (screenStreamState.isReceivingFrames) {
                                "Перезапустить экран"
                            } else {
                                "Показать экран ПК"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { showAgentCodeDialog = true },
                        modifier = Modifier.testTag("remote_agent_code_button")
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Агент ПК")
                    }
                }

                if (showStreamConfig) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Приёмник экрана слушает локальный адрес ${phoneIp.ifBlank { "Wi-Fi" }}:${screenStreamState.listenPort} и Bluetooth SPP (DuckyScreenStream). Либо укажите URL веб-трансляции (VNC/MJPEG):",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (connectedDevice.identifier.contains(":")) {
                        OutlinedButton(
                            onClick = {
                                screenReceiver.connectBluetoothSppClient(connectedDevice.identifier)
                                onNotify("Запрос Bluetooth SPP потока от ${connectedDevice.name}...")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Подключиться к экрану по Bluetooth SPP (${connectedDevice.identifier})")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = streamUrlInput,
                            onValueChange = { streamUrlInput = it },
                            placeholder = { Text("http://192.168.1.10:8080") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("remote_stream_url_input")
                        )
                        Button(
                            onClick = {
                                val trimmed = streamUrlInput.trim()
                                activeStreamUrl = when {
                                    trimmed.isEmpty() -> null
                                    trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                                    else -> "http://$trimmed"
                                }
                                showStreamConfig = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonViolet,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("remote_stream_connect_button")
                        ) {
                            Text("URL")
                        }
                    }
                    if (activeStreamUrl != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { activeStreamUrl = null },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Закрыть URL-просмотр")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Real Desktop Monitor / Touchpad Box
                if (activeStreamUrl != null) {
                    RemoteStreamWebViewport(
                        url = activeStreamUrl!!,
                        onClose = { activeStreamUrl = null }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                InteractivePcScreenSurface(
                    screenStreamState = screenStreamState,
                    isHidActive = isHidActive,
                    touchMode = touchMode,
                    holdLeftDrag = holdLeftDrag,
                    sensitivity = sensitivity,
                    cursorNormX = cursorNormX,
                    cursorNormY = cursorNormY,
                    targetLabel = targetMode.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (screenStreamState.latestFrame != null &&
                                screenStreamState.frameWidth > 0 &&
                                screenStreamState.frameHeight > 0
                            ) {
                                val ratio = (screenStreamState.frameWidth.toFloat() / screenStreamState.frameHeight)
                                    .coerceIn(0.6f, 2.4f)
                                Modifier.aspectRatio(ratio)
                            } else {
                                Modifier.height(if (activeStreamUrl != null) 140.dp else 220.dp)
                            }
                        )
                        .testTag("remote_touchpad"),
                    onUpdateCursor = { nx, ny ->
                        cursorNormX = nx
                        cursorNormY = ny
                    },
                    onAbsoluteTap = { nx, ny, button ->
                        scope.launch {
                            val label = if (button == HidKeymap.MOUSE_RIGHT) "ПКМ (${(nx * 100).roundToInt()}%, ${(ny * 100).roundToInt()}%)"
                            else "Касание (${(nx * 100).roundToInt()}%, ${(ny * 100).roundToInt()}%)"
                            reportResult(label, btManager.sendHidAbsoluteTap(nx, ny, button))
                        }
                    },
                    onAbsoluteDoubleTap = { nx, ny ->
                        scope.launch {
                            val r1 = btManager.sendHidAbsoluteTap(nx, ny, HidKeymap.MOUSE_LEFT)
                            delay(40)
                            val r2 = if (r1.isSuccess) btManager.sendHidAbsoluteTap(nx, ny, HidKeymap.MOUSE_LEFT) else r1
                            reportResult("Двойной клик", r2)
                        }
                    },
                    onAbsoluteMove = { nx, ny, pressed ->
                        val mask = if (pressed) HidKeymap.MOUSE_LEFT else HidKeymap.MOUSE_NONE
                        val res = btManager.sendHidAbsolutePointer(nx, ny, mask)
                        lastActionText = if (res.isSuccess) {
                            "Курсор ${(nx * 100).roundToInt()}%, ${(ny * 100).roundToInt()}%"
                        } else {
                            "Требуется Bluetooth HID"
                        }
                    },
                    onRelativeTap = {
                        reportResult("Клик ЛКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT))
                    },
                    onRelativeDoubleTap = {
                        val r1 = btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT)
                        val r2 = if (r1.isSuccess) btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT) else r1
                        reportResult("Двойной клик", r2)
                    },
                    onRelativeDrag = { dx, dy, pressed ->
                        val mask = if (pressed) HidKeymap.MOUSE_LEFT else HidKeymap.MOUSE_NONE
                        val res = btManager.sendHidMouseMove(dx, dy, buttons = mask)
                        lastActionText = if (res.isSuccess) {
                            "Мышь ($dx, $dy)"
                        } else {
                            "Требуется Bluetooth HID ($dx, $dy)"
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Mouse Buttons & Scroll Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = { reportResult("ЛКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT)) },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("remote_lmb_button")
                    ) {
                        Text("ЛКМ")
                    }
                    FilledTonalButton(
                        onClick = { reportResult("СКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_MIDDLE)) },
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text("СКМ")
                    }
                    FilledTonalButton(
                        onClick = { reportResult("ПКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_RIGHT)) },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("remote_rmb_button")
                    ) {
                        Text("ПКМ")
                    }
                    OutlinedButton(
                        onClick = { reportResult("Скролл ▲", btManager.sendHidMouseMove(0, 0, wheel = 3)) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Прокрутить вверх")
                    }
                    OutlinedButton(
                        onClick = { reportResult("Скролл ▼", btManager.sendHidMouseMove(0, 0, wheel = -3)) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Прокрутить вниз")
                    }
                }

                if (touchMode == TouchControlMode.RELATIVE_TOUCHPAD) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Mouse, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Скорость курсора: ${"%.1f".format(sensitivity)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = sensitivity,
                            onValueChange = { sensitivity = it },
                            valueRange = 0.6f..3.0f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan
                            )
                        )
                    }
                }
            }
        }

        // 4. Live Keyboard Typing Card
        item {
            CyberCard(borderColor = CyberBorder) {
                Text(
                    text = "Живой ввод текста и команд",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = liveTextInput,
                        onValueChange = { liveTextInput = it },
                        placeholder = { Text("Введите текст или команду...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remote_text_input")
                    )
                    Button(
                        onClick = {
                            val textToSend = liveTextInput
                            if (textToSend.isNotEmpty()) {
                                scope.launch {
                                    val res = btManager.sendHidText(textToSend, pressEnter = autoPressEnter)
                                    reportResult("Ввод: ${textToSend.take(18)}", res)
                                    if (res.isSuccess) liveTextInput = ""
                                }
                            }
                        },
                        modifier = Modifier.testTag("remote_send_text_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить текст")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = autoPressEnter,
                        onClick = { autoPressEnter = !autoPressEnter },
                        label = { Text("+ Enter") }
                    )
                    OutlinedButton(onClick = { sendSingleKey("BACKSPACE", "Backspace") }) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(onClick = { sendSingleKey("ENTER", "Enter") }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = "Enter", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Enter")
                    }
                    OutlinedButton(onClick = { sendSingleKey("SPACE", "Пробел") }) {
                        Text("Пробел")
                    }
                    OutlinedButton(onClick = { sendSingleKey("ESC", "Esc") }) {
                        Text("Esc")
                    }
                    OutlinedButton(onClick = { sendSingleKey("TAB", "Tab") }) {
                        Text("Tab")
                    }
                }
            }
        }

        // 5. Mode-specific Remote Panel (PC / TV / Phone)
        item {
            when (targetMode) {
                RemoteTargetMode.PC -> PcRemoteControlsCard(
                    onSendKey = ::sendKey,
                    onSendSingleKey = ::sendSingleKey,
                    onSendConsumer = ::sendConsumer,
                    onLaunchCmd = {
                        scope.launch {
                            val r1 = btManager.sendHidKeyReport(
                                HidKeymap.MOD_LGUI,
                                HidKeymap.keyNameToUsage("r") ?: 0x15
                            )
                            if (r1.isFailure) {
                                reportResult("Открыть CMD", r1)
                            } else {
                                delay(550)
                                val r2 = btManager.sendHidText("cmd", pressEnter = true)
                                reportResult("Открыт CMD на ПК", r2)
                            }
                        }
                    }
                )

                RemoteTargetMode.TV -> TvRemoteControlsCard(
                    onSendSingleKey = ::sendSingleKey,
                    onSendConsumer = ::sendConsumer
                )

                RemoteTargetMode.PHONE -> PhoneRemoteControlsCard(
                    onSendKey = ::sendKey,
                    onSendSingleKey = ::sendSingleKey,
                    onSendConsumer = ::sendConsumer
                )
            }
        }
    }

    // Confirm launching transparent PC desktop screen stream via Bluetooth HID
    if (showLaunchScreenConfirm) {
        val currentIp = screenReceiver.refreshLocalIp().ifBlank { "192.168.1.100" }
        val cmd = PcScreenReceiver.buildHidLaunchOneLiner(currentIp, screenStreamState.listenPort)
        AlertDialog(
            onDismissRequest = { showLaunchScreenConfirm = false },
            containerColor = CyberPanelDark,
            title = { Text("Запустить показ экрана ПК?", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "По активному Bluetooth-подключению на компьютер будет отправлена команда открытия PowerShell, которая запустит временный показ рабочего стола на этот смартфон (${currentIp}:${screenStreamState.listenPort}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberObsidian, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Win+R -> powershell ->\n$cmd",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonCyan
                        )
                    }
                    Text(
                        text = "Трансляция полностью прекращается, как только вы закроете окно PowerShell на компьютере.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonGreen
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLaunchScreenConfirm = false
                        launchPcScreenStreamerOverBluetooth()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberObsidian
                    )
                ) {
                    Text("Запустить на ПК", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLaunchScreenConfirm = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // Inspect / Copy PC Agent Script Dialog (Wi-Fi or Pure Bluetooth COM)
    if (showAgentCodeDialog) {
        val currentIp = screenReceiver.refreshLocalIp().ifBlank { "192.168.1.100" }
        val oneLiner = PcScreenReceiver.buildHidLaunchOneLiner(currentIp, screenStreamState.listenPort)
        val fullAgent = PcScreenReceiver.buildWindowsScreenAgentScript(currentIp, screenStreamState.listenPort)
        AlertDialog(
            onDismissRequest = { showAgentCodeDialog = false },
            containerColor = CyberPanelDark,
            title = { Text("Трансляция экрана ПК", color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "1. Быстрая команда для PowerShell на Windows (передаёт экран на $currentIp:${screenStreamState.listenPort}):",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberObsidian, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = oneLiner,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonCyan
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(oneLiner))
                            onNotify("Однострочник PowerShell скопирован")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Скопировать команду запуска")
                    }

                    Text(
                        text = "2. Полный код агента (поддерживает и Bluetooth COM-порт через параметр -ComPort COMx):",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberObsidian, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = fullAgent,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonGreen
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(fullAgent))
                        onNotify("Полный PowerShell-скрипт скопирован")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberObsidian
                    )
                ) {
                    Text("Копировать скрипт")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAgentCodeDialog = false }) {
                    Text("Закрыть")
                }
            }
        )
    }

    // Fullscreen Touch Screen Modal
    if (isFullscreenScreen) {
        Dialog(
            onDismissRequest = { isFullscreenScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyberObsidian)
                    .padding(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (screenStreamState.isReceivingFrames) {
                                "${screenStreamState.frameWidth}×${screenStreamState.frameHeight} • ${screenStreamState.fps} FPS • $lastActionText"
                            } else {
                                "Полный экран (${targetMode.title}) • $lastActionText"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { isFullscreenScreen = false }) {
                            Icon(Icons.Filled.FullscreenExit, contentDescription = "Выйти из полного экрана", tint = NeonCrimson)
                        }
                    }

                    InteractivePcScreenSurface(
                        screenStreamState = screenStreamState,
                        isHidActive = isHidActive,
                        touchMode = touchMode,
                        holdLeftDrag = holdLeftDrag,
                        sensitivity = sensitivity,
                        cursorNormX = cursorNormX,
                        cursorNormY = cursorNormY,
                        targetLabel = targetMode.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onUpdateCursor = { nx, ny ->
                            cursorNormX = nx
                            cursorNormY = ny
                        },
                        onAbsoluteTap = { nx, ny, button ->
                            scope.launch {
                                reportResult("Клик", btManager.sendHidAbsoluteTap(nx, ny, button))
                            }
                        },
                        onAbsoluteDoubleTap = { nx, ny ->
                            scope.launch {
                                val r1 = btManager.sendHidAbsoluteTap(nx, ny, HidKeymap.MOUSE_LEFT)
                                delay(40)
                                val r2 = if (r1.isSuccess) btManager.sendHidAbsoluteTap(nx, ny, HidKeymap.MOUSE_LEFT) else r1
                                reportResult("2× клик", r2)
                            }
                        },
                        onAbsoluteMove = { nx, ny, pressed ->
                            val mask = if (pressed) HidKeymap.MOUSE_LEFT else HidKeymap.MOUSE_NONE
                            val res = btManager.sendHidAbsolutePointer(nx, ny, mask)
                            if (res.isSuccess) lastActionText = "Курсор ${(nx * 100).roundToInt()}%, ${(ny * 100).roundToInt()}%"
                        },
                        onRelativeTap = {
                            reportResult("ЛКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT))
                        },
                        onRelativeDoubleTap = {
                            val r1 = btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT)
                            val r2 = if (r1.isSuccess) btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT) else r1
                            reportResult("2× клик", r2)
                        },
                        onRelativeDrag = { dx, dy, pressed ->
                            val mask = if (pressed) HidKeymap.MOUSE_LEFT else HidKeymap.MOUSE_NONE
                            btManager.sendHidMouseMove(dx, dy, buttons = mask)
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = touchMode == TouchControlMode.DIRECT_SCREEN,
                            onClick = {
                                touchMode = if (touchMode == TouchControlMode.DIRECT_SCREEN) {
                                    TouchControlMode.RELATIVE_TOUCHPAD
                                } else {
                                    TouchControlMode.DIRECT_SCREEN
                                }
                            },
                            label = { Text(touchMode.label) }
                        )
                        FilledTonalButton(onClick = { reportResult("ЛКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_LEFT)) }) {
                            Text("ЛКМ")
                        }
                        FilledTonalButton(onClick = { reportResult("ПКМ", btManager.sendHidMouseClick(HidKeymap.MOUSE_RIGHT)) }) {
                            Text("ПКМ")
                        }
                        OutlinedButton(onClick = { sendKey("GUI", "d", "Win+D") }) {
                            Text("Win+D")
                        }
                        OutlinedButton(onClick = { sendSingleKey("ESC", "Esc") }) {
                            Text("Esc")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractivePcScreenSurface(
    screenStreamState: ScreenStreamState,
    isHidActive: Boolean,
    touchMode: TouchControlMode,
    holdLeftDrag: Boolean,
    sensitivity: Float,
    cursorNormX: Float,
    cursorNormY: Float,
    targetLabel: String,
    modifier: Modifier = Modifier,
    onUpdateCursor: (Float, Float) -> Unit,
    onAbsoluteTap: (Float, Float, Byte) -> Unit,
    onAbsoluteDoubleTap: (Float, Float) -> Unit,
    onAbsoluteMove: (Float, Float, Boolean) -> Unit,
    onRelativeTap: () -> Unit,
    onRelativeDoubleTap: () -> Unit,
    onRelativeDrag: (Int, Int, Boolean) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val frame = screenStreamState.latestFrame

    fun mapOffsetToNorm(offset: Offset): Pair<Float, Float> {
        val w = boxSize.width.toFloat().coerceAtLeast(1f)
        val h = boxSize.height.toFloat().coerceAtLeast(1f)
        if (frame == null || frame.width <= 0 || frame.height <= 0) {
            return (offset.x / w).coerceIn(0f, 1f) to (offset.y / h).coerceIn(0f, 1f)
        }
        val frameAspect = frame.width.toFloat() / frame.height.toFloat()
        val boxAspect = w / h
        val drawnW: Float
        val drawnH: Float
        val left: Float
        val top: Float
        if (boxAspect > frameAspect) {
            drawnH = h
            drawnW = h * frameAspect
            left = (w - drawnW) / 2f
            top = 0f
        } else {
            drawnW = w
            drawnH = w / frameAspect
            left = 0f
            top = (h - drawnH) / 2f
        }
        val nx = ((offset.x - left) / drawnW.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val ny = ((offset.y - top) / drawnH.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return nx to ny
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CyberObsidian)
            .border(
                width = 1.dp,
                color = when {
                    frame != null -> NeonGreen.copy(alpha = 0.8f)
                    isHidActive -> NeonCyan.copy(alpha = 0.7f)
                    else -> CyberBorder
                },
                shape = RoundedCornerShape(12.dp)
            )
            .onSizeChanged { boxSize = it }
            .pointerInput(touchMode, holdLeftDrag, sensitivity, frame, boxSize) {
                detectTapGestures(
                    onTap = { offset ->
                        val (nx, ny) = mapOffsetToNorm(offset)
                        onUpdateCursor(nx, ny)
                        if (touchMode == TouchControlMode.DIRECT_SCREEN) {
                            onAbsoluteTap(nx, ny, HidKeymap.MOUSE_LEFT)
                        } else {
                            onRelativeTap()
                        }
                    },
                    onDoubleTap = { offset ->
                        val (nx, ny) = mapOffsetToNorm(offset)
                        onUpdateCursor(nx, ny)
                        if (touchMode == TouchControlMode.DIRECT_SCREEN) {
                            onAbsoluteDoubleTap(nx, ny)
                        } else {
                            onRelativeDoubleTap()
                        }
                    },
                    onLongPress = { offset ->
                        val (nx, ny) = mapOffsetToNorm(offset)
                        onUpdateCursor(nx, ny)
                        if (touchMode == TouchControlMode.DIRECT_SCREEN) {
                            onAbsoluteTap(nx, ny, HidKeymap.MOUSE_RIGHT)
                        }
                    }
                )
            }
            .pointerInput(touchMode, holdLeftDrag, sensitivity, frame, boxSize) {
                var lastDragNormX = cursorNormX
                var lastDragNormY = cursorNormY
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val (nx, ny) = mapOffsetToNorm(startOffset)
                        lastDragNormX = nx
                        lastDragNormY = ny
                        onUpdateCursor(nx, ny)
                        if (touchMode == TouchControlMode.DIRECT_SCREEN) {
                            onAbsoluteMove(nx, ny, holdLeftDrag)
                        }
                    },
                    onDragEnd = {
                        if (touchMode == TouchControlMode.DIRECT_SCREEN && holdLeftDrag) {
                            onAbsoluteMove(lastDragNormX, lastDragNormY, false)
                        }
                    },
                    onDragCancel = {
                        if (touchMode == TouchControlMode.DIRECT_SCREEN && holdLeftDrag) {
                            onAbsoluteMove(lastDragNormX, lastDragNormY, false)
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (touchMode == TouchControlMode.DIRECT_SCREEN) {
                            val (nx, ny) = mapOffsetToNorm(change.position)
                            lastDragNormX = nx
                            lastDragNormY = ny
                            onUpdateCursor(nx, ny)
                            onAbsoluteMove(nx, ny, holdLeftDrag)
                        } else {
                            val dx = (dragAmount.x * sensitivity).roundToInt().coerceIn(-60, 60)
                            val dy = (dragAmount.y * sensitivity).roundToInt().coerceIn(-60, 60)
                            if (dx != 0 || dy != 0) {
                                val nextX = (cursorNormX + dragAmount.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                val nextY = (cursorNormY + dragAmount.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                onUpdateCursor(nextX, nextY)
                                onRelativeDrag(dx, dy, holdLeftDrag)
                            }
                        }
                    }
                )
            }
    ) {
        if (frame != null) {
            Image(
                bitmap = frame.asImageBitmap(),
                contentDescription = "Настоящий экран компьютера",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridCols = 6
                val gridRows = 4
                for (c in 1 until gridCols) {
                    val x = size.width * c / gridCols
                    drawLine(
                        color = CyberBorder.copy(alpha = 0.4f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                }
                for (r in 1 until gridRows) {
                    val y = size.height * r / gridRows
                    drawLine(
                        color = CyberBorder.copy(alpha = 0.4f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }
            }
        }

        // Live Touch Reticle Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * cursorNormX
            val cy = size.height * cursorNormY
            drawCircle(
                color = (if (isHidActive) NeonCyan else NeonViolet).copy(alpha = 0.25f),
                radius = 24f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = if (isHidActive) NeonCyan else NeonViolet,
                radius = 7f,
                center = Offset(cx, cy)
            )
        }

        if (frame == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.TouchApp,
                    contentDescription = null,
                    tint = NeonCyan.copy(alpha = 0.8f),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isHidActive) {
                        "Bluetooth HID подключён! Нажмите «Показать экран ПК» выше, чтобы увидеть реальный монитор и нажимать прямо по окнам."
                    } else {
                        "Сенсорная панель ($targetLabel)\nПодключите ПК к «keyboard_28» и запустите трансляцию экрана (${screenStreamState.phoneIpAddress.ifBlank { "Wi-Fi" }}:${screenStreamState.listenPort} / BT SPP)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RemoteStreamWebViewport(
    url: String,
    onClose: () -> Unit
) {
    var reloadNonce by remember { mutableStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, NeonViolet.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .background(CyberObsidian)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberPanelDark)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Веб-экран: $url",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = NeonCyan,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row {
                IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Обновить экран", tint = NeonCyan, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть веб-экран", tint = NeonCrimson, modifier = Modifier.size(16.dp))
                }
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    webViewClient = WebViewClient()
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url || reloadNonce > 0) {
                    webView.loadUrl(url)
                }
            }
        )
    }
}

@Composable
private fun PcRemoteControlsCard(
    onSendKey: (String, String, String) -> Unit,
    onSendSingleKey: (String, String) -> Unit,
    onSendConsumer: (Int, String) -> Unit,
    onLaunchCmd: () -> Unit
) {
    CyberCard(borderColor = NeonCyan.copy(alpha = 0.45f)) {
        Text(
            text = "Быстрое управление ПК",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onLaunchCmd,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberObsidian)
            ) {
                Text("Открыть CMD", fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onSendKey("GUI", "r", "Win + R") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Win + R")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSendKey("CTRL", "SHIFT ESC", "Диспетчер задач") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Диспетчер")
            }
            OutlinedButton(
                onClick = { onSendKey("GUI", "d", "Свернуть всё (Win+D)") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Win + D")
            }
            OutlinedButton(
                onClick = { onSendKey("ALT", "TAB", "Alt + Tab") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Alt + Tab")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSendSingleKey("F11", "Полный экран (F11)") },
                modifier = Modifier.weight(1f)
            ) {
                Text("F11")
            }
            OutlinedButton(
                onClick = { onSendKey("CTRL", "c", "Копировать (Ctrl+C)") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Ctrl + C")
            }
            OutlinedButton(
                onClick = { onSendKey("CTRL", "v", "Вставить (Ctrl+V)") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Ctrl + V")
            }
            OutlinedButton(
                onClick = { onSendKey("ALT", "F4", "Закрыть окно (Alt+F4)") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Alt+F4", color = NeonCrimson)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        MediaTransportRow(onSendConsumer = onSendConsumer)
    }
}

@Composable
private fun TvRemoteControlsCard(
    onSendSingleKey: (String, String) -> Unit,
    onSendConsumer: (Int, String) -> Unit
) {
    CyberCard(borderColor = NeonViolet.copy(alpha = 0.55f)) {
        Text(
            text = "Пульт Smart TV / Медиаплеера",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { onSendSingleKey("UP", "Вверх ▲") },
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Вверх")
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = { onSendSingleKey("LEFT", "Влево ◀") },
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Влево")
                }

                Button(
                    onClick = { onSendSingleKey("ENTER", "OK / Выбор") },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberObsidian
                    ),
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("remote_tv_ok_button")
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = { onSendSingleKey("RIGHT", "Вправо ▶") },
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Вправо")
                }
            }

            FilledTonalButton(
                onClick = { onSendSingleKey("DOWN", "Вниз ▼") },
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Вниз")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_BACK, "Назад (TV)") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Назад")
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_HOME, "Домой (TV)") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Home, contentDescription = "Домой", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Домой")
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_SEARCH, "Поиск (TV)") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Search, contentDescription = "Поиск", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Поиск")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        MediaTransportRow(onSendConsumer = onSendConsumer)
    }
}

@Composable
private fun PhoneRemoteControlsCard(
    onSendKey: (String, String, String) -> Unit,
    onSendSingleKey: (String, String) -> Unit,
    onSendConsumer: (Int, String) -> Unit
) {
    CyberCard(borderColor = NeonGreen.copy(alpha = 0.5f)) {
        Text(
            text = "Пульт для второго смартфона",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_BACK, "Назад (Телефон)") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Назад")
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_HOME, "Домой (Телефон)") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Home, contentDescription = "Домой", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Домой")
            }
            OutlinedButton(
                onClick = { onSendKey("ALT", "TAB", "Переключить приложение") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Окна")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { onSendSingleKey("PAGEUP", "Лента вверх") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Лента ▲")
            }
            FilledTonalButton(
                onClick = { onSendSingleKey("PAGEDOWN", "Лента вниз") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Лента ▼")
            }
            Button(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_VOLUME_UP, "Спуск камеры (Громк.+)") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = CyberObsidian)
            ) {
                Text("Камера +", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        MediaTransportRow(onSendConsumer = onSendConsumer)
    }
}

@Composable
private fun MediaTransportRow(
    onSendConsumer: (Int, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_VOLUME_DOWN, "Громкость −") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Тише", modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_MUTE, "Без звука") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Без звука", modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_VOLUME_UP, "Громкость +") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Громче", modifier = Modifier.size(18.dp))
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_PREV_TRACK, "Предыдущий трек") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий", modifier = Modifier.size(18.dp))
            }
            FilledTonalButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_PLAY_PAUSE, "Плей / Пауза") },
                modifier = Modifier.weight(1.2f)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Плей / Пауза", modifier = Modifier.size(20.dp))
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_STOP, "Стоп") },
                modifier = Modifier.weight(0.9f)
            ) {
                Icon(Icons.Filled.Stop, contentDescription = "Стоп", modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { onSendConsumer(HidKeymap.CONSUMER_NEXT_TRACK, "Следующий трек") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Следующий", modifier = Modifier.size(18.dp))
            }
        }
    }
}
