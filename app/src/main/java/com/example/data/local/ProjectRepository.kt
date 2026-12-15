package com.example.data.local

import com.example.domain.model.ScriptLanguage
import kotlinx.coroutines.flow.Flow

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val runHistoryDao: RunHistoryDao
) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()
    val allRuns: Flow<List<RunHistoryEntity>> = runHistoryDao.observeAllRuns()

    suspend fun getProjectById(id: Long): ProjectEntity? = projectDao.getById(id)

    suspend fun findProjectByName(name: String): ProjectEntity? = projectDao.getByName(name)

    suspend fun saveProject(
        existingId: Long?,
        name: String,
        language: ScriptLanguage,
        content: String
    ): Long {
        val now = System.currentTimeMillis()
        if (existingId != null) {
            val existing = projectDao.getById(existingId)
            if (existing != null) {
                projectDao.update(
                    existing.copy(
                        name = name,
                        languageKey = language.name,
                        content = content,
                        updatedAt = now
                    )
                )
                return existingId
            }
        }
        return projectDao.insert(
            ProjectEntity(
                name = name,
                languageKey = language.name,
                content = content,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun renameProject(id: Long, newName: String) {
        val existing = projectDao.getById(id) ?: return
        projectDao.update(
            existing.copy(
                name = newName,
                languageKey = ScriptLanguage.fromFileName(newName).name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteProject(id: Long) {
        projectDao.deleteById(id)
    }

    suspend fun recordRun(entry: RunHistoryEntity): Long = runHistoryDao.insert(entry)

    suspend fun deleteRun(id: Long) = runHistoryDao.deleteById(id)

    suspend fun clearRunHistory() = runHistoryDao.clearAll()
}
