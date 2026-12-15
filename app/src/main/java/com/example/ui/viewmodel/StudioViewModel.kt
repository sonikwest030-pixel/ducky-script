package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantService
import com.example.ai.AiExtractedCode
import com.example.ai.AiQuickAction
import com.example.ai.AiStreamEvent
import com.example.data.local.AiProviderMode
import com.example.data.local.AppDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectRepository
import com.example.data.local.RunHistoryEntity
import com.example.data.local.SettingsRepository
import com.example.data.local.StudioSettings
import com.example.device.DeviceConnectionCoordinator
import com.example.domain.model.BluetoothDeviceItem
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.EditorTab
import com.example.domain.model.ExecutionLogEntry
import com.example.domain.model.ExecutionPlan
import com.example.domain.model.ExecutionSessionState
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.HardwareCapabilities
import com.example.domain.model.LogLevel
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.UsbDeviceInfo
import com.example.editor.CodeValidator
import com.example.execution.ScriptExecutionEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val extractedCode: AiExtractedCode? = null,
    val isStreaming: Boolean = false
)

data class OverwriteConfirmationRequest(
    val tabId: String,
    val targetFileName: String,
    val existingProjectId: Long
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val projectRepository = ProjectRepository(
        projectDao = database.projectDao(),
        runHistoryDao = database.runHistoryDao()
    )
    private val settingsRepository = SettingsRepository(application)
    val deviceCoordinator = DeviceConnectionCoordinator(application)
    private val executionEngine = ScriptExecutionEngine()
    private val aiService = AiAssistantService()

    val settings: StateFlow<StudioSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    val projects: StateFlow<List<ProjectEntity>> = projectRepository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val runHistory: StateFlow<List<RunHistoryEntity>> = projectRepository.allRuns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectedDevice: StateFlow<ConnectedDeviceInfo> = deviceCoordinator.connectedDevice
    val capabilities: StateFlow<HardwareCapabilities> = deviceCoordinator.capabilities
    val usbDevices: StateFlow<List<UsbDeviceInfo>> = deviceCoordinator.usbDevices
    val bluetoothDevices: StateFlow<List<BluetoothDeviceItem>> = deviceCoordinator.bluetoothDevices
    val isBluetoothScanning: StateFlow<Boolean> = deviceCoordinator.isBluetoothScanning
    val bluetoothBroadcastState = deviceCoordinator.bluetoothBroadcastState
    val screenStreamState = deviceCoordinator.screenStreamState
    val webPortalState = deviceCoordinator.webPortalState
    val usbStatusMessage: StateFlow<String> = deviceCoordinator.usbManager.statusMessage
    val bluetoothStatusMessage: StateFlow<String> = deviceCoordinator.bluetoothManager.statusMessage
    val hidProfileAvailable: StateFlow<Boolean> = deviceCoordinator.bluetoothManager.hidProfileAvailable
    val hidAppRegistered: StateFlow<Boolean> = deviceCoordinator.bluetoothManager.hidAppRegistered

    private val initialTab = EditorTab(
        fileName = "welcome_test.ducky",
        language = ScriptLanguage.DUCKY_SCRIPT,
        content = """
            REM Безопасный тестовый сценарий DuckyScript Studio
            REM Проверка задержки и вывода тестовой строки
            DELAY 300
            STRING Тест подключения DuckyScript Studio
            ENTER
        """.trimIndent(),
        savedContent = ""
    )

    private val _tabs = MutableStateFlow(listOf(initialTab))
    val tabs: StateFlow<List<EditorTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _executionState = MutableStateFlow(ExecutionSessionState())
    val executionState: StateFlow<ExecutionSessionState> = _executionState.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    private var executionJob: Job? = null

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private var aiJob: Job? = null
    private var lastAiRequest: Pair<String, String>? = null

    private val _overwritePrompt = MutableStateFlow<OverwriteConfirmationRequest?>(null)
    val overwritePrompt: StateFlow<OverwriteConfirmationRequest?> = _overwritePrompt.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    fun activeTab(): EditorTab? =
        _tabs.value.firstOrNull { it.id == _activeTabId.value } ?: _tabs.value.firstOrNull()

    fun notify(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun switchTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
        }
    }

    fun createNewTab(
        language: ScriptLanguage = ScriptLanguage.DUCKY_SCRIPT,
        fileName: String? = null,
        initialContent: String? = null
    ) {
        val existingNames = _tabs.value.map { it.fileName }.toSet()
        var candidate = fileName ?: language.defaultFileName
        var counter = 1
        while (candidate in existingNames) {
            val base = (fileName ?: language.defaultFileName).substringBeforeLast('.')
            candidate = "${base}_${counter++}.${language.extension}"
        }
        val starter = initialContent ?: defaultStarterFor(language)
        val newTab = EditorTab(
            fileName = candidate,
            language = language,
            content = starter,
            savedContent = if (initialContent != null) "" else starter
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
    }

    fun closeTab(tabId: String) {
        val current = _tabs.value
        if (current.size <= 1) {
            createNewTab(ScriptLanguage.DUCKY_SCRIPT)
        }
        _tabs.update { list ->
            val filtered = list.filterNot { it.id == tabId }
            if (filtered.isEmpty()) listOf(initialTab.copy(id = UUID.randomUUID().toString())) else filtered
        }
        if (_activeTabId.value == tabId) {
            _activeTabId.value = _tabs.value.first().id
        }
    }

    fun openProjectInTab(project: ProjectEntity) {
        val existing = _tabs.value.firstOrNull { it.projectId == project.id }
        if (existing != null) {
            _activeTabId.value = existing.id
            return
        }
        val tab = EditorTab(
            projectId = project.id,
            fileName = project.name,
            language = ScriptLanguage.fromKey(project.languageKey),
            content = project.content,
            savedContent = project.content
        )
        _tabs.update { it + tab }
        _activeTabId.value = tab.id
    }

    fun updateActiveTabContent(newText: String, pushUndo: Boolean = true) {
        val id = _activeTabId.value
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id != id || tab.content == newText) tab
                else {
                    val nextUndo = if (pushUndo) (tab.undoStack + tab.content).takeLast(50) else tab.undoStack
                    tab.copy(
                        content = newText,
                        undoStack = nextUndo,
                        redoStack = if (pushUndo) emptyList() else tab.redoStack
                    )
                }
            }
        }
    }

    fun changeActiveTabLanguage(language: ScriptLanguage) {
        val id = _activeTabId.value
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id != id) tab
                else {
                    val base = tab.fileName.substringBeforeLast('.', tab.fileName)
                    tab.copy(
                        language = language,
                        fileName = "$base.${language.extension}"
                    )
                }
            }
        }
    }

    fun undoActiveTab() {
        val tab = activeTab() ?: return
        val prev = tab.undoStack.lastOrNull() ?: return
        _tabs.update { list ->
            list.map {
                if (it.id != tab.id) it
                else it.copy(
                    content = prev,
                    undoStack = it.undoStack.dropLast(1),
                    redoStack = (it.redoStack + it.content).takeLast(50)
                )
            }
        }
    }

    fun redoActiveTab() {
        val tab = activeTab() ?: return
        val next = tab.redoStack.lastOrNull() ?: return
        _tabs.update { list ->
            list.map {
                if (it.id != tab.id) it
                else it.copy(
                    content = next,
                    undoStack = (it.undoStack + it.content).takeLast(50),
                    redoStack = it.redoStack.dropLast(1)
                )
            }
        }
    }

    fun insertSnippetIntoActiveTab(snippet: String) {
        val tab = activeTab() ?: return
        val prefix = if (tab.content.isNotEmpty() && !tab.content.endsWith("\n")) "\n" else ""
        updateActiveTabContent(tab.content + prefix + snippet)
        _snackbarEvents.tryEmit("Фрагмент добавлен в редактор")
    }

    fun validateActiveTab(): Boolean {
        val tab = activeTab() ?: return false
        val result = CodeValidator.validate(tab.content, tab.language, settings.value.strictSecurityScanner)
        _tabs.update { list ->
            list.map {
                if (it.id != tab.id) it
                else it.copy(issues = result.issues, lastValidatedAt = System.currentTimeMillis())
            }
        }
        _snackbarEvents.tryEmit(result.summary)
        return result.isValid
    }

    fun saveActiveTab(forceOverwrite: Boolean = false) {
        val tab = activeTab() ?: return
        saveTabWithName(tab, tab.fileName, forceOverwrite)
    }

    fun saveActiveTabAs(newName: String, forceOverwrite: Boolean = false) {
        val tab = activeTab() ?: return
        val cleanName = newName.trim().ifBlank { return }
        saveTabWithName(tab, cleanName, forceOverwrite)
    }

    private fun saveTabWithName(tab: EditorTab, targetName: String, forceOverwrite: Boolean) {
        viewModelScope.launch {
            val conflict = projectRepository.findProjectByName(targetName)
            if (conflict != null && conflict.id != tab.projectId && !forceOverwrite) {
                _overwritePrompt.value = OverwriteConfirmationRequest(
                    tabId = tab.id,
                    targetFileName = targetName,
                    existingProjectId = conflict.id
                )
                return@launch
            }
            val targetId = if (conflict != null && forceOverwrite) conflict.id else tab.projectId
            val lang = ScriptLanguage.fromFileName(targetName)
            val savedId = projectRepository.saveProject(
                existingId = targetId,
                name = targetName,
                language = lang,
                content = tab.content
            )
            _tabs.update { list ->
                list.map {
                    if (it.id != tab.id) it
                    else it.copy(
                        projectId = savedId,
                        fileName = targetName,
                        language = lang,
                        savedContent = tab.content
                    )
                }
            }
            _overwritePrompt.value = null
            _snackbarEvents.tryEmit("Сохранено: $targetName")
        }
    }

    fun dismissOverwritePrompt() {
        _overwritePrompt.value = null
    }

    fun confirmOverwriteSave() {
        val req = _overwritePrompt.value ?: return
        val tab = _tabs.value.firstOrNull { it.id == req.tabId } ?: run {
            _overwritePrompt.value = null
            return
        }
        saveTabWithName(tab, req.targetFileName, forceOverwrite = true)
    }

    fun importFileIntoNewTab(fileName: String, content: String) {
        val lang = ScriptLanguage.fromFileName(fileName)
        createNewTab(language = lang, fileName = fileName, initialContent = content)
        _snackbarEvents.tryEmit("Импортирован файл: $fileName")
    }

    fun saveExternalScriptAsProject(fileName: String, language: ScriptLanguage, content: String) {
        viewModelScope.launch {
            val clean = fileName.trim().ifBlank { language.defaultFileName }
            projectRepository.saveProject(
                existingId = null,
                name = clean,
                language = language,
                content = content
            )
            _snackbarEvents.tryEmit("Сохранено в «Мои проекты»: $clean")
        }
    }

    fun renameProject(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            projectRepository.renameProject(id, newName.trim())
            _tabs.update { list ->
                list.map { tab ->
                    if (tab.projectId != id) tab
                    else tab.copy(
                        fileName = newName.trim(),
                        language = ScriptLanguage.fromFileName(newName.trim())
                    )
                }
            }
            _snackbarEvents.tryEmit("Проект переименован")
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch {
            projectRepository.deleteProject(id)
            _snackbarEvents.tryEmit("Проект удалён")
        }
    }

    fun clearRunHistory() {
        viewModelScope.launch {
            projectRepository.clearRunHistory()
            _snackbarEvents.tryEmit("История запусков очищена")
        }
    }

    // --- Execution Control ---
    fun requestRunActiveScript() {
        val tab = activeTab() ?: return
        validateActiveTab()
        val plan = executionEngine.buildPlan(
            scriptName = tab.fileName,
            language = tab.language,
            code = tab.content,
            connectedDevice = connectedDevice.value,
            strictSecurity = settings.value.strictSecurityScanner
        )

        if (plan.blockedReasons.isNotEmpty()) {
            _executionState.value = ExecutionSessionState(
                status = ExecutionStatus.ERROR,
                errorMessage = plan.blockedReasons.joinToString("\n"),
                logs = plan.blockedReasons.map {
                    ExecutionLogEntry(level = LogLevel.ERROR, message = it)
                }
            )
            _snackbarEvents.tryEmit("Запуск заблокирован проверкой кода/безопасности")
            return
        }

        if (settings.value.requireRunConfirmation || plan.warnings.isNotEmpty() || plan.isHardwareConnected) {
            _executionState.update {
                it.copy(
                    status = ExecutionStatus.AWAITING_CONFIRMATION,
                    pendingPlan = plan,
                    errorMessage = null
                )
            }
        } else {
            startExecutionWithPlan(plan, tab.content)
        }
    }

    fun cancelRunConfirmation() {
        _executionState.update {
            it.copy(status = ExecutionStatus.IDLE, pendingPlan = null)
        }
    }

    fun confirmAndStartExecution() {
        val plan = _executionState.value.pendingPlan ?: return
        val tab = activeTab() ?: return
        startExecutionWithPlan(plan, tab.content)
    }

    private fun startExecutionWithPlan(plan: ExecutionPlan, code: String) {
        executionJob?.cancel()
        _isPaused.value = false
        val startedAt = System.currentTimeMillis()
        _executionState.value = ExecutionSessionState(
            status = ExecutionStatus.RUNNING,
            currentStepIndex = 0,
            totalSteps = plan.steps.size.coerceAtLeast(1),
            currentCommand = "Подготовка...",
            progress = 0f,
            logs = emptyList(),
            pendingPlan = null
        )

        executionJob = viewModelScope.launch {
            var completedOk = false
            var stoppedByUser = false
            try {
                completedOk = executionEngine.execute(
                    plan = plan,
                    code = code,
                    coordinator = deviceCoordinator,
                    isPausedFlow = _isPaused,
                    onProgress = { step, total, cmd ->
                        val ratio = (step.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
                        _executionState.update { state ->
                            state.copy(
                                currentStepIndex = step,
                                totalSteps = total,
                                currentCommand = cmd,
                                progress = ratio
                            )
                        }
                    },
                    onLog = { entry ->
                        _executionState.update { state ->
                            state.copy(logs = (state.logs + entry).takeLast(300))
                        }
                    }
                )
            } catch (_: CancellationException) {
                stoppedByUser = true
            } finally {
                val finalStatus = when {
                    stoppedByUser -> ExecutionStatus.STOPPED
                    completedOk -> ExecutionStatus.COMPLETED
                    else -> ExecutionStatus.ERROR
                }
                _executionState.update { state ->
                    state.copy(
                        status = finalStatus,
                        progress = if (completedOk) 1f else state.progress
                    )
                }
                val duration = System.currentTimeMillis() - startedAt
                val finalState = _executionState.value
                val statusLabel = when (finalStatus) {
                    ExecutionStatus.COMPLETED -> "Успешно"
                    ExecutionStatus.STOPPED -> "Остановлено"
                    ExecutionStatus.ERROR -> "Ошибка"
                    else -> "Завершено"
                }
                projectRepository.recordRun(
                    RunHistoryEntity(
                        scriptName = plan.scriptName,
                        languageKey = plan.language.name,
                        targetDevice = plan.targetLabel,
                        status = statusLabel,
                        completedSteps = finalState.currentStepIndex,
                        totalSteps = finalState.totalSteps,
                        durationMs = duration,
                        summary = finalState.logs.lastOrNull()?.message ?: statusLabel,
                        logsText = finalState.logs.joinToString("\n") { "[${it.level}] ${it.message}" }
                    )
                )
            }
        }
    }

    fun pauseExecution() {
        if (_executionState.value.status == ExecutionStatus.RUNNING) {
            _isPaused.value = true
            _executionState.update { it.copy(status = ExecutionStatus.PAUSED) }
        }
    }

    fun resumeExecution() {
        if (_executionState.value.status == ExecutionStatus.PAUSED) {
            _isPaused.value = false
            _executionState.update { it.copy(status = ExecutionStatus.RUNNING) }
        }
    }

    fun stopExecution() {
        _isPaused.value = false
        executionJob?.cancel()
        executionJob = null
        _executionState.update { state ->
            state.copy(
                status = ExecutionStatus.STOPPED,
                pendingPlan = null,
                currentCommand = "Остановлено"
            )
        }
    }

    // --- AI Assistant ---
    fun sendAiUserPrompt(
        userText: String,
        targetLang: ScriptLanguage = ScriptLanguage.DUCKY_SCRIPT,
        attachActiveCode: Boolean = false
    ) {
        val clean = userText.trim()
        if (clean.isEmpty() || _isAiBusy.value) return
        val tab = if (attachActiveCode) activeTab() else null
        val fullPrompt = buildString {
            if (!clean.contains("python", ignoreCase = true) && !clean.contains("ducky", ignoreCase = true)) {
                append("[Целевой язык: ${targetLang.displayName}] ")
            }
            append(clean)
            if (tab != null && tab.content.isNotBlank()) {
                val snippet = tab.content.take(6000)
                append("\n\n[Текущий файл в редакторе: ${tab.fileName} (${tab.language.displayName})]\n```\n$snippet\n```")
                val issues = CodeValidator.validate(tab.content, tab.language, settings.value.strictSecurityScanner).issues
                if (issues.isNotEmpty()) {
                    append("\nЗамечания проверки:\n")
                    append(issues.take(5).joinToString("\n") { "Строка ${it.line}: ${it.message}" })
                }
            }
        }
        executeAiPrompt(displayMessage = clean, fullPrompt = fullPrompt)
    }

    fun runAiQuickAction(action: AiQuickAction, targetTranslateLang: ScriptLanguage? = null) {
        if (_isAiBusy.value) return
        val tab = activeTab()
        val code = tab?.content.orEmpty()
        val langName = tab?.language?.displayName ?: "DuckyScript"
        val validationIssues = if (tab != null) {
            CodeValidator.validate(code, tab.language, settings.value.strictSecurityScanner).issues
                .joinToString("\n") { "Строка ${it.line}: ${it.message}" }
        } else ""

        val (display, prompt) = when (action) {
            AiQuickAction.GENERATE_DUCKY ->
                "Создай безопасный DuckyScript-пример" to
                    "Создай безопасный учебный DuckyScript-скрипт для автоматизации открытия текстового редактора и ввода диагностической заметки с комментариями на русском."

            AiQuickAction.GENERATE_PYTHON ->
                "Создай Python-скрипт для песочницы" to
                    "Создай безопасный Python-скрипт для изолированной песочницы DuckyScript Studio (с использованием print, time.sleep и ducky.string/ducky.delay) с комментариями."

            AiQuickAction.DEBUG_RUNTIME -> {
                val execErr = _executionState.value.errorMessage.orEmpty()
                val recentErrLogs = _executionState.value.logs
                    .filter { it.level == LogLevel.ERROR || it.level == LogLevel.WARNING }
                    .takeLast(5)
                    .joinToString("\n") { it.message }
                "Отладь ${tab?.fileName ?: "скрипт"}" to
                    buildString {
                        append("Выполни полную отладку скрипта ($langName) на русском языке: найди баги, исправь код и объясни причину каждого сбоя.\n")
                        if (validationIssues.isNotBlank()) append("\nОшибки проверки синтаксиса:\n$validationIssues\n")
                        if (execErr.isNotBlank() || recentErrLogs.isNotBlank()) {
                            append("\nЖурнал последнего сбоя выполнения:\n$execErr\n$recentErrLogs\n")
                        }
                        append("\nИсходный код:\n```\n$code\n```")
                    }
            }

            AiQuickAction.EXPLAIN ->
                "Объясни текущий скрипт (${tab?.fileName ?: ""})" to
                    "Подробно объясни на русском языке каждую команду и блок следующего кода ($langName):\n\n```\n$code\n```"

            AiQuickAction.FIX_ERRORS ->
                "Исправь ошибки в (${tab?.fileName ?: ""})" to
                    "Проверь и исправь ошибки в следующем коде ($langName). Выявленные локальные замечания:\n$validationIssues\n\nКод:\n```\n$code\n```"

            AiQuickAction.TRANSLATE -> {
                val target = targetTranslateLang ?: ScriptLanguage.DUCKY_SCRIPT
                "Переведи ${tab?.fileName ?: ""} в ${target.displayName}" to
                    "Переведи следующий скрипт из $langName в формат ${target.displayName}. Сохрани логику и добавь комментарии:\n\n```\n$code\n```"
            }

            AiQuickAction.ADD_COMMENTS ->
                "Добавь комментарии к (${tab?.fileName ?: ""})" to
                    "Добавь понятные русские комментарии к каждой важной строке кода ($langName), не меняя поведение:\n\n```\n$code\n```"

            AiQuickAction.OPTIMIZE ->
                "Оптимизируй (${tab?.fileName ?: ""})" to
                    "Оптимизируй следующий код ($langName), улучши читаемость и надёжность задержек:\n\n```\n$code\n```"

            AiQuickAction.ANALYZE_SAFETY ->
                "Проанализируй действия и риски (${tab?.fileName ?: ""})" to
                    "Подробно объясни на русском, какие действия выполнит этот скрипт ($langName), какие у него риски безопасности и ограничения на Android:\n\n```\n$code\n```"
        }

        executeAiPrompt(display, prompt)
    }

    fun replaceActiveTabWithAiCode(extracted: AiExtractedCode) {
        val tab = activeTab() ?: run {
            createNewTab(language = extracted.language, initialContent = extracted.code)
            return
        }
        if (tab.language != extracted.language) {
            changeActiveTabLanguage(extracted.language)
        }
        updateActiveTabContent(extracted.code)
        _snackbarEvents.tryEmit("Код ИИ применён в файл «${tab.fileName}»")
    }

    fun retryLastAiPrompt() {
        val last = lastAiRequest ?: return
        if (_isAiBusy.value) return
        executeAiPrompt(displayMessage = last.first, fullPrompt = last.second, isRetry = true)
    }

    fun cancelAiRequest() {
        aiJob?.cancel()
        aiJob = null
        _aiMessages.update { list ->
            list.mapNotNull { msg ->
                if (msg.isStreaming && msg.text.isBlank()) null
                else if (msg.isStreaming) msg.copy(isStreaming = false)
                else msg
            }
        }
        _isAiBusy.value = false
    }

    private fun executeAiPrompt(displayMessage: String, fullPrompt: String, isRetry: Boolean = false) {
        aiJob?.cancel()
        lastAiRequest = displayMessage to fullPrompt

        val existing = _aiMessages.value
        val lastMsg = existing.lastOrNull()
        val reuseTrailingUser = isRetry && lastMsg != null && lastMsg.isUser && lastMsg.text == displayMessage
        val baseMessages = if (reuseTrailingUser) existing.dropLast(1) else existing

        val priorHistory = AiAssistantService.sanitizeChatHistory(
            baseMessages.filter { !it.isStreaming && it.text.isNotBlank() }.map { it.isUser to it.text }
        )

        val userMsg = AiChatMessage(isUser = true, text = displayMessage)
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderMsg = AiChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )
        _aiMessages.value = baseMessages + userMsg + placeholderMsg
        _aiError.value = null
        _isAiBusy.value = true

        aiJob = viewModelScope.launch {
            try {
                aiService.askAssistant(
                    prompt = fullPrompt,
                    historyTurns = priorHistory,
                    settings = settings.value,
                    strictSecurity = settings.value.strictSecurityScanner
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Loading -> Unit
                        is AiStreamEvent.Chunk -> {
                            _aiMessages.update { list ->
                                list.map {
                                    if (it.id == assistantMsgId) it.copy(text = event.accumulatedText, isStreaming = true)
                                    else it
                                }
                            }
                        }
                        is AiStreamEvent.Completed -> {
                            _aiMessages.update { list ->
                                list.map {
                                    if (it.id == assistantMsgId) it.copy(
                                        text = event.fullText,
                                        extractedCode = event.extractedCode,
                                        isStreaming = false
                                    ) else it
                                }
                            }
                            _isAiBusy.value = false
                        }
                        is AiStreamEvent.Error -> {
                            _aiMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                            _aiError.value = event.message
                            _isAiBusy.value = false
                        }
                    }
                }
            } catch (_: CancellationException) {
                _aiMessages.update { list ->
                    list.mapNotNull { msg ->
                        if (msg.id == assistantMsgId && msg.text.isBlank()) null
                        else if (msg.id == assistantMsgId) msg.copy(isStreaming = false)
                        else msg
                    }
                }
                _isAiBusy.value = false
            }
        }
    }

    fun clearAiChat() {
        cancelAiRequest()
        lastAiRequest = null
        _aiMessages.value = emptyList()
        _aiError.value = null
    }

    // --- Settings ---
    fun setAiProviderMode(mode: AiProviderMode) {
        viewModelScope.launch { settingsRepository.updateAiProviderMode(mode) }
    }

    fun setCustomGeminiApiKey(key: String) {
        viewModelScope.launch { settingsRepository.updateCustomGeminiApiKey(key) }
    }

    fun setCustomGeminiModel(model: String) {
        viewModelScope.launch { settingsRepository.updateCustomGeminiModel(model) }
    }

    fun setEditorFontSize(size: Int) {
        viewModelScope.launch { settingsRepository.updateEditorFontSize(size) }
    }

    fun setTabSize(tabSize: Int) {
        viewModelScope.launch { settingsRepository.updateTabSize(tabSize) }
    }

    fun setAutoIndent(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoIndent(enabled) }
    }

    fun setAutoCloseBrackets(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoCloseBrackets(enabled) }
    }

    fun setRequireRunConfirmation(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateRequireRunConfirmation(enabled) }
    }

    fun setStrictSecurityScanner(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateStrictSecurityScanner(enabled) }
    }

    fun setStoreAuthorNick(nick: String) {
        viewModelScope.launch { settingsRepository.updateStoreAuthorNick(nick) }
    }

    private fun defaultStarterFor(language: ScriptLanguage): String = when (language) {
        ScriptLanguage.DUCKY_SCRIPT -> """
            REM Новый сценарий DuckyScript
            DELAY 500
            STRING Привет из DuckyScript Studio!
            ENTER
        """.trimIndent()

        ScriptLanguage.PYTHON -> """
            # Изолированный Python-скрипт
            import time
            import ducky

            for step in range(1, 4):
                print(f"Шаг {step}: подготовка команды")
                ducky.delay(250)
            ducky.string("Готово!")
        """.trimIndent()

        ScriptLanguage.JAVASCRIPT -> """
            // Скрипт JavaScript (изолированная среда)
            const title = "DuckyScript Studio";
            console.log("Запуск: " + title);
            ducky.delay(200);
            ducky.string("JS тест завершён");
        """.trimIndent()

        ScriptLanguage.JSON -> """
            {
              "name": "safe_macro",
              "delayMs": 300,
              "commands": [
                "REM Пакет команд из JSON",
                "DELAY 300",
                "STRING Проверка JSON-профиля"
              ]
            }
        """.trimIndent()

        ScriptLanguage.AUTOMATION_TXT -> """
            # Текстовый сценарий автоматизации
            LOG Старт сценария TXT
            WAIT 300
            TEXT Привет, мир!
            ENTER
        """.trimIndent()
    }

    override fun onCleared() {
        super.onCleared()
        deviceCoordinator.release()
    }
}
