package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StoreCategory(val label: String, val emojiTag: String) {
    FUNNY("Смешные", "Юмор"),
    SCARY("Страшные", "Хоррор"),
    PRANK("Пранки", "Розыгрыш"),
    CHAOS("Безумные", "Хаос"),
    UTILITY("Полезные", "Утилита");

    companion object {
        fun fromKey(raw: String): StoreCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FUNNY
    }
}

@Keep
@IgnoreExtraProperties
data class StoreScriptDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = StoreCategory.FUNNY.name,
    val languageKey: String = ScriptLanguage.DUCKY_SCRIPT.name,
    val code: String = "",
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val downloadsCount: Long = 0L,
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StoreScriptItem(
    val id: String,
    val userId: String,
    val authorName: String,
    val title: String,
    val description: String,
    val category: StoreCategory,
    val language: ScriptLanguage,
    val code: String,
    val likesCount: Long,
    val downloadsCount: Long,
    val tags: List<String>,
    val builtInCurated: Boolean,
    val likedByCurrentUser: Boolean = false,
    val ownedByCurrentUser: Boolean = false,
    val createdAtMillis: Long = 0L
)
