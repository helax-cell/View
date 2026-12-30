package com.example.ui.viewfinder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.util.Log
import android.util.Size
import android.view.Display
import android.view.HapticFeedbackConstants
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.AppPreferences
import com.example.data.AspectPreset
import com.example.data.EditRecipe
import com.example.data.FilmCatalog
import com.example.data.GridStyle
import com.example.data.ImageEngine
import com.example.data.NormalizedRect
import com.example.data.PhotoRecord
import com.example.ui.ScanUiState
import com.example.ui.components.ArcZoomDial
import com.example.ui.components.PrecisionTickRuler
import com.example.ui.components.formatEv
import com.example.ui.components.formatEvCompact
import com.example.ui.components.formatSignedPercent
import com.example.ui.theme.ChalkText
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.MatteCarbon
import com.example.ui.theme.ObsidianStage
import com.example.ui.theme.OpticalVermilion
import com.example.ui.theme.PewterMeta
import com.example.ui.theme.ScanGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

private enum class ViewfinderDockMode(val label: String) {
    SCAN("SCAN"),
    ZOOM("ZOOM"),
    PRO("PRO"),
    DRAW("DRAW")
}

private enum class ProAdjustMetric(val label: String, val isPositiveOnly: Boolean = false) {
    BRIGHTNESS("EV"),
    CONTRAST("CONTRAST"),
    WARMTH("WARMTH"),
    SATURATION("COLOR"),
    GRAIN("GRAIN", true)
}

private val FLUID_SPRING = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

