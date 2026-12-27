package com.nakshmirg.loom.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.nakshmirg.loom.core.CanvasSurfaceRenderer
import com.nakshmirg.loom.core.FontManager
import com.nakshmirg.loom.core.HabitState
import com.nakshmirg.loom.core.SearchEngine
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.core.WeatherSnapshot
import com.nakshmirg.loom.core.WidgetConfig
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.CalendarRepository
import com.nakshmirg.loom.data.DeviceStatsRepository
import com.nakshmirg.loom.data.MediaListenerService
import com.nakshmirg.loom.data.QuoteCatalog
import com.nakshmirg.loom.data.WeatherRepository
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Single source of truth renderer for all 12 Loom widgets.
 * Powers both live RemoteViews home screen widgets and the in-app Studio preview
 * so phones and tablets render identically with zero aspect-ratio warping.
 */
object WidgetCanvasRenderer {

    fun render(
        context: Context,
        type: WidgetType,
        rawConfig: WidgetConfig,
        widthPx: Int,
        heightPx: Int,
        dpScale: Float,
        habitState: HabitState = HabitState(),
        weatherSnapshot: WeatherSnapshot? = null,
        mediaSnapshot: MediaListenerService.MediaSnapshot = MediaListenerService.latestSnapshot,
        events: List<CalendarRepository.EventItem> = emptyList(),
        hasCalendarPermission: Boolean = true,
        stats: DeviceStatsRepository.DeviceStats = DeviceStatsRepository.DeviceStats(82, false, 31.2f, 54),
        isPreview: Boolean = false
    ): Bitmap {
        val config = ThemePresets.resolveDynamicColors(context, rawConfig)
        val (bmp, canvas, inner) = CanvasSurfaceRenderer.createCardCanvas(widthPx, heightPx, dpScale, config)

        when (type) {
            WidgetType.DIGITAL_CLOCK -> drawDigitalClock(context, canvas, inner, dpScale, config)
            WidgetType.ANALOG_CLOCK -> drawAnalogClock(canvas, inner, dpScale, config)
            WidgetType.CALENDAR_MONTH -> drawCalendarMonth(context, canvas, inner, dpScale, config)
            WidgetType.CALENDAR_AGENDA -> drawCalendarAgenda(context, canvas, inner, dpScale, config, events, hasCalendarPermission)
            WidgetType.SEARCH_BAR -> {
                if (isPreview) drawSearchBarPreview(context, canvas, inner, dpScale, config)
            }
            WidgetType.BATTERY -> drawBattery(context, canvas, inner, dpScale, config, stats)
            WidgetType.QUICK_DOCK -> {
                if (isPreview) drawQuickDockPreview(context, canvas, inner, dpScale, config)
            }
            WidgetType.NOTE_QUOTE -> drawNoteQuote(context, canvas, inner, dpScale, config)
            WidgetType.HABIT -> drawHabit(context, canvas, inner, dpScale, config, habitState)
            WidgetType.COUNTDOWN -> drawCountdown(context, canvas, inner, dpScale, config)
            WidgetType.MEDIA -> drawMedia(context, canvas, inner, dpScale, config, mediaSnapshot, isPreview)
            WidgetType.WEATHER -> drawWeather(context, canvas, inner, dpScale, config, weatherSnapshot)
        }
        return bmp
    }

    private fun alignFor(config: WidgetConfig): Paint.Align = when (config.alignment) {
        "center" -> Paint.Align.CENTER
        "right" -> Paint.Align.RIGHT
        else -> Paint.Align.LEFT
    }

    private fun anchorX(inner: RectF, config: WidgetConfig): Float = when (config.alignment) {
        "center" -> inner.centerX()
        "right" -> inner.right
        else -> inner.left
    }

