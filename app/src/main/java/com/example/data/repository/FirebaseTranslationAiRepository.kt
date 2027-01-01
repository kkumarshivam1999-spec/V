package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.AlternativeTranslation
import com.example.data.model.IdiomConversionResult
import com.example.data.model.IdiomExpression
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "FirebaseTranslationAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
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
)

private const val TRANSLATION_SYSTEM_PROMPT = """
You are Dialectly, an expert multilingual linguist and cultural translator covering 450+ world languages, regional dialects, Romanized speech (such as Hinglish), and colloquial slang.
Rules:
1. Understand informal, Romanized, or misspelled inputs naturally (e.g., "mein kaha hu" means "where am I" in Hindi/Hinglish).
2. Always write the primary translation and alternatives in the target language's natural script and exact requested dialect. If dialect is "Normal", use neutral everyday standard language.
3. Produce EXACTLY 10 genuinely DIFFERENT, natural, non-repetitive alternatives spanning distinct tones:
   Casual, Formal, Warm & Friendly, Concise, Respectful, Conversational, Professional, Emphatic, Storytelling, and Regional Flavor.
   Never repeat the same sentence with only minor tags or placeholders.
4. Provide 3 authentic idiomatic expressions/proverbs capturing the same meaning in the target language & dialect (or natural figurative equivalents if none exist verbatim), with literal meaning, vibe, and usage example.
5. In Idiom Mode, make primaryTranslation itself a natural vivid idiom or cultural phrase conveying the original meaning.
"""

private const val IDIOM_SYSTEM_PROMPT = """
You are Dialectly's Idiom & Phrase Studio expert. Transform plain everyday sentences into vivid, authentic idioms, proverbs, and figurative phrases in the requested target language and dialect.
Rules:
1. Understand Romanized inputs (like Hinglish) and casual phrasing effortlessly.
2. Provide 4 rich idiomatic expressions matching the requested style intensity (Everyday, Expressive, or Poetic), each with idiom text, clear literalMeaning in English, vibe tag, and natural usageExample in the target language.
3. Provide EXACTLY 10 genuinely unique idiomatic or figurative alternative rewrites spanning distinct tones with concise nuance notes. Never repeat the same phrasing.
"""

