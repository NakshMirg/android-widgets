package com.nakshmirg.loom.widgets

import com.nakshmirg.loom.core.WidgetType

class DigitalClockWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.DIGITAL_CLOCK }
class AnalogClockWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.ANALOG_CLOCK }
class WorldClockWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.WORLD_CLOCK }
class CalendarMonthWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.CALENDAR_MONTH }
class CalendarAgendaWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.CALENDAR_AGENDA }
class SearchBarWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.SEARCH_BAR }
class AiHubWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.AI_HUB }
class BatteryWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.BATTERY }
class StorageInfoWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.STORAGE_INFO }
class QuickDockWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.QUICK_DOCK }
class QuickContactWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.QUICK_CONTACT }
class HabitWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.HABIT }
class PomodoroWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.POMODORO }
class ChecklistWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.CHECKLIST }
class CountdownWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.COUNTDOWN }
class YearProgressWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.YEAR_PROGRESS }
class NoteQuoteWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.NOTE_QUOTE }
class HydrationWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.HYDRATION }
class PhotoFrameWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.PHOTO_FRAME }
class MoonPhaseWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.MOON_PHASE }
class MediaWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.MEDIA }
class WeatherWidgetProvider : BaseLoomWidgetProvider() { override val widgetType = WidgetType.WEATHER }