@Composable
fun ViewfinderScreen(
    preferences: AppPreferences,
    scanState: ScanUiState,
    activeSceneIndex: Int,
    customFrame: NormalizedRect?,
    useLiveCamera: Boolean,
    latestPhoto: PhotoRecord?,
    isSaving: Boolean,
    onToggleLiveCamera: (Boolean) -> Unit,
    onSelectScene: (Int) -> Unit,
    onCustomFrameChanged: (NormalizedRect?) -> Unit,
    onClearGuidance: () -> Unit,
    onScanSampleAi: () -> Unit,
    onApplySamplePreset: () -> Unit,
    onScanLiveBitmap: (Bitmap) -> Unit,
    onCaptureSample: (
        aspectLabel: String,
        zoom: Float,
        frameRect: NormalizedRect?,
        autoExposure: Float,
        autoContrast: Float,
        autoWarmth: Float,
        autoSaturation: Float,
        autoGrain: Float
    ) -> Unit,
    onCaptureLiveBitmap: (
        bitmap: Bitmap,
        aspectLabel: String,
        frameRect: NormalizedRect?,
        autoExposure: Float,
        autoContrast: Float,
        autoWarmth: Float,
        autoSaturation: Float,
        autoGrain: Float
    ) -> Unit,
    onImportUri: (Uri) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAutoRequestedPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) onToggleLiveCamera(true)
    }

    LaunchedEffect(useLiveCamera, hasCameraPermission) {
        if (useLiveCamera && !hasCameraPermission && !hasAutoRequestedPermission) {
            hasAutoRequestedPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportUri(uri)
    }

    var aspectPreset by remember(preferences.defaultAspect) { mutableStateOf(preferences.defaultAspect) }
    var gridStyle by remember(preferences.defaultGrid) { mutableStateOf(preferences.defaultGrid) }
    var dockMode by remember { mutableStateOf(ViewfinderDockMode.SCAN) }
    var activeMetric by remember { mutableStateOf(ProAdjustMetric.BRIGHTNESS) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }

    // Camera optical state (1:1 instant drag, spring-smoothed for auto-zoom/presets)
    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var isZoomDragging by remember { mutableStateOf(false) }
    var isProDragging by remember { mutableStateOf(false) }
    var hardwareMinZoom by remember { mutableFloatStateOf(1.0f) }
    var hardwareMaxZoom by remember { mutableFloatStateOf(5.0f) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var hasMultipleCameras by remember { mutableStateOf(true) }
    var hasExposureControl by remember { mutableStateOf(false) }
    var lastSentZoom by remember { mutableFloatStateOf(-1f) }
    var lastSentExpIdx by remember { mutableIntStateOf(Int.MIN_VALUE) }
    var panTargetX by remember { mutableFloatStateOf(0f) }
    var panTargetY by remember { mutableFloatStateOf(0f) }
    var exposureVal by remember { mutableFloatStateOf(0f) }
    var contrastVal by remember { mutableFloatStateOf(0f) }
    var warmthVal by remember { mutableFloatStateOf(0f) }
    var saturationVal by remember { mutableFloatStateOf(0f) }
    var grainVal by remember { mutableFloatStateOf(0f) }
    var isAutoLocked by remember { mutableStateOf(false) }

    var flashAlpha by remember { mutableFloatStateOf(0f) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }

    var tapFocusCenter by remember { mutableStateOf<Offset?>(null) }
    val tapFocusProgress = remember { Animatable(0f) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val pendingAiFrame = remember { AtomicBoolean(false) }
    val pendingAiCallback = remember { AtomicReference<((Bitmap) -> Unit)?>(null) }

    val tiltDegreesState = rememberHorizonTiltDegreesState(context)

    val shutterInteraction = remember { MutableInteractionSource() }
    val shutterPressed by shutterInteraction.collectIsPressedAsState()
    val shutterScale by animateFloatAsState(
        targetValue = if (shutterPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "shutter_bounce"
    )

    val springZoom by animateFloatAsState(targetValue = zoomRatio, animationSpec = FLUID_SPRING, label = "vf_zoom")
    val animatedZoom = if (isZoomDragging) zoomRatio else springZoom
    val animatedPanX by animateFloatAsState(targetValue = panTargetX, animationSpec = FLUID_SPRING, label = "vf_pan_x")
    val animatedPanY by animateFloatAsState(targetValue = panTargetY, animationSpec = FLUID_SPRING, label = "vf_pan_y")
    val springExposure by animateFloatAsState(targetValue = exposureVal, animationSpec = FLUID_SPRING, label = "vf_exp")
    val springContrast by animateFloatAsState(targetValue = contrastVal, animationSpec = FLUID_SPRING, label = "vf_con")
    val springWarmth by animateFloatAsState(targetValue = warmthVal, animationSpec = FLUID_SPRING, label = "vf_warm")
    val springSaturation by animateFloatAsState(targetValue = saturationVal, animationSpec = FLUID_SPRING, label = "vf_sat")

    // Bypass spring delay during live Pro ruler drag for instant 0ms response.
    val effExposure = if (isProDragging) exposureVal else springExposure
    val effContrast = if (isProDragging) contrastVal else springContrast
    val effWarmth = if (isProDragging) warmthVal else springWarmth
    val effSaturation = if (isProDragging) saturationVal else springSaturation

    val liveAutoColorFilter = remember(effExposure, effContrast, effWarmth, effSaturation) {
        if (abs(effExposure) < 0.005f &&
            abs(effContrast) < 0.005f &&
            abs(effWarmth) < 0.005f &&
            abs(effSaturation) < 0.005f
        ) {
            null
        } else {
            ColorFilter.colorMatrix(
                ImageEngine.buildComposeColorMatrix(
                    EditRecipe(
                        filmId = "original",
                        filmIntensity = 0f,
                        exposure = effExposure,
                        contrast = effContrast,
                        warmth = effWarmth,
                        saturation = effSaturation
                    )
                )
            )
        }
    }

    LaunchedEffect(flashAlpha) {
        if (flashAlpha > 0f) {
            delay(80)
            flashAlpha = 0f
        }
    }

    LaunchedEffect(activeSceneIndex, useLiveCamera, lensFacing) {
        zoomRatio = 1.0f
        panTargetX = 0f
        panTargetY = 0f
        exposureVal = 0f
        contrastVal = 0f
        warmthVal = 0f
        saturationVal = 0f
        grainVal = 0f
        isAutoLocked = false
        isZoomDragging = false
        isProDragging = false
        lastSentZoom = -1f
        lastSentExpIdx = Int.MIN_VALUE
        if (!useLiveCamera) {
            hardwareMinZoom = 1.0f
            hardwareMaxZoom = 5.0f
            hasFlashUnit = false
            isTorchEnabled = false
            hasExposureControl = false
        }
    }

    // Observe actual phone camera optical zoom range & torch state across devices
    DisposableEffect(cameraRef, lifecycleOwner, useLiveCamera) {
        val cam = cameraRef
        if (!useLiveCamera || cam == null) {
            return@DisposableEffect onDispose {}
        }
        val zoomObserver = androidx.lifecycle.Observer<androidx.camera.core.ZoomState> { zs ->
            if (zs != null) {
                hardwareMinZoom = zs.minZoomRatio.coerceAtLeast(0.5f)
                hardwareMaxZoom = zs.maxZoomRatio.coerceIn(1.5f, 10.0f)
            }
        }
        val torchObserver = androidx.lifecycle.Observer<Int> { state ->
            isTorchEnabled = state == androidx.camera.core.TorchState.ON
        }
        cam.cameraInfo.zoomState.observe(lifecycleOwner, zoomObserver)
        cam.cameraInfo.torchState.observe(lifecycleOwner, torchObserver)
        onDispose {
            cam.cameraInfo.zoomState.removeObserver(zoomObserver)
            cam.cameraInfo.torchState.removeObserver(torchObserver)
        }
    }

    fun applyZoomImmediate(target: Float) {
        val clamped = target.coerceIn(hardwareMinZoom, hardwareMaxZoom)
        zoomRatio = clamped
        if (useLiveCamera && abs(clamped - lastSentZoom) >= 0.008f) {
            lastSentZoom = clamped
            cameraRef?.cameraControl?.setZoomRatio(clamped)
        }
    }

    fun applyExposureImmediate(target: Float) {
        exposureVal = target
        val cam = cameraRef ?: return
        if (!useLiveCamera || !hasExposureControl) return
        val expState = cam.cameraInfo.exposureState
        if (expState.isExposureCompensationSupported) {
            val range = expState.exposureCompensationRange
            val targetIdx = (target * range.upper).roundToInt().coerceIn(range.lower, range.upper)
            if (targetIdx != lastSentExpIdx) {
                lastSentExpIdx = targetIdx
                cam.cameraControl.setExposureCompensationIndex(targetIdx)
            }
        }
    }

    fun toggleTorch() {
        val cam = cameraRef ?: return
        if (!hasFlashUnit || !useLiveCamera) return
        val next = !isTorchEnabled
        isTorchEnabled = next
        if (preferences.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        cam.cameraControl.enableTorch(next)
    }

    fun triggerLiveAiScan() {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        val pv = previewViewRef
        val raw = runCatching { pv?.bitmap }.getOrNull()
        if (raw != null && raw.width > 16 && raw.height > 16) {
            scope.launch {
                val compact = withContext(Dispatchers.Default) {
                    downscaleForFastAi(raw, maxSide = 384)
                }
                if (compact != null) {
                    onScanLiveBitmap(compact)
                } else {
                    pendingAiCallback.set(onScanLiveBitmap)
                    pendingAiFrame.set(true)
                }
            }
        } else {
            // Fallback to compact ImageAnalysis next frame when PreviewView GPU bitmap isn't ready yet
            pendingAiCallback.set(onScanLiveBitmap)
            pendingAiFrame.set(true)
        }
    }

    val activeScene = FilmCatalog.sampleScenes[activeSceneIndex.coerceIn(0, FilmCatalog.sampleScenes.lastIndex)]
    val analysis = (scanState as? ScanUiState.Success)?.analysis
    val activeFrame = customFrame ?: analysis?.targetFrame

    val targetZoom = analysis?.targetZoom
    val isZoomAligned by remember(zoomRatio, targetZoom) {
        derivedStateOf { targetZoom == null || abs(zoomRatio - targetZoom) <= 0.18f }
    }
    val isFrameLocked by remember(isAutoLocked, analysis, isZoomAligned) {
        derivedStateOf { isAutoLocked || (analysis != null && isZoomAligned) }
    }

    LaunchedEffect(analysis?.compositionScore, analysis?.isLiveAi) {
        if (analysis?.isPerfectScene == true && preferences.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun lockIntoTargetFrame(frame: NormalizedRect, tapNormalized: Offset = Offset(frame.centerX, frame.centerY)) {
        val desiredZoom = analysis?.targetZoom
            ?: (1f / maxOf(frame.width, frame.height)).coerceIn(1.25f, 3.2f)

        isZoomDragging = false
        applyZoomImmediate(desiredZoom)
        panTargetX = (0.5f - frame.centerX).coerceIn(-0.42f, 0.42f)
        panTargetY = (0.5f - frame.centerY).coerceIn(-0.42f, 0.42f)

        applyExposureImmediate(analysis?.recommendedExposure ?: 0.08f)
        contrastVal = analysis?.recommendedContrast ?: 0.14f
        warmthVal = analysis?.recommendedWarmth ?: 0.0f
        isAutoLocked = true

        val cam = cameraRef
        val pv = previewViewRef
        if (useLiveCamera && cam != null && pv != null && pv.width > 0 && pv.height > 0) {
            runCatching {
                val point = pv.meteringPointFactory.createPoint(
                    tapNormalized.x * pv.width,
                    tapNormalized.y * pv.height
                )
                val action = FocusMeteringAction.Builder(
                    point,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
                ).setAutoCancelDuration(4, TimeUnit.SECONDS).build()
                cam.cameraControl.startFocusAndMetering(action)
            }
        }

        if (preferences.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        }

        tapFocusCenter = tapNormalized
        scope.launch {
            tapFocusProgress.snapTo(0.01f)
            tapFocusProgress.animateTo(1f, animationSpec = tween(durationMillis = 480))
            tapFocusCenter = null
        }
    }

    fun resetAutoLock() {
        isZoomDragging = false
        applyZoomImmediate(1.0f.coerceIn(hardwareMinZoom, hardwareMaxZoom))
        panTargetX = 0f
        panTargetY = 0f
        applyExposureImmediate(0f)
        contrastVal = 0f
        warmthVal = 0f
        saturationVal = 0f
        grainVal = 0f
        isAutoLocked = false
    }

    fun triggerFlipCamera() {
        if (useLiveCamera && hasCameraPermission && !hasMultipleCameras) return
        if (preferences.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        if (isTorchEnabled) {
            isTorchEnabled = false
            cameraRef?.cameraControl?.enableTorch(false)
        }
        onClearGuidance()
        if (!useLiveCamera) {
            lensFacing = CameraSelector.LENS_FACING_FRONT
            if (hasCameraPermission) onToggleLiveCamera(true)
            else permissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
        }
    }

    val readMetric: (ProAdjustMetric) -> Float = { metric ->
        when (metric) {
            ProAdjustMetric.BRIGHTNESS -> exposureVal
            ProAdjustMetric.CONTRAST -> contrastVal
            ProAdjustMetric.WARMTH -> warmthVal
            ProAdjustMetric.SATURATION -> saturationVal
            ProAdjustMetric.GRAIN -> grainVal
        }
    }

    val writeMetric: (ProAdjustMetric, Float) -> Unit = { metric, v ->
        when (metric) {
            ProAdjustMetric.BRIGHTNESS -> applyExposureImmediate(v)
            ProAdjustMetric.CONTRAST -> contrastVal = v
            ProAdjustMetric.WARMTH -> warmthVal = v
            ProAdjustMetric.SATURATION -> saturationVal = v
            ProAdjustMetric.GRAIN -> grainVal = v
        }
    }

    val latestZoomRatio by rememberUpdatedState(zoomRatio)
    val latestApplyZoom by rememberUpdatedState<(Float) -> Unit>({ target ->
        applyZoomImmediate(target)
        if (target <= 1.02f) {
            panTargetX = 0f
            panTargetY = 0f
            isAutoLocked = false
        }
    })
    val latestHaptics by rememberUpdatedState(preferences.hapticsEnabled)

    // ── FULL-BLEED CLEAN VIEWFINDER LAYOUT ───────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianStage)
    ) {
        // 1. Live Full-Bleed Camera / Sample Scene Stage
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { stageSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var pinching = false
                        var pinchZoom = 1f
                        try {
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    if (!pinching) {
                                        pinching = true
                                        pinchZoom = latestZoomRatio
                                        isZoomDragging = true
                                        isProDragging = false
                                        dockMode = ViewfinderDockMode.ZOOM
                                        if (latestHaptics) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                    if (abs(zoomChange - 1f) > 0.0005f) {
                                        pinchZoom = (pinchZoom * zoomChange).coerceIn(hardwareMinZoom, hardwareMaxZoom)
                                        latestApplyZoom(pinchZoom)
                                    }
                                    event.changes.forEach { change ->
                                        if (change.positionChanged()) change.consume()
                                    }
                                } else if (pinching) {
                                    pinching = false
                                    isZoomDragging = false
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            if (pinching) {
                                isZoomDragging = false
                            }
                        }
                    }
                }
                .pointerInput(activeFrame, analysis, stageSize, dockMode) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            if (stageSize.width <= 0 || stageSize.height <= 0) return@detectTapGestures
                            val nx = (tapOffset.x / stageSize.width).coerceIn(0f, 1f)
                            val ny = (tapOffset.y / stageSize.height).coerceIn(0f, 1f)
                            val frame = activeFrame
                            if (frame != null) {
                                val pad = 0.04f
                                val inside = nx in (frame.left - pad)..(frame.right + pad) &&
                                    ny in (frame.top - pad)..(frame.bottom + pad)
                                if (inside) {
                                    lockIntoTargetFrame(frame, Offset(nx, ny))
                                } else if (isAutoLocked) {
                                    resetAutoLock()
                                }
                            } else if (dockMode == ViewfinderDockMode.SCAN) {
                                val miniFrame = NormalizedRect(
                                    left = (nx - 0.30f).coerceIn(0f, 0.4f),
                                    top = (ny - 0.30f).coerceIn(0f, 0.4f),
                                    right = (nx + 0.30f).coerceIn(0.6f, 1f),
                                    bottom = (ny + 0.30f).coerceIn(0.6f, 1f)
                                )
                                lockIntoTargetFrame(miniFrame, Offset(nx, ny))
                            }
                        },
                        onDoubleTap = {
                            if (isAutoLocked || zoomRatio > 1.05f) {
                                resetAutoLock()
                            }
                        }
                    )
                }
                .pointerInput(dockMode, stageSize) {
                    if (dockMode != ViewfinderDockMode.DRAW) return@pointerInput
                    detectDragGestures(
                        onDragStart = { start ->
                            dragStart = start
                            isAutoLocked = false
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val s = dragStart ?: return@detectDragGestures
                            if (stageSize.width <= 0 || stageSize.height <= 0) return@detectDragGestures
                            val cur = change.position
                            val l = (minOf(s.x, cur.x) / stageSize.width).coerceIn(0f, 1f)
                            val t = (minOf(s.y, cur.y) / stageSize.height).coerceIn(0f, 1f)
                            val r = (maxOf(s.x, cur.x) / stageSize.width).coerceIn(0f, 1f)
                            val b = (maxOf(s.y, cur.y) / stageSize.height).coerceIn(0f, 1f)
                            if (r - l > 0.08f && b - t > 0.08f) {
                                onCustomFrameChanged(NormalizedRect(l, t, r, b))
                            }
                        },
                        onDragEnd = { dragStart = null },
                        onDragCancel = { dragStart = null }
                    )
                }
        ) {
            if (useLiveCamera) {
                if (hasCameraPermission) {
                    LiveCameraPreview(
                        lifecycleOwner = lifecycleOwner,
                        lensFacing = lensFacing,
                        pendingAiFrame = pendingAiFrame,
                        pendingAiCallback = pendingAiCallback,
                        modifier = Modifier.fillMaxSize(),
                        onCameraReady = { camera, capture, previewView, multipleLenses ->
                            cameraRef = camera
                            imageCaptureRef = capture
                            previewViewRef = previewView
                            hasMultipleCameras = multipleLenses
                            hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                            isTorchEnabled = false
                            hasExposureControl = camera.cameraInfo.exposureState.isExposureCompensationSupported
                            val zs = camera.cameraInfo.zoomState.value
                            if (zs != null) {
                                hardwareMinZoom = zs.minZoomRatio.coerceAtLeast(0.5f)
                                hardwareMaxZoom = zs.maxZoomRatio.coerceIn(1.5f, 10.0f)
                            }
                            camera.cameraControl.setZoomRatio(zoomRatio.coerceIn(hardwareMinZoom, hardwareMaxZoom))
                        }
                    )
                } else {
                    CameraPermissionCard(
                        onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onUseSamples = { onToggleLiveCamera(false) }
                    )
                }
            } else {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(activeScene.drawableRes)
                } else null

                AsyncImage(
                    model = activeScene.drawableRes,
                    contentDescription = activeScene.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    colorFilter = liveAutoColorFilter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedZoom
                            scaleY = animatedZoom
                            val maxTx = ((animatedZoom - 1f) * size.width) / 2f
                            val maxTy = ((animatedZoom - 1f) * size.height) / 2f
                            translationX = (animatedPanX * size.width * animatedZoom).coerceIn(-maxTx, maxTx)
                            translationY = (animatedPanY * size.height * animatedZoom).coerceIn(-maxTy, maxTy)
                        }
                )
            }

            // Delicate top & bottom scrims for crisp floating controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ObsidianStage.copy(alpha = 0.56f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, ObsidianStage.copy(alpha = 0.90f))
                        )
                    )
            )

            ViewfinderGridOverlay(gridStyle = gridStyle)
            HorizonLevelOverlay(tiltDegreesProvider = { tiltDegreesState.value })

            // Glowing golden rounded frame box & floating label pill
            if (activeFrame != null && !isAutoLocked) {
                FramingReticleOverlay(
                    frame = activeFrame,
                    isLocked = isFrameLocked,
                    isAutoZoomed = false
                )

                val labelText = analysis?.subject?.lowercase() ?: "tap to zoom"
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                val tagX = (activeFrame.left * wPx).roundToInt().coerceIn(24, (wPx * 0.48f).roundToInt().coerceAtLeast(24))
                val tagY = ((activeFrame.top * hPx) - 108f).roundToInt().coerceAtLeast(180)
                Surface(
                    onClick = { lockIntoTargetFrame(activeFrame) },
                    color = ObsidianStage.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ScanGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .offset { IntOffset(tagX, tagY) }
                        .minimumInteractiveComponentSize()
                        .testTag("frame_label_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = ChalkText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(12.dp)
                                .background(ChalkText.copy(alpha = 0.35f))
                        )
                        Icon(
                            imageVector = Icons.Outlined.SouthWest,
                            contentDescription = "Zoom into suggested view",
                            tint = ScanGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (activeFrame != null && isAutoLocked) {
                FramingReticleOverlay(
                    frame = NormalizedRect(0.04f, 0.08f, 0.96f, 0.78f),
                    isLocked = true,
                    isAutoZoomed = true
                )
            }

            TapFocusLockOverlay(
                centerNormalized = tapFocusCenter,
                progressProvider = { tapFocusProgress.value }
            )

            if (scanState is ScanUiState.Scanning) {
                ScanBeamOverlay()
            }

            if (flashAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = flashAlpha }
                        .background(ChalkText)
                )
            }
        }

        // 2. Minimal Floating Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = ObsidianStage.copy(alpha = 0.56f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ChalkText.copy(alpha = 0.16f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SourcePill(
                        label = "SAMPLE",
                        selected = !useLiveCamera,
                        testTag = "source_sample_button",
                        onClick = { onToggleLiveCamera(false) }
                    )
                    SourcePill(
                        label = "LIVE",
                        selected = useLiveCamera,
                        testTag = "source_live_button",
                        onClick = {
                            if (hasCameraPermission) onToggleLiveCamera(true)
                            else permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        val all = listOf(
                            AspectPreset.RATIO_4_5,
                            AspectPreset.RATIO_3_4,
                            AspectPreset.RATIO_1_1,
                            AspectPreset.RATIO_3_2
                        )
                        aspectPreset = all[(all.indexOf(aspectPreset) + 1) % all.size]
                    },
                    color = Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("aspect_ratio_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = aspectPreset.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = ChalkText
                        )
                    }
                }

                if (useLiveCamera && hasCameraPermission && hasFlashUnit) {
                    IconButton(
                        onClick = ::toggleTorch,
                        modifier = Modifier.testTag("flash_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isTorchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                            contentDescription = if (isTorchEnabled) "Turn flash off" else "Turn flash on",
                            tint = if (isTorchEnabled) ScanGold else ChalkText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val all = GridStyle.entries
                        gridStyle = all[(all.indexOf(gridStyle) + 1) % all.size]
                    },
                    modifier = Modifier.testTag("grid_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridOn,
                        contentDescription = "Cycle composition grid",
                        tint = if (gridStyle == GridStyle.OFF) PewterMeta else ChalkText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("import_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = "Import photo",
                        tint = ChalkText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Settings",
                        tint = ChalkText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 3. Top-Left Screenshot-Style Floating Status Pill
        val statusPillText = when {
            scanState is ScanUiState.Scanning -> "Scanning scene..."
            isAutoLocked -> "Locked · ${String.format("%.1f", zoomRatio)}×"
            scanState is ScanUiState.Success -> "Perfect shot found"
            scanState is ScanUiState.Error -> "Retry scan"
            dockMode == ViewfinderDockMode.DRAW -> "Draw a frame"
            else -> null
        }

        AnimatedVisibility(
            visible = statusPillText != null,
            enter = fadeIn(tween(200)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 16.dp)
        ) {
            Surface(
                onClick = {
                    if (isAutoLocked) resetAutoLock()
                    else if (activeFrame != null) lockIntoTargetFrame(activeFrame)
                    else if (scanState is ScanUiState.Error) {
                        if (useLiveCamera) triggerLiveAiScan() else onScanSampleAi()
                    }
                },
                color = ObsidianStage.copy(alpha = 0.84f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    1.2.dp,
                    if (isAutoLocked) OpticalVermilion else ScanGold
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("perfect_scene_alert")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(if (isAutoLocked) OpticalVermilion else ScanGold, CircleShape)
                    )
                    Text(
                        text = statusPillText.orEmpty(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ChalkText
                    )
                    if (activeFrame != null || isAutoLocked || scanState is ScanUiState.Error) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear frame",
                            tint = PewterMeta,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    resetAutoLock()
                                    onClearGuidance()
                                }
                        )
                    }
                }
            }
        }

        // 4. Clean Bottom Control Deck with Animated Drawers (Arc Zoom Dial, Numeric Pro Ruler, Scan Banner)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // GPU-composited contextual drawers (slide + fade avoids relayout jank over live camera!)
            AnimatedVisibility(
                visible = dockMode == ViewfinderDockMode.ZOOM,
                enter = fadeIn(tween(150)) + slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(110)) + slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(120)
                )
            ) {
                ArcZoomDial(
                    zoomRatio = zoomRatio,
                    minZoom = hardwareMinZoom,
                    maxZoom = hardwareMaxZoom,
                    hapticsEnabled = preferences.hapticsEnabled,
                    externalDragging = isZoomDragging,
                    onDragStateChange = { dragging -> isZoomDragging = dragging },
                    onZoomChange = { next ->
                        applyZoomImmediate(next)
                        if (next <= 1.02f) {
                            panTargetX = 0f
                            panTargetY = 0f
                            isAutoLocked = false
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = dockMode == ViewfinderDockMode.PRO,
                enter = fadeIn(tween(150)) + slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(110)) + slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(120)
                )
            ) {
                Surface(
                    color = ObsidianStage.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProAdjustMetric.entries.forEach { metric ->
                                val v = readMetric(metric)
                                val active = metric == activeMetric
                                val modified = abs(v) > 0.01f
                                val numLabel = if (metric == ProAdjustMetric.BRIGHTNESS) {
                                    formatEvCompact(v)
                                } else {
                                    formatSignedPercent(v)
                                }
                                Surface(
                                    onClick = {
                                        isProDragging = false
                                        activeMetric = metric
                                    },
                                    color = if (active) ElevatedGraphite else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            active -> ScanGold
                                            modified -> ChalkText.copy(alpha = 0.45f)
                                            else -> HairlineDark
                                        }
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pro_chip_${metric.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = numLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = if (modified) ScanGold else ChalkText
                                        )
                                        Text(
                                            text = metric.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (active) ChalkText else PewterMeta
                                        )
                                    }
                                }
                            }
                        }

                        PrecisionTickRuler(
                            label = if (activeMetric == ProAdjustMetric.BRIGHTNESS) "Brightness" else activeMetric.label,
                            value = readMetric(activeMetric),
                            minValue = if (activeMetric.isPositiveOnly) 0f else -1f,
                            maxValue = 1f,
                            displayFormatter = { v ->
                                if (activeMetric == ProAdjustMetric.BRIGHTNESS) formatEv(v)
                                else formatSignedPercent(v)
                            },
                            hapticsEnabled = preferences.hapticsEnabled,
                            onDragStateChange = { dragging -> isProDragging = dragging },
                            onValueChange = { v -> writeMetric(activeMetric, v) },
                            onReset = { writeMetric(activeMetric, 0f) }
                        )
                    }
                }
            }

            // Sample strip + Clean golden-outlined 2-line prompt banner when in SCAN / DRAW mode
            AnimatedVisibility(
                visible = dockMode == ViewfinderDockMode.SCAN || dockMode == ViewfinderDockMode.DRAW,
                enter = fadeIn(tween(150)) + slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(110)) + slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(120)
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!useLiveCamera) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilmCatalog.sampleScenes.forEachIndexed { idx, scene ->
                                val selected = idx == activeSceneIndex
                                Surface(
                                    onClick = { onSelectScene(idx) },
                                    color = ObsidianStage.copy(alpha = if (selected) 0.85f else 0.48f),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) ScanGold else ChalkText.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("sample_scene_${scene.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AsyncImage(
                                            model = scene.drawableRes,
                                            contentDescription = scene.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                        )
                                        Text(
                                            text = scene.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) ChalkText else PewterMeta
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val headlineText: String
                    val accentLine: String
                    when {
                        scanState is ScanUiState.Scanning -> {
                            headlineText = "Reading light & geometry"
                            accentLine = "Finding your best frame…"
                        }
                        scanState is ScanUiState.Error -> {
                            headlineText = scanState.message
                            accentLine = if (!useLiveCamera) "Tap here to retry or use preset" else "Tap here to retry scan"
                        }
                        isAutoLocked -> {
                            headlineText = "Zoomed & balanced (${formatEv(exposureVal)})"
                            accentLine = "Tap shutter to capture"
                        }
                        scanState is ScanUiState.Success -> {
                            headlineText = "Automatically found the"
                            accentLine = "best frame you missed"
                        }
                        dockMode == ViewfinderDockMode.DRAW -> {
                            headlineText = "Draw your own frame"
                            accentLine = "Drag around what caught your eye"
                        }
                        else -> {
                            headlineText = "Point at any ordinary spot"
                            accentLine = "Let Viewfinder scan the scene"
                        }
                    }

                    Surface(
                        onClick = {
                            when {
                                scanState is ScanUiState.Error -> {
                                    if (!useLiveCamera) onApplySamplePreset() else triggerLiveAiScan()
                                }
                                activeFrame != null && !isAutoLocked -> lockIntoTargetFrame(activeFrame)
                                isAutoLocked -> resetAutoLock()
                                useLiveCamera -> triggerLiveAiScan()
                                else -> onScanSampleAi()
                            }
                        },
                        color = ObsidianStage.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (isAutoLocked) OpticalVermilion.copy(alpha = 0.82f) else ScanGold.copy(alpha = 0.82f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_banner_card")
                    ) {
                        AnimatedContent(
                            targetState = headlineText to accentLine,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "banner_text"
                        ) { (top, bottom) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = top,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChalkText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = bottom,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isAutoLocked) OpticalVermilion else ScanGold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Sleek Screenshot-Style Mode Selector Strip: SCAN · ZOOM · PRO · DRAW
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewfinderDockMode.entries.forEach { mode ->
                    val selected = dockMode == mode
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) ScanGold else ChalkText.copy(alpha = 0.72f),
                        animationSpec = tween(160),
                        label = "dock_tab_color"
                    )
                    val label = if (mode == ViewfinderDockMode.ZOOM && abs(zoomRatio - 1.0f) > 0.04f) {
                        val tenths = (zoomRatio * 10f).roundToInt()
                        "${tenths / 10}.${tenths % 10}×"
                    } else mode.label

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (preferences.hapticsEnabled) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                isProDragging = false
                                isZoomDragging = false
                                dockMode = mode
                                if (mode == ViewfinderDockMode.DRAW) {
                                    resetAutoLock()
                                    onClearGuidance()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("dock_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                letterSpacing = 1.1.sp
                            ),
                            color = labelColor
                        )
                    }
                }
            }

            // Ultra-Clean Primary Shutter Row: Archive · Scan · Shutter · Flip · Reset/PRO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Archive Thumbnail
                Surface(
                    onClick = onOpenGallery,
                    shape = CircleShape,
                    color = ElevatedGraphite,
                    border = BorderStroke(1.5.dp, ChalkText.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("open_gallery_button")
                ) {
                    if (latestPhoto != null) {
                        val model: Any? = latestPhoto.editedFilePath?.let { File(it) }
                            ?: latestPhoto.filePath?.let { File(it) }
                            ?: FilmCatalog.sampleDrawableRes(latestPhoto.drawableKey)
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = "Open Gallery Archive",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = "Open Gallery",
                                tint = ChalkText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // AI Scan Quick Button
                DeckCircleButton(
                    icon = Icons.Outlined.AutoAwesome,
                    contentDescription = "Scan scene with AI",
                    highlighted = scanState is ScanUiState.Scanning,
                    testTag = "scan_trigger_button",
                    onClick = {
                        dockMode = ViewfinderDockMode.SCAN
                        resetAutoLock()
                        if (useLiveCamera) {
                            triggerLiveAiScan()
                        } else {
                            onScanSampleAi()
                        }
                    }
                )

                // Tactile Spring-Bounce Shutter Button
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .graphicsLayer {
                            scaleX = shutterScale
                            scaleY = shutterScale
                        }
                        .clip(CircleShape)
                        .border(
                            width = 2.5.dp,
                            color = when {
                                isAutoLocked -> OpticalVermilion
                                scanState is ScanUiState.Success -> ScanGold
                                else -> ChalkText.copy(alpha = 0.9f)
                            },
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = shutterInteraction,
                            indication = null,
                            enabled = !isSaving
                        ) {
                            if (preferences.hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            flashAlpha = 0.85f
                            if (useLiveCamera) {
                                captureFromCameraX(
                                    context = context,
                                    imageCapture = imageCaptureRef,
                                    previewFallback = previewViewRef,
                                    mirrorHorizontally = lensFacing == CameraSelector.LENS_FACING_FRONT,
                                    onResult = { bmp ->
                                        onCaptureLiveBitmap(
                                            bmp,
                                            aspectPreset.label,
                                            if (isAutoLocked) null else activeFrame,
                                            exposureVal,
                                            contrastVal,
                                            warmthVal,
                                            saturationVal,
                                            grainVal
                                        )
                                    }
                                )
                            } else {
                                onCaptureSample(
                                    aspectPreset.label,
                                    zoomRatio,
                                    activeFrame,
                                    exposureVal,
                                    contrastVal,
                                    warmthVal,
                                    saturationVal,
                                    grainVal
                                )
                            }
                        }
                        .testTag("shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .background(if (isSaving) PewterMeta else ChalkText, CircleShape)
                    )
                }

                // Front / Rear Camera Flip Button (shown only when device supports multiple lenses or on sample mode)
                if (!useLiveCamera || !hasCameraPermission || hasMultipleCameras) {
                    DeckCircleButton(
                        icon = Icons.Outlined.Cameraswitch,
                        contentDescription = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                            "Switch to rear camera"
                        } else {
                            "Switch to front camera"
                        },
                        highlighted = useLiveCamera && lensFacing == CameraSelector.LENS_FACING_FRONT,
                        testTag = "flip_camera_button",
                        onClick = ::triggerFlipCamera
                    )
                }

                // Quick Spacer / Pro Adjust Button
                DeckCircleButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = "Open Pro exposure and tone dials",
                    highlighted = dockMode == ViewfinderDockMode.PRO,
                    testTag = "quick_pro_button",
                    onClick = {
                        dockMode = if (dockMode == ViewfinderDockMode.PRO) ViewfinderDockMode.SCAN else ViewfinderDockMode.PRO
                    }
                )
            }
        }
    }
}

