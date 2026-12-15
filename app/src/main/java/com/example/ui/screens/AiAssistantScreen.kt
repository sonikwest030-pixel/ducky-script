package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiExtractedCode
import com.example.ai.AiQuickAction
import com.example.data.local.AiProviderMode
import com.example.data.local.StudioSettings
import com.example.domain.model.ScriptLanguage
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiChatMessage

@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    isBusy: Boolean,
    errorMessage: String?,
    settings: StudioSettings,
    activeFileName: String,
    onSendPrompt: (String, ScriptLanguage, Boolean) -> Unit,
    onQuickAction: (AiQuickAction, ScriptLanguage?) -> Unit,
    onRetryLast: () -> Unit,
    onCancelRequest: () -> Unit,
    onClearChat: () -> Unit,
    onOpenCodeInEditor: (AiExtractedCode) -> Unit,
    onReplaceActiveCode: (AiExtractedCode) -> Unit,
    onSaveCodeAsFile: (AiExtractedCode) -> Unit,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var promptInput by remember { mutableStateOf("") }
    var showTranslateMenu by remember { mutableStateOf(false) }
    var selectedAiLang by remember { mutableStateOf(ScriptLanguage.DUCKY_SCRIPT) }
    var includeActiveCodeContext by remember { mutableStateOf(true) }

    val lastMsgLength = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastMsgLength) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + AI Provider indicator
        Surface(color = CyberPanelDark, border = BorderStroke(0.5.dp, CyberBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "ИИ-помощник Firebase AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (settings.aiProviderMode == AiProviderMode.FIREBASE_AI_LOGIC) {
                                "Генерация и отладка DuckyScript / Python (Firebase AI Logic)"
                            } else {
                                "Режим своего API-ключа (${settings.customGeminiModel})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_clear_chat_button")) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Очистить чат", tint = TextSecondary)
                    }
                }
            }
        }

        // Target Generator / Debugger Bar (DuckyScript | Python + Context toggle + Debug button)
        Surface(color = CyberSurface, border = BorderStroke(0.5.dp, CyberBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Язык:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                listOf(ScriptLanguage.DUCKY_SCRIPT, ScriptLanguage.PYTHON).forEach { lang ->
                    val active = selectedAiLang == lang
                    AssistChip(
                        onClick = { selectedAiLang = lang },
                        label = {
                            Text(
                                text = lang.displayName,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("ai_target_${lang.extension}"),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (active) NeonCyan.copy(alpha = 0.22f) else CyberPanelDark,
                            labelColor = if (active) NeonCyan else TextSecondary
                        )
                    )
                }
                FilterChip(
                    selected = includeActiveCodeContext,
                    onClick = { includeActiveCodeContext = !includeActiveCodeContext },
                    label = { Text("Контекст: $activeFileName") },
                    modifier = Modifier.testTag("ai_context_toggle"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonViolet.copy(alpha = 0.24f),
                        selectedLabelColor = TextPrimary
                    )
                )
                AssistChip(
                    onClick = {
                        if (!isBusy) {
                            onQuickAction(AiQuickAction.DEBUG_RUNTIME, null)
                        }
                    },
                    label = { Text("Отладить «$activeFileName»") },
                    modifier = Modifier.testTag("ai_debug_current_button"),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = NeonGreen.copy(alpha = 0.16f),
                        labelColor = NeonGreen
                    )
                )
            }
        }

        // Quick Actions Bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberSurface),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AiQuickAction.entries) { action ->
                if (action == AiQuickAction.TRANSLATE) {
                    androidx.compose.foundation.layout.Box {
                        AssistChip(
                            onClick = { if (!isBusy) showTranslateMenu = true },
                            label = { Text(action.title) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = CyberPanelDark,
                                labelColor = NeonCyan
                            )
                        )
                        DropdownMenu(
                            expanded = showTranslateMenu,
                            onDismissRequest = { showTranslateMenu = false }
                        ) {
                            listOf(
                                ScriptLanguage.DUCKY_SCRIPT,
                                ScriptLanguage.PYTHON,
                                ScriptLanguage.JAVASCRIPT,
                                ScriptLanguage.JSON,
                                ScriptLanguage.AUTOMATION_TXT
                            ).forEach { target ->
                                DropdownMenuItem(
                                    text = { Text("Перевести в ${target.displayName}") },
                                    onClick = {
                                        showTranslateMenu = false
                                        onQuickAction(AiQuickAction.TRANSLATE, target)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    AssistChip(
                        onClick = { if (!isBusy) onQuickAction(action, null) },
                        label = { Text(action.title) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = CyberPanelDark,
                            labelColor = NeonViolet
                        )
                    )
                }
            }
        }

        // Error Banner (Real error propagation + Retry & Settings actions)
        if (errorMessage != null) {
            Surface(
                color = NeonCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NeonCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Error, contentDescription = null, tint = NeonCrimson)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onRetryLast,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("ai_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Повторить", color = NeonCyan)
                        }
                        TextButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("ai_error_settings_button")
                        ) {
                            Text("Настройки ИИ", color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    CyberCard(borderColor = NeonViolet.copy(alpha = 0.4f)) {
                        Text(
                            text = "Спросите ИИ-помощника на русском языке",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "• Создать DuckyScript или Python-скрипт для песочницы\n• Объяснить каждую команду файла «$activeFileName»\n• Исправить ошибки, перевести формат или оптимизировать\n• Проверить безопасность перед запуском\n\nВесь сгенерированный код автоматически проходит локальную проверку синтаксиса и безопасности приложением.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    if (msg.isUser) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                color = NeonViolet.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    } else {
                        CyberCard(borderColor = NeonCyan.copy(alpha = 0.4f)) {
                            if (msg.text.isEmpty() && msg.isStreaming) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = NeonCyan,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ИИ формирует ответ...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NeonCyan
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                if (msg.isStreaming) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Дописывается...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                            }

                            msg.extractedCode?.let { extracted ->
                                Spacer(modifier = Modifier.height(10.dp))
                                val valid = extracted.validation.isValid
                                Surface(
                                    color = (if (valid) NeonGreen else NeonCrimson).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, if (valid) NeonGreen else NeonCrimson),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (valid) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                                contentDescription = null,
                                                tint = if (valid) NeonGreen else NeonCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Локальная проверка (${extracted.language.displayName}): ${extracted.validation.summary}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary
                                            )
                                        }
                                        if (!valid && extracted.validation.issues.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            extracted.validation.issues.take(2).forEach { issue ->
                                                Text(
                                                    text = "• Стр. ${issue.line}: ${issue.message}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onOpenCodeInEditor(extracted) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonCyan,
                                            contentColor = CyberObsidian
                                        )
                                    ) {
                                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("В новую вкладку")
                                    }
                                    OutlinedButton(onClick = { onReplaceActiveCode(extracted) }) {
                                        Text("В текущий файл")
                                    }
                                    OutlinedButton(onClick = { onSaveCodeAsFile(extracted) }) {
                                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Сохранить файл")
                                    }
                                    OutlinedButton(onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("AI Code", extracted.code))
                                        onNotify("Код скопирован")
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Копия")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Input Bar
        Surface(color = CyberPanelDark, border = BorderStroke(1.dp, CyberBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = {
                        Text(
                            "Опишите сценарий (${selectedAiLang.displayName}) или вопрос...",
                            color = TextMuted
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    maxLines = 4
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (isBusy) {
                    Button(
                        onClick = onCancelRequest,
                        modifier = Modifier.testTag("ai_stop_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCrimson,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = "Остановить ИИ")
                    }
                } else {
                    Button(
                        onClick = {
                            val raw = promptInput.trim()
                            promptInput = ""
                            onSendPrompt(raw, selectedAiLang, includeActiveCodeContext)
                        },
                        enabled = promptInput.isNotBlank(),
                        modifier = Modifier.testTag("ai_send_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonViolet,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                    }
                }
            }
        }
    }
}
