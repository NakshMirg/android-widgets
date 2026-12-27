package com.nakshmirg.loom.core

import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * 16 curated built-in themes + Android 12+ Material You dynamic color resolution.
 */
object ThemePresets {

    val all: List<ThemePreset> = listOf(
        ThemePreset(
            id = "frosted_minimal",
            name = "Frosted Minimal",
            description = "Cool translucent glass, hairline edge, crisp sans typography.",
            bgColor = 0xFF141820.toInt(), bgAlpha = 185, accentColor = 0xFF7CC4FA.toInt(),
            textColor = 0xFFF5F7FA.toInt(), secondaryTextColor = 0xFFB0BAC9.toInt(),
            borderAlpha = 60, cornerRadiusDp = 24f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.SYSTEM_SANS
        ),
        ThemePreset(
            id = "obsidian_glass",
            name = "Obsidian Glass",
            description = "Deep smoked charcoal with subtle grain and luminous amber.",
            bgColor = 0xFF0E1014.toInt(), bgAlpha = 215, accentColor = 0xFFF5B971.toInt(),
            textColor = 0xFFF4F4F6.toInt(), secondaryTextColor = 0xFF9BA1AC.toInt(),
            borderAlpha = 70, cornerRadiusDp = 22f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = true, defaultFontId = FontManager.GEOMETRIC_SANS
        ),
        ThemePreset(
            id = "paper_editorial",
            name = "Paper Editorial",
            description = "Warm alabaster card with deep ink serif headings.",
            bgColor = 0xFFF6F1E7.toInt(), bgAlpha = 238, accentColor = 0xFFB85C38.toInt(),
            textColor = 0xFF1D1B18.toInt(), secondaryTextColor = 0xFF6B655B.toInt(),
            borderAlpha = 38, cornerRadiusDp = 18f, borderWidthDp = 1.0f,
            frostedSheen = false, grainEnabled = true, defaultFontId = FontManager.EDITORIAL_SERIF
        ),
        ThemePreset(
            id = "amoled_void",
            name = "AMOLED Void",
            description = "Pure black surface with crisp monospace precision.",
            bgColor = 0xFF000000.toInt(), bgAlpha = 245, accentColor = 0xFF8CF2B5.toInt(),
            textColor = 0xFFFFFFFF.toInt(), secondaryTextColor = 0xFF8E959E.toInt(),
            borderAlpha = 50, cornerRadiusDp = 20f, borderWidthDp = 1.0f,
            frostedSheen = false, grainEnabled = false, defaultFontId = FontManager.CLEAN_MONO
        ),
        ThemePreset(
            id = "nordic_mist",
            name = "Nordic Mist",
            description = "Airy slate blue-grey glass paired with calm sage.",
            bgColor = 0xFFE9EFF4.toInt(), bgAlpha = 205, accentColor = 0xFF3E7B78.toInt(),
            textColor = 0xFF1C2733.toInt(), secondaryTextColor = 0xFF5A6B7A.toInt(),
            borderAlpha = 90, cornerRadiusDp = 26f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.ROUNDED_DISPLAY
        ),
        ThemePreset(
            id = "monet_adaptive",
            name = "Monet Adaptive",
            description = "Follows your Android 12+ wallpaper palette automatically.",
            bgColor = 0xFF1B2028.toInt(), bgAlpha = 200, accentColor = 0xFF9AC8FF.toInt(),
            textColor = 0xFFF2F5F9.toInt(), secondaryTextColor = 0xFFB5C0CE.toInt(),
            borderAlpha = 60, cornerRadiusDp = 24f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, useDynamicColors = true, defaultFontId = FontManager.SYSTEM_SANS
        ),
        // --- 10 NEW THEMES ---
        ThemePreset(
            id = "nothing_mono",
            name = "Nothing Monochrome",
            description = "Crisp stark black, pure white & signature signal red.",
            bgColor = 0xFF111111.toInt(), bgAlpha = 240, accentColor = 0xFFFF3B30.toInt(),
            textColor = 0xFFFFFFFF.toInt(), secondaryTextColor = 0xFF8C8C8C.toInt(),
            borderAlpha = 45, cornerRadiusDp = 28f, borderWidthDp = 1.0f,
            frostedSheen = false, grainEnabled = false, defaultFontId = FontManager.CLEAN_MONO
        ),
        ThemePreset(
            id = "retro_terminal",
            name = "Retro Terminal",
            description = "Phosphor green monospace over deep CRT charcoal.",
            bgColor = 0xFF0A140F.toInt(), bgAlpha = 236, accentColor = 0xFF4AF626.toInt(),
            textColor = 0xFFD8FFE0.toInt(), secondaryTextColor = 0xFF6AA87B.toInt(),
            borderAlpha = 75, cornerRadiusDp = 14f, borderWidthDp = 1.2f,
            frostedSheen = false, grainEnabled = true, defaultFontId = FontManager.CLEAN_MONO
        ),
        ThemePreset(
            id = "terracotta_warm",
            name = "Terracotta Warm",
            description = "Sun-baked clay tones with soft espresso ink.",
            bgColor = 0xFF2B1C17.toInt(), bgAlpha = 220, accentColor = 0xFFE58A65.toInt(),
            textColor = 0xFFFBF2EC.toInt(), secondaryTextColor = 0xFFC7ADA2.toInt(),
            borderAlpha = 50, cornerRadiusDp = 24f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = true, defaultFontId = FontManager.EDITORIAL_SERIF
        ),
        ThemePreset(
            id = "forest_moss",
            name = "Forest Moss",
            description = "Grounded pine green paired with warm lichen mint.",
            bgColor = 0xFF131F19.toInt(), bgAlpha = 220, accentColor = 0xFF9CD19B.toInt(),
            textColor = 0xFFF1F7F2.toInt(), secondaryTextColor = 0xFFA1B8A6.toInt(),
            borderAlpha = 55, cornerRadiusDp = 24f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.GEOMETRIC_SANS
        ),
        ThemePreset(
            id = "midnight_indigo",
            name = "Midnight Indigo",
            description = "Velvet twilight navy with electric periwinkle accent.",
            bgColor = 0xFF13172B.toInt(), bgAlpha = 215, accentColor = 0xFF8FA8FF.toInt(),
            textColor = 0xFFF4F6FF.toInt(), secondaryTextColor = 0xFF9AA5CC.toInt(),
            borderAlpha = 65, cornerRadiusDp = 24f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.GEOMETRIC_SANS
        ),
        ThemePreset(
            id = "sunset_dusk",
            name = "Sunset Dusk",
            description = "Warm plum twilight lifted with coral peach.",
            bgColor = 0xFF241522.toInt(), bgAlpha = 210, accentColor = 0xFFFF9671.toInt(),
            textColor = 0xFFFFF4F1.toInt(), secondaryTextColor = 0xFFC7A8B5.toInt(),
            borderAlpha = 60, cornerRadiusDp = 26f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = true, defaultFontId = FontManager.ROUNDED_DISPLAY
        ),
        ThemePreset(
            id = "lavender_mist",
            name = "Lavender Mist",
            description = "Soft daylight lilac glass with deep violet typography.",
            bgColor = 0xFFF0ECF8.toInt(), bgAlpha = 225, accentColor = 0xFF7B5AC9.toInt(),
            textColor = 0xFF231C36.toInt(), secondaryTextColor = 0xFF695F82.toInt(),
            borderAlpha = 80, cornerRadiusDp = 26f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.ROUNDED_DISPLAY
        ),
        ThemePreset(
            id = "ocean_slate",
            name = "Ocean Slate",
            description = "Coastal deep teal glass accented with seafoam cyan.",
            bgColor = 0xFF0E2028.toInt(), bgAlpha = 215, accentColor = 0xFF56CFE1.toInt(),
            textColor = 0xFFEFF9FB.toInt(), secondaryTextColor = 0xFF96BAC5.toInt(),
            borderAlpha = 62, cornerRadiusDp = 24f, borderWidthDp = 1.0f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.SYSTEM_SANS
        ),
        ThemePreset(
            id = "cream_minimal",
            name = "Cream Minimal",
            description = "Soft stone ivory card with crisp modern slate accent.",
            bgColor = 0xFFF8F6F2.toInt(), bgAlpha = 242, accentColor = 0xFF2C3E50.toInt(),
            textColor = 0xFF1A1A1A.toInt(), secondaryTextColor = 0xFF707070.toInt(),
            borderAlpha = 35, cornerRadiusDp = 22f, borderWidthDp = 1.0f,
            frostedSheen = false, grainEnabled = false, defaultFontId = FontManager.GEOMETRIC_SANS
        ),
        ThemePreset(
            id = "neon_cyber",
            name = "Neon Cyber",
            description = "High-contrast obsidian with luminous magenta-cyan edge.",
            bgColor = 0xFF090914.toInt(), bgAlpha = 232, accentColor = 0xFFFF4FD8.toInt(),
            textColor = 0xFFF5F5FF.toInt(), secondaryTextColor = 0xFF9EA0C8.toInt(),
            borderAlpha = 85, cornerRadiusDp = 18f, borderWidthDp = 1.4f,
            frostedSheen = true, grainEnabled = false, defaultFontId = FontManager.CLEAN_MONO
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
