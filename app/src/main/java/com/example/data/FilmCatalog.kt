package com.example.data

import com.example.R

object FilmCatalog {
    val films: List<FilmStock> = listOf(
        FilmStock(
            id = "original",
            name = "Original",
            code = "RAW",
            subtitle = "Unprocessed sensor output",
            isPro = false,
            defaultGrain = 0f,
            defaultVignette = 0f,
            colorMatrix = identityMatrix()
        ),
        FilmStock(
            id = "hp5_400",
            name = "Ilford HP5",
            code = "HP5+",
            subtitle = "Classic silver gelatin monochrome",
            isPro = false,
            defaultGrain = 0.28f,
            defaultVignette = 0.18f,
            defaultContrast = 0.16f,
            isMonochrome = true,
            colorMatrix = floatArrayOf(
                0.33f, 0.56f, 0.11f, 0f, 6f,
                0.33f, 0.56f, 0.11f, 0f, 6f,
                0.33f, 0.56f, 0.11f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        FilmStock(
            id = "portra_400",
            name = "Portra 400",
            code = "P400",
            subtitle = "Warm daylight editorial tones",
            isPro = false,
            defaultGrain = 0.15f,
            defaultVignette = 0.10f,
            defaultWarmth = 0.12f,
            colorMatrix = floatArrayOf(
                1.06f, 0.03f, -0.02f, 0f, 8f,
                0.01f, 1.02f, 0.01f, 0f, 4f,
                -0.02f, 0.02f, 0.94f, 0f, 6f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        FilmStock(
            id = "trix_400",
            name = "Tri-X 400",
            code = "TX4",
            subtitle = "High-contrast street monochrome",
            isPro = true,
            defaultGrain = 0.42f,
            defaultVignette = 0.28f,
            defaultContrast = 0.34f,
            isMonochrome = true,
            colorMatrix = floatArrayOf(
                0.42f, 0.48f, 0.10f, 0f, -12f,
                0.42f, 0.48f, 0.10f, 0f, -12f,
                0.42f, 0.48f, 0.10f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        FilmStock(
            id = "cinestill_800t",
            name = "CineStill 800T",
            code = "800T",
            subtitle = "Cool tungsten night emulsion",
            isPro = true,
            defaultGrain = 0.30f,
            defaultVignette = 0.24f,
            colorMatrix = floatArrayOf(
                0.96f, 0.0f, 0.08f, 0f, 4f,
                0.0f, 1.01f, 0.05f, 0f, 2f,
                0.02f, 0.06f, 1.15f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        FilmStock(
            id = "gold_200",
            name = "Gold 200",
            code = "G200",
            subtitle = "Golden sunlit nostalgia",
            isPro = true,
            defaultGrain = 0.20f,
            defaultVignette = 0.14f,
            defaultWarmth = 0.24f,
            colorMatrix = floatArrayOf(
                1.12f, 0.04f, -0.04f, 0f, 10f,
                0.02f, 1.04f, -0.02f, 0f, 6f,
                -0.06f, -0.02f, 0.85f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        FilmStock(
            id = "acros_100",
            name = "Acros 100",
            code = "ACII",
            subtitle = "Fine-grain deep obsidian B&W",
            isPro = true,
            defaultGrain = 0.10f,
            defaultVignette = 0.22f,
            defaultContrast = 0.25f,
            isMonochrome = true,
            colorMatrix = floatArrayOf(
                0.24f, 0.64f, 0.12f, 0f, -6f,
                0.24f, 0.64f, 0.12f, 0f, -4f,
                0.24f, 0.64f, 0.12f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        FilmStock(
            id = "velvia_50",
            name = "Velvia 50",
            code = "RVP",
            subtitle = "Rich slide film depth & tone",
            isPro = true,
            defaultGrain = 0.12f,
            defaultVignette = 0.18f,
            defaultContrast = 0.20f,
            colorMatrix = floatArrayOf(
                1.14f, -0.05f, -0.05f, 0f, -6f,
                -0.04f, 1.12f, -0.04f, 0f, -4f,
                -0.04f, -0.02f, 1.14f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )

    val frames: List<FrameStyle> = listOf(
        FrameStyle(
            id = "none",
            name = "None",
            description = "Full-bleed edge-to-edge print",
            isPro = false,
            borderFraction = 0f
        ),
        FrameStyle(
            id = "museum_white",
            name = "White Mat",
            description = "Archival alabaster gallery border",
            isPro = false,
            isDark = false,
            borderFraction = 0.085f
        ),
        FrameStyle(
            id = "hairline",
            name = "Hairline",
            description = "Fine editorial keyline border",
            isPro = false,
            isDark = false,
            isHairline = true,
            borderFraction = 0.055f
        ),
        FrameStyle(
            id = "museum_dark",
            name = "Charcoal Mat",
            description = "Deep obsidian exhibition frame",
            isPro = true,
            isDark = true,
            borderFraction = 0.09f
        ),
        FrameStyle(
            id = "polaroid",
            name = "Instant",
            description = "Weighted bottom border with caption",
            isPro = true,
            isDark = false,
            isPolaroid = true,
            borderFraction = 0.075f
        ),
        FrameStyle(
            id = "contact_sheet",
            name = "Contact",
            description = "Darkroom film strip edge markings",
            isPro = true,
            isDark = true,
            isContactSheet = true,
            borderFraction = 0.08f
        )
    )

    val sampleScenes: List<SampleScene> = listOf(
        SampleScene(
            id = "architecture",
            title = "Concrete Geometry",
            locationMeta = "Barbican · 08:14 AM",
            lensMeta = "35mm · f/5.6",
            drawableRes = R.drawable.img_scene_architecture,
            presetAnalysis = SceneAnalysis(
                lightQuality = "Hard morning sun",
                lightDirection = "45° left diagonal",
                subject = "Cantilevered balconies",
                compositionScore = 91,
                critique = "Sharp geometric shadows anchor the right two-thirds; clean negative sky balances the mass.",
                guidanceCue = "Step slightly left and zoom to 1.3× to isolate the diagonal shadow rhythm.",
                targetZoom = 1.3f,
                targetFrame = NormalizedRect(0.24f, 0.14f, 0.96f, 0.86f),
                isLiveAi = false,
                recommendedFilmId = "hp5_400",
                recommendedExposure = -0.08f,
                recommendedContrast = 0.20f,
                recommendedWarmth = -0.04f
            ),
            defaultRecipe = EditRecipe(
                filmId = "hp5_400",
                filmIntensity = 0.92f,
                contrast = 0.18f,
                grain = 0.24f,
                vignette = 0.16f,
                frameId = "museum_white"
            )
        ),
        SampleScene(
            id = "cafe",
            title = "Quiet Espresso",
            locationMeta = "Le Marais · 09:40 AM",
            lensMeta = "50mm · f/2.0",
            drawableRes = R.drawable.img_scene_cafe,
            presetAnalysis = SceneAnalysis(
                lightQuality = "Soft window diffused",
                lightDirection = "Side-lit from left",
                subject = "Porcelain cup & notebook",
                compositionScore = 88,
                critique = "Warm travertine wall and bentwood chair create calm depth around the tabletop still life.",
                guidanceCue = "Tap the frame to zoom 1.5× and brighten the shadowed porcelain.",
                targetZoom = 1.5f,
                targetFrame = NormalizedRect(0.08f, 0.34f, 0.86f, 0.82f),
                isLiveAi = false,
                recommendedFilmId = "portra_400",
                recommendedExposure = 0.18f,
                recommendedContrast = 0.08f,
                recommendedWarmth = 0.14f
            ),
            defaultRecipe = EditRecipe(
                filmId = "portra_400",
                filmIntensity = 0.88f,
                warmth = 0.10f,
                grain = 0.16f,
                frameId = "hairline"
            )
        ),
        SampleScene(
            id = "coastal",
            title = "Still Horizon",
            locationMeta = "Lofoten · 06:52 AM",
            lensMeta = "28mm · f/8.0",
            drawableRes = R.drawable.img_scene_coastal,
            presetAnalysis = SceneAnalysis(
                lightQuality = "Diffused overcast mist",
                lightDirection = "Overhead flat light",
                subject = "Receding wooden pier",
                compositionScore = 94,
                critique = "Exact central vanishing point and generous misty upper third create effortless serenity.",
                guidanceCue = "Tap the frame to lift mist brightness and sharpen the wooden pier.",
                targetZoom = 1.25f,
                targetFrame = NormalizedRect(0.10f, 0.22f, 0.90f, 0.94f),
                isLiveAi = false,
                recommendedFilmId = "hp5_400",
                recommendedExposure = 0.14f,
                recommendedContrast = 0.18f,
                recommendedWarmth = -0.06f
            ),
            defaultRecipe = EditRecipe(
                filmId = "hp5_400",
                filmIntensity = 0.78f,
                exposure = 0.08f,
                contrast = 0.12f,
                frameId = "museum_white"
            )
        ),
        SampleScene(
            id = "portrait",
            title = "After Rain",
            locationMeta = "Shoreditch · 17:18 PM",
            lensMeta = "35mm · f/2.8",
            drawableRes = R.drawable.img_scene_portrait,
            presetAnalysis = SceneAnalysis(
                lightQuality = "Low golden backlight",
                lightDirection = "Rear center horizon",
                subject = "Crossing silhouette",
                compositionScore = 92,
                critique = "Wet asphalt reflects warm sky light right beneath the stride, anchoring strong leading lines.",
                guidanceCue = "Tap the frame to zoom 1.45× and deepen silhouette reflections.",
                targetZoom = 1.45f,
                targetFrame = NormalizedRect(0.20f, 0.24f, 0.80f, 0.86f),
                isLiveAi = false,
                recommendedFilmId = "trix_400",
                recommendedExposure = -0.06f,
                recommendedContrast = 0.24f,
                recommendedWarmth = 0.12f
            ),
            defaultRecipe = EditRecipe(
                filmId = "original",
                contrast = 0.16f,
                shadows = -0.10f,
                vignette = 0.26f,
                grain = 0.20f,
                frameId = "none"
            )
        )
    )

    fun filmById(id: String): FilmStock =
        films.firstOrNull { it.id == id } ?: films.first()

    fun frameById(id: String): FrameStyle =
        frames.firstOrNull { it.id == id } ?: frames.first()

    fun sampleDrawableRes(key: String?): Int? = when (key) {
        "architecture" -> R.drawable.img_scene_architecture
        "cafe" -> R.drawable.img_scene_cafe
        "coastal" -> R.drawable.img_scene_coastal
        "portrait" -> R.drawable.img_scene_portrait
        else -> null
    }

    private fun identityMatrix(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
}
