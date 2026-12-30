package com.example.ui.viewfinder

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.data.GridStyle
import com.example.data.NormalizedRect
import com.example.ui.theme.ChalkText
import com.example.ui.theme.OpticalVermilion
import com.example.ui.theme.ScanGold
import kotlin.math.abs

@Composable
fun ViewfinderGridOverlay(
    gridStyle: GridStyle,
    modifier: Modifier = Modifier
) {
    if (gridStyle == GridStyle.OFF) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = ChalkText.copy(alpha = 0.22f)
        val stroke = 0.85.dp.toPx()

        when (gridStyle) {
            GridStyle.THIRDS -> {
                for (i in 1..2) {
                    val x = w * i / 3f
                    val y = h * i / 3f
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = stroke)
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = stroke)
                }
            }
            GridStyle.GOLDEN -> {
                val phi1 = 0.382f
                val phi2 = 0.618f
                drawLine(lineColor, Offset(w * phi1, 0f), Offset(w * phi1, h), strokeWidth = stroke)
                drawLine(lineColor, Offset(w * phi2, 0f), Offset(w * phi2, h), strokeWidth = stroke)
                drawLine(lineColor, Offset(0f, h * phi1), Offset(w, h * phi1), strokeWidth = stroke)
                drawLine(lineColor, Offset(0f, h * phi2), Offset(w, h * phi2), strokeWidth = stroke)
            }
            GridStyle.CENTER -> {
                val cx = w / 2f
                val cy = h / 2f
                val arm = 16.dp.toPx()
                drawLine(ChalkText.copy(alpha = 0.5f), Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.dp.toPx())
                drawLine(ChalkText.copy(alpha = 0.5f), Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.dp.toPx())
                drawCircle(ChalkText.copy(alpha = 0.22f), radius = 28.dp.toPx(), center = Offset(cx, cy), style = Stroke(stroke))
            }
            GridStyle.OFF -> Unit
        }
    }
}

@Composable
fun HorizonLevelOverlay(
    tiltDegreesProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val tiltDegrees = tiltDegreesProvider()
        val isLevel = abs(tiltDegrees) <= 1.4f
        val color = if (isLevel) ScanGold.copy(alpha = 0.85f) else ChalkText.copy(alpha = 0.42f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val centerR = 20.dp.toPx()
        val armLen = 44.dp.toPx()
        val rad = Math.toRadians(tiltDegrees.coerceIn(-25f, 25f).toDouble())
        val dx = kotlin.math.cos(rad).toFloat()
        val dy = kotlin.math.sin(rad).toFloat()
        val strokeW = if (isLevel) 1.5.dp.toPx() else 0.9.dp.toPx()

        drawCircle(color = color.copy(alpha = color.alpha * 0.72f), radius = centerR, center = Offset(cx, cy), style = Stroke(strokeW))
        drawLine(
            color = color,
            start = Offset(cx - dx * (centerR + armLen), cy - dy * (centerR + armLen)),
            end = Offset(cx - dx * centerR, cy - dy * centerR),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(cx + dx * centerR, cy + dy * centerR),
            end = Offset(cx + dx * (centerR + armLen), cy + dy * (centerR + armLen)),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Luminous golden scan beam sweeping cleanly across the live scene (120 fps GPU-composited).
 */
@Composable
fun ScanBeamOverlay(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "scan_beam")
    val progress = infinite.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )
    val beamBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                ScanGold.copy(alpha = 0.30f),
                ScanGold.copy(alpha = 0.95f),
                ChalkText.copy(alpha = 0.92f),
                ScanGold.copy(alpha = 0.95f),
                ScanGold.copy(alpha = 0.30f),
                Color.Transparent
            )
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeightPx = constraints.maxHeight.toFloat()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationY = (totalHeightPx * progress.value) - (size.height / 2f)
                }
                .background(beamBrush)
        )
    }
}

/**
 * Rounded glowing golden framing box with dashed diagonal composition guide line.
 */
@Composable
fun FramingReticleOverlay(
    frame: NormalizedRect,
    isLocked: Boolean,
    isAutoZoomed: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isAutoZoomed) OpticalVermilion else ScanGold
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val l = frame.left * w
        val t = frame.top * h
        val r = frame.right * w
        val b = frame.bottom * h
        val fw = r - l
        val fh = b - t
        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

        if (!isAutoZoomed) {
            // Soft outer glow stroke
            drawRoundRect(
                color = accent.copy(alpha = 0.32f),
                topLeft = Offset(l, t),
                size = Size(fw, fh),
                cornerRadius = corner,
                style = Stroke(width = 7.dp.toPx())
            )
            // Crisp golden rounded frame
            drawRoundRect(
                color = accent,
                topLeft = Offset(l, t),
                size = Size(fw, fh),
                cornerRadius = corner,
                style = Stroke(width = 2.8.dp.toPx())
            )
            // Subtle dashed diagonal leading-line guide inside the frame
            drawLine(
                color = accent.copy(alpha = 0.85f),
                start = Offset(l + fw * 0.48f, t + fh * 0.56f),
                end = Offset(r - fw * 0.06f, t + fh * 0.08f),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = dashEffect
            )
        } else {
            // Minimal edge lock brackets once smoothly zoomed in
            val bracketLen = 22.dp.toPx()
            val strokeW = 2.4.dp.toPx()
            drawLine(accent, Offset(l, t), Offset(l + bracketLen, t), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(l, t), Offset(l, t + bracketLen), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(r, t), Offset(r - bracketLen, t), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(r, t), Offset(r, t + bracketLen), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(l, b), Offset(l + bracketLen, b), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(l, b), Offset(l, b - bracketLen), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(r, b), Offset(r - bracketLen, b), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(r, b), Offset(r, b - bracketLen), strokeW, StrokeCap.Round)
        }
    }
}

@Composable
fun TapFocusLockOverlay(
    centerNormalized: Offset?,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    if (centerNormalized == null) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progressProvider()
        if (p <= 0f || p >= 1f) return@Canvas
        val cx = centerNormalized.x * size.width
        val cy = centerNormalized.y * size.height
        val radius = 56.dp.toPx() * (1f - p * 0.48f)
        val alpha = (1f - p).coerceIn(0f, 1f)
        drawCircle(
            color = ScanGold.copy(alpha = alpha * 0.92f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = ChalkText.copy(alpha = alpha * 0.65f),
            radius = radius * 0.64f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
