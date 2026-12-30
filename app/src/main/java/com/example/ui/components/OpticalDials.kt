package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.ChalkText
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.ObsidianStage
import com.example.ui.theme.OpticalMono
import com.example.ui.theme.PewterMeta
import com.example.ui.theme.ScanGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

private val CANDIDATE_ZOOM_STOPS = listOf(0.5f, 0.6f, 1.0f, 2.0f, 3.0f, 5.0f, 10.0f)

private fun buildZoomStops(minZ: Float, maxZ: Float): List<Float> {
    val stops = CANDIDATE_ZOOM_STOPS.filter { it >= minZ - 0.02f && it <= maxZ + 0.02f }.toMutableList()
    if (stops.none { abs(it - minZ) < 0.08f }) stops.add(0, minZ)
    if (stops.none { abs(it - maxZ) < 0.25f }) stops.add(maxZ)
    val distinct = stops.distinctBy { (it * 10f).roundToInt() }.sorted()
    if (distinct.size <= 6) return distinct
    return listOf(minZ, 1.0f, 2.0f, 3.0f, 5.0f, maxZ)
        .filter { it >= minZ - 0.02f && it <= maxZ + 0.02f }
        .distinctBy { (it * 10f).roundToInt() }
        .sorted()
}

private fun zoomToNorm(zoom: Float, minZ: Float, maxZ: Float): Float {
    val safeMin = minZ.coerceAtLeast(0.1f)
    val safeMax = maxZ.coerceAtLeast(safeMin + 0.1f)
    val safe = zoom.coerceIn(safeMin, safeMax)
    return (ln(safe / safeMin) / ln(safeMax / safeMin)).coerceIn(0f, 1f)
}

private fun normToZoom(norm: Float, minZ: Float, maxZ: Float): Float {
    val safeMin = minZ.coerceAtLeast(0.1f)
    val safeMax = maxZ.coerceAtLeast(safeMin + 0.1f)
    val n = norm.coerceIn(0f, 1f)
    return (safeMin * exp(n * ln(safeMax / safeMin))).coerceIn(safeMin, safeMax)
}

private fun formatStopLabel(stop: Float, withCross: Boolean): String {
    val tenths = (stop * 10f).roundToInt()
    val base = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    return if (withCross) "$base×" else base
}

private fun formatOneDecimal(value: Float): String {
    val neg = value < -0.049f
    val tenths = (abs(value) * 10f).roundToInt()
    val prefix = if (neg) "-" else ""
    return "$prefix${tenths / 10}.${tenths % 10}"
}

/**
 * Curved radial arc zoom dial running at locked 120 fps.
 * All geometry (dome Path, Brush, Strokes, Paint) is cached via drawWithCache and drag position
 * updates a draw-phase float directly with zero coroutine launches or per-frame allocations.
 */
