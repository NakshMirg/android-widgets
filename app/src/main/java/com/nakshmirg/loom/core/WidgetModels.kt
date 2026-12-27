package com.nakshmirg.loom.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * All 22 modular home screen widgets provided by Loom v1.1.
 */
enum class WidgetType(
    val id: String,
    val displayName: String,
    val category: WidgetCategory,
    val description: String,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
    val minCellsW: Int,
    val minCellsH: Int
) {
    // --- CLOCKS ---
    DIGITAL_CLOCK(
        id = "digital_clock",
        displayName = "Digital Clock",
        category = WidgetCategory.CLOCKS,
        description = "Horizontal, stacked, split flip, pill, word & terminal clock styles.",
        defaultWidthDp = 250, defaultHeightDp = 110, minCellsW = 3, minCellsH = 2
    ),
    ANALOG_CLOCK(
        id = "analog_clock",
        displayName = "Analog Clock",
        category = WidgetCategory.CLOCKS,
        description = "Precision vector dial with ticks, dots, minimal & chrono ring styles.",
        defaultWidthDp = 160, defaultHeightDp = 160, minCellsW = 2, minCellsH = 2
    ),
    WORLD_CLOCK(
        id = "world_clock",
        displayName = "World Clock",
        category = WidgetCategory.CLOCKS,
        description = "Track up to 3 global time zones with day/night dot indicators.",
        defaultWidthDp = 260, defaultHeightDp = 120, minCellsW = 4, minCellsH = 2
    ),

    // --- CALENDAR ---
    CALENDAR_MONTH(
        id = "calendar_month",
        displayName = "Calendar Month",
        category = WidgetCategory.CALENDAR,
        description = "Clean month grid with today highlight and week-start option.",
        defaultWidthDp = 260, defaultHeightDp = 220, minCellsW = 4, minCellsH = 3
    ),
    CALENDAR_AGENDA(
        id = "calendar_agenda",
        displayName = "Calendar Agenda",
        category = WidgetCategory.CALENDAR,
        description = "Upcoming device calendar events with graceful month fallback.",
        defaultWidthDp = 260, defaultHeightDp = 150, minCellsW = 4, minCellsH = 2
    ),

    // --- SEARCH & AI ---
    SEARCH_BAR(
        id = "search_bar",
        displayName = "Smart Search Bar",
        category = WidgetCategory.SEARCH_AI,
        description = "Configurable engine with Voice, Lens, Google AI Mode & Gemini buttons.",
        defaultWidthDp = 310, defaultHeightDp = 64, minCellsW = 4, minCellsH = 1
    ),
    AI_HUB(
        id = "ai_hub",
        displayName = "AI Prompt Hub",
        category = WidgetCategory.SEARCH_AI,
        description = "One-tap launch pad for Gemini, Google AI Mode, Perplexity & Voice.",
        defaultWidthDp = 270, defaultHeightDp = 100, minCellsW = 4, minCellsH = 2
    ),

    // --- SYSTEM & UTILITY ---
    BATTERY(
        id = "battery",
        displayName = "Battery & Device Health",
        category = WidgetCategory.SYSTEM,
        description = "Circular battery ring with charging indicator, temp & RAM bar.",
        defaultWidthDp = 170, defaultHeightDp = 140, minCellsW = 2, minCellsH = 2
    ),
    STORAGE_INFO(
        id = "storage_info",
        displayName = "Storage & System Info",
        category = WidgetCategory.SYSTEM,
        description = "Free/used storage gauge, RAM usage & device uptime summary.",
        defaultWidthDp = 230, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    QUICK_DOCK(
        id = "quick_dock",
        displayName = "Quick App Dock",
        category = WidgetCategory.SYSTEM,
        description = "2–6 app shortcuts that reflow seamlessly on phones & tablets.",
        defaultWidthDp = 290, defaultHeightDp = 82, minCellsW = 4, minCellsH = 1
    ),
    QUICK_CONTACT(
        id = "quick_contact",
        displayName = "Quick Action Card",
        category = WidgetCategory.SYSTEM,
        description = "One-tap Call, Message or custom shortcut card.",
        defaultWidthDp = 190, defaultHeightDp = 110, minCellsW = 3, minCellsH = 2
    ),

    // --- PRODUCTIVITY ---
    HABIT(
        id = "habit",
        displayName = "Habit & Streak",
        category = WidgetCategory.PRODUCTIVITY,
        description = "One-tap daily check-in with 7-day dot matrix and streak counter.",
        defaultWidthDp = 200, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    POMODORO(
        id = "pomodoro",
        displayName = "Focus / Pomodoro",
        category = WidgetCategory.PRODUCTIVITY,
        description = "Tap to start/pause a 25m focus or 5m break timer right on home screen.",
        defaultWidthDp = 200, defaultHeightDp = 130, minCellsW = 3, minCellsH = 2
    ),
    CHECKLIST(
        id = "checklist",
        displayName = "Mini Checklist",
        category = WidgetCategory.PRODUCTIVITY,
        description = "Interactive home-screen to-do list. Tap to cycle items done.",
        defaultWidthDp = 230, defaultHeightDp = 160, minCellsW = 3, minCellsH = 2
    ),
    COUNTDOWN(
        id = "countdown",
        displayName = "Event Countdown",
        category = WidgetCategory.PRODUCTIVITY,
        description = "Track days remaining to a launch, trip, or milestone.",
        defaultWidthDp = 200, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    YEAR_PROGRESS(
        id = "year_progress",
        displayName = "Year & Day Progress",
        category = WidgetCategory.PRODUCTIVITY,
        description = "Visual dot matrix or sleek bars tracking year, month & day elapsed.",
        defaultWidthDp = 250, defaultHeightDp = 120, minCellsW = 4, minCellsH = 2
    ),

    // --- LIFESTYLE ---
    NOTE_QUOTE(
        id = "note_quote",
        displayName = "Note & Daily Quote",
        category = WidgetCategory.LIFESTYLE,
        description = "Pin a personal reminder or rotate curated minimalist quotes.",
        defaultWidthDp = 250, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    HYDRATION(
        id = "hydration",
        displayName = "Hydration Tracker",
        category = WidgetCategory.LIFESTYLE,
        description = "One-tap daily water intake ring with customizable cup goal.",
        defaultWidthDp = 170, defaultHeightDp = 135, minCellsW = 2, minCellsH = 2
    ),
    PHOTO_FRAME(
        id = "photo_frame",
        displayName = "Minimal Photo Frame",
        category = WidgetCategory.LIFESTYLE,
        description = "Frame a favorite photo with glass, polaroid or rounded styling.",
        defaultWidthDp = 200, defaultHeightDp = 200, minCellsW = 3, minCellsH = 3
    ),
    MOON_PHASE(
        id = "moon_phase",
        displayName = "Moon & Golden Hour",
        category = WidgetCategory.LIFESTYLE,
        description = "Live moon phase disc, illumination % and golden hour window.",
        defaultWidthDp = 210, defaultHeightDp = 130, minCellsW = 3, minCellsH = 2
    ),

    // --- MEDIA & WEATHER ---
    MEDIA(
        id = "media",
        displayName = "Media Control",
        category = WidgetCategory.MEDIA_WEATHER,
        description = "Active track, artist & Play/Pause/Skip controls via MediaSession.",
        defaultWidthDp = 280, defaultHeightDp = 110, minCellsW = 4, minCellsH = 2
    ),
    WEATHER(
        id = "weather",
        displayName = "Weather & Sun Arc",
        category = WidgetCategory.MEDIA_WEATHER,
        description = "Open-Meteo forecast with high/low temps and sunrise/sunset arc.",
        defaultWidthDp = 260, defaultHeightDp = 140, minCellsW = 4, minCellsH = 2
    );

    companion object {
        fun fromId(id: String?): WidgetType =
            entries.firstOrNull { it.id == id } ?: DIGITAL_CLOCK
    }
}

enum class WidgetCategory(val label: String) {
    CLOCKS("Clocks"),
    CALENDAR("Calendar"),
    SEARCH_AI("Search & AI"),
    SYSTEM("System"),
    PRODUCTIVITY("Productivity"),
    LIFESTYLE("Lifestyle"),
    MEDIA_WEATHER("Media & Weather")
}

enum class SearchEngine(val id: String, val label: String, val searchUrlPrefix: String) {
    GOOGLE("google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("brave", "Brave", "https://search.brave.com/search?q="),
    PERPLEXITY("perplexity", "Perplexity", "https://www.perplexity.ai/search?q=");

    companion object {
        fun fromId(id: String?): SearchEngine =
            entries.firstOrNull { it.id == id } ?: GOOGLE

        const val GOOGLE_AI_MODE_URL = "https://www.google.com/search?udm=50"
        const val GEMINI_PACKAGE = "com.google.android.apps.bard"
        const val GEMINI_WEB_URL = "https://gemini.google.com/"
        const val LENS_PACKAGE = "com.google.ar.lens"
        const val PERPLEXITY_URL = "https://www.perplexity.ai/"
    }
}

data class ThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val bgColor: Int,
    val bgAlpha: Int,
    val accentColor: Int,
    val textColor: Int,
    val secondaryTextColor: Int,
    val borderAlpha: Int,
    val cornerRadiusDp: Float,
    val borderWidthDp: Float,
    val frostedSheen: Boolean,
    val grainEnabled: Boolean,
    val useDynamicColors: Boolean = false,
    val defaultFontId: String = FontManager.SYSTEM_SANS
)

data class WidgetConfig(
    val themeId: String = "frosted_minimal",
    val bgColor: Int = 0xFF141820.toInt(),
    val bgAlpha: Int = 185,
    val accentColor: Int = 0xFF7CC4FA.toInt(),
    val textColor: Int = 0xFFF5F7FA.toInt(),
    val secondaryTextColor: Int = 0xFFB0BAC9.toInt(),
    val cornerRadiusDp: Float = 24f,
    val borderWidthDp: Float = 1.0f,
    val borderAlpha: Int = 55,
    val paddingDp: Float = 16f,
    val frostedSheen: Boolean = true,
    val grainEnabled: Boolean = false,
    val shadowEnabled: Boolean = true,
    val useDynamicColors: Boolean = false,
    val fontId: String = FontManager.SYSTEM_SANS,
    val textScale: Float = 1.0f,
    val alignment: String = "left", // "left", "center", "right"
    // Style variant key (e.g., "stacked", "split_flip", "word", "dots", "trio", "polaroid")
    val styleVariant: String = "default",
    // Widget-specific options
    val use24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val analogDialStyle: String = "ticks", // "ticks", "dots", "minimal", "chrono"
    val worldClockZones: List<String> = listOf("Asia/Kolkata", "Europe/London", "America/New_York"),
    val weekStartsMonday: Boolean = true,
    val searchEngine: String = SearchEngine.GOOGLE.id,
    val searchShowVoice: Boolean = true,
    val searchShowLens: Boolean = true,
    val searchShowAiMode: Boolean = true,
    val searchShowGemini: Boolean = true,
    val searchPlaceholder: String = "Search the web…",
    val showRamInBattery: Boolean = true,
    val dockPackages: List<String> = emptyList(),
    val contactLabel: String = "Quick Call",
    val contactNumber: String = "",
    val noteMode: String = "quote", // "note" or "quote"
    val noteText: String = "Stay focused. Keep it simple.",
    val habitTitle: String = "Daily Focus",
    val checklistItems: List<String> = listOf("Plan top 3 priorities", "Deep work block", "Evening walk"),
    val checklistDoneMask: Int = 1,
    val hydrationGoal: Int = 8,
    val photoUriString: String = "",
    val photoCaption: String = "Good memories",
    val countdownTitle: String = "New Year",
    val countdownEpochMillis: Long = 0L,
    val weatherUseCelsius: Boolean = true,
    val weatherShowSunArc: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("themeId", themeId)
        put("bgColor", bgColor)
        put("bgAlpha", bgAlpha.coerceIn(0, 255))
        put("accentColor", accentColor)
        put("textColor", textColor)
        put("secondaryTextColor", secondaryTextColor)
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("borderWidthDp", borderWidthDp.toDouble())
        put("borderAlpha", borderAlpha.coerceIn(0, 255))
        put("paddingDp", paddingDp.toDouble())
        put("frostedSheen", frostedSheen)
        put("grainEnabled", grainEnabled)
        put("shadowEnabled", shadowEnabled)
        put("useDynamicColors", useDynamicColors)
        put("fontId", fontId)
        put("textScale", textScale.toDouble())
        put("alignment", alignment)
        put("styleVariant", styleVariant)
        put("use24Hour", use24Hour)
        put("showSeconds", showSeconds)
        put("showDate", showDate)
        put("analogDialStyle", analogDialStyle)
        put("worldClockZones", JSONArray(worldClockZones))
        put("weekStartsMonday", weekStartsMonday)
        put("searchEngine", searchEngine)
        put("searchShowVoice", searchShowVoice)
        put("searchShowLens", searchShowLens)
        put("searchShowAiMode", searchShowAiMode)
        put("searchShowGemini", searchShowGemini)
        put("searchPlaceholder", searchPlaceholder)
        put("showRamInBattery", showRamInBattery)
        put("dockPackages", JSONArray(dockPackages))
        put("contactLabel", contactLabel)
        put("contactNumber", contactNumber)
        put("noteMode", noteMode)
        put("noteText", noteText)
        put("habitTitle", habitTitle)
        put("checklistItems", JSONArray(checklistItems))
        put("checklistDoneMask", checklistDoneMask)
        put("hydrationGoal", hydrationGoal)
        put("photoUriString", photoUriString)
        put("photoCaption", photoCaption)
        put("countdownTitle", countdownTitle)
        put("countdownEpochMillis", countdownEpochMillis)
        put("weatherUseCelsius", weatherUseCelsius)
        put("weatherShowSunArc", weatherShowSunArc)
    }

    fun applyTheme(preset: ThemePreset): WidgetConfig = copy(
        themeId = preset.id,
        bgColor = preset.bgColor,
        bgAlpha = preset.bgAlpha,
        accentColor = preset.accentColor,
        textColor = preset.textColor,
        secondaryTextColor = preset.secondaryTextColor,
        cornerRadiusDp = preset.cornerRadiusDp,
        borderWidthDp = preset.borderWidthDp,
        borderAlpha = preset.borderAlpha,
        frostedSheen = preset.frostedSheen,
        grainEnabled = preset.grainEnabled,
        useDynamicColors = preset.useDynamicColors,
        fontId = preset.defaultFontId
    )

    companion object {
        private fun readStringList(json: JSONObject, key: String, fallback: List<String>): List<String> {
            val arr = json.optJSONArray(key) ?: return fallback
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                if (item.isNotBlank()) out.add(item)
            }
            return if (out.isEmpty()) fallback else out
        }

        fun fromJson(json: JSONObject): WidgetConfig = WidgetConfig(
            themeId = json.optString("themeId", "frosted_minimal"),
            bgColor = json.optInt("bgColor", 0xFF141820.toInt()),
            bgAlpha = json.optInt("bgAlpha", 185).coerceIn(0, 255),
            accentColor = json.optInt("accentColor", 0xFF7CC4FA.toInt()),
            textColor = json.optInt("textColor", 0xFFF5F7FA.toInt()),
            secondaryTextColor = json.optInt("secondaryTextColor", 0xFFB0BAC9.toInt()),
            cornerRadiusDp = json.optDouble("cornerRadiusDp", 24.0).toFloat().coerceIn(0f, 48f),
            borderWidthDp = json.optDouble("borderWidthDp", 1.0).toFloat().coerceIn(0f, 6f),
            borderAlpha = json.optInt("borderAlpha", 55).coerceIn(0, 255),
            paddingDp = json.optDouble("paddingDp", 16.0).toFloat().coerceIn(4f, 36f),
            frostedSheen = json.optBoolean("frostedSheen", true),
            grainEnabled = json.optBoolean("grainEnabled", false),
            shadowEnabled = json.optBoolean("shadowEnabled", true),
            useDynamicColors = json.optBoolean("useDynamicColors", false),
            fontId = json.optString("fontId", FontManager.SYSTEM_SANS),
            textScale = json.optDouble("textScale", 1.0).toFloat().coerceIn(0.6f, 1.6f),
            alignment = json.optString("alignment", "left"),
            styleVariant = json.optString("styleVariant", "default"),
            use24Hour = json.optBoolean("use24Hour", false),
            showSeconds = json.optBoolean("showSeconds", false),
            showDate = json.optBoolean("showDate", true),
            analogDialStyle = json.optString("analogDialStyle", "ticks"),
            worldClockZones = readStringList(json, "worldClockZones", listOf("Asia/Kolkata", "Europe/London", "America/New_York")),
            weekStartsMonday = json.optBoolean("weekStartsMonday", true),
            searchEngine = json.optString("searchEngine", SearchEngine.GOOGLE.id),
            searchShowVoice = json.optBoolean("searchShowVoice", true),
            searchShowLens = json.optBoolean("searchShowLens", true),
            searchShowAiMode = json.optBoolean("searchShowAiMode", true),
            searchShowGemini = json.optBoolean("searchShowGemini", true),
            searchPlaceholder = json.optString("searchPlaceholder", "Search the web…"),
            showRamInBattery = json.optBoolean("showRamInBattery", true),
            dockPackages = readStringList(json, "dockPackages", emptyList()),
            contactLabel = json.optString("contactLabel", "Quick Call"),
            contactNumber = json.optString("contactNumber", ""),
            noteMode = json.optString("noteMode", "quote"),
            noteText = json.optString("noteText", "Stay focused. Keep it simple."),
            habitTitle = json.optString("habitTitle", "Daily Focus"),
            checklistItems = readStringList(json, "checklistItems", listOf("Plan top 3 priorities", "Deep work block", "Evening walk")),
            checklistDoneMask = json.optInt("checklistDoneMask", 1),
            hydrationGoal = json.optInt("hydrationGoal", 8).coerceIn(1, 20),
            photoUriString = json.optString("photoUriString", ""),
            photoCaption = json.optString("photoCaption", "Good memories"),
            countdownTitle = json.optString("countdownTitle", "New Year"),
            countdownEpochMillis = json.optLong("countdownEpochMillis", 0L),
            weatherUseCelsius = json.optBoolean("weatherUseCelsius", true),
            weatherShowSunArc = json.optBoolean("weatherShowSunArc", true)
        )
    }
}

data class HabitState(
    val streak: Int = 0,
    val lastCompletedEpochDay: Long = -1L,
    val completedDaysMask: Int = 0
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("streak", streak)
        put("lastCompletedEpochDay", lastCompletedEpochDay)
        put("completedDaysMask", completedDaysMask)
    }

    companion object {
        fun fromJson(json: JSONObject): HabitState = HabitState(
            streak = json.optInt("streak", 0),
            lastCompletedEpochDay = json.optLong("lastCompletedEpochDay", -1L),
            completedDaysMask = json.optInt("completedDaysMask", 0)
        )
    }
}

data class PomodoroState(
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val updatedAtMillis: Long = 0L
) {
    fun liveRemainingSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        if (!isRunning || updatedAtMillis <= 0L) return remainingSeconds.coerceAtLeast(0)
        val elapsed = ((nowMillis - updatedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        return (remainingSeconds - elapsed).coerceAtLeast(0)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("isRunning", isRunning)
        put("isBreak", isBreak)
        put("remainingSeconds", remainingSeconds)
        put("updatedAtMillis", updatedAtMillis)
    }

    companion object {
        fun fromJson(json: JSONObject): PomodoroState = PomodoroState(
            isRunning = json.optBoolean("isRunning", false),
            isBreak = json.optBoolean("isBreak", false),
            remainingSeconds = json.optInt("remainingSeconds", 25 * 60),
            updatedAtMillis = json.optLong("updatedAtMillis", 0L)
        )
    }
}

data class HydrationState(
    val cupsToday: Int = 0,
    val epochDay: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("cupsToday", cupsToday)
        put("epochDay", epochDay)
    }

    companion object {
        fun fromJson(json: JSONObject): HydrationState = HydrationState(
            cupsToday = json.optInt("cupsToday", 0),
            epochDay = json.optLong("epochDay", 0L)
        )
    }
}

data class WeatherSnapshot(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val tempC: Double,
    val highC: Double,
    val lowC: Double,
    val weatherCode: Int,
    val sunriseEpochMillis: Long,
    val sunsetEpochMillis: Long,
    val updatedAtMillis: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("cityName", cityName)
        put("latitude", latitude)
        put("longitude", longitude)
        put("tempC", tempC)
        put("highC", highC)
        put("lowC", lowC)
        put("weatherCode", weatherCode)
        put("sunriseEpochMillis", sunriseEpochMillis)
        put("sunsetEpochMillis", sunsetEpochMillis)
        put("updatedAtMillis", updatedAtMillis)
    }

    companion object {
        fun fromJson(json: JSONObject): WeatherSnapshot = WeatherSnapshot(
            cityName = json.optString("cityName", "Local"),
            latitude = json.optDouble("latitude", 0.0),
            longitude = json.optDouble("longitude", 0.0),
            tempC = json.optDouble("tempC", 22.0),
            highC = json.optDouble("highC", 26.0),
            lowC = json.optDouble("lowC", 18.0),
            weatherCode = json.optInt("weatherCode", 0),
            sunriseEpochMillis = json.optLong("sunriseEpochMillis", 0L),
            sunsetEpochMillis = json.optLong("sunsetEpochMillis", 0L),
            updatedAtMillis = json.optLong("updatedAtMillis", 0L)
        )
    }
}
