package com.example.ui.editor

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.FilterFrames
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EditRecipe
import com.example.data.FilmCatalog
import com.example.data.ImageEngine
import com.example.data.PhotoRecord
import com.example.ui.theme.ChalkText
import com.example.ui.theme.EditorialSerif
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.MatteCarbon
import com.example.ui.theme.MuseumMatCharcoal
import com.example.ui.theme.MuseumMatWhite
import com.example.ui.theme.ObsidianStage
import com.example.ui.theme.OpticalVermilion
import com.example.ui.theme.PewterMeta
import com.example.ui.theme.PolaroidPaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import java.util.Random

private enum class EditorTab(val label: String) {
    FILM("Film"),
    ADJUST("Adjust"),
    FRAMES("Frames"),
    CROP("Crop")
}

private enum class AdjustParam(val label: String, val isPositiveOnly: Boolean = false) {
    EXPOSURE("Exposure"),
    CONTRAST("Contrast"),
    HIGHLIGHTS("Highlights"),
    SHADOWS("Shadows"),
    WARMTH("Warmth"),
    SATURATION("Saturation"),
    VIGNETTE("Vignette", true),
    GRAIN("Grain", true)
}

@Composable
fun DarkroomEditorScreen(
    photo: PhotoRecord,
    isPro: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (EditRecipe) -> Unit,
    onOpenPaywall: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
    var activeTab by remember { mutableStateOf(EditorTab.FILM) }
    var selectedParam by remember { mutableStateOf(AdjustParam.EXPOSURE) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    val history = remember(photo.id) { mutableStateListOf(photo.recipe) }
    var historyIndex by remember(photo.id) { mutableIntStateOf(0) }
    var currentRecipe by remember(photo.id) { mutableStateOf(photo.recipe) }

    LaunchedEffect(photo.id) {
        sourceBitmap = withContext(Dispatchers.IO) {
            ImageEngine.loadBitmap(context, photo, maxDim = 1100)
        }
    }

    // Cache GPU ImageBitmap + compact 160px thumbnail once per photo to avoid 9x per-frame allocations!
    val sourceImageBitmap = remember(sourceBitmap) { sourceBitmap?.asImageBitmap() }
    val thumbImageBitmap = remember(sourceBitmap) {
        sourceBitmap?.let { bmp ->
            val maxSide = maxOf(bmp.width, bmp.height).coerceAtLeast(1)
            val scale = 160f / maxSide
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                ).asImageBitmap()
            } else {
                bmp.asImageBitmap()
            }
        }
    }

    fun pushRecipe(next: EditRecipe) {
        if (next == currentRecipe) return
        while (history.lastIndex > historyIndex) {
            history.removeAt(history.lastIndex)
        }
        history.add(next)
        if (history.size > 30) {
            history.removeAt(0)
        } else {
            historyIndex++
        }
        currentRecipe = next
    }

    val selectedFilm = FilmCatalog.filmById(currentRecipe.filmId)
    val selectedFrame = FilmCatalog.frameById(currentRecipe.frameId)
    val hasLockedSelection = !isPro && (selectedFilm.isPro || selectedFrame.isPro)

    val liveColorFilter = remember(currentRecipe, isComparingOriginal) {
        if (isComparingOriginal) null
        else ColorFilter.colorMatrix(ImageEngine.buildComposeColorMatrix(currentRecipe))
    }

    val dateLabel = remember(photo.capturedAt) {
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(photo.capturedAt))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianStage)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ── Top Darkroom Bar ────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("editor_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = ChalkText
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    enabled = historyIndex > 0,
                    onClick = {
                        if (historyIndex > 0) {
                            historyIndex--
                            currentRecipe = history[historyIndex]
                        }
                    },
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = "Undo edit",
                        tint = if (historyIndex > 0) ChalkText else PewterMeta.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    enabled = historyIndex < history.lastIndex,
                    onClick = {
                        if (historyIndex < history.lastIndex) {
                            historyIndex++
                            currentRecipe = history[historyIndex]
                        }
                    },
                    modifier = Modifier.testTag("editor_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Redo,
                        contentDescription = "Redo edit",
                        tint = if (historyIndex < history.lastIndex) ChalkText else PewterMeta.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val bmp = sourceBitmap ?: return@IconButton
                        if (hasLockedSelection) {
                            onOpenPaywall("Export with Pro look")
                            return@IconButton
                        }
                        scope.launch {
                            val shareIntent = withContext(Dispatchers.IO) {
                                val rendered = ImageEngine.renderEditedBitmap(
                                    context,
                                    bmp,
                                    currentRecipe,
                                    photo.capturedAt
                                )
                                ImageEngine.createShareIntent(context, rendered, photo.title).also {
                                    rendered.recycle()
                                }
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Photo"))
                        }
                    },
                    modifier = Modifier.testTag("editor_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share edited photo",
                        tint = ChalkText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (hasLockedSelection) {
                        onOpenPaywall("Save Pro Look & Frame")
                    } else {
                        onSave(currentRecipe)
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasLockedSelection) OpticalVermilion else ChalkText,
                    contentColor = if (hasLockedSelection) ChalkText else ObsidianStage
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag("editor_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = ObsidianStage,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (hasLockedSelection) "UNLOCK" else "SAVE",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // ── Live Darkroom Preview Stage ─────────────────────────────────────────
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isComparingOriginal = true
                            tryAwaitRelease()
                            isComparingOriginal = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val bmp = sourceBitmap
            if (bmp == null) {
                CircularProgressIndicator(color = ChalkText, strokeWidth = 1.5.dp)
            } else {
                val frame = if (isComparingOriginal) FilmCatalog.frameById("none") else selectedFrame
                val matColor = when {
                    frame.id == "none" -> Color.Transparent
                    frame.isDark -> MuseumMatCharcoal
                    frame.isPolaroid -> PolaroidPaper
                    else -> MuseumMatWhite
                }
                val aspectRatio = when (currentRecipe.cropAspect) {
                    "4:5" -> 4f / 5f
                    "3:4" -> 3f / 4f
                    "1:1" -> 1f
                    "3:2" -> 3f / 2f
                    "16:9" -> 16f / 9f
                    else -> (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.6f, 1.8f)
                }

                val sidePad = if (frame.id == "none") 0.dp else 18.dp
                val bottomPad = when {
                    frame.id == "none" -> 0.dp
                    frame.isPolaroid -> 48.dp
                    frame.isContactSheet -> 32.dp
                    else -> 18.dp
                }

                Column(
                    modifier = Modifier
                        .background(matColor, RoundedCornerShape(if (frame.id == "none") 2.dp else 1.dp))
                        .padding(start = sidePad, end = sidePad, top = sidePad, bottom = bottomPad),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(aspectRatio)
                            .clip(RoundedCornerShape(1.dp))
                            .then(
                                if (frame.isHairline) Modifier.border(1.dp, HairlineDark)
                                else Modifier
                            )
                    ) {
                        if (sourceImageBitmap != null) {
                            Image(
                                bitmap = sourceImageBitmap,
                                contentDescription = photo.title,
                                colorFilter = liveColorFilter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (!isComparingOriginal) {
                                            rotationZ = currentRecipe.straightenDegrees
                                            val scale = 1f + abs(currentRecipe.straightenDegrees) * 0.025f
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                    }
                            )
                        }

                        // Real-time vignette overlay
                        if (!isComparingOriginal && currentRecipe.vignette > 0.02f) {
                            val vigBrush = remember(currentRecipe.vignette) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        ObsidianStage.copy(alpha = currentRecipe.vignette * 0.72f)
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(vigBrush)
                            )
                        }

                        // Batched GPU grain overlay (2 drawPoints calls instead of 900 drawCircle calls!)
                        if (!isComparingOriginal && currentRecipe.grain > 0.03f) {
                            val (lightNorm, darkNorm) = remember {
                                val rand = Random(17L)
                                val light = ArrayList<Offset>(450)
                                val dark = ArrayList<Offset>(450)
                                repeat(900) {
                                    val pt = Offset(rand.nextFloat(), rand.nextFloat())
                                    if (rand.nextBoolean()) light.add(pt) else dark.add(pt)
                                }
                                light to dark
                            }
                            val grainAlpha = (currentRecipe.grain * 0.18f).coerceAtMost(0.24f)
                            val lightCount = (currentRecipe.grain * lightNorm.size).toInt().coerceIn(0, lightNorm.size)
                            val darkCount = (currentRecipe.grain * darkNorm.size).toInt().coerceIn(0, darkNorm.size)
                            val lightGrain = ChalkText.copy(alpha = grainAlpha)
                            val darkGrain = ObsidianStage.copy(alpha = grainAlpha)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val ptSize = 1.6.dp.toPx()
                                if (lightCount > 0) {
                                    drawPoints(
                                        points = ArrayList<Offset>(lightCount).apply {
                                            for (i in 0 until lightCount) add(Offset(lightNorm[i].x * w, lightNorm[i].y * h))
                                        },
                                        pointMode = PointMode.Points,
                                        color = lightGrain,
                                        strokeWidth = ptSize,
                                        cap = StrokeCap.Round
                                    )
                                }
                                if (darkCount > 0) {
                                    drawPoints(
                                        points = ArrayList<Offset>(darkCount).apply {
                                            for (i in 0 until darkCount) add(Offset(darkNorm[i].x * w, darkNorm[i].y * h))
                                        },
                                        pointMode = PointMode.Points,
                                        color = darkGrain,
                                        strokeWidth = ptSize,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    if (!isComparingOriginal && frame.isPolaroid) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = currentRecipe.caption.ifBlank { dateLabel },
                            fontFamily = EditorialSerif,
                            fontSize = 18.sp,
                            color = ObsidianStage.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (!isComparingOriginal && frame.isContactSheet) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "VIEWFINDER · ${selectedFilm.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PewterMeta
                            )
                            Text(
                                text = "01A  $dateLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = PewterMeta
                            )
                        }
                    }
                }

                // Hold-to-compare badge
                if (isComparingOriginal) {
                    Surface(
                        color = ObsidianStage.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "ORIGINAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (hasLockedSelection) {
                    Surface(
                        onClick = { onOpenPaywall("Viewfinder Pro") },
                        color = ObsidianStage.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, OpticalVermilion.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = OpticalVermilion,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "PREVIEWING PRO LOOK · TAP TO UNLOCK",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalkText
                            )
                        }
                    }
                }
            }
        }

        // ── Active Tool Drawer ──────────────────────────────────────────────────
        Surface(
            color = MatteCarbon,
            border = BorderStroke(1.dp, HairlineDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 8 }) togetherWith fadeOut(tween(100))
                    },
                    label = "editor_drawer"
                ) { tab ->
                    when (tab) {
                        EditorTab.FILM -> FilmDrawer(
                            thumbBitmap = thumbImageBitmap,
                            recipe = currentRecipe,
                            isPro = isPro,
                            onSelectFilm = { film ->
                                pushRecipe(
                                    currentRecipe.copy(
                                        filmId = film.id,
                                        filmIntensity = if (film.id == "original") 0f else 0.88f,
                                        grain = film.defaultGrain,
                                        vignette = film.defaultVignette,
                                        contrast = film.defaultContrast,
                                        warmth = film.defaultWarmth
                                    )
                                )
                            },
                            onIntensityChange = { value ->
                                currentRecipe = currentRecipe.copy(filmIntensity = value)
                            }
                        )

                        EditorTab.ADJUST -> AdjustDrawer(
                            selectedParam = selectedParam,
                            recipe = currentRecipe,
                            onSelectParam = { selectedParam = it },
                            onValueChange = { param, value ->
                                currentRecipe = updateParam(currentRecipe, param, value)
                            },
                            onResetParam = { param ->
                                pushRecipe(updateParam(currentRecipe, param, 0f))
                            }
                        )

                        EditorTab.FRAMES -> FramesDrawer(
                            recipe = currentRecipe,
                            isPro = isPro,
                            onSelectFrame = { frameId ->
                                pushRecipe(currentRecipe.copy(frameId = frameId))
                            },
                            onCaptionChange = { text ->
                                currentRecipe = currentRecipe.copy(caption = text)
                            }
                        )

                        EditorTab.CROP -> CropDrawer(
                            recipe = currentRecipe,
                            onSelectAspect = { aspect ->
                                pushRecipe(currentRecipe.copy(cropAspect = aspect))
                            },
                            onStraightenChange = { deg ->
                                currentRecipe = currentRecipe.copy(straightenDegrees = deg)
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Bottom Tool Switcher Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EditorTabButton(
                        label = "Film",
                        icon = Icons.Outlined.AutoFixHigh,
                        selected = activeTab == EditorTab.FILM,
                        testTag = "editor_tab_film",
                        onClick = { activeTab = EditorTab.FILM }
                    )
                    EditorTabButton(
                        label = "Adjust",
                        icon = Icons.Outlined.Tune,
                        selected = activeTab == EditorTab.ADJUST,
                        testTag = "editor_tab_adjust",
                        onClick = { activeTab = EditorTab.ADJUST }
                    )
                    EditorTabButton(
                        label = "Frames",
                        icon = Icons.Outlined.FilterFrames,
                        selected = activeTab == EditorTab.FRAMES,
                        testTag = "editor_tab_frames",
                        onClick = { activeTab = EditorTab.FRAMES }
                    )
                    EditorTabButton(
                        label = "Crop",
                        icon = Icons.Outlined.Crop,
                        selected = activeTab == EditorTab.CROP,
                        testTag = "editor_tab_crop",
                        onClick = { activeTab = EditorTab.CROP }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilmDrawer(
    thumbBitmap: ImageBitmap?,
    recipe: EditRecipe,
    isPro: Boolean,
    onSelectFilm: (com.example.data.FilmStock) -> Unit,
    onIntensityChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilmCatalog.films.forEach { film ->
                val selected = recipe.filmId == film.id
                val locked = film.isPro && !isPro
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clickable { onSelectFilm(film) }
                        .testTag("film_${film.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) OpticalVermilion else HairlineDark,
                                shape = RoundedCornerShape(3.dp)
                            )
                            .background(ElevatedGraphite)
                    ) {
                        if (thumbBitmap != null) {
                            val filter = remember(film.id) {
                                ColorFilter.colorMatrix(ImageEngine.buildFilmPreviewColorMatrix(film))
                            }
                            Image(
                                bitmap = thumbBitmap,
                                contentDescription = film.name,
                                colorFilter = filter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (locked) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(16.dp)
                                    .background(ObsidianStage.copy(alpha = 0.85f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Pro film stock",
                                    tint = ChalkText,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                        Text(
                            text = film.code,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = ChalkText,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .background(ObsidianStage.copy(alpha = 0.72f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = film.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ChalkText else PewterMeta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (recipe.filmId != "original") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "INTENSITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = PewterMeta
                )
                Slider(
                    value = recipe.filmIntensity,
                    onValueChange = onIntensityChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ChalkText,
                        activeTrackColor = ChalkText,
                        inactiveTrackColor = HairlineDark
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(recipe.filmIntensity * 100).roundToInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChalkText,
                    modifier = Modifier.width(30.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun AdjustDrawer(
    selectedParam: AdjustParam,
    recipe: EditRecipe,
    onSelectParam: (AdjustParam) -> Unit,
    onValueChange: (AdjustParam, Float) -> Unit,
    onResetParam: (AdjustParam) -> Unit
) {
    val currentVal = readParam(recipe, selectedParam)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdjustParam.entries.forEach { param ->
                val v = readParam(recipe, param)
                val selected = param == selectedParam
                val isModified = abs(v) > 0.01f
                val badgeText = if (param == AdjustParam.EXPOSURE) {
                    com.example.ui.components.formatEvCompact(v)
                } else {
                    val pct = (v * 100f).roundToInt()
                    if (pct > 0 && !param.isPositiveOnly) "+$pct" else "$pct"
                }

                Surface(
                    onClick = { onSelectParam(param) },
                    color = if (selected) ElevatedGraphite else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            selected -> com.example.ui.theme.ScanGold
                            isModified -> ChalkText.copy(alpha = 0.45f)
                            else -> HairlineDark
                        }
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = when {
                                isModified -> com.example.ui.theme.ScanGold
                                selected -> ChalkText
                                else -> PewterMeta
                            }
                        )
                        Text(
                            text = param.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (selected) ChalkText else PewterMeta
                        )
                    }
                }
            }
        }

        com.example.ui.components.PrecisionTickRuler(
            label = selectedParam.label,
            value = currentVal,
            minValue = if (selectedParam.isPositiveOnly) 0f else -1f,
            maxValue = 1f,
            displayFormatter = { v ->
                if (selectedParam == AdjustParam.EXPOSURE) {
                    com.example.ui.components.formatEv(v)
                } else {
                    com.example.ui.components.formatSignedPercent(v)
                }
            },
            onValueChange = { onValueChange(selectedParam, it) },
            onReset = { onResetParam(selectedParam) }
        )
    }
}

@Composable
private fun FramesDrawer(
    recipe: EditRecipe,
    isPro: Boolean,
    onSelectFrame: (String) -> Unit,
    onCaptionChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilmCatalog.frames.forEach { frame ->
                val selected = recipe.frameId == frame.id
                val locked = frame.isPro && !isPro
                Surface(
                    onClick = { onSelectFrame(frame.id) },
                    color = if (selected) ElevatedGraphite else Color.Transparent,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) OpticalVermilion else HairlineDark
                    ),
                    modifier = Modifier
                        .width(86.dp)
                        .testTag("frame_${frame.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 46.dp)
                                .background(
                                    when {
                                        frame.id == "none" -> ElevatedGraphite
                                        frame.isDark -> MuseumMatCharcoal
                                        frame.isPolaroid -> PolaroidPaper
                                        else -> MuseumMatWhite
                                    },
                                    RoundedCornerShape(1.dp)
                                )
                                .border(0.5.dp, HairlineDark, RoundedCornerShape(1.dp))
                                .padding(
                                    start = if (frame.id == "none") 0.dp else 5.dp,
                                    end = if (frame.id == "none") 0.dp else 5.dp,
                                    top = if (frame.id == "none") 0.dp else 5.dp,
                                    bottom = when {
                                        frame.id == "none" -> 0.dp
                                        frame.isPolaroid -> 12.dp
                                        else -> 5.dp
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(PewterMeta.copy(alpha = 0.48f))
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (locked) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Pro frame",
                                    tint = PewterMeta,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Text(
                                text = frame.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ChalkText else PewterMeta,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (recipe.frameId == "polaroid") {
            OutlinedTextField(
                value = recipe.caption,
                onValueChange = { if (it.length <= 36) onCaptionChange(it) },
                placeholder = { Text("Add editorial caption or date…", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ChalkText,
                    unfocusedBorderColor = HairlineDark,
                    focusedTextColor = ChalkText,
                    unfocusedTextColor = ChalkText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun CropDrawer(
    recipe: EditRecipe,
    onSelectAspect: (String) -> Unit,
    onStraightenChange: (Float) -> Unit
) {
    val aspects = listOf("ORIG", "4:5", "3:4", "1:1", "3:2", "16:9")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            aspects.forEach { aspect ->
                val selected = recipe.cropAspect == aspect
                Surface(
                    onClick = { onSelectAspect(aspect) },
                    color = if (selected) ChalkText else Color.Transparent,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, if (selected) ChalkText else HairlineDark),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = aspect,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ObsidianStage else PewterMeta
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "LEVEL",
                style = MaterialTheme.typography.labelSmall,
                color = PewterMeta
            )
            Slider(
                value = recipe.straightenDegrees,
                onValueChange = onStraightenChange,
                valueRange = -15f..15f,
                colors = SliderDefaults.colors(
                    thumbColor = ChalkText,
                    activeTrackColor = ChalkText,
                    inactiveTrackColor = HairlineDark
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${String.format("%.1f", recipe.straightenDegrees)}°",
                style = MaterialTheme.typography.labelMedium,
                color = ChalkText,
                modifier = Modifier.width(46.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun EditorTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) ChalkText else PewterMeta,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ChalkText else PewterMeta,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
        if (selected) {
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(OpticalVermilion, CircleShape)
            )
        }
    }
}

private fun readParam(recipe: EditRecipe, param: AdjustParam): Float = when (param) {
    AdjustParam.EXPOSURE -> recipe.exposure
    AdjustParam.CONTRAST -> recipe.contrast
    AdjustParam.HIGHLIGHTS -> recipe.highlights
    AdjustParam.SHADOWS -> recipe.shadows
    AdjustParam.WARMTH -> recipe.warmth
    AdjustParam.SATURATION -> recipe.saturation
    AdjustParam.VIGNETTE -> recipe.vignette
    AdjustParam.GRAIN -> recipe.grain
}

private fun updateParam(recipe: EditRecipe, param: AdjustParam, value: Float): EditRecipe = when (param) {
    AdjustParam.EXPOSURE -> recipe.copy(exposure = value)
    AdjustParam.CONTRAST -> recipe.copy(contrast = value)
    AdjustParam.HIGHLIGHTS -> recipe.copy(highlights = value)
    AdjustParam.SHADOWS -> recipe.copy(shadows = value)
    AdjustParam.WARMTH -> recipe.copy(warmth = value)
    AdjustParam.SATURATION -> recipe.copy(saturation = value)
    AdjustParam.VIGNETTE -> recipe.copy(vignette = value)
    AdjustParam.GRAIN -> recipe.copy(grain = value)
}
