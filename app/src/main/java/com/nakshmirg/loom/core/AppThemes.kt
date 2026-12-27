package com.nakshmirg.loom.core

import android.app.Activity
import com.nakshmirg.loom.R

/**
 * Curated themes for the Loom app itself (separate from widget themes).
 */
data class AppThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val isLight: Boolean,
    val bgColor: Int,
    val surfaceColor: Int,
    val accentColor: Int,
    val textColor: Int,
    val secondaryTextColor: Int,
    val styleResId: Int
)

object AppThemes {

    val all: List<AppThemePreset> = listOf(
        AppThemePreset(
            id = "midnight_studio",
            name = "Midnight Studio",
            description = "Default cool dark slate with crisp sky-blue accent.",
            isLight = false,
            bgColor = 0xFF0F131A.toInt(),
            surfaceColor = 0xFF181E29.toInt(),
            accentColor = 0xFF7CC4FA.toInt(),
            textColor = 0xFFF4F7FB.toInt(),
            secondaryTextColor = 0xFF9AA6B8.toInt(),
            styleResId = R.style.Theme_Loom
        ),
        AppThemePreset(
            id = "amoled_pure",
            name = "AMOLED Pure",
            description = "True #000000 black background with mint accent.",
            isLight = false,
            bgColor = 0xFF000000.toInt(),
            surfaceColor = 0xFF0D0D0F.toInt(),
            accentColor = 0xFF8CF2B5.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            secondaryTextColor = 0xFF959BA6.toInt(),
            styleResId = R.style.Theme_Loom_Amoled
        ),
        AppThemePreset(
            id = "obsidian_amber",
            name = "Obsidian Amber",
            description = "Smoked espresso dark mode with warm gold highlights.",
            isLight = false,
            bgColor = 0xFF0E0D0C.toInt(),
            surfaceColor = 0xFF1A1715.toInt(),
            accentColor = 0xFFF5B971.toInt(),
            textColor = 0xFFF7F3EE.toInt(),
            secondaryTextColor = 0xFFABA197.toInt(),
            styleResId = R.style.Theme_Loom_ObsidianAmber
        ),
        AppThemePreset(
            id = "forest_night",
            name = "Forest Night",
            description = "Deep pine dark studio accented with calm sage mint.",
            isLight = false,
            bgColor = 0xFF0D1611.toInt(),
            surfaceColor = 0xFF15231B.toInt(),
            accentColor = 0xFF9CD19B.toInt(),
            textColor = 0xFFF1F7F2.toInt(),
            secondaryTextColor = 0xFF99B3A1.toInt(),
            styleResId = R.style.Theme_Loom_ForestNight
        ),
        AppThemePreset(
            id = "indigo_velvet",
            name = "Indigo Velvet",
            description = "Twilight navy backdrop with soft periwinkle accent.",
            isLight = false,
            bgColor = 0xFF0E1020.toInt(),
            surfaceColor = 0xFF171B33.toInt(),
            accentColor = 0xFF8FA8FF.toInt(),
            textColor = 0xFFF4F6FF.toInt(),
            secondaryTextColor = 0xFF9AA5CC.toInt(),
            styleResId = R.style.Theme_Loom_IndigoVelvet
        ),
        AppThemePreset(
            id = "ocean_deep",
            name = "Ocean Deep",
            description = "Coastal deep teal surface with seafoam cyan accent.",
            isLight = false,
            bgColor = 0xFF09151B.toInt(),
            surfaceColor = 0xFF11242D.toInt(),
            accentColor = 0xFF56CFE1.toInt(),
            textColor = 0xFFEFF9FB.toInt(),
            secondaryTextColor = 0xFF92B7C2.toInt(),
            styleResId = R.style.Theme_Loom_OceanDeep
        ),
        AppThemePreset(
            id = "rose_dusk",
            name = "Rose Dusk",
            description = "Warm plum evening mode paired with coral peach.",
            isLight = false,
            bgColor = 0xFF1A1018.toInt(),
            surfaceColor = 0xFF271824.toInt(),
            accentColor = 0xFFFF9671.toInt(),
            textColor = 0xFFFFF4F6.toInt(),
            secondaryTextColor = 0xFFC7A5B4.toInt(),
            styleResId = R.style.Theme_Loom_RoseDusk
        ),
        AppThemePreset(
            id = "nordic_day",
            name = "Nordic Day",
            description = "Crisp light slate interface with deep teal accents.",
            isLight = true,
            bgColor = 0xFFEEF3F7.toInt(),
            surfaceColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF3E7B78.toInt(),
            textColor = 0xFF18232E.toInt(),
            secondaryTextColor = 0xFF56697A.toInt(),
            styleResId = R.style.Theme_Loom_NordicDay
        ),
        AppThemePreset(
            id = "paper_warm",
            name = "Paper Warm",
            description = "Warm alabaster light mode with terracotta ink.",
            isLight = true,
            bgColor = 0xFFF5F0E6.toInt(),
            surfaceColor = 0xFFFCF9F3.toInt(),
            accentColor = 0xFFB85C38.toInt(),
            textColor = 0xFF1E1B18.toInt(),
            secondaryTextColor = 0xFF6D655B.toInt(),
            styleResId = R.style.Theme_Loom_PaperWarm
        ),
        AppThemePreset(
            id = "lavender_day",
            name = "Lavender Day",
            description = "Airy daylight lilac cards with violet highlights.",
            isLight = true,
            bgColor = 0xFFF2EEF9.toInt(),
            surfaceColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF7B5AC9.toInt(),
            textColor = 0xFF231C36.toInt(),
            secondaryTextColor = 0xFF6A5F84.toInt(),
            styleResId = R.style.Theme_Loom_LavenderDay
        )
    )

    fun byId(id: String?): AppThemePreset =
        all.firstOrNull { it.id == id } ?: all.first()

    /**
     * Must be called before super.onCreate() / setContentView() in every Activity.
     */
    fun apply(activity: Activity) {
        val preset = byId(ConfigStore.getAppThemeId(activity))
        activity.setTheme(preset.styleResId)
    }
}