@Composable
private fun DeckCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "deck_btn_bounce"
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = if (highlighted) ScanGold.copy(alpha = 0.22f) else ObsidianStage.copy(alpha = 0.62f),
        border = BorderStroke(
            1.dp,
            if (highlighted) ScanGold else ChalkText.copy(alpha = 0.24f)
        ),
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) ScanGold else ChalkText,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun SourcePill(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) ChalkText else Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) ObsidianStage else ChalkText.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun CameraPermissionCard(
    onRequest: () -> Unit,
    onUseSamples: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteCarbon)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.CameraAlt,
            contentDescription = null,
            tint = ChalkText,
            modifier = Modifier.size(36.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Camera Access",
            style = MaterialTheme.typography.headlineMedium,
            color = ChalkText
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Enable camera access for live rear & selfie framing, or keep exploring curated sample scenes.",
            style = MaterialTheme.typography.bodySmall,
            color = PewterMeta,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRequest,
            colors = ButtonDefaults.buttonColors(containerColor = ChalkText, contentColor = ObsidianStage),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text("Enable Camera", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onUseSamples,
            border = BorderStroke(1.dp, HairlineDark),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text("Use Sample Scenes", style = MaterialTheme.typography.labelLarge, color = ChalkText)
        }
    }
}

@Composable
private fun LiveCameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    lensFacing: Int,
    pendingAiFrame: AtomicBoolean,
    pendingAiCallback: AtomicReference<((Bitmap) -> Unit)?>,
    modifier: Modifier = Modifier,
    onCameraReady: (Camera, ImageCapture, PreviewView, Boolean) -> Unit
) {
    val context = LocalContext.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(lensFacing, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                val hasBack = runCatching { cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
                val hasFront = runCatching { cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
                val multipleLenses = hasBack && hasFront

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                val analysisResolution = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(480, 640),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                        )
                    )
                    .build()
                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(analysisResolution)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    try {
                        if (pendingAiFrame.compareAndSet(true, false)) {
                            val upright = imageAnalysisProxyToBitmap(
                                imageProxy,
                                mirrorHorizontally = lensFacing == CameraSelector.LENS_FACING_FRONT,
                                maxSide = 384
                            )
                            val callback = pendingAiCallback.getAndSet(null)
                            if (upright != null && callback != null) {
                                mainExecutor.execute { callback(upright) }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("ViewfinderCamera", "AI frame grab failed", e)
                    } finally {
                        imageProxy.close()
                    }
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                val resolvedSelector = when {
                    cameraProvider.hasCamera(selector) -> selector
                    hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> selector
                }
                cameraProvider.unbindAll()
                val camera = try {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        resolvedSelector,
                        preview,
                        imageCapture,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.w("ViewfinderCamera", "3-stream bind unsupported; falling back to Preview + ImageCapture", e)
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        resolvedSelector,
                        preview,
                        imageCapture
                    )
                }
                onCameraReady(camera, imageCapture, previewView, multipleLenses)
            } catch (e: Exception) {
                Log.e("ViewfinderCamera", "CameraX bind failed for lensFacing=$lensFacing", e)
            }
        }, mainExecutor)
    }

    AndroidView(
        modifier = modifier,
        factory = { previewView }
    )
}

