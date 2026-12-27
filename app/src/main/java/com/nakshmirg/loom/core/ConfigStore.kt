package com.nakshmirg.loom.core

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Thread-safe SharedPreferences repository for Loom themes, per-widget configs,
 * habit state, weather cache, and JSON export/import.
 */
object ConfigStore {
    private const val PREFS_NAME = "loom_prefs"
    private const val KEY_GLOBAL_CONFIG = "global_config"
    private const val KEY_WIDGET_PREFIX = "widget_cfg_"
    private const val KEY_WIDGET_TYPE_PREFIX = "widget_type_"
    private const val KEY_DRAFT_PREFIX = "draft_cfg_"
    private const val KEY_HABIT_PREFIX = "habit_state_"
    private const val KEY_POMO_PREFIX = "pomo_state_"
    private const val KEY_HYDRATION_PREFIX = "hydration_state_"
    private const val KEY_FEEDBACK_HISTORY = "feedback_history"
    private const val KEY_WEATHER_CACHE = "weather_cache"
    private const val KEY_WEATHER_CITY = "weather_city"
    private const val KEY_WEATHER_LAT = "weather_lat"
    private const val KEY_WEATHER_LON = "weather_lon"
    private const val KEY_WEATHER_REFRESH_MIN = "weather_refresh_min"
    private const val KEY_WALLPAPER_STYLE = "wallpaper_style"
    private const val KEY_WALLPAPER_SEED = "wallpaper_seed"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getGlobalConfig(context: Context): WidgetConfig {
        val raw = prefs(context).getString(KEY_GLOBAL_CONFIG, null) ?: return WidgetConfig()
        return runCatching { WidgetConfig.fromJson(JSONObject(raw)) }.getOrDefault(WidgetConfig())
    }

    fun setGlobalConfig(context: Context, config: WidgetConfig) {
        prefs(context).edit().putString(KEY_GLOBAL_CONFIG, config.toJson().toString()).apply()
    }

    fun getWidgetConfig(context: Context, appWidgetId: Int): WidgetConfig {
        val raw = prefs(context).getString("$KEY_WIDGET_PREFIX$appWidgetId", null)
        if (raw != null) {
            runCatching { return WidgetConfig.fromJson(JSONObject(raw)) }
        }
        return getGlobalConfig(context)
    }

    fun setWidgetConfig(context: Context, appWidgetId: Int, type: WidgetType, config: WidgetConfig) {
        prefs(context).edit()
            .putString("$KEY_WIDGET_PREFIX$appWidgetId", config.toJson().toString())
            .putString("$KEY_WIDGET_TYPE_PREFIX$appWidgetId", type.id)
            .apply()
    }

    fun deleteWidgetConfig(context: Context, appWidgetId: Int) {
        prefs(context).edit()
            .remove("$KEY_WIDGET_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_TYPE_PREFIX$appWidgetId")
            .remove("$KEY_HABIT_PREFIX$appWidgetId")
            .remove("$KEY_POMO_PREFIX$appWidgetId")
            .remove("$KEY_HYDRATION_PREFIX$appWidgetId")
            .apply()
    }

    fun getDraftConfig(context: Context, type: WidgetType): WidgetConfig {
        val raw = prefs(context).getString("$KEY_DRAFT_PREFIX${type.id}", null)
        if (raw != null) {
            runCatching { return WidgetConfig.fromJson(JSONObject(raw)) }
        }
        return getGlobalConfig(context)
    }

    fun setDraftConfig(context: Context, type: WidgetType, config: WidgetConfig) {
        prefs(context).edit()
            .putString("$KEY_DRAFT_PREFIX${type.id}", config.toJson().toString())
            .apply()
    }

    /**
     * Copies a draft configuration onto a newly pinned appWidgetId.
     */
    fun promoteDraftToWidget(context: Context, type: WidgetType, appWidgetId: Int) {
        val draft = getDraftConfig(context, type)
        setWidgetConfig(context, appWidgetId, type, draft)
    }

    /**
     * Applies a ThemePreset to the global config and updates every placed widget's visual palette
     * while preserving widget-specific functional settings (e.g., dock apps, countdown date).
     */
    fun applyThemeGlobally(context: Context, preset: ThemePreset) {
        val p = prefs(context)
        val editor = p.edit()
        val newGlobal = getGlobalConfig(context).applyTheme(preset)
        editor.putString(KEY_GLOBAL_CONFIG, newGlobal.toJson().toString())

        p.all.keys.forEach { key ->
            if (key.startsWith(KEY_WIDGET_PREFIX) || key.startsWith(KEY_DRAFT_PREFIX)) {
                val raw = p.getString(key, null) ?: return@forEach
                runCatching {
                    val updated = WidgetConfig.fromJson(JSONObject(raw)).applyTheme(preset)
                    editor.putString(key, updated.toJson().toString())
                }
            }
        }
        editor.apply()
    }

    /**
     * Returns all tracked widget IDs with their WidgetType.
     */
    fun getAllTrackedWidgets(context: Context): List<Pair<Int, WidgetType>> {
        val p = prefs(context)
        return p.all.keys
            .filter { it.startsWith(KEY_WIDGET_TYPE_PREFIX) }
            .mapNotNull { key ->
                val id = key.removePrefix(KEY_WIDGET_TYPE_PREFIX).toIntOrNull() ?: return@mapNotNull null
                val type = WidgetType.fromId(p.getString(key, null))
                id to type
            }
            .sortedBy { it.first }
    }

    fun getHabitState(context: Context, appWidgetId: Int): HabitState {
        val raw = prefs(context).getString("$KEY_HABIT_PREFIX$appWidgetId", null) ?: return HabitState()
        return runCatching { HabitState.fromJson(JSONObject(raw)) }.getOrDefault(HabitState())
    }

