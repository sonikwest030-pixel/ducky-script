package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "ducky_studio_settings")

enum class AiProviderMode {
    FIREBASE_AI_LOGIC,
    CUSTOM_GEMINI_KEY
}

data class StudioSettings(
    val aiProviderMode: AiProviderMode = AiProviderMode.FIREBASE_AI_LOGIC,
    val customGeminiApiKey: String = "",
    val customGeminiModel: String = "gemini-3.5-flash-lite",
    val editorFontSizeSp: Int = 14,
    val tabSize: Int = 4,
    val autoIndent: Boolean = true,
    val autoCloseBrackets: Boolean = true,
    val requireRunConfirmation: Boolean = true,
    val strictSecurityScanner: Boolean = true,
    val storeAuthorNick: String = ""
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val AI_PROVIDER_MODE = stringPreferencesKey("ai_provider_mode")
        val CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")
        val CUSTOM_GEMINI_MODEL = stringPreferencesKey("custom_gemini_model")
        val EDITOR_FONT_SIZE = intPreferencesKey("editor_font_size")
        val TAB_SIZE = intPreferencesKey("tab_size")
        val AUTO_INDENT = booleanPreferencesKey("auto_indent")
        val AUTO_CLOSE_BRACKETS = booleanPreferencesKey("auto_close_brackets")
        val REQUIRE_RUN_CONFIRMATION = booleanPreferencesKey("require_run_confirmation")
        val STRICT_SECURITY_SCANNER = booleanPreferencesKey("strict_security_scanner")
        val STORE_AUTHOR_NICK = stringPreferencesKey("store_author_nick")
    }

    val settingsFlow: Flow<StudioSettings> = context.settingsDataStore.data.map { prefs ->
        val mode = prefs[Keys.AI_PROVIDER_MODE]?.let { raw ->
            AiProviderMode.entries.firstOrNull { it.name == raw }
        } ?: AiProviderMode.FIREBASE_AI_LOGIC

        val rawModel = prefs[Keys.CUSTOM_GEMINI_MODEL]?.trim().orEmpty()
        val safeModel = if (
            rawModel.isBlank() ||
            rawModel.startsWith("gemini-1.") ||
            rawModel.startsWith("gemini-2.") ||
            rawModel == "gemini-pro"
        ) {
            "gemini-3.5-flash-lite"
        } else {
            rawModel
        }

        StudioSettings(
            aiProviderMode = mode,
            customGeminiApiKey = prefs[Keys.CUSTOM_GEMINI_API_KEY] ?: "",
            customGeminiModel = safeModel,
            editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE] ?: 14).coerceIn(11, 22),
            tabSize = (prefs[Keys.TAB_SIZE] ?: 4).coerceIn(2, 8),
            autoIndent = prefs[Keys.AUTO_INDENT] ?: true,
            autoCloseBrackets = prefs[Keys.AUTO_CLOSE_BRACKETS] ?: true,
            requireRunConfirmation = prefs[Keys.REQUIRE_RUN_CONFIRMATION] ?: true,
            strictSecurityScanner = prefs[Keys.STRICT_SECURITY_SCANNER] ?: true,
            storeAuthorNick = prefs[Keys.STORE_AUTHOR_NICK] ?: ""
        )
    }

    suspend fun updateAiProviderMode(mode: AiProviderMode) {
        context.settingsDataStore.edit { it[Keys.AI_PROVIDER_MODE] = mode.name }
    }

    suspend fun updateCustomGeminiApiKey(apiKey: String) {
        context.settingsDataStore.edit { it[Keys.CUSTOM_GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun updateCustomGeminiModel(model: String) {
        context.settingsDataStore.edit { it[Keys.CUSTOM_GEMINI_MODEL] = model.trim() }
    }

    suspend fun updateEditorFontSize(sizeSp: Int) {
        context.settingsDataStore.edit { it[Keys.EDITOR_FONT_SIZE] = sizeSp.coerceIn(11, 22) }
    }

    suspend fun updateTabSize(tabSize: Int) {
        context.settingsDataStore.edit { it[Keys.TAB_SIZE] = tabSize.coerceIn(2, 8) }
    }

    suspend fun updateAutoIndent(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_INDENT] = enabled }
    }

    suspend fun updateAutoCloseBrackets(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CLOSE_BRACKETS] = enabled }
    }

    suspend fun updateRequireRunConfirmation(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REQUIRE_RUN_CONFIRMATION] = enabled }
    }

    suspend fun updateStrictSecurityScanner(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.STRICT_SECURITY_SCANNER] = enabled }
    }

    suspend fun updateStoreAuthorNick(nick: String) {
        context.settingsDataStore.edit { it[Keys.STORE_AUTHOR_NICK] = nick.trim().take(40) }
    }
}
