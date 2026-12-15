package com.example.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.domain.model.DuckyCommandLibrary
import com.example.domain.model.ScriptLanguage

object EditorInputProcessor {

    private val closingPairs = mapOf(
        '(' to ')',
        '[' to ']',
        '{' to '}',
        '"' to '"',
        '\'' to '\''
    )

    fun processChange(
        previous: TextFieldValue,
        incoming: TextFieldValue,
        autoIndent: Boolean,
        autoCloseBrackets: Boolean,
        tabSize: Int
    ): TextFieldValue {
        val oldText = previous.text
        val newText = incoming.text

        // Only enhance single-character insertions at cursor
        val delta = newText.length - oldText.length
        val cursor = incoming.selection.start
        if (delta == 1 && incoming.selection.collapsed && cursor > 0) {
            val insertedChar = newText[cursor - 1]

            // Auto-indent on Enter
            if (autoIndent && insertedChar == '\n') {
                val prevLineStart = oldText.lastIndexOf('\n', (cursor - 2).coerceAtLeast(0))
                    .let { if (it == -1) 0 else it + 1 }
                val prevLine = oldText.substring(prevLineStart, (cursor - 1).coerceAtLeast(prevLineStart))
                val leadingSpaces = prevLine.takeWhile { it == ' ' || it == '\t' }
                val trimmedPrev = prevLine.trimEnd()
                val extraIndent = if (trimmedPrev.endsWith(":") || trimmedPrev.endsWith("{")) {
                    " ".repeat(tabSize)
                } else {
                    ""
                }
                val indent = leadingSpaces + extraIndent
                if (indent.isNotEmpty()) {
                    val updated = buildString {
                        append(newText.substring(0, cursor))
                        append(indent)
                        append(newText.substring(cursor))
                    }
                    return TextFieldValue(
                        text = updated,
                        selection = TextRange(cursor + indent.length)
                    )
                }
            }

            // Auto-close brackets and quotes
            if (autoCloseBrackets && insertedChar in closingPairs) {
                val closing = closingPairs[insertedChar]!!
                val nextChar = newText.getOrNull(cursor)
                if (nextChar == null || nextChar.isWhitespace() || nextChar in listOf(')', ']', '}', ',', ';')) {
                    val updated = buildString {
                        append(newText.substring(0, cursor))
                        append(closing)
                        append(newText.substring(cursor))
                    }
                    return TextFieldValue(
                        text = updated,
                        selection = TextRange(cursor)
                    )
                }
            }
        }
        return incoming
    }

    fun getCurrentLineNumber(value: TextFieldValue): Int {
        val pos = value.selection.start.coerceIn(0, value.text.length)
        var line = 1
        for (i in 0 until pos) {
            if (value.text[i] == '\n') line++
        }
        return line
    }

    fun getAutocompleteSuggestions(
        value: TextFieldValue,
        language: ScriptLanguage
    ): List<String> {
        val pos = value.selection.start.coerceIn(0, value.text.length)
        val lineStart = value.text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0))
            .let { if (it == -1) 0 else it + 1 }
        val prefix = value.text.substring(lineStart, pos).trimStart()
        if (prefix.isEmpty() || prefix.contains(' ') && language != ScriptLanguage.DUCKY_SCRIPT) {
            return emptyList()
        }

        val candidates = when (language) {
            ScriptLanguage.DUCKY_SCRIPT -> DuckyCommandLibrary.autocompleteKeywords
            ScriptLanguage.PYTHON -> listOf(
                "def ", "if ", "elif ", "else:", "for i in range(5):", "while ",
                "print()", "time.sleep(0.5)", "import time", "import json",
                "ducky.string(\"\")", "ducky.delay(500)", "ducky.enter()", "return "
            )
            ScriptLanguage.JAVASCRIPT -> listOf(
                "const ", "let ", "function ", "console.log()", "if () {}", "for (let i = 0; i < 5; i++) {}",
                "JSON.stringify()", "JSON.parse()", "delay(500)", "return "
            )
            ScriptLanguage.JSON -> listOf(
                "\"name\": \"\"", "\"delayMs\": 500", "\"commands\": []", "\"enabled\": true"
            )
            ScriptLanguage.AUTOMATION_TXT -> listOf(
                "WAIT 500", "LOG ", "TEXT ", "KEY ENTER", "# Комментарий"
            )
        }

        return candidates.filter { candidate ->
            candidate.startsWith(prefix, ignoreCase = true) && !candidate.equals(prefix, ignoreCase = true)
        }.take(6)
    }

    fun applyAutocomplete(
        value: TextFieldValue,
        suggestion: String
    ): TextFieldValue {
        val pos = value.selection.start.coerceIn(0, value.text.length)
        val lineStart = value.text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0))
            .let { if (it == -1) 0 else it + 1 }
        val leadingSpaces = value.text.substring(lineStart, pos).takeWhile { it.isWhitespace() }
        val replaceFrom = lineStart + leadingSpaces.length
        val updated = value.text.substring(0, replaceFrom) + suggestion + value.text.substring(pos)
        val newCursor = replaceFrom + suggestion.length
        return TextFieldValue(
            text = updated,
            selection = TextRange(newCursor)
        )
    }

    fun findMatches(text: String, query: String, ignoreCase: Boolean = true): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val matches = mutableListOf<IntRange>()
        var idx = text.indexOf(query, ignoreCase = ignoreCase)
        while (idx >= 0) {
            matches.add(idx until (idx + query.length))
            idx = text.indexOf(query, startIndex = idx + query.length.coerceAtLeast(1), ignoreCase = ignoreCase)
        }
        return matches
    }

    fun replaceAll(text: String, query: String, replacement: String, ignoreCase: Boolean = true): String {
        if (query.isEmpty()) return text
        return text.replace(query, replacement, ignoreCase = ignoreCase)
    }
}
