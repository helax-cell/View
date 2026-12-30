package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import org.json.JSONObject

enum class AspectPreset(val label: String, val ratio: Float) {
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_3_2("3:2", 3f / 2f),
    RATIO_1_1("1:1", 1f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_3_4("3:4", 3f / 4f);

    companion object {
        fun fromLabel(label: String): AspectPreset =
            entries.firstOrNull { it.label == label } ?: RATIO_4_5
    }
}

enum class GridStyle(val label: String) {
    THIRDS("Thirds"),
    GOLDEN("Golden"),
    CENTER("Cross"),
    OFF("Off");

    companion object {
        fun fromName(name: String): GridStyle =
            entries.firstOrNull { it.name == name } ?: THIRDS
    }
}

enum class PhotoSource {
    CAMERA,
    SAMPLE,
    IMPORTED
}

enum class SubscriptionTier(val label: String, val priceText: String) {
    NONE("Free", "$0"),
    MONTHLY("Monthly", "$6.99/mo"),
    YEARLY("Yearly", "$29.99/yr"),
    UNLOCKED("Pro Unlocked", "Code");

    companion object {
        fun fromName(name: String): SubscriptionTier =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class AppTab {
    VIEWFINDER,
    GALLERY
}

@Immutable
data class NormalizedRect(
    val left: Float = 0.15f,
    val top: Float = 0.15f,
    val right: Float = 0.85f,
    val bottom: Float = 0.85f
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun clamped(): NormalizedRect {
        val l = left.coerceIn(0f, 0.90f)
        val t = top.coerceIn(0f, 0.90f)
        val r = right.coerceIn(l + 0.10f, 1f)
        val b = bottom.coerceIn(t + 0.10f, 1f)
        return NormalizedRect(l, t, r, b)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("left", left.toDouble())
        put("top", top.toDouble())
        put("right", right.toDouble())
        put("bottom", bottom.toDouble())
    }

    companion object {
        fun fromJson(json: JSONObject?): NormalizedRect {
            if (json == null) return NormalizedRect()
            return NormalizedRect(
                left = json.optDouble("left", 0.15).toFloat(),
                top = json.optDouble("top", 0.15).toFloat(),
                right = json.optDouble("right", 0.85).toFloat(),
                bottom = json.optDouble("bottom", 0.85).toFloat()
            ).clamped()
        }
    }
}

@Immutable
data class SceneAnalysis(
    val lightQuality: String,
    val lightDirection: String,
    val subject: String,
    val compositionScore: Int,
    val critique: String,
    val guidanceCue: String,
    val targetZoom: Float,
    val targetFrame: NormalizedRect,
    val isLiveAi: Boolean,
    val recommendedFilmId: String = "hp5_400",
    val recommendedExposure: Float = 0f,
    val recommendedContrast: Float = 0f,
    val recommendedWarmth: Float = 0f
) {
    val isPerfectScene: Boolean get() = compositionScore >= 86

    fun toJsonString(): String = JSONObject().apply {
        put("lightQuality", lightQuality)
        put("lightDirection", lightDirection)
        put("subject", subject)
        put("compositionScore", compositionScore)
        put("critique", critique)
        put("guidanceCue", guidanceCue)
        put("targetZoom", targetZoom.toDouble())
        put("targetFrame", targetFrame.toJson())
        put("isLiveAi", isLiveAi)
        put("recommendedFilmId", recommendedFilmId)
        put("recommendedExposure", recommendedExposure.toDouble())
        put("recommendedContrast", recommendedContrast.toDouble())
        put("recommendedWarmth", recommendedWarmth.toDouble())
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): SceneAnalysis? {
            if (raw.isNullOrBlank()) return null
            return try {
                val json = JSONObject(raw)
                SceneAnalysis(
                    lightQuality = json.optString("lightQuality", "Soft directional"),
                    lightDirection = json.optString("lightDirection", "Side light"),
                    subject = json.optString("subject", "Primary subject"),
                    compositionScore = json.optInt("compositionScore", 82),
                    critique = json.optString("critique", ""),
                    guidanceCue = json.optString("guidanceCue", "Hold steady and align frame"),
                    targetZoom = json.optDouble("targetZoom", 1.2).toFloat().coerceIn(1f, 4f),
                    targetFrame = NormalizedRect.fromJson(json.optJSONObject("targetFrame")),
                    isLiveAi = json.optBoolean("isLiveAi", false),
                    recommendedFilmId = json.optString("recommendedFilmId", "hp5_400"),
                    recommendedExposure = json.optDouble("recommendedExposure", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                    recommendedContrast = json.optDouble("recommendedContrast", 0.0).toFloat().coerceIn(-0.5f, 0.6f),
                    recommendedWarmth = json.optDouble("recommendedWarmth", 0.0).toFloat().coerceIn(-0.5f, 0.5f)
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Immutable
data class EditRecipe(
    val filmId: String = "original",
    val filmIntensity: Float = 0.85f,
    val exposure: Float = 0f,      // -1f..1f
    val contrast: Float = 0f,      // -1f..1f
    val highlights: Float = 0f,    // -1f..1f
    val shadows: Float = 0f,       // -1f..1f
    val warmth: Float = 0f,        // -1f..1f
    val saturation: Float = 0f,    // -1f..1f
    val vignette: Float = 0f,      // 0f..1f
    val grain: Float = 0f,         // 0f..1f
    val frameId: String = "none",
    val caption: String = "",
    val straightenDegrees: Float = 0f, // -15f..15f
    val cropAspect: String = "ORIG"
) {
    fun isModified(): Boolean =
        filmId != "original" ||
            exposure != 0f || contrast != 0f || highlights != 0f ||
            shadows != 0f || warmth != 0f || saturation != 0f ||
            vignette != 0f || grain != 0f || frameId != "none" ||
            straightenDegrees != 0f || cropAspect != "ORIG"

    fun toJsonString(): String = JSONObject().apply {
        put("filmId", filmId)
        put("filmIntensity", filmIntensity.toDouble())
        put("exposure", exposure.toDouble())
        put("contrast", contrast.toDouble())
        put("highlights", highlights.toDouble())
        put("shadows", shadows.toDouble())
        put("warmth", warmth.toDouble())
        put("saturation", saturation.toDouble())
        put("vignette", vignette.toDouble())
        put("grain", grain.toDouble())
        put("frameId", frameId)
        put("caption", caption)
        put("straightenDegrees", straightenDegrees.toDouble())
        put("cropAspect", cropAspect)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): EditRecipe {
            if (raw.isNullOrBlank()) return EditRecipe()
            return try {
                val json = JSONObject(raw)
                EditRecipe(
                    filmId = json.optString("filmId", "original"),
                    filmIntensity = json.optDouble("filmIntensity", 0.85).toFloat().coerceIn(0f, 1f),
                    exposure = json.optDouble("exposure", 0.0).toFloat().coerceIn(-1f, 1f),
                    contrast = json.optDouble("contrast", 0.0).toFloat().coerceIn(-1f, 1f),
                    highlights = json.optDouble("highlights", 0.0).toFloat().coerceIn(-1f, 1f),
                    shadows = json.optDouble("shadows", 0.0).toFloat().coerceIn(-1f, 1f),
                    warmth = json.optDouble("warmth", 0.0).toFloat().coerceIn(-1f, 1f),
                    saturation = json.optDouble("saturation", 0.0).toFloat().coerceIn(-1f, 1f),
                    vignette = json.optDouble("vignette", 0.0).toFloat().coerceIn(0f, 1f),
                    grain = json.optDouble("grain", 0.0).toFloat().coerceIn(0f, 1f),
                    frameId = json.optString("frameId", "none"),
                    caption = json.optString("caption", ""),
                    straightenDegrees = json.optDouble("straightenDegrees", 0.0).toFloat().coerceIn(-15f, 15f),
                    cropAspect = json.optString("cropAspect", "ORIG")
                )
            } catch (_: Exception) {
                EditRecipe()
            }
        }
    }
}

@Immutable
data class FilmStock(
    val id: String,
    val name: String,
    val code: String,
    val subtitle: String,
    val isPro: Boolean,
    val defaultGrain: Float,
    val defaultVignette: Float,
    val defaultContrast: Float = 0f,
    val defaultWarmth: Float = 0f,
    val isMonochrome: Boolean = false,
    val colorMatrix: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FilmStock) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

@Immutable
data class FrameStyle(
    val id: String,
    val name: String,
    val description: String,
    val isPro: Boolean,
    val isDark: Boolean = false,
    val isPolaroid: Boolean = false,
    val isContactSheet: Boolean = false,
    val isHairline: Boolean = false,
    val borderFraction: Float = 0f
)

@Immutable
data class SampleScene(
    val id: String,
    val title: String,
    val locationMeta: String,
    val lensMeta: String,
    @param:DrawableRes val drawableRes: Int,
    val presetAnalysis: SceneAnalysis,
    val defaultRecipe: EditRecipe
)

@Immutable
data class AppPreferences(
    val isPro: Boolean = false,
    val subscriptionTier: SubscriptionTier = SubscriptionTier.NONE,
    val defaultAspect: AspectPreset = AspectPreset.RATIO_4_5,
    val defaultGrid: GridStyle = GridStyle.THIRDS,
    val hapticsEnabled: Boolean = true,
    val saveOriginalCopy: Boolean = true,
    val promoFailedAttempts: Int = 0,
    val promoCooldownUntilMs: Long = 0L
)

@Immutable
data class PhotoRecord(
    val id: String,
    val title: String,
    val source: PhotoSource,
    val filePath: String?,
    val editedFilePath: String?,
    val drawableKey: String?,
    val capturedAt: Long,
    val aspectLabel: String,
    val isFavorite: Boolean,
    val isEdited: Boolean,
    val recipe: EditRecipe,
    val analysis: SceneAnalysis?
)
