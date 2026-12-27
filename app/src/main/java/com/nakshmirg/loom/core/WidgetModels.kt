package com.nakshmirg.loom.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * All 12 modular home screen widgets provided by Loom.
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
    DIGITAL_CLOCK(
        id = "digital_clock",
        displayName = "Digital Clock",
        category = WidgetCategory.CORE,
        description = "Crisp minimal time & date with 12/24h toggle and custom font.",
        defaultWidthDp = 250, defaultHeightDp = 110, minCellsW = 3, minCellsH = 2
    ),
    ANALOG_CLOCK(
        id = "analog_clock",
        displayName = "Analog Clock",
        category = WidgetCategory.CORE,
        description = "Precision vector dial with minimal ticks and optional accent seconds.",
        defaultWidthDp = 160, defaultHeightDp = 160, minCellsW = 2, minCellsH = 2
    ),
    CALENDAR_MONTH(
        id = "calendar_month",
        displayName = "Calendar Month",
        category = WidgetCategory.CORE,
        description = "Clean month grid with today highlight and week-start option.",
        defaultWidthDp = 260, defaultHeightDp = 220, minCellsW = 4, minCellsH = 3
    ),
    CALENDAR_AGENDA(
        id = "calendar_agenda",
        displayName = "Calendar Agenda",
        category = WidgetCategory.CORE,
        description = "Upcoming device calendar events with graceful month fallback.",
        defaultWidthDp = 260, defaultHeightDp = 150, minCellsW = 4, minCellsH = 2
    ),
    SEARCH_BAR(
        id = "search_bar",
        displayName = "Smart Search Bar",
        category = WidgetCategory.CORE,
        description = "Configurable engine with Voice, Lens, Google AI Mode & Gemini buttons.",
        defaultWidthDp = 310, defaultHeightDp = 64, minCellsW = 4, minCellsH = 1
    ),
    BATTERY(
        id = "battery",
        displayName = "Battery & Device Health",
        category = WidgetCategory.SYSTEM,
        description = "Circular battery ring with charging indicator, temp & RAM bar.",
        defaultWidthDp = 170, defaultHeightDp = 140, minCellsW = 2, minCellsH = 2
    ),
    QUICK_DOCK(
        id = "quick_dock",
        displayName = "Quick App Dock",
        category = WidgetCategory.SYSTEM,
        description = "2–6 app shortcuts that reflow seamlessly on phones & tablets.",
        defaultWidthDp = 290, defaultHeightDp = 82, minCellsW = 4, minCellsH = 1
    ),
    NOTE_QUOTE(
        id = "note_quote",
        displayName = "Note & Daily Quote",
        category = WidgetCategory.SYSTEM,
        description = "Pin a personal reminder or rotate curated minimalist quotes.",
        defaultWidthDp = 250, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    HABIT(
        id = "habit",
        displayName = "Habit & Streak",
        category = WidgetCategory.PRODUCTIVITY,
        description = "One-tap daily check-in with 7-day dot matrix and streak counter.",
        defaultWidthDp = 200, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    COUNTDOWN(
        id = "countdown",
        displayName = "Event Countdown",
        category = WidgetCategory.PRODUCTIVITY,
        description = "Track days remaining to a launch, trip, or milestone.",
        defaultWidthDp = 200, defaultHeightDp = 120, minCellsW = 3, minCellsH = 2
    ),
    MEDIA(
        id = "media",
        displayName = "Media Control",
        category = WidgetCategory.LIVE,
        description = "Active track, artist & Play/Pause/Skip controls via MediaSession.",
        defaultWidthDp = 280, defaultHeightDp = 110, minCellsW = 4, minCellsH = 2
    ),
    WEATHER(
        id = "weather",
        displayName = "Weather & Sun Arc",
        category = WidgetCategory.LIVE,
        description = "Open-Meteo forecast with high/low temps and sunrise/sunset arc.",
        defaultWidthDp = 260, defaultHeightDp = 140, minCellsW = 4, minCellsH = 2
    );

    companion object {
        fun fromId(id: String?): WidgetType =
            entries.firstOrNull { it.id == id } ?: DIGITAL_CLOCK
    }
}

enum class WidgetCategory(val label: String) {
    CORE("Core"),
    SYSTEM("System & Utility"),
    PRODUCTIVITY("Productivity"),
    LIVE("Media & Weather")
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
    // Widget-specific options
    val use24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val analogDialStyle: String = "ticks", // "ticks", "dots", "minimal"
    val weekStartsMonday: Boolean = true,
    val searchEngine: String = SearchEngine.GOOGLE.id,
    val searchShowVoice: Boolean = true,
    val searchShowLens: Boolean = true,
    val searchShowAiMode: Boolean = true,
    val searchShowGemini: Boolean = true,
    val searchPlaceholder: String = "Search the web…",
    val showRamInBattery: Boolean = true,
    val dockPackages: List<String> = emptyList(),
    val noteMode: String = "quote", // "note" or "quote"
    val noteText: String = "Stay focused. Keep it simple.",
    val habitTitle: String = "Daily Focus",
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
        put("use24Hour", use24Hour)
        put("showSeconds", showSeconds)
        put("showDate", showDate)
        put("analogDialStyle", analogDialStyle)
        put("weekStartsMonday", weekStartsMonday)
        put("searchEngine", searchEngine)
        put("searchShowVoice", searchShowVoice)
        put("searchShowLens", searchShowLens)
        put("searchShowAiMode", searchShowAiMode)
        put("searchShowGemini", searchShowGemini)
        put("searchPlaceholder", searchPlaceholder)
        put("showRamInBattery", showRamInBattery)
        put("dockPackages", JSONArray(dockPackages))
        put("noteMode", noteMode)
        put("noteText", noteText)
        put("habitTitle", habitTitle)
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
        fun fromJson(json: JSONObject): WidgetConfig {
            val dockList = mutableListOf<String>()
            val arr = json.optJSONArray("dockPackages")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i)
                    if (pkg.isNotBlank()) dockList.add(pkg)
                }
            }
            return WidgetConfig(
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
                use24Hour = json.optBoolean("use24Hour", false),
                showSeconds = json.optBoolean("showSeconds", false),
                showDate = json.optBoolean("showDate", true),
                analogDialStyle = json.optString("analogDialStyle", "ticks"),
                weekStartsMonday = json.optBoolean("weekStartsMonday", true),
                searchEngine = json.optString("searchEngine", SearchEngine.GOOGLE.id),
                searchShowVoice = json.optBoolean("searchShowVoice", true),
                searchShowLens = json.optBoolean("searchShowLens", true),
                searchShowAiMode = json.optBoolean("searchShowAiMode", true),
                searchShowGemini = json.optBoolean("searchShowGemini", true),
                searchPlaceholder = json.optString("searchPlaceholder", "Search the web…"),
                showRamInBattery = json.optBoolean("showRamInBattery", true),
                dockPackages = dockList,
                noteMode = json.optString("noteMode", "quote"),
                noteText = json.optString("noteText", "Stay focused. Keep it simple."),
                habitTitle = json.optString("habitTitle", "Daily Focus"),
                countdownTitle = json.optString("countdownTitle", "New Year"),
                countdownEpochMillis = json.optLong("countdownEpochMillis", 0L),
                weatherUseCelsius = json.optBoolean("weatherUseCelsius", true),
                weatherShowSunArc = json.optBoolean("weatherShowSunArc", true)
            )
        }
    }
}

data class HabitState(
    val streak: Int = 0,
    val lastCompletedEpochDay: Long = -1L,
    val completedDaysMask: Int = 0 // lowest 7 bits represent last 7 days (bit 0 = today)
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
