package com.example.data

import android.graphics.Bitmap
import android.util.Log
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

private const val TAG = "SceneAnalysisService"
// Ultra-fast primary window on gemini-3.5-flash-lite with automatic failover to gemini-4-hydrogen
private const val PRIMARY_TIMEOUT_MS = 10_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L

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

class SceneAnalysisService {
    // Compact schema minimizes decode latency while returning rich framing & auto-exposure guidance
    private val sceneSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "Short poetic 2-3 word label (e.g. 'golden sunlit pools')."),
            "lightQuality" to Schema.string(description = "2-3 words describing light."),
            "compositionScore" to Schema.integer(description = "Score 60-99."),
            "guidanceCue" to Schema.string(description = "Short 6-10 word shot cue."),
            "targetZoom" to Schema.double(description = "Zoom 1.0 to 3.0."),
            "left" to Schema.double(description = "Box left 0.0-0.8."),
            "top" to Schema.double(description = "Box top 0.0-0.8."),
            "right" to Schema.double(description = "Box right 0.2-1.0."),
            "bottom" to Schema.double(description = "Box bottom 0.2-1.0."),
            "recommendedExposure" to Schema.double(description = "Exposure bias -0.4 to 0.4."),
            "recommendedContrast" to Schema.double(description = "Contrast bias -0.2 to 0.4."),
            "recommendedWarmth" to Schema.double(description = "Warmth bias -0.3 to 0.3.")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sceneSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Free-tier ultra-fast primary model for real-time viewfinder responsiveness
    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    // Free-tier high-intelligence fallback model
    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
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
            Log.w(TAG, "Primary flash-lite model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary flash-lite transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeScene(bitmap: Bitmap): Result<SceneAnalysis> {
        // 384px on a background thread keeps geometry & lighting crisp while cutting latency and CPU stalls
        val scaled = withContext(Dispatchers.Default) {
            runCatching { scaleForAnalysis(bitmap, maxSide = 384) }.getOrNull()
        } ?: return Result.failure(IllegalStateException("Unable to read camera frame. Tap to retry."))
        return try {
            val prompt = content {
                image(scaled)
                text(
                    "Best photo crop in this image: normalized left/top/right/bottom, " +
                        "short subject, light quality, score 60-99, zoom 1.0-3.0, subtle exposure/contrast/warmth."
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
                return Result.failure(IllegalStateException("AI returned an empty analysis."))
            }

            val json = JSONObject(jsonString)
            val analysis = SceneAnalysis(
                lightQuality = json.optString("lightQuality", "Natural light"),
                lightDirection = "Auto-metered",
                subject = json.optString("subject", "framed subject"),
                compositionScore = json.optInt("compositionScore", 88).coerceIn(60, 99),
                critique = "${json.optString("lightQuality", "Natural light")} · Balanced geometry",
                guidanceCue = json.optString("guidanceCue", "Tap frame to zoom and lock exposure"),
                targetZoom = json.optDouble("targetZoom", 1.35).toFloat().coerceIn(1f, 3.2f),
                targetFrame = NormalizedRect(
                    left = json.optDouble("left", 0.14).toFloat(),
                    top = json.optDouble("top", 0.18).toFloat(),
                    right = json.optDouble("right", 0.86).toFloat(),
                    bottom = json.optDouble("bottom", 0.82).toFloat()
                ).clamped(),
                isLiveAi = true,
                recommendedFilmId = "hp5_400",
                recommendedExposure = json.optDouble("recommendedExposure", 0.0).toFloat().coerceIn(-0.4f, 0.4f),
                recommendedContrast = json.optDouble("recommendedContrast", 0.12).toFloat().coerceIn(-0.2f, 0.4f),
                recommendedWarmth = json.optDouble("recommendedWarmth", 0.0).toFloat().coerceIn(-0.3f, 0.3f)
            )
            Result.success(analysis)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scene analysis timed out", e)
            Result.failure(Exception("Scan timed out. Tap to retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene analysis failed", e)
            Result.failure(e)
        } finally {
            if (scaled !== bitmap && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    private fun scaleForAnalysis(source: Bitmap, maxSide: Int): Bitmap {
        val safeSource = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            source.config == Bitmap.Config.HARDWARE
        ) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        val longest = maxOf(safeSource.width, safeSource.height)
        if (longest <= maxSide) return safeSource
        val scale = maxSide.toFloat() / longest.toFloat()
        val w = (safeSource.width * scale).toInt().coerceAtLeast(1)
        val h = (safeSource.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(safeSource, w, h, true)
        if (safeSource !== source && safeSource !== scaled) {
            safeSource.recycle()
        }
        return scaled
    }
}
