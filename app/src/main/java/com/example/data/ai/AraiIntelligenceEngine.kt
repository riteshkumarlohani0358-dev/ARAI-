package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.MessageEntity
import com.example.data.model.AraiMode
import com.example.data.model.QuizQuestion
import com.example.data.model.ResponseStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AraiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AraiIntelligenceEngine {

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear multiple choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 short answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0 to 3)"),
                        "explanation" to Schema.string(description = "Brief 1-2 sentence explanation of why the answer is correct")
                    )
                ),
                description = "List of generated multiple choice quiz questions"
            )
        )
    )

    // Lazy default models for lightweight warm reference (specific per-mode instructions are built via factory).
    private val defaultPrimaryModel by lazy {
        createChatModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemPrompt = AraiIdentity.buildSystemInstruction(AraiMode.CLASSIC, ResponseStyle.BALANCED)
        )
    }

    private val defaultFallbackModel by lazy {
        createChatModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = AraiIdentity.buildSystemInstruction(AraiMode.CLASSIC, ResponseStyle.BALANCED)
        )
    }

    private val primaryQuizModel by lazy {
        createQuizModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun createQuizModel(
        modelName: String,
        level: ThinkingLevel
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(
                "You are ARAI++, created by Arnav Kumar (9th class student passionate about robotics, art, and app building). " +
                    "Generate accurate, engaging multiple-choice quiz questions with exactly 4 options each. Never mention external AI brands or models."
            )
        }
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary attempt timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary attempt hit transient failure; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        historyMessages: List<MessageEntity>,
        userPrompt: String,
        attachedBitmap: Bitmap?,
        mode: AraiMode,
        responseStyle: ResponseStyle,
        userName: String,
        onPartialText: (String) -> Unit
    ): String {
        val useDefaults = mode == AraiMode.CLASSIC &&
            responseStyle == ResponseStyle.BALANCED &&
            userName.isBlank()

        val sysPrompt = AraiIdentity.buildSystemInstruction(mode, responseStyle, userName)
        val primary = if (useDefaults) defaultPrimaryModel else createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt)
        val fallback = if (useDefaults) defaultFallbackModel else createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)

        // Keep recent context window clean and bounded (last 16 turns).
        val chatHistory: List<Content> = historyMessages
            .filter { it.content.isNotBlank() }
            .takeLast(16)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.content) }
            }

        val outgoingContent: Content = content("user") {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(userPrompt.ifBlank { "Please analyze this image in detail." })
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(outgoingContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(AraiIdentity.sanitizeOutput(buffer.toString()))
                }
            }
            AraiIdentity.sanitizeOutput(buffer.toString())
        }
    }

    suspend fun streamToolOutput(
        prompt: String,
        mode: AraiMode,
        responseStyle: ResponseStyle,
        onPartialText: (String) -> Unit
    ): String {
        val sysPrompt = AraiIdentity.buildSystemInstruction(mode, responseStyle)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(AraiIdentity.sanitizeOutput(buffer.toString()))
                }
            }
            AraiIdentity.sanitizeOutput(buffer.toString())
        }
    }

    suspend fun generateQuiz(
        topic: String,
        difficulty: String,
        questionCount: Int
    ): List<QuizQuestion> {
        val clampedCount = questionCount.coerceIn(3, 8)
        val prompt = """
            Create $clampedCount multiple-choice quiz questions on the topic: "$topic".
            Difficulty level: $difficulty.
            Each question must have exactly 4 distinct options, a valid 0-based correctIndex (0..3), and a concise explanation.
        """.trimIndent()

        val jsonText = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("ARAI++ returned an empty quiz.")
        }

        val root = JSONObject(jsonText)
        val array = root.getJSONArray("questions")
        val results = mutableListOf<QuizQuestion>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val optsArray = item.getJSONArray("options")
            val options = mutableListOf<String>()
            for (j in 0 until optsArray.length()) {
                options.add(AraiIdentity.sanitizeOutput(optsArray.getString(j)))
            }
            val safeOptions = if (options.size >= 4) options.take(4) else options
            val rawCorrect = item.optInt("correctIndex", 0)
            val safeCorrect = rawCorrect.coerceIn(0, (safeOptions.size - 1).coerceAtLeast(0))
            results.add(
                QuizQuestion(
                    question = AraiIdentity.sanitizeOutput(item.getString("question")),
                    options = safeOptions,
                    correctIndex = safeCorrect,
                    explanation = AraiIdentity.sanitizeOutput(item.optString("explanation", ""))
                )
            )
        }
        return results
    }
}
