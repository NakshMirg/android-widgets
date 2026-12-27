package com.nakshmirg.loom.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.nakshmirg.loom.core.WidgetType

/**
 * Helper for triggering widget updates and requesting Android 8.0+ in-app pinning.
 */
object WidgetUpdater {

    fun providerClassFor(type: WidgetType): Class<out BaseLoomWidgetProvider> = when (type) {
        WidgetType.DIGITAL_CLOCK -> DigitalClockWidgetProvider::class.java
        WidgetType.ANALOG_CLOCK -> AnalogClockWidgetProvider::class.java
        WidgetType.WORLD_CLOCK -> WorldClockWidgetProvider::class.java
        WidgetType.CALENDAR_MONTH -> CalendarMonthWidgetProvider::class.java
        WidgetType.CALENDAR_AGENDA -> CalendarAgendaWidgetProvider::class.java
        WidgetType.SEARCH_BAR -> SearchBarWidgetProvider::class.java
        WidgetType.AI_HUB -> AiHubWidgetProvider::class.java
        WidgetType.BATTERY -> BatteryWidgetProvider::class.java
        WidgetType.STORAGE_INFO -> StorageInfoWidgetProvider::class.java
        WidgetType.QUICK_DOCK -> QuickDockWidgetProvider::class.java
        WidgetType.QUICK_CONTACT -> QuickContactWidgetProvider::class.java
        WidgetType.HABIT -> HabitWidgetProvider::class.java
        WidgetType.POMODORO -> PomodoroWidgetProvider::class.java
        WidgetType.CHECKLIST -> ChecklistWidgetProvider::class.java
        WidgetType.COUNTDOWN -> CountdownWidgetProvider::class.java
        WidgetType.YEAR_PROGRESS -> YearProgressWidgetProvider::class.java
        WidgetType.NOTE_QUOTE -> NoteQuoteWidgetProvider::class.java
        WidgetType.HYDRATION -> HydrationWidgetProvider::class.java
        WidgetType.PHOTO_FRAME -> PhotoFrameWidgetProvider::class.java
        WidgetType.MOON_PHASE -> MoonPhaseWidgetProvider::class.java
        WidgetType.MEDIA -> MediaWidgetProvider::class.java
        WidgetType.WEATHER -> WeatherWidgetProvider::class.java
    }

    fun refreshType(context: Context, type: WidgetType) {
        val manager = AppWidgetManager.getInstance(context)
        val comp = ComponentName(context, providerClassFor(type))
        val ids = manager.getAppWidgetIds(comp)
        if (ids.isEmpty()) return
        val intent = Intent(context, providerClassFor(type)).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
    }

    fun refreshAll(context: Context) {
        WidgetType.entries.forEach { refreshType(context, it) }
    }

    fun requestPin(context: Context, type: WidgetType): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val comp = ComponentName(context, providerClassFor(type))
        return manager.requestPinAppWidget(comp, null, null)
    }
}