    private fun drawDigitalClock(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig
    ) {
        val now = Date()
        val timePattern = when {
            config.use24Hour && config.showSeconds -> "HH:mm:ss"
            config.use24Hour -> "HH:mm"
            config.showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
        val timeStr = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
        val dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
        val amPmStr = if (config.use24Hour) "" else SimpleDateFormat(" a", Locale.getDefault()).format(now)

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = alignFor(config)
            textSize = min(inner.height() * (if (config.showDate) 0.56f else 0.72f), inner.width() * 0.28f) * config.textScale
        }
        // Fit width gracefully on narrow phone/tablet slots
        val maxTextW = inner.width() * 0.96f
        val fullSample = if (amPmStr.isNotEmpty()) "$timeStr$amPmStr" else timeStr
        val measured = timePaint.measureText(fullSample)
        if (measured > maxTextW && measured > 0f) {
            timePaint.textSize *= (maxTextW / measured)
        }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textAlign = alignFor(config)
            textSize = (min(inner.height() * 0.18f, 16f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }

        val x = anchorX(inner, config)
        if (config.showDate) {
            val totalH = timePaint.textSize + datePaint.textSize * 1.45f
            val timeBaseline = inner.centerY() - totalH * 0.5f + timePaint.textSize * 0.85f
            canvas.drawText(timeStr, x, timeBaseline, timePaint)
            if (amPmStr.isNotEmpty() && config.alignment == "left") {
                val ampPaint = Paint(datePaint).apply {
                    color = config.accentColor
                    textAlign = Paint.Align.LEFT
                    textSize = timePaint.textSize * 0.28f
                }
                canvas.drawText(amPmStr.trim(), x + timePaint.measureText(timeStr) + 6f * dp, timeBaseline, ampPaint)
            }
            canvas.drawText(dateStr.uppercase(Locale.getDefault()), x, timeBaseline + datePaint.textSize * 1.45f, datePaint)
        } else {
            val fm = timePaint.fontMetrics
            val baseline = inner.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(timeStr, x, baseline, timePaint)
        }
    }

    private fun drawAnalogClock(canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val cx = inner.centerX()
        val cy = inner.centerY()
        val radius = min(inner.width(), inner.height()) * 0.46f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * dp
            color = CanvasSurfaceRenderer.withAlpha(config.secondaryTextColor, 110)
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Dial markers
        val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            color = CanvasSurfaceRenderer.withAlpha(config.textColor, 190)
        }
        for (i in 0 until 12) {
            val angle = Math.toRadians(i * 30.0 - 90.0)
            val isQuarter = i % 3 == 0
            when (config.analogDialStyle) {
                "dots" -> {
                    val mr = radius * 0.84f
                    markerPaint.style = Paint.Style.FILL
                    markerPaint.color = if (isQuarter) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 160)
                    canvas.drawCircle(
                        cx + (cos(angle) * mr).toFloat(),
                        cy + (sin(angle) * mr).toFloat(),
                        (if (isQuarter) 2.6f else 1.5f) * dp,
                        markerPaint
                    )
                }
                "minimal" -> {
                    if (isQuarter) {
                        markerPaint.style = Paint.Style.STROKE
                        markerPaint.strokeWidth = 2.2f * dp
                        canvas.drawLine(
                            cx + (cos(angle) * radius * 0.80f).toFloat(),
                            cy + (sin(angle) * radius * 0.80f).toFloat(),
                            cx + (cos(angle) * radius * 0.92f).toFloat(),
                            cy + (sin(angle) * radius * 0.92f).toFloat(),
                            markerPaint
                        )
                    }
                }
                else -> {
                    markerPaint.style = Paint.Style.STROKE
                    markerPaint.strokeWidth = (if (isQuarter) 2.2f else 1.1f) * dp
                    val start = if (isQuarter) radius * 0.78f else radius * 0.86f
                    canvas.drawLine(
                        cx + (cos(angle) * start).toFloat(),
                        cy + (sin(angle) * start).toFloat(),
                        cx + (cos(angle) * radius * 0.93f).toFloat(),
                        cy + (sin(angle) * radius * 0.93f).toFloat(),
                        markerPaint
                    )
                }
            }
        }

        val cal = Calendar.getInstance()
        val sec = cal.get(Calendar.SECOND)
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f

