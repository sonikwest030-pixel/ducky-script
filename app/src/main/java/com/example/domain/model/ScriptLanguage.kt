package com.example.domain.model

enum class ScriptLanguage(
    val displayName: String,
    val shortBadge: String,
    val extension: String,
    val defaultFileName: String
) {
    DUCKY_SCRIPT(
        displayName = "DuckyScript",
        shortBadge = "DUCKY",
        extension = "ducky",
        defaultFileName = "script.ducky"
    ),
    PYTHON(
        displayName = "Python",
        shortBadge = "PY",
        extension = "py",
        defaultFileName = "script.py"
    ),
    JAVASCRIPT(
        displayName = "JavaScript",
        shortBadge = "JS",
        extension = "js",
        defaultFileName = "script.js"
    ),
    JSON(
        displayName = "JSON",
        shortBadge = "JSON",
        extension = "json",
        defaultFileName = "config.json"
    ),
    AUTOMATION_TXT(
        displayName = "Сценарий TXT",
        shortBadge = "TXT",
        extension = "txt",
        defaultFileName = "macro.txt"
    );

    companion object {
        fun fromFileName(fileName: String): ScriptLanguage {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "ducky", "ds" -> DUCKY_SCRIPT
                "py" -> PYTHON
                "js" -> JAVASCRIPT
                "json" -> JSON
                else -> AUTOMATION_TXT
            }
        }

        fun fromKey(key: String): ScriptLanguage =
            entries.firstOrNull { it.name == key } ?: DUCKY_SCRIPT
    }
}
