package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val languageKey: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scriptName: String,
    val languageKey: String,
    val targetDevice: String,
    val status: String,
    val completedSteps: Int,
    val totalSteps: Int,
    val durationMs: Long,
    val summary: String,
    val logsText: String,
    val timestamp: Long = System.currentTimeMillis()
)