@Composable
fun ArcZoomDial(
    zoomRatio: Float,
    minZoom: Float = 1.0f,
    maxZoom: Float = 5.0f,
    hapticsEnabled: Boolean = true,
    onZoomChange: (Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit = {},
    externalDragging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val context = view.context
    val monoTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }
    val labelPaint = remember(monoTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            typeface = monoTypeface
            textAlign = Paint.Align.CENTER
        }
    }

    val safeMin = minZoom.coerceAtLeast(0.2f)
    val safeMax = maxZoom.coerceAtLeast(safeMin + 0.5f)
    val stops = remember(safeMin, safeMax) { buildZoomStops(safeMin, safeMax) }
    val stopMeta = remember(stops, safeMin, safeMax) {
        stops.map { stop ->
            Triple(stop, zoomToNorm(stop, safeMin, safeMax), formatStopLabel(stop, withCross = false))
        }
    }

    val latestZoom by rememberUpdatedState(zoomRatio)
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)
    val latestOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestStopMeta by rememberUpdatedState(stopMeta)

    var lastDetentIndex by remember { mutableIntStateOf(-1) }
    var isDragging by remember { mutableStateOf(false) }

    // Draw-phase float for instant 0ms drag tracking; Animatable for smooth tap-to-stop transitions.
    val dragNormState = remember { mutableFloatStateOf(zoomToNorm(zoomRatio, safeMin, safeMax)) }
    val presetAnim = remember { Animatable(zoomToNorm(zoomRatio, safeMin, safeMax)) }

    LaunchedEffect(zoomRatio, safeMin, safeMax, isDragging, externalDragging) {
        if (!isDragging) {
            val target = zoomToNorm(zoomRatio, safeMin, safeMax)
            if (externalDragging) {
                presetAnim.snapTo(target)
                dragNormState.floatValue = target
            } else {
                presetAnim.snapTo(dragNormState.floatValue)
                if (abs(presetAnim.value - target) > 0.002f) {
                    presetAnim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) {
                        dragNormState.floatValue = value
                    }
                } else {
                    dragNormState.floatValue = target
                }
            }
        }
    }

    val displayText = "${formatOneDecimal(zoomRatio.coerceIn(safeMin, safeMax))}x"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("arc_zoom_dial"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = displayText,
            fontFamily = OpticalMono,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
            color = ScanGold,
            letterSpacing = 0.5.sp
        )

        Spacer(Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .pointerInput(safeMin, safeMax) {
                    var localNorm = zoomToNorm(latestZoom, safeMin, safeMax)
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            latestOnDragStateChange(true)
                            localNorm = zoomToNorm(latestZoom, safeMin, safeMax)
                            dragNormState.floatValue = localNorm
                        },
                        onDragEnd = {
                            isDragging = false
                            latestOnDragStateChange(false)
                            lastDetentIndex = -1
                        },
                        onDragCancel = {
                            isDragging = false
                            latestOnDragStateChange(false)
                            lastDetentIndex = -1
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val sensitivityWidth = (size.width * 0.85f).coerceAtLeast(180f)
                            localNorm = (localNorm - dragAmount / sensitivityWidth).coerceIn(0f, 1f)
                            // Immediate draw-phase update (0 allocations, 0 coroutines!)
                            dragNormState.floatValue = localNorm
                            latestOnZoomChange(normToZoom(localNorm, safeMin, safeMax))

                            if (latestHaptics) {
                                val meta = latestStopMeta
                                val nearestIdx = meta.indexOfFirst { abs(it.second - localNorm) < 0.018f }
                                if (nearestIdx != -1 && nearestIdx != lastDetentIndex) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    lastDetentIndex = nearestIdx
                                } else if (nearestIdx == -1) {
                                    lastDetentIndex = -1
                                }
                            }
                        }
                    )
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val radius = w * 0.62f
                    val centerX = w / 2f
                    val centerY = radius + 12.dp.toPx()
                    val rimRadius = radius + 2.dp.toPx()
                    val arcRectTopLeft = Offset(centerX - rimRadius, centerY - rimRadius)
                    val arcSize = Size(rimRadius * 2f, rimRadius * 2f)

                    val domePath = Path().apply {
                        moveTo(0f, h)
                        val startA = (-140.0) * PI / 180.0
                        val endA = (-40.0) * PI / 180.0
                        val steps = 40
                        for (i in 0..steps) {
                            val a = startA + (endA - startA) * (i.toFloat() / steps)
                            val px = centerX + (radius + 6.dp.toPx()) * cos(a).toFloat()
                            val py = centerY + (radius + 6.dp.toPx()) * sin(a).toFloat()
                            lineTo(px, py)
                        }
                        lineTo(w, h)
                        close()
                    }
                    val domeBrush = Brush.verticalGradient(
                        colors = listOf(
                            ObsidianStage.copy(alpha = 0.72f),
                            ObsidianStage.copy(alpha = 0.90f)
                        )
                    )
                    val outerGlowStroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    val rimStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    val majorInnerR = radius - 20.dp.toPx()
                    val minorInnerR = radius - 12.dp.toPx()
                    val stopInnerR = radius - 22.dp.toPx()
                    val outerR = radius - 3.dp.toPx()
                    val labelR = radius - 36.dp.toPx()
                    val labelYOffset = 4.dp.toPx()
                    val majorTickW = 1.8.dp.toPx()
                    val minorTickW = 1.dp.toPx()
                    val stopTickW = 2.dp.toPx()
                    val needleW = 2.6.dp.toPx()
                    val needleTop = centerY - radius - 1.dp.toPx()
                    val needleBot = centerY - radius + 22.dp.toPx()
                    val apexGlowR = 8.dp.toPx()
                    val apexDotR = 4.dp.toPx()
                    val degToRad = (PI / 180.0).toFloat()
                    val textSizePx = 11.sp.toPx()

                    onDrawBehind {
                        val smoothNorm = dragNormState.floatValue
                        val maxSweepDeg = 46f

                        drawPath(path = domePath, brush = domeBrush)
                        drawArc(
                            color = ScanGold.copy(alpha = 0.28f),
                            startAngle = -132f,
                            sweepAngle = 84f,
                            useCenter = false,
                            topLeft = arcRectTopLeft,
                            size = arcSize,
                            style = outerGlowStroke
                        )
                        drawArc(
                            color = ScanGold.copy(alpha = 0.92f),
                            startAngle = -132f,
                            sweepAngle = 84f,
                            useCenter = false,
                            topLeft = arcRectTopLeft,
                            size = arcSize,
                            style = rimStroke
                        )

                        val totalMinorTicks = 48
                        for (i in 0..totalMinorTicks) {
                            val tickNorm = i.toFloat() / totalMinorTicks
                            val angleDeg = -90f + (tickNorm - smoothNorm) * (maxSweepDeg * 2f)
                            if (angleDeg < -130f || angleDeg > -50f) continue

                            val rad = (angleDeg * degToRad).toDouble()
                            val c = cos(rad).toFloat()
                            val s = sin(rad).toFloat()
                            val distFromCenter = abs(angleDeg + 90f) / 40f
                            val fade = (1f - distFromCenter * 0.72f).coerceIn(0.15f, 1f)
                            val isMajor = i % 12 == 0
                            val innerR = if (isMajor) majorInnerR else minorInnerR

                            drawLine(
                                color = ChalkText.copy(alpha = (if (isMajor) 0.92f else 0.42f) * fade),
                                start = Offset(centerX + innerR * c, centerY + innerR * s),
                                end = Offset(centerX + outerR * c, centerY + outerR * s),
                                strokeWidth = if (isMajor) majorTickW else minorTickW,
                                cap = StrokeCap.Round
                            )
                        }

                        labelPaint.textSize = textSizePx
                        val stopsNow = stopMeta
                        for (idx in stopsNow.indices) {
                            val (_, stopNorm, lbl) = stopsNow[idx]
                            val angleDeg = -90f + (stopNorm - smoothNorm) * (maxSweepDeg * 2f)
                            if (angleDeg < -128f || angleDeg > -52f) continue

                            val rad = (angleDeg * degToRad).toDouble()
                            val c = cos(rad).toFloat()
                            val s = sin(rad).toFloat()
                            val distFromCenter = abs(angleDeg + 90f) / 38f
                            val fade = (1f - distFromCenter * 0.65f).coerceIn(0.25f, 1f)

                            drawLine(
                                color = ChalkText.copy(alpha = 0.95f * fade),
                                start = Offset(centerX + stopInnerR * c, centerY + stopInnerR * s),
                                end = Offset(centerX + outerR * c, centerY + outerR * s),
                                strokeWidth = stopTickW,
                                cap = StrokeCap.Round
                            )

                            labelPaint.alpha = (fade * 255).toInt()
                            drawContext.canvas.nativeCanvas.drawText(
                                lbl,
                                centerX + labelR * c,
                                centerY + labelR * s + labelYOffset,
                                labelPaint
                            )
                        }

                        drawLine(
                            color = ScanGold,
                            start = Offset(centerX, needleTop),
                            end = Offset(centerX, needleBot),
                            strokeWidth = needleW,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = ScanGold.copy(alpha = 0.35f),
                            radius = apexGlowR,
                            center = Offset(centerX, centerY - rimRadius)
                        )
                        drawCircle(
                            color = ScanGold,
                            radius = apexDotR,
                            center = Offset(centerX, centerY - rimRadius)
                        )
                    }
                }
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stops.forEach { stop ->
                val active = abs(zoomRatio - stop) < 0.09f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDragStateChange(false)
                            onZoomChange(stop)
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatStopLabel(stop, withCross = true),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (active) ScanGold else PewterMeta
                    )
                }
            }
        }
    }
}

