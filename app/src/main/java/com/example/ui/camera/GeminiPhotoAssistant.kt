package com.example.ui.camera

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.Immutable
import com.google.firebase.Firebase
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "GeminiPhotoAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_ANALYSIS_IMAGE_DIM = 1024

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

@Immutable
data class PhotoAiAnalysis(
    val critique: String,
    val tips: List<String>,
    val recommendedFilter: FilterPreset,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val vignette: Float,
    val caption: String
)

sealed interface GeminiUiState {
    data object Idle : GeminiUiState
    data object Loading : GeminiUiState
    data class Success(val analysis: PhotoAiAnalysis) : GeminiUiState
    data class Error(val message: String) : GeminiUiState
}

/**
 * Multimodal photography critic & auto-enhancement advisor powered by Firebase AI Logic.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient errors or timeouts.
 */
object GeminiPhotoAssistant {

    private val photoAnalysisSchema = Schema.obj(
        properties = mapOf(
            "critique" to Schema.string(
                description = "Crítica fotográfica concisa en español (1-2 frases) sobre luz, composición, nitidez y estilo."
            ),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "Lista de 2 a 3 consejos prácticos y breves en español para mejorar la toma o edición."
            ),
            "recommendedFilter" to Schema.enumeration(
                values = FilterPreset.entries.map { it.name },
                description = "Preset de color recomendado que mejor complementa la fotografía."
            ),
            "brightness" to Schema.double(
                description = "Ajuste de brillo sugerido entre -0.3 y 0.3 (0.0 sin cambio)."
            ),
            "contrast" to Schema.double(
                description = "Ajuste de contraste sugerido entre 0.75 y 1.4 (1.0 sin cambio)."
            ),
            "saturation" to Schema.double(
                description = "Ajuste de saturación sugerido entre 0.4 y 1.6 (1.0 sin cambio)."
            ),
            "warmth" to Schema.double(
                description = "Ajuste de calidez sugerido entre -0.6 y 0.6 (0.0 sin cambio)."
            ),
            "vignette" to Schema.double(
                description = "Intensidad de viñeta sugerida entre 0.0 y 0.45."
            ),
            "caption" to Schema.string(
                description = "Frase corta y elegante en español lista para compartir en redes sociales."
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = photoAnalysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzePhoto(sourceBitmap: Bitmap): Result<PhotoAiAnalysis> =
        withContext(Dispatchers.IO) {
            try {
                val scaled = scaleForAnalysis(sourceBitmap)
                val prompt = content {
                    image(scaled)
                    text(
                        "Eres un director de fotografía profesional de Yarolis Cam Pro. " +
                            "Analiza esta fotografía con ojo editorial y sugiere ajustes sutiles " +
                            "y favorecedores compatibles con nuestros controles del editor. " +
                            "Responde estrictamente en español siguiendo el esquema JSON."
                    )
                }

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
                    return@withContext Result.failure(
                        IllegalStateException("Gemini devolvió una respuesta vacía.")
                    )
                }

                val json = JSONObject(jsonString)
                val filterName = json.optString("recommendedFilter", FilterPreset.ORIGINAL.name)
                val filterPreset = FilterPreset.entries.firstOrNull { it.name == filterName }
                    ?: FilterPreset.ORIGINAL

                val tipsArray = json.optJSONArray("tips")
                val tips = buildList {
                    if (tipsArray != null) {
                        for (i in 0 until tipsArray.length()) {
                            val tip = tipsArray.optString(i).trim()
                            if (tip.isNotEmpty()) add(tip)
                        }
                    }
                }

                Result.success(
                    PhotoAiAnalysis(
                        critique = json.optString("critique").trim(),
                        tips = tips,
                        recommendedFilter = filterPreset,
                        brightness = json.optDouble("brightness", 0.0).toFloat().coerceIn(-0.3f, 0.3f),
                        contrast = json.optDouble("contrast", 1.0).toFloat().coerceIn(0.75f, 1.4f),
                        saturation = json.optDouble("saturation", 1.0).toFloat().coerceIn(0.4f, 1.6f),
                        warmth = json.optDouble("warmth", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                        vignette = json.optDouble("vignette", 0.0).toFloat().coerceIn(0.0f, 0.45f),
                        caption = json.optString("caption").trim()
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Photo analysis timed out after fallback attempt", e)
                Result.failure(Exception("El análisis tardó demasiado. Inténtalo de nuevo."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini photo analysis failed", e)
                Result.failure(e)
            }
        }

    private fun scaleForAnalysis(bitmap: Bitmap): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= MAX_ANALYSIS_IMAGE_DIM || largest <= 0) return bitmap
        val scale = MAX_ANALYSIS_IMAGE_DIM.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