private fun downscaleForFastAi(source: Bitmap, maxSide: Int): Bitmap? {
    return runCatching {
        val safeSource = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            source.config == Bitmap.Config.HARDWARE
        ) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        val longest = maxOf(safeSource.width, safeSource.height)
        val result = if (longest > maxSide) {
            val scale = maxSide.toFloat() / longest.toFloat()
            val w = (safeSource.width * scale).roundToInt().coerceAtLeast(1)
            val h = (safeSource.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(safeSource, w, h, true)
        } else if (safeSource === source) {
            safeSource.copy(safeSource.config ?: Bitmap.Config.ARGB_8888, false)
        } else {
            safeSource
        }
        if (safeSource !== source && safeSource !== result && !safeSource.isRecycled) {
            safeSource.recycle()
        }
        result
    }.getOrNull()
}

private fun imageAnalysisProxyToBitmap(
    image: ImageProxy,
    mirrorHorizontally: Boolean,
    maxSide: Int = 384
): Bitmap? {
    val raw = runCatching { image.toBitmap() }.getOrNull() ?: return null
    val rot = image.imageInfo.rotationDegrees
    val longest = maxOf(raw.width, raw.height)
    val scale = if (longest > maxSide) maxSide.toFloat() / longest.toFloat() else 1f
    if (rot == 0 && !mirrorHorizontally && scale >= 0.999f) return raw
    val m = Matrix().apply {
        if (rot != 0) postRotate(rot.toFloat())
        if (scale < 0.999f || mirrorHorizontally) {
            postScale(if (mirrorHorizontally) -scale else scale, scale)
        }
    }
    val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    if (transformed !== raw) raw.recycle()
    return transformed
}

