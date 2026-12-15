package com.example.ai

import android.util.Log
import com.example.data.local.AiProviderMode
import com.example.data.local.StudioSettings
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.ValidationResult
import com.example.editor.CodeValidator
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

private const val TAG = "AiAssistantService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests",
    "deadline exceeded", "timed out", "timeout", "temporarily"
)

enum class AiQuickAction(val title: String, val description: String) {
    GENERATE_DUCKY("Создать DuckyScript", "Сгенерировать безопасный DuckyScript по описанию"),
    GENERATE_PYTHON("Создать Python", "Написать Python-скрипт для песочницы"),
    DEBUG_RUNTIME("Отладить код и ошибки", "Найти причину сбоя и исправить сценарий"),
    EXPLAIN("Объяснить команды", "Подробно разобрать текущую программу"),
    FIX_ERRORS("Исправить ошибки", "Найти и исправить ошибки в коде"),
    TRANSLATE("Перевести формат", "Конвертировать скрипт в другой язык"),
    ADD_COMMENTS("Добавить комментарии", "Прокомментировать каждую важную строку"),
    OPTIMIZE("Оптимизировать код", "Улучшить структуру и надёжность"),
    ANALYZE_SAFETY("Анализ действий", "Объяснить, что сделает скрипт и какие есть риски")
}

data class AiExtractedCode(
    val code: String,
    val language: ScriptLanguage,
    val validation: ValidationResult
)

sealed interface AiStreamEvent {
    data object Loading : AiStreamEvent
    data class Chunk(val accumulatedText: String) : AiStreamEvent
    data class Completed(val fullText: String, val extractedCode: AiExtractedCode?) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

class AiAssistantService {

    private val systemPromptText = """
        Ты — встроенный ИИ-помощник среды DuckyScript Studio на базе Firebase AI. Отвечай строго на русском языке (команды и код пиши на соответствующих языках).
        Твоя основная задача — помогать пользователю генерировать, объяснять и отлаживать сценарии DuckyScript (.ducky) и Python (.py) для изолированной песочницы, а также JavaScript (.js), JSON (.json) и TXT (.txt).

        Правила безопасности (ОБЯЗАТЕЛЬНО):
        - Генерируй и отлаживай только безопасные, учебные, диагностические и легальные скрипты автоматизации для собственных устройств пользователя.
        - КАТЕГОРИЧЕСКИ ЗАПРЕЩЕНО создавать код или инструкции для атак на Wi-Fi (deauth, beacon flood, спам SSID, перехват handshake), взлома, обхода блокировок, скрытого сбора паролей, вредоносных payload, удаления данных или атак на сети.
        - Если пользователь просит Wi-Fi атаку, Wi-Fi спам или вредоносный сценарий — строго откажи и предложи изучить легальные практики защиты беспроводных сетей или безопасную автоматизацию.

        Формат ответа при генерации или отладке кода:
        1) Кратко укажи выбранный язык (DuckyScript / Python) и цель скрипта.
        2) Приведи готовый исправленный код с понятными комментариями в одном блоке ```ducky / ```python / ```javascript / ```json.
        3) При отладке чётко перечисли найденные ошибки и как они исправлены.
        4) Объясни, что делает каждая важная часть кода и какие есть ограничения Android/песочницы или USB/Bluetooth HID.
        5) Не выдумывай несуществующие команды DuckyScript и НЕ пиши, что синтаксическая проверка уже выполнена — локальную проверку выполнит приложение.
    """.trimIndent()

