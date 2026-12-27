package com.nakshmirg.loom.wallpaper

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.nakshmirg.loom.core.CanvasSurfaceRenderer
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.core.WidgetConfig
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure on-device procedural wallpaper generator (0 KB bundled image bloat).
 * Generates crisp, unwarped bitmaps for any phone or tablet portrait/landscape resolution.
 */
object WallpaperGenerator {

    data class WallpaperStyle(val id: String, val label: String)

    val styles: List<WallpaperStyle> = listOf(
        WallpaperStyle("mesh_gradient", "Mesh Gradient"),
        WallpaperStyle("soft_aurora", "Soft Aurora"),
        WallpaperStyle("minimal_geometric", "Geometric"),
        WallpaperStyle("amoled_contour", "AMOLED Contour"),
        WallpaperStyle("monet_match", "Theme Match")
    )

    fun generate(
        styleId: String,
        widthPx: Int,
        heightPx: Int,
        seed: Long,
        themeConfig: WidgetConfig,
        grainEnabled: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(120, 2560)
        val h = heightPx.coerceIn(120, 2560)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rng = Random(seed)

        val baseBg = themeConfig.bgColor
        val accent = themeConfig.accentColor
        val secondary = shiftHue(accent, 42f)
        val tertiary = shiftHue(accent, -55f)

        when (styleId) {
            "soft_aurora" -> drawSoftAurora(canvas, w, h, rng, baseBg, accent, secondary)
            "minimal_geometric" -> drawGeometric(canvas, w, h, rng, baseBg, accent, secondary)
            "amoled_contour" -> drawAmoledContour(canvas, w, h, rng, accent, secondary)
            "monet_match" -> drawMeshGradient(canvas, w, h, rng, darken(baseBg, 0.7f), accent, secondary, tertiary)
            else -> drawMeshGradient(canvas, w, h, rng, baseBg, accent, secondary, tertiary)
        }

        if (grainEnabled) {
            val grainPaint = Paint().apply { color = Color.argb(12, 255, 255, 255) }
            val count = ((w * h) / 450).coerceIn(300, 6000)
            for (i in 0 until count) {
                canvas.drawPoint(rng.nextFloat() * w, rng.nextFloat() * h, grainPaint)
            }
        }
        return bmp
    }

    private fun drawMeshGradient(
        canvas: Canvas,
        w: Int,
        h: Int,
        rng: Random,
        baseBg: Int,
        c1: Int,
        c2: Int,
        c3: Int
    ) {
        canvas.drawColor(Color.rgb(Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg)))
        val maxDim = maxOf(w, h).toFloat()
        val blobs = listOf(c1, c2, c3, c1)
        blobs.forEach { col ->
            val bx = rng.nextFloat() * w
            val by = rng.nextFloat() * h
            val r = maxDim * (0.45f + rng.nextFloat() * 0.4f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    bx, by, r,
                    CanvasSurfaceRenderer.withAlpha(col, 130),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
    }

    private fun drawSoftAurora(
        canvas: Canvas,
        w: Int,
        h: Int,
        rng: Random,
        baseBg: Int,
        c1: Int,
        c2: Int
    ) {
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                darken(baseBg, 0.6f),
                Color.rgb(Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg)),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        for (band in 0 until 4) {
            val path = Path()
            val baseY = h * (0.28f + band * 0.16f)
            val amp = h * (0.04f + rng.nextFloat() * 0.06f)
            val freq = (1.5f + rng.nextFloat() * 2.0f) * Math.PI.toFloat() / w
            val phase = rng.nextFloat() * 6.28f

            path.moveTo(0f, h.toFloat())
            val steps = 48
            for (i in 0..steps) {
                val x = (w.toFloat() / steps) * i
                val y = baseY + sin(x * freq + phase) * amp
                path.lineTo(x, y)
            }
            path.lineTo(w.toFloat(), h.toFloat())
            path.close()

            val col = if (band % 2 == 0) c1 else c2
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, baseY - amp, 0f, h.toFloat(),
                    CanvasSurfaceRenderer.withAlpha(col, 85),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(path, p)
        }
    }

    private fun drawGeometric(
        canvas: Canvas,
        w: Int,
        h: Int,
        rng: Random,
        baseBg: Int,
        accent: Int,
        secondary: Int
    ) {
        canvas.drawColor(Color.rgb(Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg)))
        val minDim = min(w, h).toFloat()

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CanvasSurfaceRenderer.withAlpha(accent, 90)
        }
        canvas.drawCircle(w * (0.25f + rng.nextFloat() * 0.5f), h * (0.25f + rng.nextFloat() * 0.3f), minDim * 0.36f, circlePaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2f, minDim * 0.008f)
            color = CanvasSurfaceRenderer.withAlpha(secondary, 130)
        }
        canvas.drawCircle(w * (0.2f + rng.nextFloat() * 0.6f), h * (0.4f + rng.nextFloat() * 0.4f), minDim * 0.44f, ringPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = maxOf(1.5f, minDim * 0.004f)
            color = CanvasSurfaceRenderer.withAlpha(Color.WHITE, 48)
        }
        for (i in 0 until 4) {
            val y = h * (0.2f + i * 0.2f)
            canvas.drawLine(0f, y, w.toFloat(), y + (rng.nextFloat() - 0.5f) * h * 0.12f, linePaint)
        }
    }

    private fun drawAmoledContour(
        canvas: Canvas,
        w: Int,
        h: Int,
        rng: Random,
        accent: Int,
        secondary: Int
    ) {
        canvas.drawColor(Color.BLACK)
        val strokeW = maxOf(1.5f, min(w, h) * 0.0032f)
        for (i in 0 until 10) {
            val path = Path()
            val yOff = h * (0.12f + i * 0.085f)
            val amp = h * (0.03f + rng.nextFloat() * 0.05f)
            val freq = (2.0f + i * 0.15f) * Math.PI.toFloat() / w
            val phase = rng.nextFloat() * 6.28f

            for (s in 0..56) {
                val x = (w.toFloat() / 56f) * s
                val y = yOff + sin(x * freq + phase) * amp
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
                color = CanvasSurfaceRenderer.withAlpha(if (i % 2 == 0) accent else secondary, 40 + i * 11)
            }
            canvas.drawPath(path, p)
        }
    }

    fun applyToDevice(context: Context, bitmap: Bitmap, flags: Int): Result<Unit> = runCatching {
        val wm = WallpaperManager.getInstance(context)
        wm.setBitmap(bitmap, null, true, flags)
    }

    fun saveToGallery(context: Context, bitmap: Bitmap, label: String): Result<String> = runCatching {
        val fileName = "Loom_${label}_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Loom")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore entry")
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: error("Could not open output stream")
        fileName
    }

    private fun shiftHue(color: Int, delta: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[0] = (hsv[0] + delta + 360f) % 360f
        return Color.HSVToColor(hsv)
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )
}
