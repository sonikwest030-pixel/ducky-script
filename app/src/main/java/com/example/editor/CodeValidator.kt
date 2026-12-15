package com.example.editor

import com.example.domain.model.IssueSeverity
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.SyntaxIssue
import com.example.domain.model.ValidationResult
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object CodeValidator {

    private val supportedDuckyCommands = setOf(
        "REM", "REM_BLOCK", "END_REM", "DELAY", "DEFAULT_DELAY", "DEFAULTDELAY",
        "STRING", "STRINGLN", "ENTER", "RETURN", "TAB", "SPACE",
        "UP", "DOWN", "LEFT", "RIGHT", "UPARROW", "DOWNARROW", "LEFTARROW", "RIGHTARROW",
        "GUI", "WINDOWS", "CTRL", "CONTROL", "ALT", "SHIFT", "CAPSLOCK",
        "ESC", "ESCAPE", "BACKSPACE", "DELETE", "HOME", "END", "PAGEUP", "PAGEDOWN",
        "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12",
        "PRINTSCREEN", "PAUSE", "INSERT", "MENU", "APP",
        "REPEAT", "LED", "DEFINE", "VAR", "IF", "ELSE", "END_IF", "WHILE", "END_WHILE"
    )

    private val blockedMaliciousPatterns: List<Pair<Regex, String>> = listOf(
        Regex("(?i)(?:\\brm\\s+-rf\\s+/|\\bmkfs\\.|\\bdd\\s+if=/dev/zero|\\bformat\\s+[a-z]:)") to
            "Заблокировано: команда разрушительного удаления или форматирования диска",
        Regex("(?i)(invoke-expression|iex\\s*\\(|powershell[^\\n]*-enc(odedcommand)?\\b|curl[^\\n]*\\|\\s*(sh|bash))") to
            "Заблокировано: скрытое выполнение удалённого кода или обфусцированный запуск",
        Regex("(?i)\\b(mimikatz|keylogger|dump\\s+lsass|/etc/shadow|bypass\\s+uac|disable\\s+defender)\\b") to
            "Заблокировано: недопустимая операция сбора паролей или обхода защиты",
        Regex("(?i)(nc\\s+-e\\s+|/dev/tcp/|reverse.?shell|msfvenom)") to
            "Заблокировано: попытка создания скрытого сетевого туннеля / reverse shell",
        Regex("(?i)\\b(aireplay-ng|aircrack-ng|mdk3|mdk4|wifite|deauth|beacon.?flood|ssid.?spam|wifi.?spam|wifi.?attack)\\b") to
            "Заблокировано: недопустимая операция атаки или спама на Wi-Fi сети"
    )

    private val warningPatterns: List<Pair<Regex, String>> = listOf(
        Regex("(?i)\\b(password|passwd|secret_key|token|pin_code)\\b") to
            "Предупреждение безопасности: в скрипте упоминаются учётные данные или токены",
        Regex("(?i)\\b(os\\.system|subprocess|eval\\(|exec\\()\\b") to
            "Предупреждение: системный вызов не поддерживается в изолированной песочнице приложения",
        Regex("(?i)\\b(GUI\\s+r|CTRL\\s+ALT\\s+DELETE)\\b") to
            "Внимание: системная комбинация клавиш — запускайте только на собственном устройстве"
    )

    fun validate(
        code: String,
        language: ScriptLanguage,
        strictSecurityScanner: Boolean = true
    ): ValidationResult {
        val issues = mutableListOf<SyntaxIssue>()

        if (code.isBlank()) {
            issues.add(
                SyntaxIssue(
                    line = 1,
                    severity = IssueSeverity.WARNING,
                    message = "Файл пуст — добавьте команды перед запуском"
                )
            )
            return ValidationResult(
                isValid = false,
                hasSecurityBlock = false,
                issues = issues,
                summary = "Файл пуст"
            )
        }

        when (language) {
            ScriptLanguage.DUCKY_SCRIPT -> validateDuckyScript(code, issues)
            ScriptLanguage.PYTHON -> validatePython(code, issues)
            ScriptLanguage.JAVASCRIPT -> validateJavaScript(code, issues)
            ScriptLanguage.JSON -> validateJson(code, issues)
            ScriptLanguage.AUTOMATION_TXT -> validateTxtMacro(code, issues)
        }

        if (strictSecurityScanner) {
            scanSecurity(code, issues)
        }

        val sorted = issues.sortedWith(compareBy({ it.line }, { it.severity }))
        val errorCount = sorted.count { it.severity == IssueSeverity.ERROR || it.severity == IssueSeverity.SECURITY_BLOCK }
        val warningCount = sorted.count { it.severity == IssueSeverity.WARNING }
        val blocked = sorted.any { it.severity == IssueSeverity.SECURITY_BLOCK }

        val summary = when {
            blocked -> "Обнаружена критическая угроза безопасности ($errorCount)"
            errorCount > 0 -> "Найдены ошибки: $errorCount, предупреждения: $warningCount"
            warningCount > 0 -> "Синтаксис корректен, предупреждений: $warningCount"
            else -> "Проверка пройдена: ошибок не обнаружено"
        }

        return ValidationResult(
            isValid = errorCount == 0,
            hasSecurityBlock = blocked,
            issues = sorted,
            summary = summary
        )
    }

    private fun validateDuckyScript(code: String, issues: MutableList<SyntaxIssue>) {
        val lines = code.split('\n')
        var inRemBlock = false
        var hasPreviousCommand = false

        lines.forEachIndexed { idx, rawLine ->
            val lineNum = idx + 1
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            val parts = trimmed.split(Regex("\\s+"), limit = 2)
            val cmd = parts[0].uppercase()
            val arg = parts.getOrNull(1)?.trim().orEmpty()

            if (cmd == "REM_BLOCK") {
                inRemBlock = true
                return@forEachIndexed
            }
            if (cmd == "END_REM") {
                if (!inRemBlock) {
                    issues.add(
                        SyntaxIssue(lineNum, 1, IssueSeverity.ERROR, "END_REM без открывающего REM_BLOCK", trimmed)
                    )
                }
                inRemBlock = false
                return@forEachIndexed
            }
            if (inRemBlock || cmd == "REM") return@forEachIndexed

            if (cmd !in supportedDuckyCommands) {
                issues.add(
                    SyntaxIssue(
                        line = lineNum,
                        severity = IssueSeverity.ERROR,
                        message = "Неизвестная команда DuckyScript: $cmd",
                        codeSnippet = trimmed
                    )
                )
                return@forEachIndexed
            }

            when (cmd) {
                "DELAY", "DEFAULT_DELAY", "DEFAULTDELAY" -> {
                    val ms = arg.toLongOrNull()
                    if (ms == null || ms < 0) {
                        issues.add(
                            SyntaxIssue(
                                line = lineNum,
                                severity = IssueSeverity.ERROR,
                                message = "$cmd требует целое число миллисекунд (например: $cmd 500)",
                                codeSnippet = trimmed
                            )
                        )
                    } else if (ms > 60_000) {
                        issues.add(
                            SyntaxIssue(
                                line = lineNum,
                                severity = IssueSeverity.WARNING,
                                message = "Большая задержка ($ms мс) замедлит выполнение скрипта",
                                codeSnippet = trimmed
                            )
                        )
                    }
                }

                "STRING", "STRINGLN" -> {
                    if (arg.isEmpty()) {
                        issues.add(
                            SyntaxIssue(
                                line = lineNum,
                                severity = IssueSeverity.ERROR,
                                message = "Команда $cmd требует текст после пробела",
                                codeSnippet = trimmed
                            )
                        )
                    }
                }

                "REPEAT" -> {
                    val count = arg.toIntOrNull()
                    if (!hasPreviousCommand) {
                        issues.add(
                            SyntaxIssue(
                                line = lineNum,
                                severity = IssueSeverity.ERROR,
                                message = "REPEAT не может использоваться без предыдущей команды",
                                codeSnippet = trimmed
                            )
                        )
                    } else if (count == null || count < 1 || count > 200) {
                        issues.add(
                            SyntaxIssue(
                                line = lineNum,
                                severity = IssueSeverity.ERROR,
                                message = "REPEAT требует число повторов от 1 до 200",
                                codeSnippet = trimmed
                            )
                        )
                    }
                }
            }
            hasPreviousCommand = true
        }

        if (inRemBlock) {
            issues.add(
                SyntaxIssue(
                    line = lines.size,
                    severity = IssueSeverity.ERROR,
                    message = "Незакрытый блок комментария REM_BLOCK (добавьте END_REM)"
                )
            )
        }
    }

    private fun validatePython(code: String, issues: MutableList<SyntaxIssue>) {
        val lines = code.split('\n')
        checkBracketAndQuoteBalance(lines, issues, commentPrefix = "#")

        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            val commentIdx = findCommentOutsideStrings(raw, "#")
            val codePart = (if (commentIdx >= 0) raw.substring(0, commentIdx) else raw).trimEnd()
            val trimmed = codePart.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            if (trimmed.startsWith("if ") || trimmed.startsWith("elif ") ||
                trimmed.startsWith("else") || trimmed.startsWith("for ") ||
                trimmed.startsWith("while ") || trimmed.startsWith("def ") ||
                trimmed.startsWith("try") || trimmed.startsWith("except")
            ) {
                if (!trimmed.endsWith(":")) {
                    issues.add(
                        SyntaxIssue(
                            line = lineNum,
                            severity = IssueSeverity.ERROR,
                            message = "Ожидается двоеточие ':' в конце заголовка блока Python",
                            codeSnippet = trimmed
                        )
                    )
                }
            }

            if (raw.contains('\t')) {
                issues.add(
                    SyntaxIssue(
                        line = lineNum,
                        severity = IssueSeverity.WARNING,
                        message = "Обнаружена табуляция в отступе — в Python рекомендуется использовать 4 пробела",
                        codeSnippet = trimmed
                    )
                )
            }
        }
    }

    private fun validateJavaScript(code: String, issues: MutableList<SyntaxIssue>) {
        val lines = code.split('\n')
        checkBracketAndQuoteBalance(lines, issues, commentPrefix = "//")
    }

    private fun validateJson(code: String, issues: MutableList<SyntaxIssue>) {
        val trimmed = code.trim()
        // Reject trailing commas which standard JSON forbids even if org.json allows them
        val trailingCommaRegex = Regex(",\\s*([}\\]])")
        trailingCommaRegex.find(trimmed)?.let { match ->
            val prefix = trimmed.substring(0, match.range.first)
            val lineNum = prefix.count { it == '\n' } + 1
            issues.add(
                SyntaxIssue(
                    line = lineNum,
                    severity = IssueSeverity.ERROR,
                    message = "Ошибка JSON: лишняя запятая перед '${match.groupValues[1]}'"
                )
            )
            return
        }
        try {
            if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed)
            }
        } catch (e: JSONException) {
            val msg = e.message ?: "Некорректный формат JSON"
            val lineGuess = Regex("line\\s+(\\d+)").find(msg)?.groupValues?.get(1)?.toIntOrNull()
                ?: estimateJsonErrorLine(code)
            issues.add(
                SyntaxIssue(
                    line = lineGuess.coerceIn(1, code.lines().size.coerceAtLeast(1)),
                    severity = IssueSeverity.ERROR,
                    message = "Ошибка JSON: $msg"
                )
            )
        }
    }

    private fun estimateJsonErrorLine(code: String): Int {
        val lines = code.split('\n')
        var braceBalance = 0
        lines.forEachIndexed { idx, line ->
            for (ch in line) {
                if (ch == '{' || ch == '[') braceBalance++
                if (ch == '}' || ch == ']') braceBalance--
                if (braceBalance < 0) return idx + 1
            }
        }
        return lines.size.coerceAtLeast(1)
    }

    private fun validateTxtMacro(code: String, issues: MutableList<SyntaxIssue>) {
        val lines = code.split('\n')
        lines.forEachIndexed { idx, raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachIndexed
            val parts = trimmed.split(Regex("\\s+"), limit = 2)
            val cmd = parts[0].uppercase()
            if (cmd == "WAIT" || cmd == "DELAY") {
                val ms = parts.getOrNull(1)?.toLongOrNull()
                if (ms == null || ms < 0) {
                    issues.add(
                        SyntaxIssue(
                            line = idx + 1,
                            severity = IssueSeverity.ERROR,
                            message = "$cmd требует количество миллисекунд",
                            codeSnippet = trimmed
                        )
                    )
                }
            }
        }
    }

    private fun checkBracketAndQuoteBalance(
        lines: List<String>,
        issues: MutableList<SyntaxIssue>,
        commentPrefix: String
    ) {
        val stack = ArrayDeque<Pair<Char, Int>>()
        val matching = mapOf(')' to '(', ']' to '[', '}' to '{')

        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            var inSingle = false
            var inDouble = false
            var escaped = false
            val limit = findCommentOutsideStrings(raw, commentPrefix).let { if (it >= 0) it else raw.length }

            for (i in 0 until limit) {
                val ch = raw[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\') {
                    escaped = true
                    continue
                }
                if (ch == '\'' && !inDouble) {
                    inSingle = !inSingle
                    continue
                }
                if (ch == '"' && !inSingle) {
                    inDouble = !inDouble
                    continue
                }
                if (inSingle || inDouble) continue

                when (ch) {
                    '(', '[', '{' -> stack.addLast(ch to lineNum)
                    ')', ']', '}' -> {
                        val expected = matching[ch]
                        if (stack.isEmpty() || stack.last().first != expected) {
                            issues.add(
                                SyntaxIssue(
                                    line = lineNum,
                                    column = i + 1,
                                    severity = IssueSeverity.ERROR,
                                    message = "Лишняя или непарная закрывающая скобка '$ch'",
                                    codeSnippet = raw.trim()
                                )
                            )
                        } else {
                            stack.removeLast()
                        }
                    }
                }
            }

            if (inSingle || inDouble) {
                issues.add(
                    SyntaxIssue(
                        line = lineNum,
                        severity = IssueSeverity.ERROR,
                        message = "Незакрытая строковая кавычка в строке $lineNum",
                        codeSnippet = raw.trim()
                    )
                )
            }
        }

        while (stack.isNotEmpty()) {
            val (openChar, lineNum) = stack.removeLast()
            issues.add(
                SyntaxIssue(
                    line = lineNum,
                    severity = IssueSeverity.ERROR,
                    message = "Незакрытая скобка '$openChar' (открыта в строке $lineNum)"
                )
            )
        }
    }

    private fun findCommentOutsideStrings(line: String, prefix: String): Int {
        var inSingle = false
        var inDouble = false
        var escaped = false
        for (i in line.indices) {
            val ch = line[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\') {
                escaped = true
                continue
            }
            if (ch == '\'' && !inDouble) inSingle = !inSingle
            else if (ch == '"' && !inSingle) inDouble = !inDouble
            else if (!inSingle && !inDouble && line.startsWith(prefix, i)) return i
        }
        return -1
    }

    private fun scanSecurity(code: String, issues: MutableList<SyntaxIssue>) {
        val lines = code.split('\n')
        lines.forEachIndexed { idx, line ->
            val lineNum = idx + 1
            for ((regex, message) in blockedMaliciousPatterns) {
                if (regex.containsMatchIn(line)) {
                    issues.add(
                        SyntaxIssue(
                            line = lineNum,
                            severity = IssueSeverity.SECURITY_BLOCK,
                            message = message,
                            codeSnippet = line.trim()
                        )
                    )
                }
            }
            for ((regex, message) in warningPatterns) {
                if (regex.containsMatchIn(line)) {
                    issues.add(
                        SyntaxIssue(
                            line = lineNum,
                            severity = IssueSeverity.WARNING,
                            message = message,
                            codeSnippet = line.trim()
                        )
                    )
                }
            }
        }
    }
}