    private fun createFirebaseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPromptText) }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH thinking level and rejects MINIMAL with HTTP 400.
        createFirebaseModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createFirebaseModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    fun askAssistant(
        prompt: String,
        historyTurns: List<Pair<Boolean, String>> = emptyList(),
        settings: StudioSettings,
        strictSecurity: Boolean
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Loading)
        try {
            val sanitizedTurns = sanitizeChatHistory(historyTurns, maxTurns = 12)
            val chatHistory: List<Content> = sanitizedTurns.map { (isUser, msg) ->
                content(if (isUser) "user" else "model") { text(msg) }
            }

            val fullText = if (
                settings.aiProviderMode == AiProviderMode.CUSTOM_GEMINI_KEY &&
                settings.customGeminiApiKey.isNotBlank()
            ) {
                val chosenModel = settings.customGeminiModel
                    .trim()
                    .takeIf {
                        it.isNotBlank() &&
                            !it.startsWith("gemini-1.") &&
                            !it.startsWith("gemini-2.") &&
                            it != "gemini-pro"
                    } ?: "gemini-3.5-flash-lite"

                callCustomGeminiRestApi(
                    prompt = prompt,
                    historyTurns = sanitizedTurns,
                    apiKey = settings.customGeminiApiKey,
                    model = chosenModel
                )
            } else if (
                settings.aiProviderMode == AiProviderMode.CUSTOM_GEMINI_KEY &&
                settings.customGeminiApiKey.isBlank()
            ) {
                throw IllegalStateException(
                    "Выбран режим «Свой API-ключ Gemini», но ключ не указан в Настройках. Введите ключ или переключитесь на встроенный режим Firebase AI Logic."
                )
            } else {
                streamWithFallback { model ->
                    val sb = StringBuilder()
                    val stream = if (chatHistory.isNotEmpty()) {
                        model.startChat(history = chatHistory).sendMessageStream(prompt)
                    } else {
                        model.generateContentStream(prompt)
                    }
                    stream.collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            emit(AiStreamEvent.Chunk(sb.toString()))
                        }
                    }
                    sb.toString()
                }
            }

            if (fullText.isBlank()) {
                emit(
                    AiStreamEvent.Error(
                        "Модель не вернула текст (возможно, сработало ограничение безопасности или пустой ответ). Попробуйте переформулировать запрос."
                    )
                )
            } else {
                val extracted = extractAndValidateCode(fullText, strictSecurity)
                emit(AiStreamEvent.Completed(fullText, extracted))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out", e)
            emit(
                AiStreamEvent.Error(
                    "Превышено время ожидания ответа ИИ. Проверьте подключение к интернету и нажмите «Повторить»."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI request failed", e)
            emit(AiStreamEvent.Error(formatFriendlyAiError(e)))
        }
    }

    private suspend fun <T> streamWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is SocketTimeoutException) {
            return true
        }
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg || "attestation" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
            return false
        }
        if (e is ServerException || e is FirebaseAIException || e is IOException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun formatFriendlyAiError(e: Exception): String {
        val raw = e.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "attestation" in lower || Regex("\\b403\\b").containsMatchIn(lower) ->
                "Ошибка авторизации Firebase App Check (403). Убедитесь, что используется debug-сборка с App Check токеном или переключитесь на свой API-ключ Gemini в Настройках.\nДетали: $raw"

            Regex("\\b400\\b").containsMatchIn(lower) ->
                "Некорректный запрос к модели Gemini (400). Очистите чат или проверьте настройки модели.\nДетали: $raw"

            e is QuotaExceededException || Regex("\\b429\\b").containsMatchIn(lower) || "quota" in lower ->
                "Достигнут лимит запросов к Gemini (429). Подождите несколько секунд и нажмите «Повторить»."

            e is UnknownHostException || e is ConnectException || "unable to resolve host" in lower ->
                "Нет подключения к сети или сервер Gemini недоступен. Проверьте интернет и повторите запрос."

            e is SocketTimeoutException || e is RequestTimeoutException ->
                "Сервер ИИ не успел ответить вовремя. Попробуйте повторить или упростить запрос."

            raw.isNotBlank() -> raw
            else -> "Не удалось получить ответ от ИИ. Попробуйте ещё раз."
        }
    }

    private suspend fun callCustomGeminiRestApi(
        prompt: String,
        historyTurns: List<Pair<Boolean, String>>,
        apiKey: String,
        model: String
    ): String = withContext(Dispatchers.IO) {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/${model.trim()}:generateContent"
        val contentsArray = JSONArray().apply {
            for ((isUser, text) in historyTurns) {
                put(
                    JSONObject().apply {
                        put("role", if (isUser) "user" else "model")
                        put("parts", JSONArray().put(JSONObject().put("text", text)))
                    }
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }
            )
        }

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPromptText)))
            })
            put("contents", contentsArray)
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiErr = runCatching {
                    JSONObject(bodyText).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(
                    apiErr?.takeIf { it.isNotBlank() }
                        ?: "Ошибка Gemini API (HTTP ${response.code})"
                )
            }
            val json = JSONObject(bodyText)
            val candidates = json.optJSONArray("candidates")
            val first = candidates?.optJSONObject(0)
            val parts = first?.optJSONObject("content")?.optJSONArray("parts")
            buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }
            }
        }
    }

    companion object {
        private val CODE_FENCE_REGEX = Regex("```([a-zA-Z0-9_-]*)\\s*\\r?\\n([\\s\\S]*?)```")

        /**
         * Ensures multi-turn history sent to Firebase AI Logic `startChat` strictly alternates
         * user -> model turns, contains no blank entries, and ends with a completed model turn.
         * Prevents consecutive "user" roles after errored/aborted turns (which trigger HTTP 400).
         */
        fun sanitizeChatHistory(
            turns: List<Pair<Boolean, String>>,
            maxTurns: Int = 12
        ): List<Pair<Boolean, String>> {
            val paired = mutableListOf<Pair<String, String>>()
            var pendingUser: String? = null
            for ((isUser, rawText) in turns) {
                val text = rawText.trim()
                if (text.isEmpty()) continue
                if (isUser) {
                    pendingUser = text
                } else {
                    val userText = pendingUser ?: continue
                    paired.add(userText to text)
                    pendingUser = null
                }
            }
            val maxPairs = (maxTurns / 2).coerceAtLeast(1)
            return paired.takeLast(maxPairs).flatMap { (userText, modelText) ->
                listOf(true to userText, false to modelText)
            }
        }

        fun extractAndValidateCode(markdown: String, strictSecurity: Boolean): AiExtractedCode? {
            val matches = CODE_FENCE_REGEX.findAll(markdown)
                .map { m ->
                    val tag = m.groupValues[1].trim().lowercase()
                    val body = m.groupValues[2].trimEnd()
                    tag to body
                }
                .filter { (_, body) -> body.isNotBlank() }
                .toList()
            if (matches.isEmpty()) return null

            val knownTags = setOf("ducky", "duckyscript", "ds", "python", "py", "javascript", "js", "json", "txt", "text", "macro")
            // Prefer the largest substantive block (breaking ties toward the later full script block).
            val (langTag, code) = matches.maxWithOrNull(
                compareBy<Pair<String, String>>(
                    { if (it.first in knownTags) 1 else 0 },
                    { it.second.lines().size },
                    { it.second.length }
                )
            ) ?: return null

            val language = when (langTag) {
                "python", "py" -> ScriptLanguage.PYTHON
                "javascript", "js" -> ScriptLanguage.JAVASCRIPT
                "json" -> ScriptLanguage.JSON
                "txt", "text", "macro" -> ScriptLanguage.AUTOMATION_TXT
                "ducky", "duckyscript", "ds", "" -> {
                    val trimmed = code.trimStart()
                    when {
                        trimmed.startsWith("{") || trimmed.startsWith("[") -> ScriptLanguage.JSON
                        code.contains("def ") || code.contains("print(") || code.contains("import ") -> ScriptLanguage.PYTHON
                        code.contains("console.log(") || code.contains("const ") || code.contains("let ") -> ScriptLanguage.JAVASCRIPT
                        else -> ScriptLanguage.DUCKY_SCRIPT
                    }
                }
                else -> ScriptLanguage.DUCKY_SCRIPT
            }

            val validation = CodeValidator.validate(code, language, strictSecurity)
            return AiExtractedCode(
                code = code,
                language = language,
                validation = validation
            )
        }
    }
}
