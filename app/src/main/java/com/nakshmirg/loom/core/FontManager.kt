package com.nakshmirg.loom.core

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight font loader supporting System Sans + 4 compact bundled font options,
 * with safe fallbacks to built-in Android typefaces.
 */
object FontManager {
    const val SYSTEM_SANS = "system_sans"
    const val GEOMETRIC_SANS = "geometric_sans"
    const val CLEAN_MONO = "clean_mono"
    const val EDITORIAL_SERIF = "editorial_serif"
    const val ROUNDED_DISPLAY = "rounded_display"

    data class FontOption(val id: String, val label: String, val assetPath: String?)

    val options: List<FontOption> = listOf(
        FontOption(SYSTEM_SANS, "System Sans", null),
        FontOption(GEOMETRIC_SANS, "Geometric Sans", "fonts/geometric_sans.ttf"),
        FontOption(CLEAN_MONO, "Clean Mono", "fonts/clean_mono.ttf"),
        FontOption(EDITORIAL_SERIF, "Editorial Serif", "fonts/editorial_serif.ttf"),
        FontOption(ROUNDED_DISPLAY, "Rounded Display", "fonts/rounded_display.ttf")
    )

    private val cache = ConcurrentHashMap<String, Typeface>()

    fun get(context: Context, fontId: String, bold: Boolean = false): Typeface {
        val key = "$fontId:$bold"
        cache[key]?.let { return it }

        val base: Typeface = when (fontId) {
            GEOMETRIC_SANS -> loadAssetOrFallback(context, "fonts/geometric_sans.ttf", Typeface.SANS_SERIF)
            CLEAN_MONO -> loadAssetOrFallback(context, "fonts/clean_mono.ttf", Typeface.MONOSPACE)
            EDITORIAL_SERIF -> loadAssetOrFallback(context, "fonts/editorial_serif.ttf", Typeface.SERIF)
            ROUNDED_DISPLAY -> loadAssetOrFallback(context, "fonts/rounded_display.ttf", Typeface.SANS_SERIF)
            else -> Typeface.SANS_SERIF
        }
        val styled = if (bold) Typeface.create(base, Typeface.BOLD) else base
        cache[key] = styled
        return styled
    }

    private fun loadAssetOrFallback(context: Context, path: String, fallback: Typeface): Typeface {
        return try {
            Typeface.createFromAsset(context.assets, path)
        } catch (_: Throwable) {
            fallback
        }
    }

    fun labelFor(fontId: String): String =
        options.firstOrNull { it.id == fontId }?.label ?: "System Sans"
}
