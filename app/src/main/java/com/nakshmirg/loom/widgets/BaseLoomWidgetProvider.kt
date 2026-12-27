package com.nakshmirg.loom.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.view.View
import android.widget.RemoteViews
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.HabitState
import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.SearchIntentHelper
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.CalendarRepository
import com.nakshmirg.loom.data.DeviceStatsRepository
import com.nakshmirg.loom.data.MediaListenerService
import com.nakshmirg.loom.ui.WidgetEditorActivity
import java.time.LocalDate

/**
 * Shared base class for all 12 Loom AppWidgetProviders.
 * Handles responsive SizeF sizing, live theme config lookup, and tap-to-configure intents.
 */
abstract class BaseLoomWidgetProvider : AppWidgetProvider() {

    abstract val widgetType: WidgetType

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            // Ensure tracked in ConfigStore even if added directly via launcher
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
        when (intent.action) {
            ACTION_HABIT_TOGGLE -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    toggleHabit(context, id)
                    updateWidget(context, AppWidgetManager.getInstance(context), id)
                }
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
            HabitState(
                streak = (current.streak - 1).coerceAtLeast(0),
                lastCompletedEpochDay = today - 1,
                completedDaysMask = current.completedDaysMask and 1.inv()
            )
        } else {
            val continuous = current.lastCompletedEpochDay == today - 1
            val shiftDays = if (current.lastCompletedEpochDay > 0) (today - current.lastCompletedEpochDay).toInt().coerceIn(0, 7) else 7
            val shiftedMask = (current.completedDaysMask shl shiftDays) and 0x7F
            HabitState(
                streak = if (continuous) current.streak + 1 else 1,
                lastCompletedEpochDay = today,
                completedDaysMask = shiftedMask or 1
            )
        }
        ConfigStore.setHabitState(context, appWidgetId, updated)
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
            weatherSnapshot = if (widgetType == WidgetType.WEATHER) ConfigStore.getCachedWeather(context) else null,
            events = if (widgetType == WidgetType.CALENDAR_AGENDA) CalendarRepository.getUpcomingEvents(context) else emptyList(),
            hasCalendarPermission = CalendarRepository.hasPermission(context),
            stats = if (widgetType == WidgetType.BATTERY) DeviceStatsRepository.read(context) else DeviceStatsRepository.DeviceStats(100, false, 28f, 0),
            isPreview = false
        )
        val rv = RemoteViews(context.packageName, R.layout.widget_canvas_base)
        rv.setImageViewBitmap(R.id.widget_canvas_image, bmp)
        rv.setOnClickPendingIntent(R.id.widget_canvas_image, primaryPendingIntent(context, appWidgetId))
        return rv
    }

    private fun buildSearchBarRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: com.nakshmirg.loom.core.WidgetConfig,
        size: ResponsiveSizer.PixelSize
    ): RemoteViews {
        val bgBmp = WidgetCanvasRenderer.render(
            context = context,
            type = WidgetType.SEARCH_BAR,
            rawConfig = config,
            widthPx = size.widthPx,
            heightPx = size.heightPx,
            dpScale = size.scale,
            isPreview = false
        )
        val rv = RemoteViews(context.packageName, R.layout.widget_search_bar)
        rv.setImageViewBitmap(R.id.search_bg_image, bgBmp)
        rv.setTextViewText(R.id.search_placeholder_text, config.searchPlaceholder.ifBlank { "Search…" })
        rv.setTextColor(R.id.search_placeholder_text, config.secondaryTextColor)

        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        rv.setOnClickPendingIntent(
            R.id.search_bar_click_area,
            PendingIntent.getActivity(context, appWidgetId * 10 + 1, SearchIntentHelper.createSearchIntent(context, config.searchEngine), piFlags)
        )

        rv.setViewVisibility(R.id.btn_search_voice, if (config.searchShowVoice) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(
            R.id.btn_search_voice,
            PendingIntent.getActivity(context, appWidgetId * 10 + 2, SearchIntentHelper.createVoiceIntent(context), piFlags)
        )

        rv.setViewVisibility(R.id.btn_search_lens, if (config.searchShowLens) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(
            R.id.btn_search_lens,
            PendingIntent.getActivity(context, appWidgetId * 10 + 3, SearchIntentHelper.createLensIntent(context), piFlags)
        )

        rv.setViewVisibility(R.id.btn_search_ai_mode, if (config.searchShowAiMode) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(
            R.id.btn_search_ai_mode,
            PendingIntent.getActivity(context, appWidgetId * 10 + 4, SearchIntentHelper.createGoogleAiModeIntent(), piFlags)
        )

        rv.setViewVisibility(R.id.btn_search_gemini, if (config.searchShowGemini) View.VISIBLE else View.GONE)
        rv.setOnClickPendingIntent(
            R.id.btn_search_gemini,
            PendingIntent.getActivity(context, appWidgetId * 10 + 5, SearchIntentHelper.createGeminiIntent(context), piFlags)
        )

        // Tint icons nicely to match widget theme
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
        rv.setOnClickPendingIntent(
            R.id.btn_media_prev,
            PendingIntent.getBroadcast(context, appWidgetId * 10 + 1, Intent(context, javaClass).apply { action = ACTION_MEDIA_PREV }, piFlags)
        )
        rv.setOnClickPendingIntent(
            R.id.btn_media_play,
            PendingIntent.getBroadcast(context, appWidgetId * 10 + 2, Intent(context, javaClass).apply { action = ACTION_MEDIA_PLAY_PAUSE }, piFlags)
        )
        rv.setOnClickPendingIntent(
            R.id.btn_media_next,
            PendingIntent.getBroadcast(context, appWidgetId * 10 + 3, Intent(context, javaClass).apply { action = ACTION_MEDIA_NEXT }, piFlags)
        )
        rv.setInt(R.id.btn_media_prev, "setColorFilter", config.textColor)
        rv.setInt(R.id.btn_media_play, "setColorFilter", config.accentColor)
        rv.setInt(R.id.btn_media_next, "setColorFilter", config.textColor)
        return rv
    }

    private fun primaryPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return when (widgetType) {
            WidgetType.DIGITAL_CLOCK, WidgetType.ANALOG_CLOCK -> {
                val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                PendingIntent.getActivity(context, appWidgetId, intent, piFlags)
            }
            WidgetType.CALENDAR_MONTH, WidgetType.CALENDAR_AGENDA -> {
                val intent = Intent(Intent.ACTION_VIEW).setData(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                PendingIntent.getActivity(context, appWidgetId, intent, piFlags)
            }
            WidgetType.HABIT -> {
                val intent = Intent(context, javaClass).apply {
                    action = ACTION_HABIT_TOGGLE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                PendingIntent.getBroadcast(context, appWidgetId, intent, piFlags)
            }
            else -> {
                val intent = WidgetEditorActivity.createIntent(context, widgetType, appWidgetId)
                PendingIntent.getActivity(context, appWidgetId, intent, piFlags)
            }
        }
    }

    companion object {
        const val ACTION_HABIT_TOGGLE = "com.nakshmirg.loom.ACTION_HABIT_TOGGLE"
        const val ACTION_MEDIA_PLAY_PAUSE = "com.nakshmirg.loom.ACTION_MEDIA_PLAY_PAUSE"
        const val ACTION_MEDIA_NEXT = "com.nakshmirg.loom.ACTION_MEDIA_NEXT"
        const val ACTION_MEDIA_PREV = "com.nakshmirg.loom.ACTION_MEDIA_PREV"
    }
}
