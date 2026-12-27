package com.nakshmirg.loom.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.view.View
import android.widget.RemoteViews
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.HabitState
import com.nakshmirg.loom.core.HydrationState
import com.nakshmirg.loom.core.PomodoroState
import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.SearchEngine
import com.nakshmirg.loom.core.SearchIntentHelper
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.CalendarRepository
import com.nakshmirg.loom.data.DeviceStatsRepository
import com.nakshmirg.loom.data.MediaListenerService
import com.nakshmirg.loom.data.StorageStatsRepository
import com.nakshmirg.loom.ui.WidgetEditorActivity
import java.time.LocalDate

/**
 * Shared base class for all 22 Loom AppWidgetProviders.
 * Handles responsive SizeF sizing, interactive broadcasts, and tap-to-configure intents.
 */
abstract class BaseLoomWidgetProvider : AppWidgetProvider() {

    abstract val widgetType: WidgetType

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            if (!ConfigStore.getAllTrackedWidgets(context).any { it.first == id }) {
                ConfigStore.promoteDraftToWidget(context, widgetType, id)
            }
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { ConfigStore.deleteWidgetConfig(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (intent.action) {
            ACTION_HABIT_TOGGLE -> if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                toggleHabit(context, id)
                updateWidget(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_POMO_TOGGLE -> if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                togglePomodoro(context, id)
                updateWidget(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_HYDRATION_ADD -> if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                addHydrationCup(context, id)
                updateWidget(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_CHECKLIST_CYCLE -> if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                cycleChecklist(context, id)
                updateWidget(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_MEDIA_PLAY_PAUSE -> MediaListenerService.togglePlayPause()
            ACTION_MEDIA_NEXT -> MediaListenerService.skipNext()
            ACTION_MEDIA_PREV -> MediaListenerService.skipPrevious()
        }
    }

    private fun toggleHabit(context: Context, appWidgetId: Int) {
        val current = ConfigStore.getHabitState(context, appWidgetId)
        val today = LocalDate.now().toEpochDay()
        val updated = if (current.lastCompletedEpochDay == today) {
            HabitState((current.streak - 1).coerceAtLeast(0), today - 1, current.completedDaysMask and 1.inv())
        } else {
            val continuous = current.lastCompletedEpochDay == today - 1
            val shiftDays = if (current.lastCompletedEpochDay > 0) (today - current.lastCompletedEpochDay).toInt().coerceIn(0, 7) else 7
            val shiftedMask = (current.completedDaysMask shl shiftDays) and 0x7F
            HabitState(if (continuous) current.streak + 1 else 1, today, shiftedMask or 1)
        }
        ConfigStore.setHabitState(context, appWidgetId, updated)
    }

    private fun togglePomodoro(context: Context, appWidgetId: Int) {
        val now = System.currentTimeMillis()
        val cur = ConfigStore.getPomodoroState(context, appWidgetId)
        val rem = cur.liveRemainingSeconds(now)
        val next = when {
            rem <= 0 -> PomodoroState(isRunning = false, isBreak = !cur.isBreak, remainingSeconds = if (!cur.isBreak) 5 * 60 else 25 * 60, updatedAtMillis = now)
            cur.isRunning -> PomodoroState(isRunning = false, isBreak = cur.isBreak, remainingSeconds = rem, updatedAtMillis = now)
            else -> PomodoroState(isRunning = true, isBreak = cur.isBreak, remainingSeconds = rem, updatedAtMillis = now)
        }
        ConfigStore.setPomodoroState(context, appWidgetId, next)
    }

    private fun addHydrationCup(context: Context, appWidgetId: Int) {
        val today = LocalDate.now().toEpochDay()
        val cfg = ConfigStore.getWidgetConfig(context, appWidgetId)
        val cur = ConfigStore.getHydrationState(context, appWidgetId)
        val count = if (cur.epochDay == today) cur.cupsToday else 0
        val next = if (count >= cfg.hydrationGoal) 0 else count + 1
        ConfigStore.setHydrationState(context, appWidgetId, HydrationState(next, today))
    }

    private fun cycleChecklist(context: Context, appWidgetId: Int) {
        val cfg = ConfigStore.getWidgetConfig(context, appWidgetId)
        val n = cfg.checklistItems.size.coerceIn(1, 5)
        var mask = cfg.checklistDoneMask
        val firstUnchecked = (0 until n).firstOrNull { (mask and (1 shl it)) == 0 }
        mask = if (firstUnchecked != null) mask or (1 shl firstUnchecked) else 0
        ConfigStore.setWidgetConfig(context, appWidgetId, WidgetType.CHECKLIST, cfg.copy(checklistDoneMask = mask))
    }

    open fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
        val options = manager.getAppWidgetOptions(appWidgetId)
        val config = ConfigStore.getWidgetConfig(context, appWidgetId)
        val density = context.resources.displayMetrics.density

        val rv = ResponsiveSizer.buildResponsiveRemoteViews(context, options, widgetType) { wDp, hDp ->
            val size = ResponsiveSizer.computeSafePixels(wDp, hDp, density)
            when (widgetType) {
                WidgetType.SEARCH_BAR -> buildSearchBarRemoteViews(context, appWidgetId, config, size)
                WidgetType.MEDIA -> buildMediaRemoteViews(context, appWidgetId, config, size)
                WidgetType.AI_HUB -> buildAiHubRemoteViews(context, appWidgetId, config, size)
                else -> buildCanvasRemoteViews(context, appWidgetId, config, size)
            }
        }
        manager.updateAppWidget(appWidgetId, rv)
    }

    private fun buildCanvasRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: com.nakshmirg.loom.core.WidgetConfig,
        size: ResponsiveSizer.PixelSize
    ): RemoteViews {
        val bmp = WidgetCanvasRenderer.render(
            context = context,
            type = widgetType,
            rawConfig = config,
            widthPx = size.widthPx,
            heightPx = size.heightPx,
            dpScale = size.scale,
            habitState = if (widgetType == WidgetType.HABIT) ConfigStore.getHabitState(context, appWidgetId) else HabitState(),
            pomoState = if (widgetType == WidgetType.POMODORO) ConfigStore.getPomodoroState(context, appWidgetId) else PomodoroState(),
            hydrationState = if (widgetType == WidgetType.HYDRATION) ConfigStore.getHydrationState(context, appWidgetId) else HydrationState(),
            weatherSnapshot = if (widgetType == WidgetType.WEATHER) ConfigStore.getCachedWeather(context) else null,
            events = if (widgetType == WidgetType.CALENDAR_AGENDA) CalendarRepository.getUpcomingEvents(context) else emptyList(),
            hasCalendarPermission = CalendarRepository.hasPermission(context),
            stats = if (widgetType == WidgetType.BATTERY) DeviceStatsRepository.read(context) else DeviceStatsRepository.DeviceStats(100, false, 28f, 0),
            storageInfo = if (widgetType == WidgetType.STORAGE_INFO) StorageStatsRepository.read(context) else StorageStatsRepository.StorageInfo(64f, 128f, 50, 48, "1d 4h"),
            isPreview = false
        )
        val rv = RemoteViews(context.packageName, R.layout.widget_canvas_base)
        rv.setImageViewBitmap(R.id.widget_canvas_image, bmp)
        rv.setOnClickPendingIntent(R.id.widget_canvas_image, primaryPendingIntent(context, appWidgetId))
        return rv
    }

    private fun buildAiHubRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: com.nakshmirg.loom.core.WidgetConfig,
        size: ResponsiveSizer.PixelSize
    ): RemoteViews {
        val bgBmp = WidgetCanvasRenderer.render(
            context = context,
            type = WidgetType.AI_HUB,
            rawConfig = config,
            widthPx = size.widthPx,
            heightPx = size.heightPx,
            dpScale = size.scale,
            isPreview = false
        )
        val rv = RemoteViews(context.packageName, R.layout.widget_ai_hub)
        rv.setImageViewBitmap(R.id.ai_hub_bg_image, bgBmp)

        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        rv.setOnClickPendingIntent(R.id.btn_hub_gemini, PendingIntent.getActivity(context, appWidgetId * 10 + 1, SearchIntentHelper.createGeminiIntent(context), piFlags))
        rv.setOnClickPendingIntent(R.id.btn_hub_ai_mode, PendingIntent.getActivity(context, appWidgetId * 10 + 2, SearchIntentHelper.createGoogleAiModeIntent(), piFlags))
        rv.setOnClickPendingIntent(
            R.id.btn_hub_perplexity,
            PendingIntent.getActivity(context, appWidgetId * 10 + 3, Intent(Intent.ACTION_VIEW, Uri.parse(SearchEngine.PERPLEXITY_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), piFlags)
        )
        rv.setOnClickPendingIntent(R.id.btn_hub_voice, PendingIntent.getActivity(context, appWidgetId * 10 + 4, SearchIntentHelper.createVoiceIntent(context), piFlags))

        rv.setInt(R.id.btn_hub_gemini, "setColorFilter", config.accentColor)
        rv.setInt(R.id.btn_hub_ai_mode, "setColorFilter", config.accentColor)
        rv.setInt(R.id.btn_hub_perplexity, "setColorFilter", config.textColor)
        rv.setInt(R.id.btn_hub_voice, "setColorFilter", config.textColor)
        return rv
    }

    private fun buildSearchBarRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: com.nakshmirg.loom.core.WidgetConfig,
        size: ResponsiveSizer.PixelSize
    ): RemoteViews {
        val density = context.resources.displayMetrics.density
        val pillHeightPx = (48f * density).toInt().coerceAtLeast(64)
        val widthDp = (size.widthPx / size.scale).coerceAtLeast(180f)
        val pillSize = ResponsiveSizer.computeSafePixels(widthDp, 48f, density, maxLongSidePx = 720)
        val bgBmp = WidgetCanvasRenderer.render(
            context = context,
            type = WidgetType.SEARCH_BAR,
            rawConfig = config,
            widthPx = pillSize.widthPx,
            heightPx = pillSize.heightPx.coerceAtMost(pillHeightPx),
            dpScale = pillSize.scale,
            isPreview = false
        )
        val rv = RemoteViews(context.packageName, R.layout.widget_search_bar)
        rv.setImageViewBitmap(R.id.search_bg_image, bgBmp)
        val logoRes = when (SearchEngine.fromId(config.searchEngine)) {
            SearchEngine.GOOGLE -> R.drawable.ic_logo_google
            SearchEngine.DUCKDUCKGO -> R.drawable.ic_logo_duckduckgo
            SearchEngine.BRAVE -> R.drawable.ic_logo_brave
            SearchEngine.PERPLEXITY -> R.drawable.ic_logo_perplexity
        }
        rv.setImageViewResource(R.id.search_engine_logo, logoRes)
        rv.setInt(R.id.search_engine_logo, "setColorFilter", config.accentColor)
        rv.setTextViewText(R.id.search_placeholder_text, config.searchPlaceholder.ifBlank { "Search…" })
        rv.setTextColor(R.id.search_placeholder_text, config.secondaryTextColor)

        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        rv.setOnClickPendingIntent(R.id.search_bar_click_area, PendingIntent.getActivity(context, appWidgetId * 10 + 1, SearchIntentHelper.createSearchIntent(context, config.searchEngine), piFlags))
        rv.setViewVisibility(R.id.btn_search_voice, if (config.searchShowVoice) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(R.id.btn_search_voice, PendingIntent.getActivity(context, appWidgetId * 10 + 2, SearchIntentHelper.createVoiceIntent(context), piFlags))
        rv.setViewVisibility(R.id.btn_search_lens, if (config.searchShowLens) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(R.id.btn_search_lens, PendingIntent.getActivity(context, appWidgetId * 10 + 3, SearchIntentHelper.createLensIntent(context), piFlags))
        rv.setViewVisibility(R.id.btn_search_ai_mode, if (config.searchShowAiMode) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(R.id.btn_search_ai_mode, PendingIntent.getActivity(context, appWidgetId * 10 + 4, SearchIntentHelper.createGoogleAiModeIntent(), piFlags))
        rv.setViewVisibility(R.id.btn_search_gemini, if (config.searchShowGemini) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(R.id.btn_search_gemini, PendingIntent.getActivity(context, appWidgetId * 10 + 5, SearchIntentHelper.createGeminiIntent(context), piFlags))

        rv.setInt(R.id.btn_search_voice, "setColorFilter", config.textColor)
        rv.setInt(R.id.btn_search_lens, "setColorFilter", config.textColor)
        rv.setInt(R.id.btn_search_ai_mode, "setColorFilter", config.accentColor)
        rv.setInt(R.id.btn_search_gemini, "setColorFilter", config.accentColor)
        return rv
    }

    private fun buildMediaRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: com.nakshmirg.loom.core.WidgetConfig,
        size: ResponsiveSizer.PixelSize
    ): RemoteViews {
        val snap = MediaListenerService.latestSnapshot
        val bmp = WidgetCanvasRenderer.render(
            context = context,
            type = WidgetType.MEDIA,
            rawConfig = config,
            widthPx = size.widthPx,
            heightPx = size.heightPx,
            dpScale = size.scale,
            mediaSnapshot = snap,
            isPreview = false
        )
        val rv = RemoteViews(context.packageName, R.layout.widget_media)
        rv.setImageViewBitmap(R.id.media_bg_image, bmp)
        rv.setOnClickPendingIntent(R.id.media_bg_image, primaryPendingIntent(context, appWidgetId))

        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        rv.setOnClickPendingIntent(R.id.btn_media_prev, PendingIntent.getBroadcast(context, appWidgetId * 10 + 1, Intent(context, javaClass).apply { action = ACTION_MEDIA_PREV }, piFlags))
        rv.setOnClickPendingIntent(R.id.btn_media_play, PendingIntent.getBroadcast(context, appWidgetId * 10 + 2, Intent(context, javaClass).apply { action = ACTION_MEDIA_PLAY_PAUSE }, piFlags))
        rv.setOnClickPendingIntent(R.id.btn_media_next, PendingIntent.getBroadcast(context, appWidgetId * 10 + 3, Intent(context, javaClass).apply { action = ACTION_MEDIA_NEXT }, piFlags))
        rv.setInt(R.id.btn_media_prev, "setColorFilter", config.textColor)
        rv.setInt(R.id.btn_media_play, "setColorFilter", config.accentColor)
        rv.setInt(R.id.btn_media_next, "setColorFilter", config.textColor)
        return rv
    }

    private fun primaryPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return when (widgetType) {
            WidgetType.DIGITAL_CLOCK, WidgetType.ANALOG_CLOCK, WidgetType.WORLD_CLOCK -> {
                PendingIntent.getActivity(context, appWidgetId, Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), piFlags)
            }
            WidgetType.CALENDAR_MONTH, WidgetType.CALENDAR_AGENDA -> {
                PendingIntent.getActivity(context, appWidgetId, Intent(Intent.ACTION_VIEW).setData(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), piFlags)
            }
            WidgetType.HABIT -> {
                PendingIntent.getBroadcast(context, appWidgetId, Intent(context, javaClass).apply { action = ACTION_HABIT_TOGGLE; putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId) }, piFlags)
            }
            WidgetType.POMODORO -> {
                PendingIntent.getBroadcast(context, appWidgetId, Intent(context, javaClass).apply { action = ACTION_POMO_TOGGLE; putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId) }, piFlags)
            }
            WidgetType.HYDRATION -> {
                PendingIntent.getBroadcast(context, appWidgetId, Intent(context, javaClass).apply { action = ACTION_HYDRATION_ADD; putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId) }, piFlags)
            }
            WidgetType.CHECKLIST -> {
                PendingIntent.getBroadcast(context, appWidgetId, Intent(context, javaClass).apply { action = ACTION_CHECKLIST_CYCLE; putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId) }, piFlags)
            }
            WidgetType.QUICK_CONTACT -> {
                val cfg = ConfigStore.getWidgetConfig(context, appWidgetId)
                val target = if (cfg.contactNumber.isNotBlank()) {
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${cfg.contactNumber}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } else {
                    WidgetEditorActivity.createIntent(context, widgetType, appWidgetId)
                }
                PendingIntent.getActivity(context, appWidgetId, target, piFlags)
            }
            else -> PendingIntent.getActivity(context, appWidgetId, WidgetEditorActivity.createIntent(context, widgetType, appWidgetId), piFlags)
        }
    }

    companion object {
        const val ACTION_HABIT_TOGGLE = "com.nakshmirg.loom.ACTION_HABIT_TOGGLE"
        const val ACTION_POMO_TOGGLE = "com.nakshmirg.loom.ACTION_POMO_TOGGLE"
        const val ACTION_HYDRATION_ADD = "com.nakshmirg.loom.ACTION_HYDRATION_ADD"
        const val ACTION_CHECKLIST_CYCLE = "com.nakshmirg.loom.ACTION_CHECKLIST_CYCLE"
        const val ACTION_MEDIA_PLAY_PAUSE = "com.nakshmirg.loom.ACTION_MEDIA_PLAY_PAUSE"
        const val ACTION_MEDIA_NEXT = "com.nakshmirg.loom.ACTION_MEDIA_NEXT"
        const val ACTION_MEDIA_PREV = "com.nakshmirg.loom.ACTION_MEDIA_PREV"
    }
}
