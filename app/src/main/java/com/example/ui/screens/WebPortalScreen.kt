package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.device.LocalWebPortalServer
import com.example.device.ScreenShareForegroundService
import com.example.device.ScreenShareHolder
import com.example.device.WebPortalState
import com.example.domain.model.EditorTab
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
fun WebPortalScreen(
    portalServer: LocalWebPortalServer,
    portalState: WebPortalState,
    activeEditorTab: EditorTab,
    onOpenTextInEditor: (fileName: String, content: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (!portalState.isRunning) {
            portalServer.startServer()
        }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenShareHolder.pendingResultCode = result.resultCode
            ScreenShareHolder.pendingResultData = result.data
            val svcIntent = Intent(context, ScreenShareForegroundService::class.java)
            ContextCompat.startForegroundService(context, svcIntent)
            portalServer.setCanvasScreenSharing(true)
            onNotify("Показ экрана устройства запущен на веб-портале!")
        } else {
            onNotify("Запись экрана отменена пользователем")
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        var okCount = 0
        uris.forEach { uri ->
            if (portalServer.addSharedUri(uri).isSuccess) okCount++
        }
        if (okCount > 0) {
            onNotify("Добавлено файлов на сайт: $okCount")
        } else {
            onNotify("Не удалось добавить выбранные файлы")
        }
    }

    fun launchScreenShareFlow() {
        if (!portalState.isRunning) portalServer.startServer()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("web_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Server Status & URL Card
        item {
            CyberCard(
                borderColor = if (portalState.isRunning) NeonGreen.copy(alpha = 0.7f) else NeonCyan.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Веб-портал",
                            tint = if (portalState.isRunning) NeonGreen else NeonCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (portalState.isRunning) "Локальный сайт работает" else "Локальный сайт выключен",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Откройте адрес в браузере ПК, ТВ или другого телефона в этой же Wi-Fi сети",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = CyberObsidian,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = portalState.portalUrl.ifBlank { "http://127.0.0.1:${portalState.port}" },
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("web_portal_url_text")
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Portal URL", portalState.portalUrl))
                                onNotify("Адрес сайта скопирован: ${portalState.portalUrl}")
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Скопировать URL", tint = NeonCyan)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (portalState.isRunning) portalServer.stopServer() else portalServer.startServer()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_portal_toggle_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (portalState.isRunning) NeonCrimson else NeonGreen,
                            contentColor = if (portalState.isRunning) TextPrimary else CyberObsidian
                        )
                    ) {
                        Text(
                            text = if (portalState.isRunning) "Остановить сайт" else "Запустить сайт",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (portalState.pinRequired) {
                                    "Защита PIN-кодом: ${portalState.pinCode}"
                                } else {
                                    "Вход по PIN-коду выключен"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Спрашивать 4-значный код перед открытием файлов и экрана",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                    if (portalState.pinRequired) {
                        IconButton(onClick = { portalServer.regeneratePin() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Обновить PIN", tint = NeonCyan)
                        }
                    }
                    Switch(
                        checked = portalState.pinRequired,
                        onCheckedChange = { portalServer.setPinRequired(it) },
                        modifier = Modifier.testTag("web_portal_pin_switch"),
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan)
                    )
                }
            }
        }

        // 2. Control Access Requests & Active Session Card
        if (portalState.pendingControlRequests.isNotEmpty() || portalState.approvedControllerName != null) {
            item {
                CyberCard(
                    borderColor = if (portalState.pendingControlRequests.isNotEmpty()) NeonAmber else NeonGreen
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = "Запросы управления",
                            tint = if (portalState.pendingControlRequests.isNotEmpty()) NeonAmber else NeonGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Доступ к управлению с сайта",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    portalState.approvedControllerName?.let { activeName ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NeonGreen.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Активно управление: $activeName",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NeonGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                if (portalState.lastControlAction.isNotBlank()) {
                                    Text(
                                        text = portalState.lastControlAction,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Button(
                                onClick = { portalServer.revokeControlAccess() },
                                modifier = Modifier.testTag("web_portal_revoke_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCrimson,
                                    contentColor = TextPrimary
                                )
                            ) {
                                Text("Отозвать")
                            }
                        }
                    }

                    portalState.pendingControlRequests.forEach { req ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = CyberPanelDark,
                            border = BorderStroke(1.dp, NeonAmber),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Запрос доступа: ${req.deviceName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "IP: ${req.clientIp} просит разрешение на ввод текста и клики",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { portalServer.approveControlRequest(req.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("web_portal_approve_btn"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonGreen,
                                            contentColor = CyberObsidian
                                        )
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Разрешить", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { portalServer.denyControlRequest(req.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("web_portal_deny_btn")
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Отклонить")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Screen Sharing to Website Card
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cast, contentDescription = null, tint = NeonViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Показ экрана на отдельном сайте",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (portalState.isMediaProjectionActive) {
                        "Идёт трансляция реального экрана телефона в браузер. Посетитель может запросить доступ управления."
                    } else if (portalState.isScreenSharing) {
                        "На сайте отображается живой холст с текстом и указкой. Для трансляции всего экрана нажмите кнопку ниже."
                    } else {
                        "Показ экрана выключен. Включите трансляцию экрана или живого холста, чтобы зрители на сайте видели картинку."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (portalState.isMediaProjectionActive) {
                                portalServer.stopScreenSharing()
                            } else {
                                launchScreenShareFlow()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_portal_screen_share_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (portalState.isMediaProjectionActive) NeonCrimson else NeonViolet,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (portalState.isMediaProjectionActive) Icons.Filled.Stop else Icons.Filled.Cast,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (portalState.isMediaProjectionActive) "Стоп экран" else "Показывать экран",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            portalServer.setCanvasScreenSharing(!portalState.isScreenSharing)
                        },
                        modifier = Modifier.testTag("web_portal_canvas_cast_btn")
                    ) {
                        Text(if (portalState.isScreenSharing && !portalState.isMediaProjectionActive) "Скрыть холст" else "Живой холст")
                    }
                }
            }
        }

        // 4. File Transfer & Sharing Card
        item {
            CyberCard(borderColor = CyberBorder) {
                Text(
                    text = "Передача файлов (Телефон ↔ Браузер)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Добавьте файлы с телефона для скачивания на ПК, либо перетащите файлы с компьютера прямо на страницу сайта.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_portal_pick_files_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Выбрать файлы", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            portalServer.addSharedBytes(
                                rawName = activeEditorTab.fileName,
                                bytes = activeEditorTab.content.toByteArray(Charsets.UTF_8),
                                fromVisitor = false
                            )
                            onNotify("Скрипт «${activeEditorTab.fileName}» выложен на сайт")
                        },
                        modifier = Modifier.testTag("web_portal_share_script_btn")
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Текущий скрипт")
                    }
                }
            }
        }

        if (portalState.sharedFiles.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Список общих файлов пуст — выберите файл или отправьте с сайта.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(portalState.sharedFiles, key = { it.id }) { file ->
                CyberCard(borderColor = if (file.fromVisitor) NeonGreen.copy(alpha = 0.5f) else CyberBorder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatBytesHuman(file.sizeBytes)} • ${if (file.fromVisitor) "Получен с сайта" else "С телефона"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (file.fromVisitor) NeonGreen else TextSecondary
                            )
                        }
                        Row {
                            val lower = file.displayName.lowercase()
                            if (lower.endsWith(".ducky") || lower.endsWith(".py") ||
                                lower.endsWith(".js") || lower.endsWith(".json") || lower.endsWith(".txt")
                            ) {
                                IconButton(
                                    onClick = {
                                        val txt = portalServer.readFileAsText(file.id)
                                        if (txt != null) {
                                            onOpenTextInEditor(file.displayName, txt)
                                        } else {
                                            onNotify("Файл слишком большой для текстового редактора")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Code, contentDescription = "Открыть в редакторе", tint = NeonCyan)
                                }
                            }
                            IconButton(onClick = { portalServer.removeFile(file.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Удалить файл", tint = NeonCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytesHuman(bytes: Long): String = when {
    bytes < 1024L -> "$bytes Б"
    bytes < 1024L * 1024L -> "${bytes / 1024} КБ"
    else -> "${"%.2f".format(bytes / (1024f * 1024f))} МБ"
}
