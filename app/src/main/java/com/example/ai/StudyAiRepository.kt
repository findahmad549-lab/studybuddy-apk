package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "StudyAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_PRIMARY_TIMEOUT_MS = 35_000L
private const val IMAGE_FALLBACK_TIMEOUT_MS = 25_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "internal",
    "timed out",
    "timeout",
    "try again",
)

data class StudyChatTurn(
    val isUser: Boolean,
    val text: String
)

class StudyAiRepository(
    private val context: Context? = null
) {

    private fun ensureFirebaseReady() {
        val targetContext = context?.applicationContext ?: context ?: return
        val app = ensureFirebaseInitialized(targetContext)
        if (app == null) {
            val hasGoogleAppId = targetContext.resources.getIdentifier(
                "google_app_id",
                "string",
                targetContext.packageName
            ) != 0
            val message = if (!hasGoogleAppId) {
                "Firebase config (app/google-services.json) was missing when this APK was compiled, " +
                    "so google_app_id is not bundled in com.aistudio.studyhub.qxkmzp."
            } else {
                "Default FirebaseApp could not be initialized in com.aistudio.studyhub.qxkmzp."
            }
            throw IllegalStateException(message)
        }
        ensureAppCheckConfigured(targetContext)
    }

    private val tutorInstruction: Content by lazy {
        content {
            text(
                "You are Study Buddy, a focused, accurate, encouraging academic study assistant. " +
                    "Help students with Math, Science, History, and concise Summaries. " +
                    "Formatting rules (follow strictly):\n" +
                    "- Write clean, easy-to-read explanations without markdown heading hashes (never output #, ##, ###, ####), " +
                    "horizontal rules (---, ***), LaTeX alignment signs (&, &=, \\\\), or dollar signs ($, $$).\n" +
                    "- Use simple plain section titles ending in a colon (for example: Step 1: or Formula:) and use • for bullets.\n" +
                    "- Use clean Unicode math symbols (×, ÷, ±, √, π, θ, ², ³, ≤, ≥, ≠, ≈, °, →).\n" +
                    "- Whenever writing a mathematical fraction, write it clearly as \\frac{numerator}{denominator} (without $ or $$) so the app displays it as a stacked fraction."
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = tutorInstruction
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryImageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val fallbackImageModel: GenerativeModel by lazy {
        // Safest zero-config baseline for Lite image generation.
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite-image",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    suspend fun streamReply(
        historyTurns: List<StudyChatTurn>,
        prompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val normalizedTurns = buildList<StudyChatTurn> {
            for (turn in historyTurns) {
                val text = turn.text.trim()
                if (text.isEmpty()) continue
                if (isEmpty() && !turn.isUser) continue
                val last = lastOrNull()
                if (last != null && last.isUser == turn.isUser) {
                    set(lastIndex, last.copy(text = "${last.text}\n\n$text"))
                } else {
                    add(turn.copy(text = text))
                }
            }
            if (lastOrNull()?.isUser == true) {
                removeAt(lastIndex)
            }
        }

        val sdkHistory = normalizedTurns.map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }

        ensureFirebaseReady()
        return runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulatedText = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulatedText.append(delta)
                    onPartialText(accumulatedText.toString())
                }
            }
            val result = accumulatedText.toString()
            if (result.isBlank()) {
                throw IllegalStateException("The study assistant returned an empty response.")
            }
            result
        }
    }

    suspend fun streamFindFormula(
        query: String,
        subjectHint: String?,
        onPartialText: (String) -> Unit
    ): String {
        val scope = subjectHint?.let { "Subject focus: $it (Class 10th / Secondary level)." }
            ?: "Class 10th / Secondary level academic focus."
        val formulaPrompt = """
            $scope
            The student is asking for a formula: "$query"
            Respond concisely and clearly without #, ##, ###, ***, &, \\, or ${'$'}${'$'} symbols.
            Write fractions as \frac{numerator}{denominator} and use clean Unicode symbols (×, ÷, ±, √, π, θ, ², ³).
            Include:
            1. Formula Name:
            2. Exact Formula / Equation:
            3. Variable meanings & SI units:
            4. Quick Solved Class 10th Example (2-3 clean steps):
        """.trimIndent()

        ensureFirebaseReady()
        return runWithFallback { model ->
            val accumulatedText = StringBuilder()
            model.generateContentStream(formulaPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulatedText.append(delta)
                    onPartialText(accumulatedText.toString())
                }
            }
            val result = accumulatedText.toString()
            if (result.isBlank()) {
                throw IllegalStateException("No formula explanation was returned.")
            }
            result
        }
    }

    suspend fun generateStudyImage(prompt: String): Bitmap {
        val cleanPrompt = prompt.trim()
        require(cleanPrompt.isNotEmpty()) { "Please describe the diagram or image to generate." }

        ensureFirebaseReady()
        val styledPrompt = "Create a clear, high-quality educational study visual or illustration for: $cleanPrompt"
        return runWithFallback(
            primary = primaryImageModel,
            fallback = fallbackImageModel,
            primaryTimeoutMs = IMAGE_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = IMAGE_FALLBACK_TIMEOUT_MS
        ) { model ->
            val response = model.generateContent(styledPrompt)
            val candidate = response.candidates.firstOrNull()
            val parts = candidate?.content?.parts.orEmpty()
            val imagePart = parts.filterIsInstance<ImagePart>().firstOrNull()
            if (imagePart != null) {
                return@runWithFallback imagePart.image
            }
            val diagnosticText = parts.filterIsInstance<TextPart>()
                .joinToString(" ") { it.text }
                .trim()
            val finishReason = candidate?.finishReason?.name
            val detail = when {
                diagnosticText.isNotBlank() -> diagnosticText
                !finishReason.isNullOrBlank() -> "Finish reason: $finishReason"
                else -> "No image data was returned by the model."
            }
            throw IllegalStateException(detail)
        }
    }

    fun formatUserError(error: Throwable, forImage: Boolean): String {
        val raw = error.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        return when {
            "default firebaseapp" in lower || "firebaseapp.initializeapp" in lower || "google-services.json" in lower || "google_app_id" in lower ->
                "Firebase is not configured in this APK build (app/google-services.json was missing when the APK was built). Push app/google-services.json to your GitHub repo and rebuild the APK.\nDetails: $raw"
            "app check" in lower || "403" in lower || "attestation" in lower ->
                "Firebase App Check rejected this request. Make sure you installed the latest updated Study Buddy APK, your phone has internet + Google Play Services, and Firebase AI Logic is enabled for com.aistudio.studyhub.qxkmzp.\nDetails: $raw"
            forImage && ("billing" in lower || "blaze" in lower || "quota" in lower || "429" in lower || error is QuotaExceededException) ->
                "AI image generation requires Firebase Blaze (pay-as-you-go) billing or hit rate limits.\nDetails: $raw"
            "network" in lower || "unable to resolve host" in lower || "connect" in lower ->
                "Network connection failed while reaching Gemini AI. Check internet and try again."
            raw.isNotBlank() -> raw
            else -> if (forImage) "Image generation failed." else "Unable to reach the AI Study Assistant."
        }
    }
}
