package com.example.execution

import com.example.device.DeviceConnectionCoordinator
import com.example.device.HidKeymap
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.ConnectionTransport
import com.example.domain.model.ExecutionLogEntry
import com.example.domain.model.ExecutionPlan
import com.example.domain.model.ExecutionPlanStep
import com.example.domain.model.IssueSeverity
import com.example.domain.model.LogLevel
import com.example.domain.model.ScriptLanguage
import com.example.editor.CodeValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class ScriptExecutionEngine {

    fun buildPlan(
        scriptName: String,
        language: ScriptLanguage,
        code: String,
        connectedDevice: ConnectedDeviceInfo,
        strictSecurity: Boolean
    ): ExecutionPlan {
        val validation = CodeValidator.validate(code, language, strictSecurity)
        val blockedReasons = validation.issues
            .filter { it.severity == IssueSeverity.SECURITY_BLOCK || it.severity == IssueSeverity.ERROR }
            .map { "Строка ${it.line}: ${it.message}" }

        val warnings = validation.issues
            .filter { it.severity == IssueSeverity.WARNING }
            .map { "Строка ${it.line}: ${it.message}" }
            .toMutableList()

        val steps = mutableListOf<ExecutionPlanStep>()
        var estimatedMs = 0L

        when (language) {
            ScriptLanguage.DUCKY_SCRIPT -> {
                var defaultDelay = 50L
                val lines = code.split('\n')
                lines.forEachIndexed { idx, raw ->
                    val trimmed = raw.trim()
                    if (trimmed.isEmpty()) return@forEachIndexed
                    val parts = trimmed.split(Regex("\\s+"), limit = 2)
                    val cmd = parts[0].uppercase()
                    val arg = parts.getOrNull(1)?.trim().orEmpty()
                    if (cmd == "REM" || cmd == "REM_BLOCK" || cmd == "END_REM") return@forEachIndexed

                    when (cmd) {
                        "DEFAULT_DELAY", "DEFAULTDELAY" -> {
                            defaultDelay = arg.toLongOrNull() ?: 50L
                            steps.add(
                                ExecutionPlanStep(
                                    steps.size + 1, idx + 1, trimmed,
                                    "Установить паузу по умолчанию: $defaultDelay мс"
                                )
                            )
                        }
                        "DELAY" -> {
                            val ms = arg.toLongOrNull() ?: 0L
                            estimatedMs += ms
                            steps.add(
                                ExecutionPlanStep(
                                    steps.size + 1, idx + 1, trimmed,
                                    "Ожидание $ms мс"
                                )
                            )
                        }
                        "STRING", "STRINGLN" -> {
                            estimatedMs += defaultDelay + arg.length * 15L
                            steps.add(
                                ExecutionPlanStep(
                                    steps.size + 1, idx + 1, trimmed,
                                    "Ввод текста (${arg.length} симв.)${if (cmd == "STRINGLN") " + Enter" else ""}",
                                    isHardwareAction = true
                                )
                            )
                        }
                        else -> {
                            estimatedMs += defaultDelay
                            steps.add(
                                ExecutionPlanStep(
                                    steps.size + 1, idx + 1, trimmed,
                                    describeDuckyCommand(trimmed),
                                    isHardwareAction = true
                                )
                            )
                        }
                    }
                }
                if (!connectedDevice.isConnected) {
                    warnings.add("Устройство не подключено — запуск выполнится в режиме безопасного предпросмотра без отправки HID/USB.")
                } else if (connectedDevice.transport == ConnectionTransport.BLE_GATT) {
                    warnings.add("Подключён BLE GATT (не HID-клавиатура) — команды DuckyScript будут проверены локально без HID-ввода.")
                }
            }

            ScriptLanguage.PYTHON -> {
                val lines = code.split('\n')
                lines.forEachIndexed { idx, raw ->
                    val t = raw.trim()
                    if (t.isNotEmpty() && !t.startsWith("#")) {
                        steps.add(
                            ExecutionPlanStep(steps.size + 1, idx + 1, t, "Python (песочница): $t")
                        )
                    }
                }
                estimatedMs = steps.size * 30L
            }

            ScriptLanguage.JAVASCRIPT -> {
                val lines = code.split('\n')
                lines.forEachIndexed { idx, raw ->
                    val t = raw.trim()
                    if (t.isNotEmpty() && !t.startsWith("//")) {
                        steps.add(
                            ExecutionPlanStep(steps.size + 1, idx + 1, t, "JavaScript (песочница): $t")
                        )
                    }
                }
                estimatedMs = steps.size * 30L
            }

            ScriptLanguage.JSON -> {
                steps.add(
                    ExecutionPlanStep(1, 1, "JSON Parse", "Проверка структуры JSON и извлечение команд/параметров")
                )
                estimatedMs = 150L
            }

            ScriptLanguage.AUTOMATION_TXT -> {
                code.split('\n').forEachIndexed { idx, raw ->
                    val t = raw.trim()
                    if (t.isNotEmpty() && !t.startsWith("#")) {
                        steps.add(ExecutionPlanStep(steps.size + 1, idx + 1, t, "Сценарий TXT: $t"))
                    }
                }
                estimatedMs = steps.size * 80L
            }
        }

        val targetLabel = if (connectedDevice.isConnected) {
            "${connectedDevice.transport.label}: ${connectedDevice.name}"
        } else {
            "Изолированная среда приложения (без внешнего устройства)"
        }

        return ExecutionPlan(
            scriptName = scriptName,
            language = language,
            targetLabel = targetLabel,
            isHardwareConnected = connectedDevice.isConnected,
            steps = steps,
            estimatedDurationMs = estimatedMs,
            warnings = warnings.distinct(),
            blockedReasons = blockedReasons
        )
    }

    suspend fun execute(
        plan: ExecutionPlan,
        code: String,
        coordinator: DeviceConnectionCoordinator,
        isPausedFlow: StateFlow<Boolean>,
        onProgress: (stepIndex: Int, totalSteps: Int, currentCommand: String) -> Unit,
        onLog: (ExecutionLogEntry) -> Unit
    ): Boolean {
        suspend fun awaitPauseGate() {
            currentCoroutineContext().ensureActive()
            if (isPausedFlow.value) {
                onLog(ExecutionLogEntry(level = LogLevel.WARNING, message = "Выполнение приостановлено пользователем"))
                isPausedFlow.first { !it }
                currentCoroutineContext().ensureActive()
                onLog(ExecutionLogEntry(level = LogLevel.INFO, message = "Выполнение возобновлено"))
            }
        }

        suspend fun pausableDelay(totalMs: Long) {
            var remaining = totalMs.coerceAtLeast(0L)
            while (remaining > 0) {
                awaitPauseGate()
                val chunk = remaining.coerceAtMost(50L)
                delay(chunk)
                remaining -= chunk
            }
        }

        onLog(
            ExecutionLogEntry(
                level = LogLevel.INFO,
                message = "Старт: ${plan.scriptName} (${plan.language.displayName}) → ${plan.targetLabel}"
            )
        )

        return try {
            when (plan.language) {
                ScriptLanguage.DUCKY_SCRIPT -> {
                    executeDuckyScript(
                        code = code,
                        coordinator = coordinator,
                        totalSteps = plan.steps.size.coerceAtLeast(1),
                        awaitPause = ::awaitPauseGate,
                        pausableDelay = ::pausableDelay,
                        onProgress = onProgress,
                        onLog = onLog
                    )
                }

                ScriptLanguage.PYTHON -> {
                    val bridge = object : SandboxBridge {
                        override suspend fun onPrint(text: String) {
                            onLog(ExecutionLogEntry(level = LogLevel.OUTPUT, message = text))
                        }

                        override suspend fun onDelay(ms: Long) {
                            onLog(ExecutionLogEntry(level = LogLevel.INFO, message = "time.sleep(${ms} мс)"))
                            pausableDelay(ms)
                        }

                        override suspend fun onDuckyCommand(commandLine: String) {
                            dispatchDuckyLine(commandLine, coordinator, onLog)
                        }

                        override suspend fun checkPauseAndCancel() {
                            awaitPauseGate()
                        }
                    }
                    onProgress(1, plan.steps.size.coerceAtLeast(1), "Изолированный интерпретатор Python")
                    IsolatedPythonRunner(bridge).run(code)
                    onProgress(plan.steps.size.coerceAtLeast(1), plan.steps.size.coerceAtLeast(1), "Завершено")
                }

                ScriptLanguage.JAVASCRIPT -> {
                    val bridge = object : SandboxBridge {
                        override suspend fun onPrint(text: String) {
                            onLog(ExecutionLogEntry(level = LogLevel.OUTPUT, message = text))
                        }

                        override suspend fun onDelay(ms: Long) {
                            pausableDelay(ms)
                        }

                        override suspend fun onDuckyCommand(commandLine: String) {
                            dispatchDuckyLine(commandLine, coordinator, onLog)
                        }

                        override suspend fun checkPauseAndCancel() {
                            awaitPauseGate()
                        }
                    }
                    onProgress(1, plan.steps.size.coerceAtLeast(1), "Изолированная среда JS")
                    IsolatedJsRunner(bridge).run(code)
                    onProgress(plan.steps.size.coerceAtLeast(1), plan.steps.size.coerceAtLeast(1), "Завершено")
                }

                ScriptLanguage.JSON -> {
                    awaitPauseGate()
                    onProgress(1, 1, "JSON проверка и разбор")
                    val trimmed = code.trim()
                    if (trimmed.startsWith("[")) {
                        val arr = JSONArray(trimmed)
                        onLog(ExecutionLogEntry(level = LogLevel.OUTPUT, message = "JSON-массив валиден, элементов: ${arr.length()}"))
                    } else {
                        val obj = JSONObject(trimmed)
                        val keys = obj.keys().asSequence().toList()
                        onLog(ExecutionLogEntry(level = LogLevel.OUTPUT, message = "JSON-объект валиден, ключей: ${keys.size} (${keys.joinToString()})"))
                        val cmds = obj.optJSONArray("commands")
                        if (cmds != null) {
                            for (i in 0 until cmds.length()) {
                                awaitPauseGate()
                                val cmdLine = cmds.optString(i)
                                if (cmdLine.isNotBlank()) {
                                    dispatchDuckyLine(cmdLine, coordinator, onLog)
                                    pausableDelay(60L)
                                }
                            }
                        }
                    }
                }

                ScriptLanguage.AUTOMATION_TXT -> {
                    val lines = code.split('\n').map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
                    lines.forEachIndexed { idx, line ->
                        awaitPauseGate()
                        onProgress(idx + 1, lines.size.coerceAtLeast(1), line)
                        val parts = line.split(Regex("\\s+"), limit = 2)
                        val cmd = parts[0].uppercase()
                        val arg = parts.getOrNull(1).orEmpty()
                        when (cmd) {
                            "WAIT", "DELAY" -> pausableDelay(arg.toLongOrNull() ?: 200L)
                            "LOG", "PRINT", "ECHO" -> onLog(ExecutionLogEntry(level = LogLevel.OUTPUT, message = arg))
                            else -> dispatchDuckyLine(line, coordinator, onLog)
                        }
                    }
                }
            }

            onLog(ExecutionLogEntry(level = LogLevel.SUCCESS, message = "Скрипт успешно завершён"))
            true
        } catch (ce: CancellationException) {
            onLog(ExecutionLogEntry(level = LogLevel.WARNING, message = "Выполнение немедленно остановлено (STOP)"))
            throw ce
        } catch (e: Exception) {
            onLog(ExecutionLogEntry(level = LogLevel.ERROR, message = "Ошибка выполнения: ${e.localizedMessage ?: e.javaClass.simpleName}"))
            false
        }
    }

    private suspend fun executeDuckyScript(
        code: String,
        coordinator: DeviceConnectionCoordinator,
        totalSteps: Int,
        awaitPause: suspend () -> Unit,
        pausableDelay: suspend (Long) -> Unit,
        onProgress: (Int, Int, String) -> Unit,
        onLog: (ExecutionLogEntry) -> Unit
    ) {
        var defaultDelay = 50L
        var stepCounter = 0
        var lastExecutableLine: String? = null
        val lines = code.split('\n')

        for (raw in lines) {
            awaitPause()
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue
            val parts = trimmed.split(Regex("\\s+"), limit = 2)
            val cmd = parts[0].uppercase()
            val arg = parts.getOrNull(1)?.trim().orEmpty()
            if (cmd == "REM" || cmd == "REM_BLOCK" || cmd == "END_REM") continue

            stepCounter++
            onProgress(stepCounter.coerceAtMost(totalSteps), totalSteps, trimmed)

            when (cmd) {
                "DEFAULT_DELAY", "DEFAULTDELAY" -> {
                    defaultDelay = arg.toLongOrNull()?.coerceIn(0L, 10_000L) ?: 50L
                    onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "DEFAULT_DELAY = $defaultDelay мс"))
                }

                "DELAY" -> {
                    val ms = arg.toLongOrNull()?.coerceIn(0L, 60_000L) ?: 0L
                    onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "DELAY $ms мс"))
                    pausableDelay(ms)
                }

                "REPEAT" -> {
                    val times = (arg.toIntOrNull() ?: 1).coerceIn(1, 200)
                    val target = lastExecutableLine
                    if (target != null) {
                        onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "REPEAT $times × ($target)"))
                        repeat(times) {
                            awaitPause()
                            dispatchDuckyLine(target, coordinator, onLog)
                            if (defaultDelay > 0) pausableDelay(defaultDelay)
                        }
                    }
                }

                else -> {
                    dispatchDuckyLine(trimmed, coordinator, onLog)
                    lastExecutableLine = trimmed
                    if (defaultDelay > 0) pausableDelay(defaultDelay)
                }
            }
        }
    }

    private suspend fun dispatchDuckyLine(
        line: String,
        coordinator: DeviceConnectionCoordinator,
        onLog: (ExecutionLogEntry) -> Unit
    ) {
        val connected = coordinator.connectedDevice.value
        val parts = line.trim().split(Regex("\\s+"), limit = 2)
        val cmd = parts[0].uppercase()
        val arg = parts.getOrNull(1).orEmpty()

        when {
            coordinator.bluetoothManager.isHidReadyForReports() -> {
                sendLineViaBluetoothHid(cmd, arg, coordinator, onLog)
            }

            connected.transport == ConnectionTransport.USB_OTG && coordinator.usbManager.canTransmitBytes() -> {
                val bytes = "$line\n".toByteArray(Charsets.UTF_8)
                val res = coordinator.usbManager.sendBytes(bytes)
                res.onSuccess { count ->
                    onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "[USB OTG → $count байт] $line"))
                }.onFailure { err ->
                    throw IllegalStateException("Сбой отправки по USB OTG: ${err.localizedMessage}")
                }
            }

            else -> {
                onLog(
                    ExecutionLogEntry(
                        level = LogLevel.COMMAND,
                        message = "[Предпросмотр/Песочница] $line"
                    )
                )
            }
        }
    }

    private suspend fun sendLineViaBluetoothHid(
        cmd: String,
        arg: String,
        coordinator: DeviceConnectionCoordinator,
        onLog: (ExecutionLogEntry) -> Unit
    ) {
        val bt = coordinator.bluetoothManager
        when (cmd) {
            "STRING", "STRINGLN" -> {
                for (ch in arg) {
                    currentCoroutineContext().ensureActive()
                    val pair = HidKeymap.charToHidPair(ch)
                    if (pair != null) {
                        bt.sendHidKeyReport(pair.first, pair.second).getOrThrow()
                        delay(12L)
                    }
                }
                if (cmd == "STRINGLN") {
                    bt.sendHidKeyReport(HidKeymap.MOD_NONE, HidKeymap.keyNameToUsage("ENTER")!!).getOrThrow()
                }
                onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "[BT HID] $cmd (${arg.length} симв.)"))
            }

            "GUI", "WINDOWS", "CTRL", "CONTROL", "ALT", "SHIFT" -> {
                val (mod, keyCode) = HidKeymap.parseDuckyShortcut(cmd, arg)
                bt.sendHidKeyReport(mod, keyCode).getOrThrow()
                onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "[BT HID] Комбинация: $cmd $arg".trim()))
            }

            else -> {
                val keyCode = HidKeymap.keyNameToUsage(cmd)
                if (keyCode != null) {
                    bt.sendHidKeyReport(HidKeymap.MOD_NONE, keyCode).getOrThrow()
                    onLog(ExecutionLogEntry(level = LogLevel.COMMAND, message = "[BT HID] $cmd"))
                } else {
                    onLog(ExecutionLogEntry(level = LogLevel.WARNING, message = "[BT HID] Неподдерживаемая клавиша: $cmd"))
                }
            }
        }
    }

    private fun describeDuckyCommand(trimmed: String): String {
        val norm = trimmed.uppercase().replace(Regex("\\s+"), " ")
        return when (norm) {
            "GUI R", "WINDOWS R" -> "Открыть окно «Выполнить» (Win + R)"
            "GUI D", "WINDOWS D" -> "Свернуть или вернуть все окна (Win + D)"
            "GUI E", "WINDOWS E" -> "Открыть Проводник (Win + E)"
            "CTRL SHIFT ESC" -> "Открыть Диспетчер задач (Ctrl + Shift + Esc)"
            "CTRL ALT T" -> "Открыть терминал Linux (Ctrl + Alt + T)"
            "ALT F4" -> "Закрыть активное окно (Alt + F4)"
            "ALT TAB" -> "Переключить активное окно (Alt + Tab)"
            else -> "Отправка клавиши/команды: $trimmed"
        }
    }
}
