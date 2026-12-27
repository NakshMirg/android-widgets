package com.nakshmirg.loom.widgets

import com.nakshmirg.loom.core.WidgetType

class DigitalClockWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.DIGITAL_CLOCK
}

class AnalogClockWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.ANALOG_CLOCK
}

class CalendarMonthWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.CALENDAR_MONTH
}

class CalendarAgendaWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.CALENDAR_AGENDA
}

class SearchBarWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.SEARCH_BAR
}

class BatteryWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.BATTERY
}

class QuickDockWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.QUICK_DOCK
}

class NoteQuoteWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.NOTE_QUOTE
}

class HabitWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.HABIT
}

class CountdownWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.COUNTDOWN
}

class MediaWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.MEDIA
}

class WeatherWidgetProvider : BaseLoomWidgetProvider() {
    override val widgetType = WidgetType.WEATHER
}