        val hourAngle = Math.toRadians(hr * 30.0 - 90.0)
        val minAngle = Math.toRadians(min * 6.0 - 90.0)
        val secAngle = Math.toRadians(sec * 6.0 - 90.0)

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            strokeWidth = 3.8f * dp
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            cx, cy,
            cx + (cos(hourAngle) * radius * 0.50f).toFloat(),
            cy + (sin(hourAngle) * radius * 0.50f).toFloat(),
            hourPaint
        )

        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CanvasSurfaceRenderer.withAlpha(config.textColor, 230)
            strokeWidth = 2.6f * dp
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            cx, cy,
            cx + (cos(minAngle) * radius * 0.72f).toFloat(),
            cy + (sin(minAngle) * radius * 0.72f).toFloat(),
            minPaint
        )

        if (config.showSeconds) {
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor
                strokeWidth = 1.4f * dp
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(
                cx - (cos(secAngle) * radius * 0.14f).toFloat(),
                cy - (sin(secAngle) * radius * 0.14f).toFloat(),
                cx + (cos(secAngle) * radius * 0.80f).toFloat(),
                cy + (sin(secAngle) * radius * 0.80f).toFloat(),
                secPaint
            )
        }

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        canvas.drawCircle(cx, cy, 3.6f * dp, dotPaint)
    }

    private fun drawCalendarMonth(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig
    ) {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val firstDayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val firstDow = firstDayCal.get(Calendar.DAY_OF_WEEK) // 1=Sun .. 7=Sat
        val startOffset = if (config.weekStartsMonday) {
            (firstDow + 5) % 7 // Mon=0 .. Sun=6
        } else {
            firstDow - 1 // Sun=0 .. Sat=6
        }

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.11f, 17f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        canvas.drawText(monthTitle, inner.left, inner.top + headerPaint.textSize, headerPaint)

        val labels = if (config.weekStartsMonday) {
            listOf("M", "T", "W", "T", "F", "S", "S")
        } else {
            listOf("S", "M", "T", "W", "T", "F", "S")
        }

        val colW = inner.width() / 7f
        val dowY = inner.top + headerPaint.textSize * 2.1f
        val dowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = (min(inner.height() * 0.068f, 11f * dp) * config.textScale).coerceAtLeast(8f * dp)
        }
        labels.forEachIndexed { i, lbl ->
            canvas.drawText(lbl, inner.left + colW * i + colW * 0.5f, dowY, dowPaint)
        }

        val gridTop = dowY + dowPaint.textSize * 0.8f
        val rows = 6
        val rowH = (inner.bottom - gridTop) / rows
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = FontManager.get(context, config.fontId, bold = false)
            textAlign = Paint.Align.CENTER
            textSize = (min(rowH * 0.52f, 13f * dp) * config.textScale).coerceAtLeast(8f * dp)
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            style = Paint.Style.FILL
        }

        for (day in 1..daysInMonth) {
            val slot = startOffset + day - 1
            val r = slot / 7
            val c = slot % 7
            val cx = inner.left + colW * c + colW * 0.5f
            val cy = gridTop + rowH * r + rowH * 0.52f
            val isToday = day == today
            val isWeekend = if (config.weekStartsMonday) (c == 5 || c == 6) else (c == 0 || c == 6)

            if (isToday) {
                val pillR = min(colW, rowH) * 0.40f
                canvas.drawCircle(cx, cy, pillR, pillPaint)
                cellTextPaint.color = if (Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE
                cellTextPaint.typeface = FontManager.get(context, config.fontId, bold = true)
            } else {
                cellTextPaint.color = if (isWeekend) {
                    CanvasSurfaceRenderer.withAlpha(config.secondaryTextColor, 180)
                } else {
                    config.textColor
                }
                cellTextPaint.typeface = FontManager.get(context, config.fontId, bold = false)
            }
            val fm = cellTextPaint.fontMetrics
            canvas.drawText(day.toString(), cx, cy - (fm.ascent + fm.descent) * 0.5f, cellTextPaint)
        }
    }

    private fun drawCalendarAgenda(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig,
        events: List<CalendarRepository.EventItem>,
        hasPermission: Boolean
    ) {
        val dateHeader = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.13f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        canvas.drawText(dateHeader.uppercase(Locale.getDefault()), inner.left, inner.top + titlePaint.textSize, titlePaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.12f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (min(inner.height() * 0.095f, 11.5f * dp) * config.textScale).coerceAtLeast(8.5f * dp)
        }

        val startY = inner.top + titlePaint.textSize * 2.1f
        if (!hasPermission) {
            canvas.drawText("Calendar access needed", inner.left, startY + bodyPaint.textSize * 0.6f, bodyPaint)
            canvas.drawText("Open Loom → Settings to enable Agenda", inner.left, startY + bodyPaint.textSize * 1.9f, subPaint)
            return
        }
        if (events.isEmpty()) {
            canvas.drawText("Clear schedule ahead", inner.left, startY + bodyPaint.textSize * 0.6f, bodyPaint)
            canvas.drawText("No upcoming events in the next 14 days.", inner.left, startY + bodyPaint.textSize * 1.9f, subPaint)
            return
        }

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        val timeFmt = SimpleDateFormat("EEE h:mm a", Locale.getDefault())
        val dayFmt = SimpleDateFormat("EEE · All day", Locale.getDefault())
        val maxItems = ((inner.bottom - startY) / (bodyPaint.textSize * 2.4f)).toInt().coerceIn(1, 4)
        val itemH = (inner.bottom - startY) / maxItems

        events.take(maxItems).forEachIndexed { i, ev ->
            val y = startY + i * itemH
            canvas.drawRoundRect(
                inner.left, y + 3f * dp,
                inner.left + 3f * dp, y + itemH - 8f * dp,
                2f * dp, 2f * dp, barPaint
            )
            val tx = inner.left + 10f * dp
            val trimmed = ellipsize(ev.title, bodyPaint, inner.right - tx)
            canvas.drawText(trimmed, tx, y + bodyPaint.textSize * 1.05f, bodyPaint)
            val timeLabel = if (ev.allDay) dayFmt.format(Date(ev.startMillis)) else timeFmt.format(Date(ev.startMillis))
            canvas.drawText(timeLabel, tx, y + bodyPaint.textSize * 1.05f + subPaint.textSize * 1.25f, subPaint)
        }
    }

    private fun drawSearchBarPreview(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig
    ) {
        val engine = SearchEngine.fromId(config.searchEngine)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (min(inner.height() * 0.42f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            style = Paint.Style.FILL
        }
        val dotR = min(inner.height() * 0.36f, 11f * dp)
        val cy = inner.centerY()
        canvas.drawCircle(inner.left + dotR, cy, dotR, badgePaint)

        val gPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = dotR * 1.25f
        }
        val fm = gPaint.fontMetrics
        canvas.drawText(engine.label.first().toString(), inner.left + dotR, cy - (fm.ascent + fm.descent) * 0.5f, gPaint)

        val activeButtons = buildList {
            if (config.searchShowVoice) add("MIC")
            if (config.searchShowLens) add("LENS")
            if (config.searchShowAiMode) add("AI")
            if (config.searchShowGemini) add("✦")
        }
        val pillW = 28f * dp
        val gap = 6f * dp
        val buttonsReserve = activeButtons.size * (pillW + gap)

        val placeholder = ellipsize(config.searchPlaceholder.ifBlank { "Search ${engine.label}…" }, textPaint, inner.width() - dotR * 2 - 16f * dp - buttonsReserve)
        val pfm = textPaint.fontMetrics
        canvas.drawText(placeholder, inner.left + dotR * 2 + 10f * dp, cy - (pfm.ascent + pfm.descent) * 0.5f, textPaint)

        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CanvasSurfaceRenderer.withAlpha(config.textColor, 26)
        }
        val pillTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = 8.5f * dp
        }
        var rx = inner.right
        activeButtons.asReversed().forEach { label ->
            val rect = RectF(rx - pillW, cy - 12f * dp, rx, cy + 12f * dp)
            canvas.drawRoundRect(rect, 12f * dp, 12f * dp, pillBg)
            val lfm = pillTxt.fontMetrics
            canvas.drawText(label, rect.centerX(), rect.centerY() - (lfm.ascent + lfm.descent) * 0.5f, pillTxt)
            rx -= (pillW + gap)
        }
    }

    private fun drawBattery(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig,
        stats: DeviceStatsRepository.DeviceStats
    ) {
        val isWide = inner.width() > inner.height() * 1.25f
        val ringDiameter = min(inner.height() * 0.84f, if (isWide) inner.width() * 0.44f else inner.width() * 0.72f)
        val cx = if (isWide) inner.left + ringDiameter * 0.54f else inner.centerX()
        val cy = if (isWide || !config.showRamInBattery) inner.centerY() else inner.top + ringDiameter * 0.52f
        val r = ringDiameter * 0.44f
        val stroke = maxOf(4f * dp, r * 0.16f)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38)
        }
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = if (stats.batteryPercent <= 15 && !stats.isCharging) 0xFFEF5350.toInt() else config.accentColor
        }
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawOval(oval, trackPaint)
        canvas.drawArc(oval, -90f, (stats.batteryPercent / 100f) * 360f, false, progPaint)

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = (r * 0.58f * config.textScale).coerceAtLeast(12f * dp)
        }
        val fm = pctPaint.fontMetrics
        canvas.drawText("${stats.batteryPercent}%", cx, cy - (fm.ascent + fm.descent) * 0.5f, pctPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (11f * dp * config.textScale).coerceAtLeast(8.5f * dp)
        }
        if (isWide) {
            val sx = cx + r + 16f * dp
            val statusLabel = if (stats.isCharging) "⚡ Charging" else "Battery"
            canvas.drawText(statusLabel, sx, inner.centerY() - 10f * dp, Paint(subPaint).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true) })
            canvas.drawText(String.format(Locale.US, "%.1f°C", stats.temperatureC), sx, inner.centerY() + 8f * dp, subPaint)
            if (config.showRamInBattery) {
                canvas.drawText("RAM ${stats.ramUsedPercent}%", sx, inner.centerY() + 25f * dp, subPaint)
            }
        } else if (config.showRamInBattery) {
            subPaint.textAlign = Paint.Align.CENTER
            val label = if (stats.isCharging) "⚡ Charging · RAM ${stats.ramUsedPercent}%" else String.format(Locale.US, "%.0f°C · RAM %d%%", stats.temperatureC, stats.ramUsedPercent)
            canvas.drawText(label, inner.centerX(), inner.bottom - 2f * dp, subPaint)
        }
    }

    private fun drawQuickDockPreview(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        @Suppress("UNUSED_PARAMETER") dp: Float,
        config: WidgetConfig
    ) {
        val count = config.dockPackages.size.coerceIn(4, 6)
        val slotW = inner.width() / count
        val circleR = min(slotW * 0.34f, inner.height() * 0.38f)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CanvasSurfaceRenderer.withAlpha(config.accentColor, 48)
        }
        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = circleR * 0.72f
        }
        val labels = listOf("M", "C", "B", "N", "P", "S")
        for (i in 0 until count) {
            val cx = inner.left + slotW * i + slotW * 0.5f
            val cy = inner.centerY()
            canvas.drawCircle(cx, cy, circleR, circlePaint)
            val fm = txtPaint.fontMetrics
            canvas.drawText(labels[i % labels.size], cx, cy - (fm.ascent + fm.descent) * 0.5f, txtPaint)
        }
    }

    private fun drawNoteQuote(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig
    ) {
        val (body, meta) = if (config.noteMode == "note") {
            config.noteText.ifBlank { "Tap to write a note…" } to "PINNED NOTE"
        } else {
            val (q, author) = QuoteCatalog.quoteForToday()
            "“$q”" to author.uppercase(Locale.getDefault())
        }

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (10.5f * dp * config.textScale).coerceAtLeast(8f * dp)
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (min(inner.height() * 0.19f, 16f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }

        val layoutAlign = when (config.alignment) {
            "center" -> Layout.Alignment.ALIGN_CENTER
            "right" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        val w = inner.width().toInt().coerceAtLeast(40)
        val layout = StaticLayout.Builder.obtain(body, 0, body.length, textPaint, w)
            .setAlignment(layoutAlign)
            .setMaxLines(4)
            .setLineSpacing(2f * dp, 1.15f)
            .build()

        val totalH = layout.height + metaPaint.textSize * 1.9f
        val topY = inner.centerY() - totalH * 0.5f

        canvas.save()
        canvas.translate(inner.left, topY)
        layout.draw(canvas)
        canvas.restore()

        metaPaint.textAlign = alignFor(config)
        canvas.drawText(meta, anchorX(inner, config), topY + layout.height + metaPaint.textSize * 1.7f, metaPaint)
    }

    private fun drawHabit(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig,
        state: HabitState
    ) {
        val todayEpoch = LocalDate.now().toEpochDay()
        val doneToday = state.lastCompletedEpochDay == todayEpoch

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.18f, 16f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.30f, 26f * dp) * config.textScale).coerceAtLeast(14f * dp)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (10.5f * dp * config.textScale).coerceAtLeast(8f * dp)
        }

        // Check badge on top-right
        val badgeR = min(inner.height() * 0.18f, 15f * dp)
        val bx = inner.right - badgeR
        val by = inner.top + badgeR
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (doneToday) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 34)
        }
        canvas.drawCircle(bx, by, badgeR, badgePaint)
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (doneToday && Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            textSize = badgeR * 1.1f
        }
        val cfm = checkPaint.fontMetrics
        canvas.drawText(if (doneToday) "✓" else "+", bx, by - (cfm.ascent + cfm.descent) * 0.5f, checkPaint)

        canvas.drawText(ellipsize(config.habitTitle, titlePaint, inner.width() - badgeR * 2.6f), inner.left, inner.top + titlePaint.textSize, titlePaint)
        canvas.drawText("${state.streak} day streak", inner.left, inner.centerY() + streakPaint.textSize * 0.25f, streakPaint)
        canvas.drawText(if (doneToday) "Completed today" else "Tap to check in", inner.left, inner.centerY() + streakPaint.textSize * 0.25f + subPaint.textSize * 1.4f, subPaint)

        // 7-day dot matrix
        val dotR = min(inner.width() / 24f, 6f * dp)
        val dotGap = dotR * 2.8f
        val dy = inner.bottom - dotR - 2f * dp
        for (i in 6 downTo 0) {
            val idx = 6 - i
            val dx = inner.left + dotR + idx * dotGap
            val filled = (state.completedDaysMask and (1 shl i)) != 0
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (filled) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 42)
            }
            canvas.drawCircle(dx, dy, dotR, p)
        }
    }

    private fun drawCountdown(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig
    ) {
        val targetMillis = if (config.countdownEpochMillis > 0L) {
            config.countdownEpochMillis
        } else {
            Calendar.getInstance().apply {
                set(get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0)
            }.timeInMillis
        }
        val diffMs = targetMillis - System.currentTimeMillis()
        val daysLeft = (diffMs / 86_400_000L).toInt()
        val displayValue = when {
            daysLeft > 0 -> daysLeft.toString()
            daysLeft == 0 -> "0"
            else -> "Done"
        }
        val unitLabel = when {
            daysLeft == 1 -> "day left"
            daysLeft > 1 -> "days left"
            daysLeft == 0 -> "today!"
            else -> "completed"
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (11.5f * dp * config.textScale).coerceAtLeast(8.5f * dp)
        }
        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.44f, 40f * dp) * config.textScale).coerceAtLeast(18f * dp)
        }
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (12f * dp * config.textScale).coerceAtLeast(9f * dp)
        }

        canvas.drawText(ellipsize(config.countdownTitle.uppercase(Locale.getDefault()), titlePaint, inner.width()), inner.left, inner.top + titlePaint.textSize, titlePaint)
        canvas.drawText(displayValue, inner.left, inner.centerY() + bigPaint.textSize * 0.34f, bigPaint)
        canvas.drawText(unitLabel, inner.left, inner.bottom - 12f * dp, unitPaint)

        // Subtle progress track
        val trackY = inner.bottom - 3f * dp
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        canvas.drawRoundRect(inner.left, trackY - 2f * dp, inner.right, trackY + 2f * dp, 2f * dp, 2f * dp, trackPaint)
        val frac = (1f - (daysLeft.coerceIn(0, 365) / 365f)).coerceIn(0.06f, 1f)
        canvas.drawRoundRect(inner.left, trackY - 2f * dp, inner.left + inner.width() * frac, trackY + 2f * dp, 2f * dp, 2f * dp, fillPaint)
    }

    private fun drawMedia(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig,
        snapshot: MediaListenerService.MediaSnapshot,
        isPreview: Boolean
    ) {
        val artSize = min(inner.height() * 0.88f, inner.width() * 0.30f)
        val artRect = RectF(inner.left, inner.centerY() - artSize * 0.5f, inner.left + artSize, inner.centerY() + artSize * 0.5f)
        val artBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CanvasSurfaceRenderer.withAlpha(config.accentColor, 48)
        }
        canvas.drawRoundRect(artRect, 12f * dp, 12f * dp, artBg)

        if (snapshot.albumArt != null) {
            canvas.drawBitmap(snapshot.albumArt, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor
                textAlign = Paint.Align.CENTER
                textSize = artSize * 0.48f
            }
            val fm = notePaint.fontMetrics
            canvas.drawText("♪", artRect.centerX(), artRect.centerY() - (fm.ascent + fm.descent) * 0.5f, notePaint)
        }

        val textX = artRect.right + 12f * dp
        val title = if (isPreview && snapshot.packageName == null) "Midnight Echo" else snapshot.title
        val artist = if (isPreview && snapshot.packageName == null) "Loom Radio" else snapshot.artist

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.19f, 15.5f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (min(inner.height() * 0.14f, 12.5f * dp) * config.textScale).coerceAtLeast(8.5f * dp)
        }
        val maxW = (inner.right - textX).coerceAtLeast(40f)
        canvas.drawText(ellipsize(title, titlePaint, maxW), textX, inner.top + titlePaint.textSize * 1.4f, titlePaint)
        canvas.drawText(ellipsize(artist, artistPaint, maxW), textX, inner.top + titlePaint.textSize * 1.4f + artistPaint.textSize * 1.4f, artistPaint)

        if (isPreview) {
            val ctrlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.textColor
                textAlign = Paint.Align.CENTER
                textSize = 15f * dp
            }
            val cy = inner.bottom - 14f * dp
            val span = min(maxW, 120f * dp)
            val start = textX + 16f * dp
            canvas.drawText("⏮", start, cy, ctrlPaint)
            canvas.drawText("⏸", start + span * 0.42f, cy, Paint(ctrlPaint).apply { color = config.accentColor })
            canvas.drawText("⏭", start + span * 0.84f, cy, ctrlPaint)
        }
    }

    private fun drawWeather(
        context: Context,
        canvas: Canvas,
        inner: RectF,
        dp: Float,
        config: WidgetConfig,
        snapshot: WeatherSnapshot?
    ) {
        val tempStr = if (snapshot != null) WeatherRepository.formatTemp(snapshot.tempC, config.weatherUseCelsius) else "24°"
        val city = snapshot?.cityName ?: "Set city in Loom"
        val cond = snapshot?.let { WeatherRepository.conditionLabel(it.weatherCode) } ?: "Clear"
        val hiLo = if (snapshot != null) {
            "H:${WeatherRepository.formatTemp(snapshot.highC, config.weatherUseCelsius)}  L:${WeatherRepository.formatTemp(snapshot.lowC, config.weatherUseCelsius)}"
        } else {
            "H:27°  L:19°"
        }

        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.44f, 40f * dp) * config.textScale).coerceAtLeast(18f * dp)
        }
        val condPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (12.5f * dp * config.textScale).coerceAtLeast(9f * dp)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (11f * dp * config.textScale).coerceAtLeast(8.5f * dp)
        }

        canvas.drawText(tempStr, inner.left, inner.top + tempPaint.textSize * 0.9f, tempPaint)
        canvas.drawText(cond, inner.left, inner.top + tempPaint.textSize * 0.9f + condPaint.textSize * 1.45f, condPaint)
        canvas.drawText(ellipsize(city, metaPaint, inner.width() * 0.56f), inner.left, inner.bottom - metaPaint.textSize * 1.4f, metaPaint)
        canvas.drawText(hiLo, inner.left, inner.bottom - 1f * dp, metaPaint)

        // Sunrise / Sunset arc on the right
        if (config.weatherShowSunArc && inner.width() > 140f * dp) {
            val arcW = min(inner.width() * 0.36f, 110f * dp)
            val arcH = min(inner.height() * 0.52f, arcW * 0.55f)
            val ax = inner.right - arcW
            val ay = inner.centerY() - arcH * 0.3f
            val arcRect = RectF(ax, ay, ax + arcW, ay + arcH * 1.9f)

            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f * dp
                color = CanvasSurfaceRenderer.withAlpha(config.textColor, 45)
            }
            canvas.drawArc(arcRect, 180f, 180f, false, track)

            val prog = computeSunProgress(snapshot)
            val active = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.4f * dp
                color = config.accentColor
            }
            canvas.drawArc(arcRect, 180f, 180f * prog, false, active)

            val angle = Math.toRadians(180.0 + 180.0 * prog)
            val sx = arcRect.centerX() + (cos(angle) * (arcRect.width() * 0.5f)).toFloat()
            val sy = arcRect.centerY() + (sin(angle) * (arcRect.height() * 0.5f)).toFloat()
            canvas.drawCircle(sx, sy, 4.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
        }
    }

    private fun computeSunProgress(snapshot: WeatherSnapshot?): Float {
        if (snapshot == null || snapshot.sunriseEpochMillis <= 0L || snapshot.sunsetEpochMillis <= snapshot.sunriseEpochMillis) {
            return 0.62f
        }
        val now = System.currentTimeMillis()
        val frac = (now - snapshot.sunriseEpochMillis).toFloat() /
            (snapshot.sunsetEpochMillis - snapshot.sunriseEpochMillis).toFloat()
        return frac.coerceIn(0f, 1f)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
