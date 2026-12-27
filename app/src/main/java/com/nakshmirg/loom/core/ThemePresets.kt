package com.nakshmirg.loom.core

import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Curated built-in themes + Android 12+ Material You dynamic color resolution.
 */
object ThemePresets {

    val all: List<ThemePreset> = listOf(
        ThemePreset(
            id = "frosted_minimal",
            name = "Frosted Minimal",
            description = "Cool translucent glass, hairline edge, crisp sans typography.",
            bgColor = 0xFF141820.toInt(),
            bgAlpha = 185,
            accentColor = 0xFF7CC4FA.toInt(),
            textColor = 0xFFF5F7FA.toInt(),
            secondaryTextColor = 0xFFB0BAC9.toInt(),
            borderAlpha = 60,
            cornerRadiusDp = 24f,
            borderWidthDp = 1.0f,
            frostedSheen = true,
            grainEnabled = false,
            defaultFontId = FontManager.SYSTEM_SANS
        ),
        ThemePreset(
            id = "obsidian_glass",
            name = "Obsidian Glass",
            description = "Deep smoked charcoal with subtle grain and luminous amber.",
            bgColor = 0xFF0E1014.toInt(),
            bgAlpha = 215,
            accentColor = 0xFFF5B971.toInt(),
            textColor = 0xFFF4F4F6.toInt(),
            secondaryTextColor = 0xFF9BA1AC.toInt(),
            borderAlpha = 70,
            cornerRadiusDp = 22f,
            borderWidthDp = 1.0f,
            frostedSheen = true,
            grainEnabled = true,
            defaultFontId = FontManager.GEOMETRIC_SANS
        ),
        ThemePreset(
            id = "paper_editorial",
            name = "Paper Editorial",
            description = "Warm alabaster card with deep ink serif headings.",
            bgColor = 0xFFF6F1E7.toInt(),
            bgAlpha = 238,
            accentColor = 0xFFB85C38.toInt(),
            textColor = 0xFF1D1B18.toInt(),
            secondaryTextColor = 0xFF6B655B.toInt(),
            borderAlpha = 38,
            cornerRadiusDp = 18f,
            borderWidthDp = 1.0f,
            frostedSheen = false,
            grainEnabled = true,
            defaultFontId = FontManager.EDITORIAL_SERIF
        ),
        ThemePreset(
            id = "amoled_void",
            name = "AMOLED Void",
            description = "Pure black surface with crisp monospace precision.",
            bgColor = 0xFF000000.toInt(),
            bgAlpha = 245,
            accentColor = 0xFF8CF2B5.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            secondaryTextColor = 0xFF8E959E.toInt(),
            borderAlpha = 50,
            cornerRadiusDp = 20f,
            borderWidthDp = 1.0f,
            frostedSheen = false,
            grainEnabled = false,
            defaultFontId = FontManager.CLEAN_MONO
        ),
        ThemePreset(
            id = "nordic_mist",
            name = "Nordic Mist",
            description = "Airy slate blue-grey glass paired with calm sage.",
            bgColor = 0xFFE9EFF4.toInt(),
            bgAlpha = 205,
            accentColor = 0xFF3E7B78.toInt(),
            textColor = 0xFF1C2733.toInt(),
            secondaryTextColor = 0xFF5A6B7A.toInt(),
            borderAlpha = 90,
            cornerRadiusDp = 26f,
            borderWidthDp = 1.0f,
            frostedSheen = true,
            grainEnabled = false,
            defaultFontId = FontManager.ROUNDED_DISPLAY
        ),
        ThemePreset(
            id = "monet_adaptive",
            name = "Monet Adaptive",
            description = "Follows your Android 12+ wallpaper palette automatically.",
            bgColor = 0xFF1B2028.toInt(),
            bgAlpha = 200,
            accentColor = 0xFF9AC8FF.toInt(),
            textColor = 0xFFF2F5F9.toInt(),
            secondaryTextColor = 0xFFB5C0CE.toInt(),
            borderAlpha = 60,
            cornerRadiusDp = 24f,
            borderWidthDp = 1.0f,
            frostedSheen = true,
            grainEnabled = false,
            useDynamicColors = true,
            defaultFontId = FontManager.SYSTEM_SANS
        )
    )

    fun byId(id: String?): ThemePreset =
        all.firstOrNull { it.id == id } ?: all.first()

    /**
     * Resolves Android 12+ Material You colors onto [config] if dynamic colors are enabled.
     */
    fun resolveDynamicColors(context: Context, config: WidgetConfig): WidgetConfig {
        if (!config.useDynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return config
        }
        return try {
            val isDark = (context.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            if (isDark) {
                config.copy(
                    bgColor = ContextCompat.getColor(context, android.R.color.system_neutral1_900),
                    accentColor = ContextCompat.getColor(context, android.R.color.system_accent1_200),
                    textColor = ContextCompat.getColor(context, android.R.color.system_neutral1_50),
                    secondaryTextColor = ContextCompat.getColor(context, android.R.color.system_neutral2_300)
                )
            } else {
                config.copy(
                    bgColor = ContextCompat.getColor(context, android.R.color.system_neutral1_50),
                    accentColor = ContextCompat.getColor(context, android.R.color.system_accent1_600),
                    textColor = ContextCompat.getColor(context, android.R.color.system_neutral1_900),
                    secondaryTextColor = ContextCompat.getColor(context, android.R.color.system_neutral2_600)
                )
            }
        } catch (_: Throwable) {
            config
        }
    }
}
