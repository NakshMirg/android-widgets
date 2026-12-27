package com.nakshmirg.loom.core

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import kotlin.math.roundToInt

/**
 * Pure sizing math helper so widgets stay crisp and unwarped on phones and tablets
 * across portrait and landscape orientations.
 */
object ResponsiveSizer {
    data class PixelSize(val widthPx: Int, val heightPx: Int, val scale: Float)

    /**
     * Converts logical dp dimensions to safe bitmap pixel dimensions capped to keep
     * RemoteViews Binder IPC payloads tiny and fast.
     */
    fun computeSafePixels(
        widthDp: Float,
        heightDp: Float,
        density: Float,
        maxLongSidePx: Int = 640
    ): PixelSize {
        val safeW = widthDp.coerceIn(60f, 1200f)
        val safeH = heightDp.coerceIn(40f, 1200f)
        val rawW = (safeW * density).roundToInt().coerceAtLeast(120)
        val rawH = (safeH * density).roundToInt().coerceAtLeast(80)
        val longSide = maxOf(rawW, rawH)
        if (longSide <= maxLongSidePx) {
            return PixelSize(rawW, rawH, density)
        }
        val ratio = maxLongSidePx.toFloat() / longSide.toFloat()
        return PixelSize(
            widthPx = (rawW * ratio).roundToInt().coerceAtLeast(120),
            heightPx = (rawH * ratio).roundToInt().coerceAtLeast(80),
            scale = density * ratio
        )
    }

    /**
     * Reads current widget bounds from AppWidgetOptions for portrait & landscape.
     */
    fun readBoundsDp(options: Bundle?, type: WidgetType): Pair<Float, Float> {
        if (options == null) {
            return type.defaultWidthDp.toFloat() to type.defaultHeightDp.toFloat()
        }
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

        val w = if (minW > 0) minW.toFloat() else type.defaultWidthDp.toFloat()
        val h = if (maxH > 0) maxH.toFloat() else if (minH > 0) minH.toFloat() else type.defaultHeightDp.toFloat()
        // If landscape orientation swaps them, keep reasonable aspect pair
        return if (maxW > 0 && minH > 0 && maxW > minW * 1.4f && h < w * 0.55f) {
            maxW.toFloat() to minH.toFloat()
        } else {
            w to h
        }
    }

    /**
     * Builds an Android 12+ responsive SizeF RemoteViews map containing exact portrait & landscape
     * renders, so rotating a tablet switches cleanly with zero stretching. Falls back cleanly
     * to a single orientation-aware RemoteViews on API 26–30.
     */
    fun buildResponsiveRemoteViews(
        context: Context,
        options: Bundle?,
        type: WidgetType,
        render: (widthDp: Float, heightDp: Float) -> RemoteViews
    ): RemoteViews {
        val portraitW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)?.takeIf { it > 0 }?.toFloat()
            ?: type.defaultWidthDp.toFloat()
        val portraitH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)?.takeIf { it > 0 }?.toFloat()
            ?: type.defaultHeightDp.toFloat()
        val landW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)?.takeIf { it > 0 }?.toFloat()
            ?: portraitW
        val landH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)?.takeIf { it > 0 }?.toFloat()
            ?: portraitH

        val isLandscapeNow = context.resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val map = LinkedHashMap<SizeF, RemoteViews>()
            map[SizeF(portraitW, portraitH)] = render(portraitW, portraitH)
            if (kotlin.math.abs(landW - portraitW) > 28f || kotlin.math.abs(landH - portraitH) > 28f) {
                map[SizeF(landW, landH)] = render(landW, landH)
            }
            RemoteViews(map)
        } else {
            if (isLandscapeNow) render(landW, landH) else render(portraitW, portraitH)
        }
    }
}
