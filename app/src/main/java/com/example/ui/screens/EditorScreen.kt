package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.StudioSettings
import com.example.domain.model.EditorTab
import com.example.domain.model.ExecutionSessionState
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.IssueSeverity
import com.example.domain.model.LogLevel
import com.example.domain.model.ScriptLanguage
import com.example.editor.CodeVisualTransformation
import com.example.editor.EditorInputProcessor
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SyntaxColors
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EditorScreen(
    tabs: List<EditorTab>,
    activeTab: EditorTab,
    settings: StudioSettings,
    executionState: ExecutionSessionState,
    onSwitchTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCreateNewTab: (ScriptLanguage) -> Unit,
    onChangeLanguage: (ScriptLanguage) -> Unit,
    onContentChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onValidate: () -> Unit,
    onSave: () -> Unit,
    onSaveAs: (String) -> Unit,
    onImportFile: (String, String) -> Unit,
    onRun: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onPublishToStore: () -> Unit = {},
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showNewFileMenu by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(true) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var selectedIssueMessage by remember { mutableStateOf<String?>(null) }

    var textFieldValue by remember(activeTab.id) {
        mutableStateOf(
            TextFieldValue(
                text = activeTab.content,
                selection = TextRange(activeTab.content.length)
            )
        )
    }

    LaunchedEffect(activeTab.content) {
        if (textFieldValue.text != activeTab.content) {
            val safeSel = TextRange(
                textFieldValue.selection.start.coerceIn(0, activeTab.content.length),
                textFieldValue.selection.end.coerceIn(0, activeTab.content.length)
            )
            textFieldValue = TextFieldValue(activeTab.content, safeSel)
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val name = resolveDisplayName(context, uri) ?: "imported_script.txt"
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: ""
                onImportFile(name, text)
            }.onFailure {
                onNotify("Не удалось открыть файл: ${it.localizedMessage}")
            }
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(activeTab.content.toByteArray(Charsets.UTF_8))
                }
                onNotify("Файл экспортирован: ${activeTab.fileName}")
            }.onFailure {
                onNotify("Ошибка экспорта: ${it.localizedMessage}")
            }
        }
    }

    val currentLine = remember(textFieldValue) {
        EditorInputProcessor.getCurrentLineNumber(textFieldValue)
    }
    val autocompleteSuggestions = remember(textFieldValue, activeTab.language) {
        EditorInputProcessor.getAutocompleteSuggestions(textFieldValue, activeTab.language)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1. Multi-tab bar
        Surface(color = CyberPanelDark) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val isActive = tab.id == activeTab.id
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSwitchTab(tab.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) CyberSurface else CyberObsidian,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) NeonCyan else CyberBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tab.language.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonViolet,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.fileName + if (tab.isDirty) " *" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isActive) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { onCloseTab(tab.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Закрыть вкладку",
                                        tint = TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Box {
                    IconButton(
                        onClick = { showNewFileMenu = true },
                        modifier = Modifier.testTag("editor_new_tab_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Создать файл", tint = NeonCyan)
                    }
                    DropdownMenu(
                        expanded = showNewFileMenu,
                        onDismissRequest = { showNewFileMenu = false }
                    ) {
                        ScriptLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text("Новый файл ${lang.displayName} (.${lang.extension})") },
                                onClick = {
                                    showNewFileMenu = false
                                    onCreateNewTab(lang)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Editor Tools Row (Save, Open, Export, Undo/Redo, Copy/Paste, Find, Language)
        Surface(color = CyberSurface, border = BorderStroke(0.5.dp, CyberBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { openDocLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                    modifier = Modifier.testTag("editor_open_file_button")
                ) {
                    Icon(Icons.Filled.FileOpen, contentDescription = "Открыть файл", tint = TextPrimary)
                }
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(
                        Icons.Filled.Save,
                        contentDescription = "Сохранить",
                        tint = if (activeTab.isDirty) NeonAmber else NeonGreen
                    )
                }
                IconButton(
                    onClick = { showSaveAsDialog = true },
                    modifier = Modifier.testTag("editor_save_as_button")
                ) {
                    Icon(Icons.Filled.SaveAs, contentDescription = "Сохранить как", tint = TextPrimary)
                }
                IconButton(
                    onClick = { exportDocLauncher.launch(activeTab.fileName) },
                    modifier = Modifier.testTag("editor_export_button")
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = "Экспорт файла", tint = NeonCyan)
                }
                IconButton(
                    onClick = onPublishToStore,
                    modifier = Modifier.testTag("editor_publish_store_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = "Выложить в магазин", tint = NeonViolet)
                }
                IconButton(
                    onClick = onUndo,
                    enabled = activeTab.undoStack.isNotEmpty(),
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Отменить",
                        tint = if (activeTab.undoStack.isNotEmpty()) TextPrimary else TextMuted
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = activeTab.redoStack.isNotEmpty(),
                    modifier = Modifier.testTag("editor_redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Повторить",
                        tint = if (activeTab.redoStack.isNotEmpty()) TextPrimary else TextMuted
                    )
                }
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val selected = if (!textFieldValue.selection.collapsed) {
                            textFieldValue.text.substring(
                                textFieldValue.selection.min,
                                textFieldValue.selection.max
                            )
                        } else textFieldValue.text
                        clipboard.setPrimaryClip(ClipData.newPlainText("DuckyScript Studio", selected))
                        onNotify("Скопировано в буфер обмена")
                    },
                    modifier = Modifier.testTag("editor_copy_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Копировать", tint = TextPrimary)
                }
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val paste = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        if (!paste.isNullOrEmpty()) {
                            val sel = textFieldValue.selection
                            val updated = textFieldValue.text.replaceRange(sel.min, sel.max, paste)
                            val newCursor = sel.min + paste.length
                            textFieldValue = TextFieldValue(updated, TextRange(newCursor))
                            onContentChange(updated)
                        }
                    },
                    modifier = Modifier.testTag("editor_paste_button")
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = "Вставить", tint = TextPrimary)
                }
                IconButton(
                    onClick = { showFindBar = !showFindBar },
                    modifier = Modifier.testTag("editor_find_button")
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Поиск и замена",
                        tint = if (showFindBar) NeonCyan else TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                ScriptLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = activeTab.language == lang,
                        onClick = { onChangeLanguage(lang) },
                        label = { Text(lang.shortBadge, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.padding(horizontal = 2.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonViolet.copy(alpha = 0.25f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
            }
        }

        // Unsaved changes notice
        if (activeTab.isDirty) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NeonAmber.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Есть несохранённые изменения в файле «${activeTab.fileName}»",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonAmber
                )
                Text(
                    text = "Сохранить",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan,
                    modifier = Modifier.clickable(onClick = onSave)
                )
            }
        }

        // 3. Find & Replace bar
        AnimatedVisibility(visible = showFindBar) {
            val matchCount = remember(textFieldValue.text, findQuery) {
                EditorInputProcessor.findMatches(textFieldValue.text, findQuery).size
            }
            Surface(color = CyberPanelDark, border = BorderStroke(1.dp, CyberBorder)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            placeholder = { Text("Найти...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (findQuery.isEmpty()) "0" else "$matchCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text("Заменить на...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (findQuery.isNotEmpty()) {
                                    val replaced = EditorInputProcessor.replaceAll(
                                        textFieldValue.text,
                                        findQuery,
                                        replaceQuery
                                    )
                                    textFieldValue = TextFieldValue(replaced, TextRange(0))
                                    onContentChange(replaced)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = CyberObsidian
                            )
                        ) {
                            Text("Заменить все")
                        }
                    }
                }
            }
        }

        // 4. Main Code Editor Area (Gutter + Syntax-highlighted BasicTextField)
        val editorScroll = rememberScrollState()
        val lines = remember(textFieldValue.text) { textFieldValue.text.split('\n') }
        val fontSize = settings.editorFontSizeSp.sp
        val lineHeight = (settings.editorFontSizeSp + 6).sp

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CyberObsidian)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(editorScroll)
                    .padding(vertical = 10.dp)
            ) {
                // Line numbers + Error markers gutter
                Column(
                    modifier = Modifier
                        .background(CyberPanelDark)
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    lines.forEachIndexed { idx, _ ->
                        val lineNum = idx + 1
                        val issueOnLine = activeTab.issues.firstOrNull { it.line == lineNum }
                        val isCurrent = lineNum == currentLine
                        Row(
                            modifier = Modifier
                                .height(22.dp)
                                .background(
                                    when {
                                        issueOnLine != null -> SyntaxColors.ErrorLineBg
                                        isCurrent -> SyntaxColors.CurrentLineBg
                                        else -> CyberPanelDark
                                    }
                                )
                                .clickable(enabled = issueOnLine != null) {
                                    selectedIssueMessage = "Строка $lineNum: ${issueOnLine?.message}"
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (issueOnLine != null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (issueOnLine.severity == IssueSeverity.WARNING) NeonAmber else NeonCrimson
                                        )
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = lineNum.toString().padStart(3, ' '),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = (settings.editorFontSizeSp - 1).coerceAtLeast(10).sp,
                                    lineHeight = lineHeight,
                                    color = when {
                                        issueOnLine != null -> NeonCrimson
                                        isCurrent -> NeonCyan
                                        else -> SyntaxColors.LineNumber
                                    }
                                )
                            )
                        }
                    }
                }

                // Highlighted Code Field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { incoming ->
                            val processed = EditorInputProcessor.processChange(
                                previous = textFieldValue,
                                incoming = incoming,
                                autoIndent = settings.autoIndent,
                                autoCloseBrackets = settings.autoCloseBrackets,
                                tabSize = settings.tabSize
                            )
                            val changed = processed.text != textFieldValue.text
                            textFieldValue = processed
                            if (changed) {
                                onContentChange(processed.text)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                            .testTag("code_editor_input"),
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            color = TextPrimary
                        ),
                        cursorBrush = SolidColor(NeonCyan),
                        visualTransformation = remember(activeTab.language, activeTab.issues) {
                            CodeVisualTransformation(activeTab.language, activeTab.issues)
                        }
                    )
                }
            }
        }

        // Inline selected line error banner
        selectedIssueMessage?.let { msg ->
            Surface(
                color = NeonCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NeonCrimson)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { selectedIssueMessage = null },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = TextPrimary)
                    }
                }
            }
        }

        // 5. Autocomplete Bar
        if (autocompleteSuggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberPanelDark)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(autocompleteSuggestions) { suggestion ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val updated = EditorInputProcessor.applyAutocomplete(textFieldValue, suggestion)
                                textFieldValue = updated
                                onContentChange(updated.text)
                            },
                        color = CyberSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = suggestion.trim(),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Validation summary strip if issues exist
        if (activeTab.issues.isNotEmpty()) {
            val errCount = activeTab.issues.count { it.severity != IssueSeverity.WARNING }
            val warnCount = activeTab.issues.count { it.severity == IssueSeverity.WARNING }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (errCount > 0) NeonCrimson.copy(alpha = 0.14f) else NeonAmber.copy(alpha = 0.12f))
                    .clickable {
                        val first = activeTab.issues.first()
                        selectedIssueMessage = "Строка ${first.line}: ${first.message}"
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (errCount > 0) Icons.Filled.Error else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (errCount > 0) NeonCrimson else NeonAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ошибок: $errCount, предупреждений: $warnCount (нажмите на маркер строки для деталей)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 6. Execution Controls + Progress + Console
        Surface(color = CyberPanelDark, border = BorderStroke(1.dp, CyberBorder)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onValidate,
                        modifier = Modifier.testTag("validate_code_button")
                    ) {
                        Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Проверить")
                    }

                    val isRunningOrPaused = executionState.status == ExecutionStatus.RUNNING ||
                        executionState.status == ExecutionStatus.PAUSED

                    Button(
                        onClick = onRun,
                        enabled = !isRunningOrPaused,
                        modifier = Modifier.testTag("start_script_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("СТАРТ", fontWeight = FontWeight.Bold)
                    }

                    if (executionState.status == ExecutionStatus.RUNNING) {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("pause_script_button")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Пауза")
                        }
                    } else if (executionState.status == ExecutionStatus.PAUSED) {
                        Button(
                            onClick = onResume,
                            modifier = Modifier.testTag("resume_script_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = CyberObsidian
                            )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Продолжить")
                        }
                    }

                    Button(
                        onClick = onStop,
                        enabled = isRunningOrPaused,
                        modifier = Modifier.testTag("stop_script_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCrimson,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("СТОП", fontWeight = FontWeight.Bold)
                    }

                    IconButton(onClick = { showConsole = !showConsole }) {
                        Icon(
                            Icons.Filled.Terminal,
                            contentDescription = "Консоль выполнения",
                            tint = if (showConsole) NeonCyan else TextMuted
                        )
                    }
                }

                if (executionState.status != ExecutionStatus.IDLE) {
                    LinearProgressIndicator(
                        progress = { executionState.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = when (executionState.status) {
                            ExecutionStatus.ERROR, ExecutionStatus.STOPPED -> NeonCrimson
                            ExecutionStatus.PAUSED -> NeonAmber
                            else -> NeonGreen
                        },
                        trackColor = CyberSurface
                    )
                    Text(
                        text = "Шаг ${executionState.currentStepIndex}/${executionState.totalSteps} • ${executionState.currentCommand}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AnimatedVisibility(visible = showConsole && executionState.logs.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberObsidian)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(executionState.logs) { log ->
                            val color = when (log.level) {
                                LogLevel.INFO -> TextSecondary
                                LogLevel.COMMAND -> NeonCyan
                                LogLevel.OUTPUT -> TextPrimary
                                LogLevel.SUCCESS -> NeonGreen
                                LogLevel.WARNING -> NeonAmber
                                LogLevel.ERROR -> NeonCrimson
                            }
                            Text(
                                text = log.message,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                ),
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveAsDialog) {
        var nameInput by remember { mutableStateOf(activeTab.fileName) }
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            containerColor = CyberPanelDark,
            title = { Text("Сохранить файл как", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Укажите имя файла с расширением (.ducky, .py, .js, .json, .txt):",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveAsDialog = false
                        onSaveAs(nameInput)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberObsidian
                    )
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
    return uri.lastPathSegment?.substringAfterLast('/')
}
