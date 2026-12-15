package com.example.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.example.domain.model.IssueSeverity
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.SyntaxIssue
import com.example.ui.theme.SyntaxColors

class CodeVisualTransformation(
    private val language: ScriptLanguage,
    private val issues: List<SyntaxIssue>
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = SyntaxHighlighter.highlight(text.text, language, issues),
            offsetMapping = OffsetMapping.Identity
        )
    }
}

object SyntaxHighlighter {

    private val pythonKeywords = setOf(
        "False", "None", "True", "and", "as", "assert", "async", "await",
        "break", "class", "continue", "def", "del", "elif", "else", "except",
        "finally", "for", "from", "global", "if", "import", "in", "is",
        "lambda", "nonlocal", "not", "or", "pass", "raise", "return", "try",
        "while", "with", "yield"
    )

    private val pythonCommands = setOf(
        "print", "len", "range", "int", "float", "str", "bool", "list", "dict",
        "set", "tuple", "abs", "min", "max", "sum", "round", "enumerate",
        "zip", "sorted", "type", "isinstance", "sleep", "time", "json", "math",
        "ducky", "string", "delay", "enter", "dumps", "loads"
    )

    private val jsKeywords = setOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue",
        "default", "delete", "do", "else", "export", "extends", "false", "finally",
        "for", "function", "if", "import", "in", "instanceof", "let", "new",
        "null", "return", "switch", "this", "throw", "true", "try", "typeof",
        "undefined", "var", "void", "while"
    )

    private val jsCommands = setOf(
        "console", "log", "warn", "error", "setTimeout", "delay", "JSON",
        "parse", "stringify", "Math", "Array", "Object", "String", "Number",
        "Boolean", "Date", "Promise", "ducky"
    )

    private val duckyKeywords = setOf(
        "REM", "REM_BLOCK", "END_REM", "DEFINE", "VAR", "IF", "ELSE", "END_IF",
        "WHILE", "END_WHILE", "FUNCTION", "END_FUNCTION", "RETURN", "REPEAT"
    )

    private val duckyCommands = setOf(
        "DELAY", "DEFAULT_DELAY", "DEFAULTDELAY", "STRING", "STRINGLN",
        "ENTER", "RETURN", "TAB", "SPACE", "UP", "DOWN", "LEFT", "RIGHT",
        "UPARROW", "DOWNARROW", "LEFTARROW", "RIGHTARROW", "GUI", "WINDOWS",
        "CTRL", "CONTROL", "ALT", "SHIFT", "CAPSLOCK", "ESC", "ESCAPE",
        "BACKSPACE", "DELETE", "HOME", "END", "PAGEUP", "PAGEDOWN", "LED",
        "HOLD", "RELEASE"
    )

    private val txtCommands = setOf(
        "WAIT", "DELAY", "LOG", "PRINT", "ECHO", "KEY", "TEXT", "STRING", "ENTER"
    )

    fun highlight(
        code: String,
        language: ScriptLanguage,
        issues: List<SyntaxIssue> = emptyList()
    ): AnnotatedString {
        return buildAnnotatedString {
            append(code)
            if (code.isEmpty()) return@buildAnnotatedString

            when (language) {
                ScriptLanguage.DUCKY_SCRIPT -> highlightDuckyScript(code)
                ScriptLanguage.PYTHON -> highlightCLike(
                    code = code,
                    keywords = pythonKeywords,
                    commands = pythonCommands,
                    lineCommentPrefix = "#",
                    supportsSlashBlockComment = false
                )
                ScriptLanguage.JAVASCRIPT -> highlightCLike(
                    code = code,
                    keywords = jsKeywords,
                    commands = jsCommands,
                    lineCommentPrefix = "//",
                    supportsSlashBlockComment = true
                )
                ScriptLanguage.JSON -> highlightJson(code)
                ScriptLanguage.AUTOMATION_TXT -> highlightTxtMacro(code)
            }

            // Apply red error/warning underline spans on flagged lines
            if (issues.isNotEmpty()) {
                val lines = code.split('\n')
                var offset = 0
                for (lineIndex in lines.indices) {
                    val lineLen = lines[lineIndex].length
                    val lineNumber = lineIndex + 1
                    val lineIssue = issues.firstOrNull { it.line == lineNumber }
                    if (lineIssue != null && lineLen > 0) {
                        val color = when (lineIssue.severity) {
                            IssueSeverity.ERROR, IssueSeverity.SECURITY_BLOCK -> SyntaxColors.ErrorRed
                            IssueSeverity.WARNING -> com.example.ui.theme.NeonAmber
                        }
                        addStyle(
                            style = SpanStyle(
                                color = if (lineIssue.severity == IssueSeverity.WARNING) {
                                    com.example.ui.theme.NeonAmber
                                } else {
                                    SyntaxColors.ErrorRed
                                },
                                textDecoration = TextDecoration.Underline,
                                background = color.copy(alpha = 0.14f)
                            ),
                            start = offset,
                            end = offset + lineLen
                        )
                    }
                    offset += lineLen + 1
                }
            }
        }
    }

    private fun AnnotatedString.Builder.highlightDuckyScript(code: String) {
        var lineStart = 0
        while (lineStart <= code.length) {
            val lineEnd = code.indexOf('\n', lineStart).let { if (it == -1) code.length else it }
            val line = code.substring(lineStart, lineEnd)
            val trimmedStart = line.indexOfFirst { !it.isWhitespace() }
            if (trimmedStart != -1) {
                val absTokenStart = lineStart + trimmedStart
                val rest = line.substring(trimmedStart)
                val firstSpace = rest.indexOfFirst { it.isWhitespace() }
                val firstWord = if (firstSpace == -1) rest else rest.substring(0, firstSpace)
                val upper = firstWord.uppercase()

                when {
                    upper == "REM" || upper == "REM_BLOCK" || upper == "END_REM" -> {
                        addStyle(
                            SpanStyle(color = SyntaxColors.CommentGray, fontStyle = FontStyle.Italic),
                            absTokenStart,
                            lineEnd
                        )
                    }

                    upper == "STRING" || upper == "STRINGLN" -> {
                        addStyle(
                            SpanStyle(color = SyntaxColors.CommandBlue, fontWeight = FontWeight.Bold),
                            absTokenStart,
                            absTokenStart + firstWord.length
                        )
                        val payloadStart = absTokenStart + firstWord.length
                        if (payloadStart < lineEnd) {
                            addStyle(
                                SpanStyle(color = SyntaxColors.StringGreen),
                                payloadStart,
                                lineEnd
                            )
                        }
                    }

                    upper in duckyKeywords -> {
                        addStyle(
                            SpanStyle(color = SyntaxColors.KeywordPurple, fontWeight = FontWeight.Bold),
                            absTokenStart,
                            absTokenStart + firstWord.length
                        )
                        highlightDuckyArgs(code, absTokenStart + firstWord.length, lineEnd)
                    }

                    upper in duckyCommands -> {
                        addStyle(
                            SpanStyle(color = SyntaxColors.CommandBlue, fontWeight = FontWeight.SemiBold),
                            absTokenStart,
                            absTokenStart + firstWord.length
                        )
                        highlightDuckyArgs(code, absTokenStart + firstWord.length, lineEnd)
                    }

                    else -> {
                        highlightDuckyArgs(code, absTokenStart, lineEnd)
                    }
                }
            }
            if (lineEnd == code.length) break
            lineStart = lineEnd + 1
        }
    }

    private fun AnnotatedString.Builder.highlightDuckyArgs(
        code: String,
        start: Int,
        end: Int
    ) {
        var i = start
        while (i < end) {
            val ch = code[i]
            when {
                ch == '$' -> {
                    val vStart = i
                    i++
                    while (i < end && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    addStyle(SpanStyle(color = SyntaxColors.VariableCyan), vStart, i)
                }
                ch.isDigit() -> {
                    val nStart = i
                    while (i < end && code[i].isDigit()) i++
                    addStyle(SpanStyle(color = SyntaxColors.NumberOrange), nStart, i)
                }
                ch.isLetter() -> {
                    val wStart = i
                    while (i < end && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    val word = code.substring(wStart, i).uppercase()
                    if (word in duckyCommands) {
                        addStyle(SpanStyle(color = SyntaxColors.CommandBlue), wStart, i)
                    } else if (word in duckyKeywords) {
                        addStyle(SpanStyle(color = SyntaxColors.KeywordPurple), wStart, i)
                    }
                }
                else -> i++
            }
        }
    }

    private fun AnnotatedString.Builder.highlightCLike(
        code: String,
        keywords: Set<String>,
        commands: Set<String>,
        lineCommentPrefix: String,
        supportsSlashBlockComment: Boolean
    ) {
        var i = 0
        val len = code.length
        while (i < len) {
            val ch = code[i]

            // Line comment
            if (code.startsWith(lineCommentPrefix, i)) {
                val end = code.indexOf('\n', i).let { if (it == -1) len else it }
                addStyle(
                    SpanStyle(color = SyntaxColors.CommentGray, fontStyle = FontStyle.Italic),
                    i,
                    end
                )
                i = end
                continue
            }

            // Block comment /* ... */
            if (supportsSlashBlockComment && code.startsWith("/*", i)) {
                val close = code.indexOf("*/", i + 2)
                val end = if (close == -1) len else close + 2
                addStyle(
                    SpanStyle(color = SyntaxColors.CommentGray, fontStyle = FontStyle.Italic),
                    i,
                    end
                )
                i = end
                continue
            }

            // String literals ('...', "...", `...`)
            if (ch == '"' || ch == '\'' || (supportsSlashBlockComment && ch == '`')) {
                val quote = ch
                val sStart = i
                i++
                while (i < len) {
                    if (code[i] == '\\' && i + 1 < len) {
                        i += 2
                    } else if (code[i] == quote) {
                        i++
                        break
                    } else if (code[i] == '\n' && quote != '`') {
                        break
                    } else {
                        i++
                    }
                }
                addStyle(SpanStyle(color = SyntaxColors.StringGreen), sStart, i)
                continue
            }

            // Numbers
            if (ch.isDigit()) {
                val nStart = i
                while (i < len && (code[i].isDigit() || code[i] == '.' || code[i] == 'x' || code[i] == 'X' ||
                        (code[i] in 'a'..'f') || (code[i] in 'A'..'F'))
                ) {
                    i++
                }
                addStyle(SpanStyle(color = SyntaxColors.NumberOrange), nStart, i)
                continue
            }

            // Identifiers, keywords, commands, variables
            if (ch.isLetter() || ch == '_' || ch == '$') {
                val wStart = i
                i++
                while (i < len && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                val word = code.substring(wStart, i)
                val isBeforeCall = i < len && code[i] == '('
                val isAssignment = run {
                    var j = i
                    while (j < len && code[j] == ' ') j++
                    j < len && code[j] == '=' && (j + 1 >= len || code[j + 1] != '=')
                }
                when {
                    word in keywords -> addStyle(
                        SpanStyle(color = SyntaxColors.KeywordPurple, fontWeight = FontWeight.Bold),
                        wStart,
                        i
                    )
                    word in commands || isBeforeCall -> addStyle(
                        SpanStyle(color = SyntaxColors.CommandBlue),
                        wStart,
                        i
                    )
                    isAssignment || word.startsWith("$") -> addStyle(
                        SpanStyle(color = SyntaxColors.VariableCyan),
                        wStart,
                        i
                    )
                    else -> addStyle(
                        SpanStyle(color = SyntaxColors.VariableCyan.copy(alpha = 0.85f)),
                        wStart,
                        i
                    )
                }
                continue
            }

            i++
        }
    }

    private fun AnnotatedString.Builder.highlightJson(code: String) {
        var i = 0
        val len = code.length
        while (i < len) {
            val ch = code[i]
            when {
                ch == '"' -> {
                    val sStart = i
                    i++
                    while (i < len) {
                        if (code[i] == '\\' && i + 1 < len) {
                            i += 2
                        } else if (code[i] == '"') {
                            i++
                            break
                        } else {
                            i++
                        }
                    }
                    var j = i
                    while (j < len && code[j].isWhitespace()) j++
                    val isKey = j < len && code[j] == ':'
                    addStyle(
                        SpanStyle(
                            color = if (isKey) SyntaxColors.VariableCyan else SyntaxColors.StringGreen,
                            fontWeight = if (isKey) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        sStart,
                        i
                    )
                }

                ch.isDigit() || (ch == '-' && i + 1 < len && code[i + 1].isDigit()) -> {
                    val nStart = i
                    i++
                    while (i < len && (code[i].isDigit() || code[i] == '.' || code[i] == 'e' || code[i] == 'E' || code[i] == '+' || code[i] == '-')) {
                        i++
                    }
                    addStyle(SpanStyle(color = SyntaxColors.NumberOrange), nStart, i)
                }

                code.startsWith("true", i) || code.startsWith("false", i) -> {
                    val end = if (code.startsWith("true", i)) i + 4 else i + 5
                    addStyle(SpanStyle(color = SyntaxColors.KeywordPurple, fontWeight = FontWeight.Bold), i, end)
                    i = end
                }

                code.startsWith("null", i) -> {
                    addStyle(SpanStyle(color = SyntaxColors.KeywordPurple, fontWeight = FontWeight.Bold), i, i + 4)
                    i += 4
                }

                ch in setOf('{', '}', '[', ']', ':', ',') -> {
                    addStyle(SpanStyle(color = SyntaxColors.CommandBlue), i, i + 1)
                    i++
                }

                else -> i++
            }
        }
    }

    private fun AnnotatedString.Builder.highlightTxtMacro(code: String) {
        var lineStart = 0
        while (lineStart <= code.length) {
            val lineEnd = code.indexOf('\n', lineStart).let { if (it == -1) code.length else it }
            val line = code.substring(lineStart, lineEnd)
            val trimmedStart = line.indexOfFirst { !it.isWhitespace() }
            if (trimmedStart != -1) {
                val absStart = lineStart + trimmedStart
                if (line[trimmedStart] == '#') {
                    addStyle(
                        SpanStyle(color = SyntaxColors.CommentGray, fontStyle = FontStyle.Italic),
                        absStart,
                        lineEnd
                    )
                } else {
                    val spaceIdx = line.indexOf(' ', trimmedStart).let { if (it == -1) line.length else it }
                    val cmd = line.substring(trimmedStart, spaceIdx).uppercase()
                    if (cmd in txtCommands) {
                        addStyle(
                            SpanStyle(color = SyntaxColors.CommandBlue, fontWeight = FontWeight.Bold),
                            absStart,
                            lineStart + spaceIdx
                        )
                        if (lineStart + spaceIdx < lineEnd) {
                            addStyle(
                                SpanStyle(color = SyntaxColors.StringGreen),
                                lineStart + spaceIdx,
                                lineEnd
                            )
                        }
                    }
                }
            }
            if (lineEnd == code.length) break
            lineStart = lineEnd + 1
        }
    }
}