private fun captureFromCameraX(
    context: Context,
    imageCapture: ImageCapture?,
    previewFallback: PreviewView?,
    mirrorHorizontally: Boolean,
    onResult: (Bitmap) -> Unit
) {
    val fallbackBitmap = previewFallback?.bitmap
    if (imageCapture == null) {
        if (fallbackBitmap != null) onResult(fallbackBitmap)
        return
    }
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bmp = imageProxyToBitmap(image, mirrorHorizontally)
                image.close()
                if (bmp != null) {
                    onResult(bmp)
                } else if (fallbackBitmap != null) {
                    onResult(fallbackBitmap)
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("ViewfinderCamera", "Capture failed", exception)
                if (fallbackBitmap != null) onResult(fallbackBitmap)
            }
        }
    )
}

private fun imageProxyToBitmap(image: ImageProxy, mirrorHorizontally: Boolean): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rot = image.imageInfo.rotationDegrees
    if (rot == 0 && !mirrorHorizontally) return raw
    val m = Matrix().apply {
        if (rot != 0) postRotate(rot.toFloat())
        if (mirrorHorizontally) postScale(-1f, 1f)
    }
    val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    if (transformed !== raw) raw.recycle()
    return transformed
}

@Composable
private fun rememberHorizonTiltDegreesState(context: Context): androidx.compose.runtime.State<Float> {
    val tiltState = remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || accel == null) {
            return@DisposableEffect onDispose {}
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0
                val rawX = event.values[0]
                val rawY = event.values[1]
                val (gx, gy) = when (rotation) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }
                val angle = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()
                val next = tiltState.floatValue * 0.82f + angle * 0.18f
                if (abs(next - tiltState.floatValue) > 0.08f) {
                    tiltState.floatValue = next
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return tiltState
}
