package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.FirestoreStoreRepository
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreScriptDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface StoreCloudUiState<out T> {
    data object Loading : StoreCloudUiState<Nothing>
    data class Success<T>(val data: T) : StoreCloudUiState<T>
    data class Error(val message: String) : StoreCloudUiState<Nothing>
}

class StoreCloudViewModel(
    private val repository: FirestoreStoreRepository,
    val currentUserId: String
) : ViewModel() {

    val publicScriptsState: StateFlow<StoreCloudUiState<List<StoreScriptDoc>>> =
        repository.observePublicScripts()
            .map<List<StoreScriptDoc>, StoreCloudUiState<List<StoreScriptDoc>>> {
                StoreCloudUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing community scripts", rootError)
                emit(
                    StoreCloudUiState.Error(
                        rootError.localizedMessage ?: "Не удалось загрузить облачный каталог"
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = StoreCloudUiState.Loading
            )

    val userLikesState: StateFlow<Set<String>> =
        repository.observeUserLikes(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing user likes", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptySet()
            )

    suspend fun publishScript(
        title: String,
        description: String,
        category: StoreCategory,
        language: ScriptLanguage,
        code: String,
        authorName: String,
        tags: List<String>
    ): Result<String> = repository.publishScript(
        title = title,
        description = description,
        category = category,
        language = language,
        code = code,
        authorName = authorName,
        tags = tags
    )

    suspend fun toggleLike(scriptId: String, currentlyLiked: Boolean): Result<Unit> =
        repository.toggleLike(scriptId, currentlyLiked)

    suspend fun incrementDownloads(scriptId: String): Result<Unit> =
        repository.incrementDownloads(scriptId)

    suspend fun deleteScript(scriptId: String): Result<Unit> =
        repository.deleteScript(scriptId)

    private companion object {
        const val TAG = "StoreCloudVM"
    }
}