/**
 * Zero-latency linear optical tick ruler for Pro mode & Darkroom.
 * Eliminates AnimatedContent crossfade thrash and coroutine-per-pixel lag during scrubbing.
 */
@Composable
fun PrecisionTickRuler(
    label: String,
    value: Float,
    minValue: Float = -1f,
    maxValue: Float = 1f,
    displayFormatter: (Float) -> String,
    hapticsEnabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit = {},
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val latestOnReset by rememberUpdatedState(onReset)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)

    var wasAtZero by remember { mutableStateOf(abs(value) < 0.015f) }
    var isDragging by remember { mutableStateOf(false) }

    val visualNormState = remember {
        mutableFloatStateOf(((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f))
    }
    val presetAnim = remember {
        Animatable(((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f))
    }

    LaunchedEffect(value, minValue, maxValue, isDragging) {
        if (!isDragging) {
            val target = ((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
            presetAnim.snapTo(visualNormState.floatValue)
            if (abs(presetAnim.value - target) > 0.002f) {
                presetAnim.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessHigh
                    )
                ) {
                    visualNormState.floatValue = value
                }
            } else {
                visualNormState.floatValue = target
            }
        }
    }

    val isModified = abs(value) > 0.01f

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = PewterMeta
            )
            // Direct mono readout (zero crossfade lag during fast 120 fps scrubbing)
            Text(
                text = displayFormatter(value),
                fontFamily = OpticalMono,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isModified) ScanGold else ChalkText
            )
            Text(
                text = "RESET",
                style = MaterialTheme.typography.labelSmall,
                color = if (isModified) ChalkText else PewterMeta.copy(alpha = 0.45f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = isModified) {
                        if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onDragStateChange(false)
                        onReset()
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 16.dp)
                .pointerInput(minValue, maxValue) {
                    var dragValue = latestValue
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            latestOnDragStateChange(true)
                            dragValue = latestValue
                        },
                        onDragEnd = {
                            isDragging = false
                            latestOnDragStateChange(false)
                        },
                        onDragCancel = {
                            isDragging = false
                            latestOnDragStateChange(false)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val delta = (dragAmount / size.width.coerceAtLeast(1)) * (maxValue - minValue)
                            dragValue = (dragValue + delta).coerceIn(minValue, maxValue)
                            val atZero = abs(dragValue) < 0.025f && minValue < 0f && maxValue > 0f
                            val snapped = if (atZero) 0f else dragValue
                            visualNormState.floatValue = ((snapped - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
                            if (atZero && !wasAtZero && latestHaptics) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            wasAtZero = atZero
                            latestOnValueChange(snapped)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        latestOnDragStateChange(false)
                        latestOnReset()
                    })
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2f
                    val ticks = 40
                    val zeroNorm = if (minValue < 0f && maxValue > 0f) {
                        ((0f - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
                    } else 0f
                    val baselineW = 1.dp.toPx()
                    val activeW = 2.dp.toPx()
                    val majorW = 1.5.dp.toPx()
                    val minorW = 1.dp.toPx()
                    val thumbW = 2.6.dp.toPx()
                    val zeroHalf = 11.dp.toPx()
                    val majorHalf = 8.dp.toPx()
                    val minorHalf = 4.5.dp.toPx()
                    val thumbHalf = 14.dp.toPx()
                    val thumbGlowR = 10.dp.toPx()
                    val activeGold = ScanGold.copy(alpha = 0.88f)
                    val majorIdle = ChalkText.copy(alpha = 0.5f)
                    val minorIdle = ChalkText.copy(alpha = 0.2f)
                    val thumbGlow = ScanGold.copy(alpha = 0.28f)

                    onDrawBehind {
                        val smoothNorm = visualNormState.floatValue
                        drawLine(
                            color = HairlineDark,
                            start = Offset(0f, centerY),
                            end = Offset(w, centerY),
                            strokeWidth = baselineW
                        )
                        drawLine(
                            color = activeGold,
                            start = Offset(w * zeroNorm, centerY),
                            end = Offset(w * smoothNorm, centerY),
                            strokeWidth = activeW
                        )
                        for (i in 0..ticks) {
                            val tNorm = i.toFloat() / ticks
                            val x = w * tNorm
                            val isMajor = i % 10 == 0
                            val isZeroTick = abs(tNorm - zeroNorm) < 0.02f
                            val halfTick = when {
                                isZeroTick -> zeroHalf
                                isMajor -> majorHalf
                                else -> minorHalf
                            }
                            val active = (smoothNorm >= zeroNorm && tNorm in zeroNorm..smoothNorm) ||
                                (smoothNorm < zeroNorm && tNorm in smoothNorm..zeroNorm)
                            drawLine(
                                color = when {
                                    active -> activeGold
                                    isMajor -> majorIdle
                                    else -> minorIdle
                                },
                                start = Offset(x, centerY - halfTick),
                                end = Offset(x, centerY + halfTick),
                                strokeWidth = if (isMajor || isZeroTick) majorW else minorW,
                                cap = StrokeCap.Round
                            )
                        }
                        val thumbX = w * smoothNorm
                        drawCircle(
                            color = thumbGlow,
                            radius = thumbGlowR,
                            center = Offset(thumbX, centerY)
                        )
                        drawLine(
                            color = ScanGold,
                            start = Offset(thumbX, centerY - thumbHalf),
                            end = Offset(thumbX, centerY + thumbHalf),
                            strokeWidth = thumbW,
                            cap = StrokeCap.Round
                        )
                    }
                }
        )
    }
}

fun formatSignedPercent(value: Float): String {
    val p = (value * 100f).roundToInt()
    return if (p > 0) "+$p" else "$p"
}

fun formatEv(value: Float): String {
    val ev = value * 2f
    return when {
        ev > 0.05f -> "+${formatOneDecimal(ev)} EV"
        ev < -0.05f -> "${formatOneDecimal(ev)} EV"
        else -> "0.0 EV"
    }
}

fun formatEvCompact(value: Float): String {
    val ev = value * 2f
    return when {
        ev > 0.05f -> "+${formatOneDecimal(ev)}"
        ev < -0.05f -> formatOneDecimal(ev)
        else -> "0.0"
    }
}
