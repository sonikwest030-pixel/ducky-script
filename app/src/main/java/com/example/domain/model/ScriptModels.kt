package com.example.domain.model

import java.util.UUID

enum class IssueSeverity {
    ERROR,
    WARNING,
    SECURITY_BLOCK
}

data class SyntaxIssue(
    val line: Int,
    val column: Int = 1,
    val severity: IssueSeverity,
    val message: String,
    val codeSnippet: String = ""
)

data class ValidationResult(
    val isValid: Boolean,
    val hasSecurityBlock: Boolean,
    val issues: List<SyntaxIssue>,
    val summary: String
)

data class EditorTab(
    val id: String = UUID.randomUUID().toString(),
    val projectId: Long? = null,
    val fileName: String,
    val language: ScriptLanguage,
    val content: String,
    val savedContent: String = content,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val issues: List<SyntaxIssue> = emptyList(),
    val lastValidatedAt: Long? = null
) {
    val isDirty: Boolean get() = content != savedContent
}

enum class ExecutionStatus {
    IDLE,
    AWAITING_CONFIRMATION,
    RUNNING,
    PAUSED,
    COMPLETED,
    STOPPED,
    ERROR
}

enum class LogLevel {
    INFO,
    COMMAND,
    OUTPUT,
    SUCCESS,
    WARNING,
    ERROR
}

data class ExecutionLogEntry(
    val timestampMs: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val message: String
)

data class ExecutionPlanStep(
    val index: Int,
    val line: Int,
    val command: String,
    val description: String,
    val isHardwareAction: Boolean = false
)

data class ExecutionPlan(
    val scriptName: String,
    val language: ScriptLanguage,
    val targetLabel: String,
    val isHardwareConnected: Boolean,
    val steps: List<ExecutionPlanStep>,
    val estimatedDurationMs: Long,
    val warnings: List<String>,
    val blockedReasons: List<String>
)

data class ExecutionSessionState(
    val status: ExecutionStatus = ExecutionStatus.IDLE,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val currentCommand: String = "",
    val progress: Float = 0f,
    val logs: List<ExecutionLogEntry> = emptyList(),
    val pendingPlan: ExecutionPlan? = null,
    val errorMessage: String? = null
)
