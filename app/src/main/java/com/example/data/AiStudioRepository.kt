package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private const val TAG = "AiStudioRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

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

class AiStudioRepository {

    private val videoBlueprintSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy short video concept title"),
            "hook" to Schema.string(description = "First 3-second attention-grabbing opening line"),
            "scenes" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 sequential shot instructions with timestamps (e.g. 0-3s, 3-8s)"
            ),
            "voiceover" to Schema.string(description = "Punchy spoken script timed to the target duration"),
            "audioVibe" to Schema.string(description = "Recommended music/beat style"),
            "caption" to Schema.string(description = "Engaging social caption"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 relevant hashtags starting with #"
            )
        )
    )

    private fun blueprintConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = videoBlueprintSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryScriptModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = blueprintConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackScriptModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = blueprintConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_9x16)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryScriptModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackScriptModel) }
    }

    suspend fun generateVideoBlueprint(
        topicPrompt: String,
        durationSeconds: Int,
        styleVibe: String
    ): Result<AiVideoBlueprint> {
        return try {
            val prompt = """
                You are a viral short-form video director for ZILI (8-60 second vertical reels).
                Create a production-ready short video blueprint for:
                - Topic/Idea: $topicPrompt
                - Target duration: ${durationSeconds.coerceIn(8, 60)} seconds
                - Visual/Editing style: $styleVibe
                Return crisp, high-energy scenes, a scroll-stopping 3-second hook, natural voiceover script, and trending hashtags.
            """.trimIndent()

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty blueprint."))
            }

            val json = JSONObject(jsonString)
            val scenesArr = json.optJSONArray("scenes")
            val scenes = if (scenesArr != null) {
                (0 until scenesArr.length()).map { scenesArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val tagsArr = json.optJSONArray("hashtags")
            val hashtags = if (tagsArr != null) {
                (0 until tagsArr.length()).map { tagsArr.optString(it) }.filter { it.isNotBlank() }
            } else listOf("#zili", "#fyp")

            Result.success(
                AiVideoBlueprint(
                    title = json.optString("title", "ZILI Video Concept"),
                    hook = json.optString("hook", ""),
                    scenes = scenes,
                    voiceover = json.optString("voiceover", ""),
                    audioVibe = json.optString("audioVibe", "Electronic Synth Beat"),
                    caption = json.optString("caption", topicPrompt),
                    hashtags = hashtags
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Video blueprint generation timed out", e)
            Result.failure(Exception("Generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate video blueprint", e)
            Result.failure(e)
        }
    }

    suspend fun generateAiPhoto(
        promptText: String,
        stylePreset: String,
        referenceBitmap: Bitmap? = null
    ): Result<Bitmap> {
        return try {
            val fullPrompt = "Vertical 9:16 social media visual in $stylePreset style: $promptText"
            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = if (referenceBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(referenceBitmap)
                            text(fullPrompt)
                        }
                    )
                } else {
                    imageModel.generateContent(fullPrompt)
                }
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("No image was returned by the model."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI photo generation timed out", e)
            Result.failure(Exception("Image generation timed out after 60 seconds."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI image quota exceeded", e)
            Result.failure(Exception("AI image quota exceeded. Please try again later or check your Blaze plan."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI photo generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "zili_ai_photos").apply { mkdirs() }
                val file = File(dir, "zili_ai_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                file.absolutePath
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving AI bitmap", e)
                null
            }
        }
}
