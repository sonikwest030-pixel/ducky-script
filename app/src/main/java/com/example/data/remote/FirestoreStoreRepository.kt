package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreScriptDoc
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreStoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Войдите через Google, чтобы работать с облачным магазином.")
    }

    fun observePublicScripts(): Flow<List<StoreScriptDoc>> = flow {
        val uid = requireUserId()
        val path = "store_scripts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StoreScriptDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserLikes(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/store_likes"
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptySet())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("store_likes")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun publishScript(
        title: String,
        description: String,
        category: StoreCategory,
        language: ScriptLanguage,
        code: String,
        authorName: String,
        tags: List<String>
    ): Result<String> {
        var docPath = "store_scripts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanCode = code.trimEnd()
            val cleanAuthor = authorName.trim().ifBlank { "Автор Ducky" }.take(60)
            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.take(5)

            require(cleanTitle.length in 3..80) { "Название должно быть от 3 до 80 символов." }
            require(cleanDesc.length in 3..350) { "Описание должно быть от 3 до 350 символов." }
            require(cleanCode.length in 1..16000) { "Код не может быть пустым или длиннее 16 000 символов." }

            val docRef = db.collection("store_scripts").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "authorName" to cleanAuthor,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to category.name,
                "languageKey" to language.name,
                "code" to cleanCode,
                "visibility" to "PUBLIC",
                "likesCount" to 0L,
                "downloadsCount" to 0L,
                "tags" to cleanTags,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(
        scriptId: String,
        currentlyLiked: Boolean
    ): Result<Unit> {
        val path = "store_scripts/$scriptId"
        return try {
            val uid = requireUserId()
            require(scriptId.isNotBlank()) { "Некорректный ID скрипта" }

            val scriptRef = db.collection("store_scripts").document(scriptId)
            val likeRef = db.collection("users").document(uid)
                .collection("store_likes").document(scriptId)

            if (currentlyLiked) {
                scriptRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                likeRef.delete().await()
            } else {
                scriptRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                likeRef.set(
                    mapOf(
                        "scriptId" to scriptId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementDownloads(scriptId: String): Result<Unit> {
        val path = "store_scripts/$scriptId"
        return try {
            requireUserId()
            require(scriptId.isNotBlank())
            db.collection("store_scripts").document(scriptId)
                .update(
                    mapOf(
                        "downloadsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteScript(scriptId: String): Result<Unit> {
        val path = "store_scripts/$scriptId"
        return try {
            requireUserId()
            require(scriptId.isNotBlank())
            db.collection("store_scripts").document(scriptId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
