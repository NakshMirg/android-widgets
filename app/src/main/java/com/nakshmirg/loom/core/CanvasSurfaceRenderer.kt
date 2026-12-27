package com.nakshmirg.loom.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.random.Random

/**
 * Draws crisp, anti-aliased widget card backgrounds with customizable color, alpha transparency,
 * corner radius, hairline border, optional frosted sheen highlight, and subtle micro-grain.
 */
object CanvasSurfaceRenderer {

    fun drawCardSurface(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        dpScale: Float,
        config: WidgetConfig
    ): RectF {
        val inset = if (config.borderWidthDp > 0f) (config.borderWidthDp * dpScale * 0.6f) else 0f
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)
        val maxRadius = minOf(rect.width(), rect.height()) * 0.5f
        val radius = (config.cornerRadiusDp * dpScale).coerceIn(0f, maxRadius)

        val baseColor = Color.argb(
            config.bgAlpha.coerceIn(0, 255),
            Color.red(config.bgColor),
            Color.green(config.bgColor),
            Color.blue(config.bgColor)
        )

        // Card fill
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = baseColor
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        // Optional frosted top sheen
        if (config.frostedSheen && config.bgAlpha > 15) {
            val isLightBg = Color.luminance(config.bgColor) > 0.5f
            val sheenAlpha = if (isLightBg) 42 else 22
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, rect.top,
                    0f, rect.top + rect.height() * 0.55f,
                    Color.argb(sheenAlpha, 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, sheenPaint)
        }

        // Optional subtle film grain clipped inside the rounded card
        if (config.grainEnabled && config.bgAlpha > 20) {
            val clipPath = Path().apply {
                addRoundRect(rect, radius, radius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            val grainPaint = Paint().apply {
                color = Color.argb(11, 255, 255, 255)
            }
            val rng = Random(1337)
            val count = ((widthPx * heightPx) / 600).coerceIn(60, 450)
            val pts = FloatArray(count * 2)
            for (i in 0 until count) {
                pts[i * 2] = rng.nextFloat() * widthPx
                pts[i * 2 + 1] = rng.nextFloat() * heightPx
            }
            grainPaint.strokeWidth = maxOf(1f, dpScale * 0.7f)
            canvas.drawPoints(pts, grainPaint)
            canvas.restore()
        }

        // Optional hairline border
        if (config.borderWidthDp > 0f && config.borderAlpha > 0) {
            val isLightBg = Color.luminance(config.bgColor) > 0.5f
            val borderBase = if (isLightBg) 0 else 255
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = config.borderWidthDp * dpScale
                color = Color.argb(
                    config.borderAlpha.coerceIn(0, 255),
                    borderBase, borderBase, borderBase
                )
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }

        val pad = (config.paddingDp * dpScale).coerceAtMost(minOf(rect.width(), rect.height()) * 0.25f)
        return RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
    }

    /**
     * Convenience helper that allocates an ARGB_8888 bitmap, draws the surface, and returns
     * both the bitmap and inner content rect.
     */
    fun createCardCanvas(
        widthPx: Int,
        heightPx: Int,
        dpScale: Float,
        config: WidgetConfig
    ): Triple<Bitmap, Canvas, RectF> {
        val bmp = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val inner = drawCardSurface(canvas, widthPx, heightPx, dpScale, config)
        return Triple(bmp, canvas, inner)
    }

    fun withAlpha(color: Int, alpha: Int): Int = Color.argb(
        alpha.coerceIn(0, 255),
        Color.red(color),
        Color.green(color),
        Color.blue(color)
    )
}