class FirebaseTranslationAiRepository(
    context: Context,
) : TranslationAiRepository {
    private val appContext = context.applicationContext
    override val isLiveAiEnabled: Boolean = true

    private fun ensureFirebaseInitialized() {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) return
        val app = FirebaseApp.initializeApp(appContext)
        if (app != null) return
        val options = FirebaseOptions.fromResource(appContext)
        if (options != null) {
            FirebaseApp.initializeApp(appContext, options)
            return
        }
        throw IllegalStateException(
            "Firebase config (app/google-services.json) is missing in this APK build. Download the APK directly from AI Studio or push app/google-services.json to GitHub and rebuild."
        )
    }

    private val alternativeSchema = Schema.obj(
        properties = mapOf(
            "rank" to Schema.integer(description = "1-based index from 1 to 10"),
            "text" to Schema.string(description = "Natural translated or rewritten sentence in the target language and dialect"),
            "tone" to Schema.string(description = "Tone label such as Casual, Formal, Friendly, Concise, Respectful, etc."),
            "nuanceNote" to Schema.string(description = "Short explanation of when or how this phrasing feels different"),
        )
    )

    private val idiomItemSchema = Schema.obj(
        properties = mapOf(
            "idiom" to Schema.string(description = "Authentic idiom, proverb, or figurative phrase in the target language"),
            "literalMeaning" to Schema.string(description = "Literal meaning or figurative explanation in English"),
            "vibe" to Schema.string(description = "Short label such as Classic Idiom, Colloquial, Poetic, Proverb"),
            "usageExample" to Schema.string(description = "Complete natural example sentence using the idiom"),
        )
    )

    private val translationResponseSchema = Schema.obj(
        properties = mapOf(
            "primaryTranslation" to Schema.string(description = "Best natural translation matching the target language, dialect, and mode"),
            "phoneticHint" to Schema.string(description = "Romanized pronunciation guide"),
            "alternatives" to Schema.array(
                items = alternativeSchema,
                description = "Exactly 10 genuinely distinct alternatives across varied tones",
            ),
            "idiomSuggestions" to Schema.array(
                items = idiomItemSchema,
                description = "3 authentic idioms or cultural phrases expressing the same meaning",
            ),
        )
    )

    private val idiomResponseSchema = Schema.obj(
        properties = mapOf(
            "expressions" to Schema.array(
                items = idiomItemSchema,
                description = "4 vivid idiomatic expressions matching the requested intensity",
            ),
            "alternatives" to Schema.array(
                items = alternativeSchema,
                description = "Exactly 10 genuinely distinct idiomatic alternative rewrites",
            ),
        )
    )

    private fun createTranslationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(TRANSLATION_SYSTEM_PROMPT.trimIndent()) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationResponseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createIdiomModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(IDIOM_SYSTEM_PROMPT.trimIndent()) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = idiomResponseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryTranslationModel by lazy {
        createTranslationModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTranslationModel by lazy {
        createTranslationModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryIdiomModel by lazy {
        createIdiomModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackIdiomModel by lazy {
        createIdiomModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
    ): String {
        ensureFirebaseInitialized()
        suspend fun runStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
    }

    override suspend fun translate(request: TranslationRequest): TranslationResult {
        val dialectInstruction = if (request.targetDialect.code.endsWith("-normal")) {
            "Normal (neutral standard everyday ${request.targetLanguage.name})"
        } else {
            "${request.targetDialect.name} (${request.targetDialect.regionNote.ifBlank { request.targetLanguage.region.label }})"
        }

        val modeLabel = if (request.mode == TranslationMode.IDIOM) {
            "IDIOM MODE (translate using natural vivid idioms/phrases)"
        } else {
            "STANDARD MODE (accurate everyday translation)"
        }

        val prompt = """
            Source sentence: "${request.sourceText}"
            Source language: ${request.sourceLanguage.name} (${request.sourceDialect.name}) — also interpret Romanized/Hinglish text naturally if present.
            Target language: ${request.targetLanguage.name} (${request.targetLanguage.nativeName}, code: ${request.targetLanguage.code})
            Target dialect: $dialectInstruction
            Mode: $modeLabel

            Return the primary translation, Romanized phonetic hint, exactly 10 unique tone-varied alternatives, and 3 authentic idiom suggestions.
        """.trimIndent()

        val jsonText = streamJsonWithFallback(
            primary = primaryTranslationModel,
            fallback = fallbackTranslationModel,
            prompt = prompt,
        )

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        val json = JSONObject(jsonText)
        val primary = json.getString("primaryTranslation")
        val phonetic = json.optString("phoneticHint", "")

        val altsJson = json.getJSONArray("alternatives")
        val alternatives = (0 until altsJson.length()).map { idx ->
            val obj = altsJson.getJSONObject(idx)
            AlternativeTranslation(
                rank = obj.optInt("rank", idx + 1),
                text = obj.getString("text"),
                tone = obj.optString("tone", "Alternative"),
                nuanceNote = obj.optString("nuanceNote", ""),
            )
        }

        val idiomsJson = json.optJSONArray("idiomSuggestions")
        val idioms = if (idiomsJson != null) {
            (0 until idiomsJson.length()).map { idx ->
                val obj = idiomsJson.getJSONObject(idx)
                IdiomExpression(
                    idiom = obj.getString("idiom"),
                    literalMeaning = obj.optString("literalMeaning", ""),
                    vibe = obj.optString("vibe", "Idiom"),
                    usageExample = obj.optString("usageExample", ""),
                )
            }
        } else {
            emptyList()
        }

        return TranslationResult(
            sourceText = request.sourceText,
            sourceLanguage = request.sourceLanguage,
            sourceDialect = request.sourceDialect,
            targetLanguage = request.targetLanguage,
            targetDialect = request.targetDialect,
            mode = request.mode,
            primaryTranslation = primary,
            phoneticHint = phonetic,
            alternatives = alternatives,
            idiomSuggestions = idioms,
            isSamplePreview = false,
        )
    }

    override suspend fun convertToIdioms(request: IdiomRequest): IdiomConversionResult {
        val dialectInstruction = if (request.targetDialect.code.endsWith("-normal")) {
            "Normal (neutral standard everyday ${request.targetLanguage.name})"
        } else {
            "${request.targetDialect.name} (${request.targetDialect.regionNote.ifBlank { request.targetLanguage.region.label }})"
        }

        val prompt = """
            Original normal sentence: "${request.sentence}"
            Target language: ${request.targetLanguage.name} (${request.targetLanguage.nativeName}, code: ${request.targetLanguage.code})
            Target dialect: $dialectInstruction
            Expression style intensity: ${request.intensity.label} — ${request.intensity.description}

            Convert this sentence into 4 authentic idioms/proverbs and exactly 10 unique idiomatic alternative rewrites.
        """.trimIndent()

        val jsonText = streamJsonWithFallback(
            primary = primaryIdiomModel,
            fallback = fallbackIdiomModel,
            prompt = prompt,
        )

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        val json = JSONObject(jsonText)
        val exprJson = json.getJSONArray("expressions")
        val expressions = (0 until exprJson.length()).map { idx ->
            val obj = exprJson.getJSONObject(idx)
            IdiomExpression(
                idiom = obj.getString("idiom"),
                literalMeaning = obj.optString("literalMeaning", ""),
                vibe = obj.optString("vibe", request.intensity.label),
                usageExample = obj.optString("usageExample", ""),
            )
        }

        val altsJson = json.getJSONArray("alternatives")
        val alternatives = (0 until altsJson.length()).map { idx ->
            val obj = altsJson.getJSONObject(idx)
            AlternativeTranslation(
                rank = obj.optInt("rank", idx + 1),
                text = obj.getString("text"),
                tone = obj.optString("tone", "Idiom"),
                nuanceNote = obj.optString("nuanceNote", ""),
            )
        }

        return IdiomConversionResult(
            originalSentence = request.sentence,
            targetLanguage = request.targetLanguage,
            targetDialect = request.targetDialect,
            intensity = request.intensity,
            expressions = expressions,
            alternatives = alternatives,
            isSamplePreview = false,
        )
    }
}
