package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object ImageEngine {

    fun loadBitmap(context: Context, record: PhotoRecord, maxDim: Int = 1280): Bitmap? {
        val path = record.filePath
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                return decodeSampledFile(file, maxDim)
            }
        }
        val resId = FilmCatalog.sampleDrawableRes(record.drawableKey) ?: return null
        return decodeSampledResource(context, resId, maxDim)
    }

    fun decodeSampledResource(context: Context, resId: Int, maxDim: Int = 1280): Bitmap {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        val sample = computeInSampleSize(opts.outWidth, opts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
    }

    fun decodeSampledFile(file: File, maxDim: Int = 1400): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val sample = computeInSampleSize(opts.outWidth, opts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    fun copyUriToInternalStorage(context: Context, uri: Uri, filename: String): String? {
        return try {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val dest = File(dir, filename)
            context.contentResolver.openInputStream(uri)?.use { input ->
                val raw = BitmapFactory.decodeStream(input) ?: return null
                val scaled = scaleDown(raw, 1600)
                FileOutputStream(dest).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                if (scaled !== raw) raw.recycle()
            } ?: return null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveBitmap(context: Context, bitmap: Bitmap, filename: String, folder: String = "photos"): File {
        val dir = File(context.filesDir, folder).apply { mkdirs() }
        val file = File(dir, filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        return file
    }

    /**
     * Saves a JPEG directly into the phone's public Gallery (Pictures/Viewfinder) using
     * Scoped Storage MediaStore on Android 10+ (zero runtime permission needed) and legacy
     * MediaScanner indexing on Android 7-9.
     */
    fun saveToDeviceGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String = "Viewfinder_${SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())}.jpg"
    ): Uri? {
        val safeName = if (displayName.endsWith(".jpg", ignoreCase = true)) displayName else "$displayName.jpg"
        val resolver = context.contentResolver
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Viewfinder")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = resolver.insert(collection, values) ?: return null
                val wrote = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                } ?: false
                if (!wrote) {
                    resolver.delete(uri, null, null)
                    return null
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val appDir = File(picturesDir, "Viewfinder").apply { mkdirs() }
                val file = File(appDir, safeName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
                Uri.fromFile(file)
            }
        } catch (e: Exception) {
            Log.e("ImageEngine", "Failed to save image to device gallery", e)
            null
        }
    }

    fun cropToNormalizedRect(source: Bitmap, rect: NormalizedRect, zoom: Float = 1f): Bitmap {
        val safe = rect.clamped()
        val w = source.width
        val h = source.height
        val zoomFactor = zoom.coerceIn(1f, 4f)

        val baseLeft = safe.left * w
        val baseTop = safe.top * h
        val baseWidth = safe.width * w
        val baseHeight = safe.height * h

        val zoomedWidth = (baseWidth / zoomFactor).coerceAtLeast(32f)
        val zoomedHeight = (baseHeight / zoomFactor).coerceAtLeast(32f)
        val cx = baseLeft + baseWidth / 2f
        val cy = baseTop + baseHeight / 2f

        val left = (cx - zoomedWidth / 2f).toInt().coerceIn(0, (w - 32).coerceAtLeast(0))
        val top = (cy - zoomedHeight / 2f).toInt().coerceIn(0, (h - 32).coerceAtLeast(0))
        val cropW = zoomedWidth.toInt().coerceIn(32, w - left)
        val cropH = zoomedHeight.toInt().coerceIn(32, h - top)

        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    fun buildComposeColorMatrix(recipe: EditRecipe): androidx.compose.ui.graphics.ColorMatrix {
        val androidMatrix = buildAndroidColorMatrix(recipe)
        return androidx.compose.ui.graphics.ColorMatrix(androidMatrix.array)
    }

    fun buildFilmPreviewColorMatrix(film: FilmStock): androidx.compose.ui.graphics.ColorMatrix {
        val recipe = EditRecipe(
            filmId = film.id,
            filmIntensity = 1f,
            contrast = film.defaultContrast,
            warmth = film.defaultWarmth
        )
        return androidx.compose.ui.graphics.ColorMatrix(buildAndroidColorMatrix(recipe).array)
    }

    fun buildAndroidColorMatrix(recipe: EditRecipe): ColorMatrix {
        val film = FilmCatalog.filmById(recipe.filmId)
        val intensity = recipe.filmIntensity.coerceIn(0f, 1f)
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        val blended = FloatArray(20) { i ->
            identity[i] * (1f - intensity) + film.colorMatrix[i] * intensity
        }
        val result = ColorMatrix(blended)

        // Saturation adjustment
        if (!film.isMonochrome || intensity < 0.99f) {
            val satValue = (1f + recipe.saturation * 0.85f).coerceIn(0f, 2f)
            val satMatrix = ColorMatrix().apply { setSaturation(satValue) }
            result.postConcat(satMatrix)
        }

        // Exposure + Shadows/Highlights approximation
        val expOffset = recipe.exposure * 58f + recipe.shadows * 18f + recipe.highlights * 12f
        val contrastScale = (1f + recipe.contrast * 0.45f + recipe.highlights * 0.08f - recipe.shadows * 0.06f)
            .coerceIn(0.5f, 1.8f)
        val contrastTranslate = (-128f * contrastScale) + 128f + expOffset

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, contrastTranslate,
                0f, contrastScale, 0f, 0f, contrastTranslate,
                0f, 0f, contrastScale, 0f, contrastTranslate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(toneMatrix)

        // Warmth adjustment
        if (abs(recipe.warmth) > 0.005f) {
            val rShift = recipe.warmth * 22f
            val gShift = recipe.warmth * 6f
            val bShift = -recipe.warmth * 24f
            val warmMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, rShift,
                    0f, 1f, 0f, 0f, gShift,
                    0f, 0f, 1f, 0f, bShift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(warmMatrix)
        }

        return result
    }

    fun renderEditedBitmap(
        context: Context,
        source: Bitmap,
        recipe: EditRecipe,
        capturedAt: Long = System.currentTimeMillis()
    ): Bitmap {
        // 1. Crop aspect & straighten
        var working = cropByAspectAndRotate(source, recipe.cropAspect, recipe.straightenDegrees)

        // 2. Apply ColorMatrix
        val filtered = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(recipe))
        }
        canvas.drawBitmap(working, 0f, 0f, paint)
        if (working !== source) working.recycle()

        // 3. Vignette overlay
        if (recipe.vignette > 0.02f) {
            val cx = filtered.width / 2f
            val cy = filtered.height / 2f
            val radius = max(filtered.width, filtered.height) * 0.72f
            val alpha = (recipe.vignette.coerceIn(0f, 1f) * 165f).toInt()
            val grad = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 8, 8, 10)),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad }
            canvas.drawRect(0f, 0f, filtered.width.toFloat(), filtered.height.toFloat(), vigPaint)
        }

        // 4. Subtle analog grain
        if (recipe.grain > 0.03f) {
            drawGrain(filtered, recipe.grain)
        }

        // 5. Frame / Gallery Mat composition
        val frame = FilmCatalog.frameById(recipe.frameId)
        if (frame.id == "none") return filtered

        return applyGalleryFrame(context, filtered, frame, recipe.caption, capturedAt)
    }

    private fun cropByAspectAndRotate(source: Bitmap, aspect: String, degrees: Float): Bitmap {
        var current = source
        if (abs(degrees) > 0.2f) {
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
            // Trim edges slightly to avoid black corners
            val insetRatio = (abs(degrees) / 15f) * 0.14f
            val ix = (rotated.width * insetRatio).toInt()
            val iy = (rotated.height * insetRatio).toInt()
            val nw = (rotated.width - ix * 2).coerceAtLeast(32)
            val nh = (rotated.height - iy * 2).coerceAtLeast(32)
            current = Bitmap.createBitmap(rotated, ix, iy, nw, nh)
            if (rotated !== source && rotated !== current) rotated.recycle()
        }

        val targetRatio = when (aspect) {
            "4:5" -> 4f / 5f
            "3:2" -> 3f / 2f
            "1:1" -> 1f
            "16:9" -> 16f / 9f
            "3:4" -> 3f / 4f
            else -> return current
        }

        val srcRatio = current.width.toFloat() / current.height.toFloat()
        if (abs(srcRatio - targetRatio) < 0.02f) return current

        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = current.height
            cropW = (cropH * targetRatio).toInt().coerceIn(32, current.width)
        } else {
            cropW = current.width
            cropH = (cropW / targetRatio).toInt().coerceIn(32, current.height)
        }
        val left = (current.width - cropW) / 2
        val top = (current.height - cropH) / 2
        val out = Bitmap.createBitmap(current, left, top, cropW, cropH)
        if (current !== source) current.recycle()
        return out
    }

    private fun drawGrain(bitmap: Bitmap, amount: Float) {
        val canvas = Canvas(bitmap)
        val dotCount = (amount * 18_000).toInt().coerceIn(1000, 22_000)
        val rand = Random(42L)
        val paint = Paint().apply {
            strokeWidth = max(1f, min(bitmap.width, bitmap.height) / 520f)
        }
        val w = bitmap.width
        val h = bitmap.height
        val alphaBase = (amount * 44f).toInt().coerceIn(6, 48)
        for (i in 0 until dotCount) {
            val x = rand.nextFloat() * w
            val y = rand.nextFloat() * h
            val bright = rand.nextBoolean()
            paint.color = if (bright) {
                Color.argb(alphaBase, 248, 246, 240)
            } else {
                Color.argb(alphaBase, 14, 14, 16)
            }
            canvas.drawPoint(x, y, paint)
        }
    }

    private fun applyGalleryFrame(
        context: Context,
        photo: Bitmap,
        frame: FrameStyle,
        caption: String,
        capturedAt: Long
    ): Bitmap {
        val baseDim = min(photo.width, photo.height)
        val padSide = (baseDim * frame.borderFraction).toInt().coerceAtLeast(24)
        val padTop = padSide
        val padBottom = when {
            frame.isPolaroid -> (padSide * 3.1f).toInt()
            frame.isContactSheet -> (padSide * 1.6f).toInt()
            else -> padSide
        }

        val outW = photo.width + padSide * 2
        val outH = photo.height + padTop + padBottom
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val bgColor = when {
            frame.isDark -> Color.parseColor("#141417")
            frame.isPolaroid -> Color.parseColor("#F4F2EC")
            else -> Color.parseColor("#FAF9F6")
        }
        canvas.drawColor(bgColor)
        canvas.drawBitmap(photo, padSide.toFloat(), padTop.toFloat(), null)

        if (frame.isHairline) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2E2E34")
                style = Paint.Style.STROKE
                strokeWidth = max(2f, baseDim * 0.0025f)
            }
            canvas.drawRect(
                padSide.toFloat(),
                padTop.toFloat(),
                (padSide + photo.width).toFloat(),
                (padTop + photo.height).toFloat(),
                linePaint
            )
        }

        val dateText = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(capturedAt))
        val textToDraw = caption.ifBlank { dateText }

        if (frame.isPolaroid) {
            val serif = ResourcesCompat.getFont(context, R.font.cormorant_garamond) ?: Typeface.SERIF
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#262523")
                textSize = (padSide * 0.56f).coerceAtLeast(24f)
                typeface = serif
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                textToDraw,
                outW / 2f,
                photo.height + padTop + padBottom * 0.54f,
                textPaint
            )
        } else if (frame.isContactSheet) {
            val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
            val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#9B9A95")
                textSize = (padSide * 0.34f).coerceAtLeast(16f)
                typeface = mono
            }
            val y = photo.height + padTop + padBottom * 0.58f
            canvas.drawText("VIEWFINDER · 400", padSide.toFloat(), y, edgePaint)
            edgePaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("FRAME 01A  $dateText", (outW - padSide).toFloat(), y, edgePaint)
        }

        photo.recycle()
        return out
    }

    fun createShareIntent(context: Context, bitmap: Bitmap, title: String): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "viewfinder_export_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$title · Shot with Viewfinder")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun scaleDown(source: Bitmap, maxDim: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxDim) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val longest = max(width, height)
        while (longest / sample > maxDim * 1.4f) {
            sample *= 2
        }
        return sample
    }
}