    fun setHabitState(context: Context, appWidgetId: Int, state: HabitState) {
        prefs(context).edit().putString("$KEY_HABIT_PREFIX$appWidgetId", state.toJson().toString()).apply()
    }

    fun getPomodoroState(context: Context, appWidgetId: Int): PomodoroState {
        val raw = prefs(context).getString("$KEY_POMO_PREFIX$appWidgetId", null) ?: return PomodoroState()
        return runCatching { PomodoroState.fromJson(JSONObject(raw)) }.getOrDefault(PomodoroState())
    }

    fun setPomodoroState(context: Context, appWidgetId: Int, state: PomodoroState) {
        prefs(context).edit().putString("$KEY_POMO_PREFIX$appWidgetId", state.toJson().toString()).apply()
    }

    fun getHydrationState(context: Context, appWidgetId: Int): HydrationState {
        val raw = prefs(context).getString("$KEY_HYDRATION_PREFIX$appWidgetId", null) ?: return HydrationState()
        return runCatching { HydrationState.fromJson(JSONObject(raw)) }.getOrDefault(HydrationState())
    }

    fun setHydrationState(context: Context, appWidgetId: Int, state: HydrationState) {
        prefs(context).edit().putString("$KEY_HYDRATION_PREFIX$appWidgetId", state.toJson().toString()).apply()
    }

    fun saveFeedbackNote(context: Context, summary: String) {
        val prev = getFeedbackHistory(context)
        val updated = (listOf(summary) + prev).take(10).joinToString("\n---\n")
        prefs(context).edit().putString(KEY_FEEDBACK_HISTORY, updated).apply()
    }

    fun getFeedbackHistory(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_FEEDBACK_HISTORY, null) ?: return emptyList()
        return raw.split("\n---\n").filter { it.isNotBlank() }
    }

    fun getCachedWeather(context: Context): WeatherSnapshot? {
        val raw = prefs(context).getString(KEY_WEATHER_CACHE, null) ?: return null
        return runCatching { WeatherSnapshot.fromJson(JSONObject(raw)) }.getOrNull()
    }

    fun setCachedWeather(context: Context, snapshot: WeatherSnapshot) {
        prefs(context).edit()
            .putString(KEY_WEATHER_CACHE, snapshot.toJson().toString())
            .apply()
    }

    fun getWeatherLocation(context: Context): Triple<String, Double, Double>? {
        val p = prefs(context)
        val city = p.getString(KEY_WEATHER_CITY, null) ?: return null
        val lat = java.lang.Double.longBitsToDouble(p.getLong(KEY_WEATHER_LAT, 0L))
        val lon = java.lang.Double.longBitsToDouble(p.getLong(KEY_WEATHER_LON, 0L))
        return Triple(city, lat, lon)
    }

    fun setWeatherLocation(context: Context, city: String, lat: Double, lon: Double) {
        prefs(context).edit()
            .putString(KEY_WEATHER_CITY, city)
            .putLong(KEY_WEATHER_LAT, java.lang.Double.doubleToRawLongBits(lat))
            .putLong(KEY_WEATHER_LON, java.lang.Double.doubleToRawLongBits(lon))
            .apply()
    }

    fun getWeatherRefreshMinutes(context: Context): Int =
        prefs(context).getInt(KEY_WEATHER_REFRESH_MIN, 60)

    fun setWeatherRefreshMinutes(context: Context, minutes: Int) {
        prefs(context).edit().putInt(KEY_WEATHER_REFRESH_MIN, minutes).apply()
    }

    fun getWallpaperStyle(context: Context): String =
        prefs(context).getString(KEY_WALLPAPER_STYLE, "mesh_gradient") ?: "mesh_gradient"

    fun setWallpaperStyle(context: Context, style: String) {
        prefs(context).edit().putString(KEY_WALLPAPER_STYLE, style).apply()
    }

    fun getWallpaperSeed(context: Context): Long =
        prefs(context).getLong(KEY_WALLPAPER_SEED, 42L)

    fun setWallpaperSeed(context: Context, seed: Long) {
        prefs(context).edit().putLong(KEY_WALLPAPER_SEED, seed).apply()
    }

    /**
     * Exports Loom global & draft theme settings as formatted JSON string.
     */
    fun exportToJson(context: Context): String {
        val p = prefs(context)
        val root = JSONObject()
        root.put("loomVersion", 1)
        root.put("global", getGlobalConfig(context).toJson())

        val drafts = JSONObject()
        WidgetType.entries.forEach { type ->
            val raw = p.getString("$KEY_DRAFT_PREFIX${type.id}", null)
            if (raw != null) {
                runCatching { drafts.put(type.id, JSONObject(raw)) }
            }
        }
        root.put("drafts", drafts)
        return root.toString(2)
    }

    /**
     * Imports global & draft settings from a previously exported JSON string.
     */
    fun importFromJson(context: Context, jsonText: String): Result<Unit> = runCatching {
        val root = JSONObject(jsonText)
        val globalObj = root.optJSONObject("global")
            ?: throw IllegalArgumentException("Missing 'global' theme configuration.")
        val globalCfg = WidgetConfig.fromJson(globalObj)
        setGlobalConfig(context, globalCfg)

        val draftsObj = root.optJSONObject("drafts")
        if (draftsObj != null) {
            WidgetType.entries.forEach { type ->
                draftsObj.optJSONObject(type.id)?.let { cfgObj ->
                    setDraftConfig(context, type, WidgetConfig.fromJson(cfgObj))
                }
            }
        }
    }
}
