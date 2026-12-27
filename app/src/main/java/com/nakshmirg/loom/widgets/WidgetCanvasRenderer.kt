package com.nakshmirg.loom.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.CanvasSurfaceRenderer
import com.nakshmirg.loom.core.FontManager
import com.nakshmirg.loom.core.HabitState
import com.nakshmirg.loom.core.HydrationState
import com.nakshmirg.loom.core.PomodoroState
import com.nakshmirg.loom.core.SearchEngine
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.core.WeatherSnapshot
import com.nakshmirg.loom.core.WidgetConfig
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.CalendarRepository
import com.nakshmirg.loom.data.DeviceStatsRepository
import com.nakshmirg.loom.data.MediaListenerService
import com.nakshmirg.loom.data.MoonPhaseHelper
import com.nakshmirg.loom.data.QuoteCatalog
import com.nakshmirg.loom.data.StorageStatsRepository
import com.nakshmirg.loom.data.WeatherRepository
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Single source of truth renderer for all 22 Loom widgets and their curated style variants.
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
        pomoState: PomodoroState = PomodoroState(),
        hydrationState: HydrationState = HydrationState(),
        weatherSnapshot: WeatherSnapshot? = null,
        mediaSnapshot: MediaListenerService.MediaSnapshot = MediaListenerService.latestSnapshot,
        events: List<CalendarRepository.EventItem> = emptyList(),
        hasCalendarPermission: Boolean = true,
        stats: DeviceStatsRepository.DeviceStats = DeviceStatsRepository.DeviceStats(82, false, 31.2f, 54),
        storageInfo: StorageStatsRepository.StorageInfo = StorageStatsRepository.StorageInfo(62f, 128f, 48, 52, "1d 6h"),
        isPreview: Boolean = false
    ): Bitmap {
        val config = ThemePresets.resolveDynamicColors(context, rawConfig)
        val (bmp, canvas, inner) = CanvasSurfaceRenderer.createCardCanvas(widthPx, heightPx, dpScale, config)

        when (type) {
            WidgetType.DIGITAL_CLOCK -> drawDigitalClock(context, canvas, inner, dpScale, config)
            WidgetType.ANALOG_CLOCK -> drawAnalogClock(canvas, inner, dpScale, config)
            WidgetType.WORLD_CLOCK -> drawWorldClock(context, canvas, inner, dpScale, config)
            WidgetType.CALENDAR_MONTH -> drawCalendarMonth(context, canvas, inner, dpScale, config)
            WidgetType.CALENDAR_AGENDA -> drawCalendarAgenda(context, canvas, inner, dpScale, config, events, hasCalendarPermission)
            WidgetType.SEARCH_BAR -> if (isPreview) drawSearchBarPreview(context, canvas, inner, dpScale, config)
            WidgetType.AI_HUB -> if (isPreview) drawAiHubPreview(context, canvas, inner, dpScale, config)
            WidgetType.BATTERY -> drawBattery(context, canvas, inner, dpScale, config, stats)
            WidgetType.STORAGE_INFO -> drawStorageInfo(context, canvas, inner, dpScale, config, storageInfo)
            WidgetType.QUICK_DOCK -> if (isPreview) drawQuickDockPreview(context, canvas, inner, config)
            WidgetType.QUICK_CONTACT -> drawQuickContact(context, canvas, inner, dpScale, config)
            WidgetType.NOTE_QUOTE -> drawNoteQuote(context, canvas, inner, dpScale, config)
            WidgetType.HABIT -> drawHabit(context, canvas, inner, dpScale, config, habitState)
            WidgetType.POMODORO -> drawPomodoro(context, canvas, inner, dpScale, config, pomoState)
            WidgetType.CHECKLIST -> drawChecklist(context, canvas, inner, dpScale, config)
            WidgetType.COUNTDOWN -> drawCountdown(context, canvas, inner, dpScale, config)
            WidgetType.YEAR_PROGRESS -> drawYearProgress(context, canvas, inner, dpScale, config)
            WidgetType.HYDRATION -> drawHydration(context, canvas, inner, dpScale, config, hydrationState)
            WidgetType.PHOTO_FRAME -> drawPhotoFrame(context, canvas, inner, dpScale, config, isPreview)
            WidgetType.MOON_PHASE -> drawMoonPhase(context, canvas, inner, dpScale, config)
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

    private fun isCompactRow(inner: RectF, dp: Float): Boolean =
        inner.height() < 64f * dp || (inner.height() < 78f * dp && inner.width() / inner.height().coerceAtLeast(1f) > 2.5f)

    private fun drawDigitalClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val cal = Calendar.getInstance()
        if (isCompactRow(inner, dp) && config.styleVariant != "split_flip") {
            drawCompactDigitalClock(context, canvas, inner, dp, config, cal.time)
            return
        }
        when (config.styleVariant) {
            "stacked" -> drawStackedClock(context, canvas, inner, dp, config, cal)
            "split_flip" -> drawSplitFlipClock(context, canvas, inner, dp, config, cal)
            "word" -> drawWordClock(context, canvas, inner, dp, config, cal)
            "terminal" -> drawTerminalClock(context, canvas, inner, dp, config, cal)
            else -> drawClassicDigitalClock(context, canvas, inner, dp, config, cal.time)
        }
    }

    private fun drawCompactDigitalClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, now: Date) {
        val pattern = if (config.use24Hour) {
            if (config.showSeconds) "HH:mm:ss" else "HH:mm"
        } else {
            if (config.showSeconds) "h:mm:ss a" else "h:mm a"
        }
        val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(now)
        val dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now).uppercase(Locale.getDefault())
        val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (inner.height() * 0.62f * config.textScale).coerceAtMost(inner.height() * 0.72f)
        }
        val maxTimeW = if (config.showDate) inner.width() * 0.62f else inner.width() * 0.96f
        val measured = timeP.measureText(timeStr)
        if (measured > maxTimeW && measured > 0f) timeP.textSize *= (maxTimeW / measured)
        val tfm = timeP.fontMetrics
        val baseY = inner.centerY() - (tfm.ascent + tfm.descent) * 0.5f

        if (config.showDate) {
            canvas.drawText(timeStr, inner.left, baseY, timeP)
            val dateP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.secondaryTextColor
                typeface = FontManager.get(context, config.fontId, bold = false)
                textAlign = Paint.Align.RIGHT
                textSize = (inner.height() * 0.28f * config.textScale).coerceIn(9f * dp, 13.5f * dp)
            }
            val dfm = dateP.fontMetrics
            canvas.drawText(dateStr, inner.right, inner.centerY() - (dfm.ascent + dfm.descent) * 0.5f, dateP)
        } else {
            timeP.textAlign = Paint.Align.CENTER
            canvas.drawText(timeStr, inner.centerX(), baseY, timeP)
        }
    }

    private fun drawClassicDigitalClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, now: Date) {
        val pattern = when {
            config.use24Hour && config.showSeconds -> "HH:mm:ss"
            config.use24Hour -> "HH:mm"
            config.showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
        val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(now)
        val dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
        val amPmStr = if (config.use24Hour) "" else SimpleDateFormat(" a", Locale.getDefault()).format(now)

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = alignFor(config)
            textSize = min(inner.height() * (if (config.showDate) 0.56f else 0.72f), inner.width() * 0.28f) * config.textScale
        }
        val maxW = inner.width() * 0.96f
        val fullSample = if (amPmStr.isNotEmpty()) "$timeStr$amPmStr" else timeStr
        val measured = timePaint.measureText(fullSample)
        if (measured > maxW && measured > 0f) timePaint.textSize *= (maxW / measured)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textAlign = alignFor(config)
            textSize = (min(inner.height() * 0.18f, 15f * dp) * config.textScale).coerceAtLeast(9.5f * dp)
        }
        val x = anchorX(inner, config)
        if (config.showDate) {
            val totalH = timePaint.textSize + datePaint.textSize * 1.45f
            val base = inner.centerY() - totalH * 0.5f + timePaint.textSize * 0.85f
            canvas.drawText(timeStr, x, base, timePaint)
            if (amPmStr.isNotEmpty() && config.alignment == "left") {
                canvas.drawText(amPmStr.trim(), x + timePaint.measureText(timeStr) + 6f * dp, base, Paint(datePaint).apply {
                    color = config.accentColor; textAlign = Paint.Align.LEFT; textSize = timePaint.textSize * 0.28f
                })
            }
            canvas.drawText(dateStr.uppercase(Locale.getDefault()), x, base + datePaint.textSize * 1.45f, datePaint)
        } else {
            val fm = timePaint.fontMetrics
            canvas.drawText(timeStr, x, inner.centerY() - (fm.ascent + fm.descent) * 0.5f, timePaint)
        }
    }

    private fun drawStackedClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, cal: Calendar) {
        val hr = if (config.use24Hour) String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY))
        else String.format(Locale.US, "%02d", cal.get(Calendar.HOUR).let { if (it == 0) 12 else it })
        val mn = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))

        val datePaint = if (config.showDate) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.secondaryTextColor
                textAlign = Paint.Align.CENTER
                textSize = (min(inner.height() * 0.13f, 11f * dp) * config.textScale).coerceIn(7.5f * dp, 14f * dp)
                typeface = FontManager.get(context, config.fontId, bold = false)
            }
        } else null

        val dateReserve = if (datePaint != null) (datePaint.textSize * 1.45f + 4f * dp) else 0f
        val availH = (inner.height() - dateReserve).coerceAtLeast(24f)
        val lineGap = (availH * 0.08f).coerceAtLeast(2f * dp)

        // Cap height of digits is ~0.73 * textSize; fit 2 stacked digit lines + gap strictly in availH
        val maxByHeight = (availH - lineGap) / (2f * 0.78f)
        val maxByWidth = inner.width() * 0.50f
        val digitSize = (min(maxByHeight, maxByWidth) * config.textScale.coerceIn(0.75f, 1.15f))
            .coerceAtMost(maxByHeight)
            .coerceAtLeast(12f * dp)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = digitSize
        }
        val capH = digitSize * 0.72f
        val totalBlockH = capH * 2f + lineGap
        val topY = inner.top + (availH - totalBlockH) * 0.5f
        val cx = inner.centerX()

        p.color = config.textColor
        canvas.drawText(hr, cx, topY + capH, p)
        p.color = config.accentColor
        canvas.drawText(mn, cx, topY + capH * 2f + lineGap, p)

        if (datePaint != null) {
            val dateStr = SimpleDateFormat("EEE · MMM d", Locale.getDefault()).format(cal.time)
            val fm = datePaint.fontMetrics
            canvas.drawText(dateStr.uppercase(Locale.getDefault()), cx, inner.bottom - fm.descent, datePaint)
        }
    }

    private fun drawSplitFlipClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, cal: Calendar) {
        val hr = if (config.use24Hour) String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY))
        else String.format(Locale.US, "%02d", cal.get(Calendar.HOUR).let { if (it == 0) 12 else it })
        val mn = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
        val gap = 10f * dp
        val tileW = (inner.width() - gap) * 0.5f
        val tileH = inner.height() * 0.92f
        val top = inner.centerY() - tileH * 0.5f
        val r1 = RectF(inner.left, top, inner.left + tileW, top + tileH)
        val r2 = RectF(inner.left + tileW + gap, top, inner.right, top + tileH)
        val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 26) }
        val splitLine = Paint().apply { color = CanvasSurfaceRenderer.withAlpha(config.bgColor, 175); strokeWidth = 1.6f * dp }
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = min(tileH * 0.62f, tileW * 0.52f) * config.textScale
        }
        val fm = txt.fontMetrics
        listOf(r1 to hr, r2 to mn).forEach { (rect, label) ->
            canvas.drawRoundRect(rect, 12f * dp, 12f * dp, tileBg)
            canvas.drawText(label, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) * 0.5f, txt)
            canvas.drawLine(rect.left + 4f * dp, rect.centerY(), rect.right - 4f * dp, rect.centerY(), splitLine)
        }
    }

    private fun drawWordClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, cal: Calendar) {
        val h = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val m = cal.get(Calendar.MINUTE)
        val words = arrayOf("twelve", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve")
        val nextH = words[(h % 12) + 1]
        val phrase = when {
            m < 3 -> "It is\n${words[h]} o'clock"
            m < 8 -> "Five past\n${words[h]}"
            m < 13 -> "Ten past\n${words[h]}"
            m < 18 -> "Quarter past\n${words[h]}"
            m < 23 -> "Twenty past\n${words[h]}"
            m < 28 -> "Twenty-five\npast ${words[h]}"
            m < 33 -> "Half past\n${words[h]}"
            m < 38 -> "Twenty-five\nto $nextH"
            m < 43 -> "Twenty to\n$nextH"
            m < 48 -> "Quarter to\n$nextH"
            m < 53 -> "Ten to\n$nextH"
            m < 58 -> "Five to\n$nextH"
            else -> "Almost\n$nextH"
        }
        val lines = phrase.split("\n")
        val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (min(inner.height() * 0.24f, 20f * dp) * config.textScale).coerceAtLeast(11f * dp)
        }
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.30f, 24f * dp) * config.textScale).coerceAtLeast(13f * dp)
        }
        canvas.drawText(lines[0], inner.left, inner.centerY() - 6f * dp, p1)
        canvas.drawText(lines[1], inner.left, inner.centerY() + p2.textSize * 0.92f, p2)
    }

    private fun drawTerminalClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, cal: Calendar) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(cal.time)
        val date = SimpleDateFormat("yyyy-MM-dd EEE", Locale.getDefault()).format(cal.time)
        val mono = FontManager.get(context, FontManager.CLEAN_MONO, bold = false)
        val monoB = FontManager.get(context, FontManager.CLEAN_MONO, bold = true)
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = monoB; textSize = 10f * dp * config.textScale }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = monoB; textSize = min(inner.height() * 0.42f, 30f * dp) * config.textScale }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = mono; textSize = 10.5f * dp * config.textScale }
        canvas.drawText("> loom --time", inner.left, inner.top + head.textSize, head)
        canvas.drawText(time, inner.left, inner.centerY() + body.textSize * 0.36f, body)
        canvas.drawText("[$date]", inner.left, inner.bottom - 2f * dp, sub)
    }

    private fun drawAnalogClock(canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val cx = inner.centerX()
        val cy = inner.centerY()
        val radius = min(inner.width(), inner.height()) * 0.46f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.6f * dp
            color = CanvasSurfaceRenderer.withAlpha(config.secondaryTextColor, 110)
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

        val cal = Calendar.getInstance()
        val sec = cal.get(Calendar.SECOND)
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f

        if (config.analogDialStyle == "chrono") {
            val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(oval, -90f, (min / 60f) * 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 3f * dp; strokeCap = Paint.Cap.ROUND; color = config.accentColor
            })
        }

        val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; color = CanvasSurfaceRenderer.withAlpha(config.textColor, 190) }
        for (i in 0 until 12) {
            val angle = Math.toRadians(i * 30.0 - 90.0)
            val isQ = i % 3 == 0
            when (config.analogDialStyle) {
                "dots" -> {
                    markerPaint.style = Paint.Style.FILL
                    markerPaint.color = if (isQ) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 160)
                    canvas.drawCircle(cx + (cos(angle) * radius * 0.84f).toFloat(), cy + (sin(angle) * radius * 0.84f).toFloat(), (if (isQ) 2.8f else 1.5f) * dp, markerPaint)
                }
                "minimal" -> if (isQ) {
                    markerPaint.style = Paint.Style.STROKE; markerPaint.strokeWidth = 2.4f * dp
                    canvas.drawLine(cx + (cos(angle) * radius * 0.78f).toFloat(), cy + (sin(angle) * radius * 0.78f).toFloat(), cx + (cos(angle) * radius * 0.92f).toFloat(), cy + (sin(angle) * radius * 0.92f).toFloat(), markerPaint)
                }
                else -> {
                    markerPaint.style = Paint.Style.STROKE; markerPaint.strokeWidth = (if (isQ) 2.2f else 1.1f) * dp
                    val start = if (isQ) radius * 0.78f else radius * 0.86f
                    canvas.drawLine(cx + (cos(angle) * start).toFloat(), cy + (sin(angle) * start).toFloat(), cx + (cos(angle) * radius * 0.93f).toFloat(), cy + (sin(angle) * radius * 0.93f).toFloat(), markerPaint)
                }
            }
        }
        val ha = Math.toRadians(hr * 30.0 - 90.0)
        val ma = Math.toRadians(min * 6.0 - 90.0)
        val sa = Math.toRadians(sec * 6.0 - 90.0)
        canvas.drawLine(cx, cy, cx + (cos(ha) * radius * 0.50f).toFloat(), cy + (sin(ha) * radius * 0.50f).toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; strokeWidth = 3.8f * dp; strokeCap = Paint.Cap.ROUND })
        canvas.drawLine(cx, cy, cx + (cos(ma) * radius * 0.72f).toFloat(), cy + (sin(ma) * radius * 0.72f).toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 230); strokeWidth = 2.6f * dp; strokeCap = Paint.Cap.ROUND })
        if (config.showSeconds) {
            canvas.drawLine(cx - (cos(sa) * radius * 0.14f).toFloat(), cy - (sin(sa) * radius * 0.14f).toFloat(), cx + (cos(sa) * radius * 0.80f).toFloat(), cy + (sin(sa) * radius * 0.80f).toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; strokeWidth = 1.4f * dp; strokeCap = Paint.Cap.ROUND })
        }
        canvas.drawCircle(cx, cy, 3.6f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
    }

    private fun drawWorldClock(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val zones = config.worldClockZones.ifEmpty { listOf("Asia/Kolkata", "Europe/London", "America/New_York") }.take(3)
        val now = Date()
        if (isCompactRow(inner, dp)) {
            val colW = inner.width() / zones.size
            val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor
                typeface = FontManager.get(context, config.fontId, bold = true)
                textAlign = Paint.Align.CENTER
                textSize = (min(inner.height() * 0.36f, 15f * dp) * config.textScale).coerceAtLeast(10f * dp)
            }
            val cityP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.secondaryTextColor
                typeface = FontManager.get(context, config.fontId, bold = false)
                textAlign = Paint.Align.CENTER
                textSize = (min(inner.height() * 0.22f, 10.5f * dp) * config.textScale).coerceAtLeast(8f * dp)
            }
            zones.forEachIndexed { idx, tzId ->
                val tz = TimeZone.getTimeZone(tzId)
                val fmt = SimpleDateFormat(if (config.use24Hour) "HH:mm" else "h:mm a", Locale.US).apply { timeZone = tz }
                val cx = inner.left + colW * idx + colW * 0.5f
                val label = ellipsize(tzId.substringAfterLast('/').replace('_', ' '), cityP, colW - 8f * dp)
                canvas.drawText(fmt.format(now), cx, inner.centerY() - 1f * dp, timeP)
                canvas.drawText(label, cx, inner.centerY() + cityP.textSize * 1.25f, cityP)
            }
            return
        }
        val rowH = inner.height() / zones.size
        val cityP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(rowH * 0.42f, 14.5f * dp) * config.textScale).coerceAtLeast(10f * dp) }
        val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = (min(rowH * 0.48f, 16f * dp) * config.textScale).coerceAtLeast(11f * dp) }
        zones.forEachIndexed { idx, tzId ->
            val tz = TimeZone.getTimeZone(tzId)
            val fmt = SimpleDateFormat(if (config.use24Hour) "HH:mm" else "h:mm a", Locale.US).apply { timeZone = tz }
            val cal = Calendar.getInstance(tz)
            val isDay = cal.get(Calendar.HOUR_OF_DAY) in 6..18
            val cy = inner.top + rowH * idx + rowH * 0.5f
            val dotCol = if (isDay) 0xFFF5B971.toInt() else 0xFF7CC4FA.toInt()
            canvas.drawCircle(inner.left + 4f * dp, cy, 3.6f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotCol })
            val label = tzId.substringAfterLast('/').replace('_', ' ')
            val fm = cityP.fontMetrics
            canvas.drawText(label, inner.left + 14f * dp, cy - (fm.ascent + fm.descent) * 0.5f, cityP)
            canvas.drawText(fmt.format(now), inner.right, cy - (fm.ascent + fm.descent) * 0.5f, timeP)
        }
    }

    private fun drawCalendarMonth(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK)
        val startOffset = if (config.weekStartsMonday) (firstDow + 5) % 7 else firstDow - 1

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (config.styleVariant == "accent_header") config.accentColor else config.textColor
            typeface = FontManager.get(context, config.fontId, bold = true)
            textSize = (min(inner.height() * 0.11f, 17f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        canvas.drawText(monthTitle, inner.left, inner.top + headerPaint.textSize, headerPaint)
        val labels = if (config.weekStartsMonday) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("S", "M", "T", "W", "T", "F", "S")
        val colW = inner.width() / 7f
        val dowY = inner.top + headerPaint.textSize * 2.1f
        val dowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true)
            textAlign = Paint.Align.CENTER; textSize = (min(inner.height() * 0.068f, 11f * dp) * config.textScale).coerceAtLeast(8f * dp)
        }
        labels.forEachIndexed { i, lbl -> canvas.drawText(lbl, inner.left + colW * i + colW * 0.5f, dowY, dowPaint) }

        val gridTop = dowY + dowPaint.textSize * 0.8f
        val rowH = (inner.bottom - gridTop) / 6f
        val cellP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = (min(rowH * 0.52f, 13f * dp) * config.textScale).coerceAtLeast(8f * dp) }
        val pillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }

        for (day in 1..daysInMonth) {
            val slot = startOffset + day - 1
            val r = slot / 7; val c = slot % 7
            val cx = inner.left + colW * c + colW * 0.5f
            val cy = gridTop + rowH * r + rowH * 0.52f
            val isToday = day == today
            val isWknd = if (config.weekStartsMonday) (c == 5 || c == 6) else (c == 0 || c == 6)
            if (isToday) {
                canvas.drawCircle(cx, cy, min(colW, rowH) * 0.40f, pillP)
                cellP.color = if (Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE
                cellP.typeface = FontManager.get(context, config.fontId, bold = true)
            } else {
                cellP.color = if (isWknd) CanvasSurfaceRenderer.withAlpha(config.secondaryTextColor, 180) else config.textColor
                cellP.typeface = FontManager.get(context, config.fontId, bold = false)
            }
            val fm = cellP.fontMetrics
            canvas.drawText(day.toString(), cx, cy - (fm.ascent + fm.descent) * 0.5f, cellP)
        }
    }

    private fun drawCalendarAgenda(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, events: List<CalendarRepository.EventItem>, hasPermission: Boolean) {
        val dateHeader = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.13f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp) }
        canvas.drawText(dateHeader.uppercase(Locale.getDefault()), inner.left, inner.top + titleP.textSize, titleP)
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.12f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp) }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = (min(inner.height() * 0.095f, 11.5f * dp) * config.textScale).coerceAtLeast(8.5f * dp) }
        val startY = inner.top + titleP.textSize * 2.1f
        if (!hasPermission) {
            canvas.drawText("Calendar access needed", inner.left, startY + bodyP.textSize * 0.6f, bodyP)
            canvas.drawText("Open Loom → Settings to enable Agenda", inner.left, startY + bodyP.textSize * 1.9f, subP)
            return
        }
        if (events.isEmpty()) {
            canvas.drawText("Clear schedule ahead", inner.left, startY + bodyP.textSize * 0.6f, bodyP)
            canvas.drawText("No upcoming events in the next 14 days.", inner.left, startY + bodyP.textSize * 1.9f, subP)
            return
        }
        val barP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        val timeFmt = SimpleDateFormat("EEE h:mm a", Locale.getDefault())
        val dayFmt = SimpleDateFormat("EEE · All day", Locale.getDefault())
        val maxItems = ((inner.bottom - startY) / (bodyP.textSize * 2.4f)).toInt().coerceIn(1, 4)
        val itemH = (inner.bottom - startY) / maxItems
        events.take(maxItems).forEachIndexed { i, ev ->
            val y = startY + i * itemH
            canvas.drawRoundRect(inner.left, y + 3f * dp, inner.left + 3f * dp, y + itemH - 8f * dp, 2f * dp, 2f * dp, barP)
            val tx = inner.left + 10f * dp
            canvas.drawText(ellipsize(ev.title, bodyP, inner.right - tx), tx, y + bodyP.textSize * 1.05f, bodyP)
            canvas.drawText(if (ev.allDay) dayFmt.format(Date(ev.startMillis)) else timeFmt.format(Date(ev.startMillis)), tx, y + bodyP.textSize * 1.05f + subP.textSize * 1.25f, subP)
        }
    }

    private fun drawVectorIcon(context: Context, canvas: Canvas, resId: Int, cx: Float, cy: Float, sizePx: Float, tintColor: Int) {
        val drawable = ContextCompat.getDrawable(context, resId)?.mutate() ?: return
        val half = (sizePx * 0.5f).toInt().coerceAtLeast(1)
        drawable.setBounds((cx - half).toInt(), (cy - half).toInt(), (cx + half).toInt(), (cy + half).toInt())
        drawable.setTint(tintColor)
        drawable.draw(canvas)
    }

    private fun drawSearchBarPreview(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val engine = SearchEngine.fromId(config.searchEngine)
        val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColor
            typeface = FontManager.get(context, config.fontId, bold = false)
            textSize = (min(inner.height() * 0.42f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp)
        }
        val logoSize = min(inner.height() * 0.58f, 20f * dp)
        val cy = inner.centerY()
        val logoRes = when (engine) {
            SearchEngine.GOOGLE -> R.drawable.ic_logo_google
            SearchEngine.DUCKDUCKGO -> R.drawable.ic_logo_duckduckgo
            SearchEngine.BRAVE -> R.drawable.ic_logo_brave
            SearchEngine.PERPLEXITY -> R.drawable.ic_logo_perplexity
        }
        drawVectorIcon(context, canvas, logoRes, inner.left + logoSize * 0.5f, cy, logoSize, config.accentColor)

        val activeIcons = buildList {
            if (config.searchShowVoice) add(R.drawable.ic_mic to config.textColor)
            if (config.searchShowLens) add(R.drawable.ic_lens to config.textColor)
            if (config.searchShowAiMode) add(R.drawable.ic_ai_mode to config.accentColor)
            if (config.searchShowGemini) add(R.drawable.ic_gemini to config.accentColor)
        }
        val pillSize = min(inner.height() * 0.72f, 26f * dp)
        val gap = 6f * dp
        val iconSize = pillSize * 0.62f
        val reserve = activeIcons.size * (pillSize + gap)
        val placeholder = ellipsize(
            config.searchPlaceholder.ifBlank { "Search ${engine.label}…" },
            textP,
            (inner.width() - logoSize - 12f * dp - reserve).coerceAtLeast(40f)
        )
        val pfm = textP.fontMetrics
        canvas.drawText(placeholder, inner.left + logoSize + 10f * dp, cy - (pfm.ascent + pfm.descent) * 0.5f, textP)

        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 24) }
        var rx = inner.right
        activeIcons.asReversed().forEach { (resId, tint) ->
            val icx = rx - pillSize * 0.5f
            canvas.drawCircle(icx, cy, pillSize * 0.5f, pillBg)
            drawVectorIcon(context, canvas, resId, icx, cy, iconSize, tint)
            rx -= (pillSize + gap)
        }
    }

    private fun drawAiHubPreview(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val items = listOf(
            R.drawable.ic_gemini to config.accentColor,
            R.drawable.ic_ai_mode to config.accentColor,
            R.drawable.ic_logo_perplexity to config.textColor,
            R.drawable.ic_mic to config.textColor
        )
        val gap = 10f * dp
        val w = (inner.width() - gap * (items.size - 1)) / items.size
        val h = min(inner.height() * 0.76f, 44f * dp)
        val iconSize = min(w * 0.48f, h * 0.54f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.accentColor, 34) }
        items.forEachIndexed { i, (resId, tint) ->
            val left = inner.left + i * (w + gap)
            val r = RectF(left, inner.centerY() - h * 0.5f, left + w, inner.centerY() + h * 0.5f)
            canvas.drawRoundRect(r, 14f * dp, 14f * dp, pillBg)
            drawVectorIcon(context, canvas, resId, r.centerX(), r.centerY(), iconSize, tint)
        }
    }

    private fun drawBattery(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, stats: DeviceStatsRepository.DeviceStats) {
        val isWide = inner.width() > inner.height() * 1.25f
        val ringD = min(inner.height() * 0.84f, if (isWide) inner.width() * 0.44f else inner.width() * 0.72f)
        val cx = if (isWide) inner.left + ringD * 0.54f else inner.centerX()
        val cy = if (isWide || !config.showRamInBattery) inner.centerY() else inner.top + ringD * 0.52f
        val r = ringD * 0.44f; val stroke = maxOf(4f * dp, r * 0.16f)
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawOval(oval, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) })
        canvas.drawArc(oval, -90f, (stats.batteryPercent / 100f) * 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
            color = if (stats.batteryPercent <= 15 && !stats.isCharging) 0xFFEF5350.toInt() else config.accentColor
        })
        val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.CENTER; textSize = (r * 0.58f * config.textScale).coerceAtLeast(12f * dp) }
        val fm = pctP.fontMetrics
        canvas.drawText("${stats.batteryPercent}%", cx, cy - (fm.ascent + fm.descent) * 0.5f, pctP)
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = (11f * dp * config.textScale).coerceAtLeast(8.5f * dp) }
        if (isWide) {
            val sx = cx + r + 16f * dp
            canvas.drawText(if (stats.isCharging) "⚡ Charging" else "Battery", sx, inner.centerY() - 10f * dp, Paint(subP).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true) })
            canvas.drawText(String.format(Locale.US, "%.1f°C", stats.temperatureC), sx, inner.centerY() + 8f * dp, subP)
            if (config.showRamInBattery) canvas.drawText("RAM ${stats.ramUsedPercent}%", sx, inner.centerY() + 25f * dp, subP)
        } else if (config.showRamInBattery) {
            subP.textAlign = Paint.Align.CENTER
            canvas.drawText(if (stats.isCharging) "⚡ Charging · RAM ${stats.ramUsedPercent}%" else String.format(Locale.US, "%.0f°C · RAM %d%%", stats.temperatureC, stats.ramUsedPercent), inner.centerX(), inner.bottom - 2f * dp, subP)
        }
    }

    private fun drawStorageInfo(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, info: StorageStatsRepository.StorageInfo) {
        if (isCompactRow(inner, dp)) {
            val bigP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.42f, 16f * dp) * config.textScale).coerceAtLeast(11f * dp) }
            val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = (min(inner.height() * 0.30f, 12f * dp) * config.textScale).coerceAtLeast(9f * dp) }
            val topY = inner.centerY() - 2f * dp
            canvas.drawText(String.format(Locale.US, "%.0f/%.0f GB", info.usedGb, info.totalGb), inner.left, topY, bigP)
            canvas.drawText("RAM ${info.ramUsedPercent}% · ${info.uptimeLabel}", inner.right, topY, subP)
            val barY = inner.centerY() + 7f * dp
            canvas.drawRoundRect(inner.left, barY, inner.right, barY + 5f * dp, 2.5f * dp, 2.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) })
            canvas.drawRoundRect(inner.left, barY, inner.left + inner.width() * (info.usedPercent / 100f), barY + 5f * dp, 2.5f * dp, 2.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
            return
        }
        val hP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 11f * dp * config.textScale }
        val bigP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = min(inner.height() * 0.30f, 24f * dp) * config.textScale }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = 10.5f * dp * config.textScale }
        canvas.drawText("STORAGE & SYSTEM", inner.left, inner.top + hP.textSize, hP)
        canvas.drawText(String.format(Locale.US, "%.0f / %.0f GB", info.usedGb, info.totalGb), inner.left, inner.centerY() + bigP.textSize * 0.25f, bigP)
        val barY = inner.bottom - 22f * dp
        canvas.drawRoundRect(inner.left, barY, inner.right, barY + 6f * dp, 3f * dp, 3f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) })
        canvas.drawRoundRect(inner.left, barY, inner.left + inner.width() * (info.usedPercent / 100f), barY + 6f * dp, 3f * dp, 3f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
        canvas.drawText("RAM ${info.ramUsedPercent}% · Uptime ${info.uptimeLabel}", inner.left, inner.bottom - 2f * dp, subP)
    }

    private fun drawQuickDockPreview(context: Context, canvas: Canvas, inner: RectF, config: WidgetConfig) {
        val count = config.dockPackages.size.coerceIn(4, 6)
        val slotW = inner.width() / count
        val r = min(slotW * 0.34f, inner.height() * 0.38f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.accentColor, 48) }
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.CENTER; textSize = r * 0.72f }
        val labels = listOf("M", "C", "B", "N", "P", "S")
        for (i in 0 until count) {
            val cx = inner.left + slotW * i + slotW * 0.5f; val cy = inner.centerY()
            canvas.drawCircle(cx, cy, r, bg)
            val fm = txt.fontMetrics
            canvas.drawText(labels[i % labels.size], cx, cy - (fm.ascent + fm.descent) * 0.5f, txt)
        }
    }

    private fun drawQuickContact(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val r = min(inner.height() * 0.28f, 20f * dp)
        val cx = inner.left + r; val cy = inner.centerY()
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
        val initP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE
            typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.CENTER; textSize = r * 0.9f
        }
        val fm = initP.fontMetrics
        val initial = config.contactLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
        canvas.drawText(initial, cx, cy - (fm.ascent + fm.descent) * 0.5f, initP)
        val tx = cx + r + 12f * dp
        canvas.drawText(ellipsize(config.contactLabel, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 14f * dp }, inner.right - tx), tx, cy - 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 14f * dp * config.textScale })
        canvas.drawText(if (config.contactNumber.isBlank()) "Tap to set number" else config.contactNumber, tx, cy + 14f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = 11f * dp * config.textScale })
    }

    private fun drawNoteQuote(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val (body, meta) = if (config.noteMode == "note") config.noteText.ifBlank { "Tap to write a note…" } to "PINNED NOTE"
        else QuoteCatalog.quoteForToday().let { "“${it.first}”" to it.second.uppercase(Locale.getDefault()) }
        val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (10.5f * dp * config.textScale).coerceAtLeast(8f * dp) }
        val txtP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = (min(inner.height() * 0.19f, 16f * dp) * config.textScale).coerceAtLeast(10f * dp) }
        val align = when (config.alignment) { "center" -> Layout.Alignment.ALIGN_CENTER; "right" -> Layout.Alignment.ALIGN_OPPOSITE; else -> Layout.Alignment.ALIGN_NORMAL }
        val layout = StaticLayout.Builder.obtain(body, 0, body.length, txtP, inner.width().toInt().coerceAtLeast(40)).setAlignment(align).setMaxLines(4).setLineSpacing(2f * dp, 1.15f).build()
        val topY = inner.centerY() - (layout.height + metaP.textSize * 1.9f) * 0.5f
        canvas.save(); canvas.translate(inner.left, topY); layout.draw(canvas); canvas.restore()
        metaP.textAlign = alignFor(config)
        canvas.drawText(meta, anchorX(inner, config), topY + layout.height + metaP.textSize * 1.7f, metaP)
    }

    private fun drawHabit(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, state: HabitState) {
        val doneToday = state.lastCompletedEpochDay == LocalDate.now().toEpochDay()
        if (isCompactRow(inner, dp)) {
            val badgeR = min(inner.height() * 0.40f, 15f * dp)
            val bx = inner.right - badgeR; val by = inner.centerY()
            canvas.drawCircle(bx, by, badgeR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (doneToday) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 34) })
            val cP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (doneToday && Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; textSize = badgeR * 1.1f }
            val cfm = cP.fontMetrics
            canvas.drawText(if (doneToday) "✓" else "+", bx, by - (cfm.ascent + cfm.descent) * 0.5f, cP)
            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.36f, 15f * dp) * config.textScale).coerceAtLeast(10f * dp) }
            val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.24f, 11f * dp) * config.textScale).coerceAtLeast(8.5f * dp) }
            canvas.drawText(ellipsize(config.habitTitle, titleP, inner.width() - badgeR * 2.8f), inner.left, inner.centerY() - 2f * dp, titleP)
            canvas.drawText("${state.streak} day streak · ${if (doneToday) "Done" else "Tap to check"}", inner.left, inner.centerY() + subP.textSize * 1.25f, subP)
            return
        }
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.18f, 16f * dp) * config.textScale).coerceAtLeast(10f * dp) }
        val streakP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.30f, 25f * dp) * config.textScale).coerceAtLeast(14f * dp) }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = (10.5f * dp * config.textScale).coerceAtLeast(8f * dp) }
        val badgeR = min(inner.height() * 0.18f, 15f * dp)
        val bx = inner.right - badgeR; val by = inner.top + badgeR
        canvas.drawCircle(bx, by, badgeR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (doneToday) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 34) })
        val cP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (doneToday && Color.luminance(config.accentColor) > 0.55f) Color.BLACK else Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; textSize = badgeR * 1.1f }
        val fm = cP.fontMetrics
        canvas.drawText(if (doneToday) "✓" else "+", bx, by - (fm.ascent + fm.descent) * 0.5f, cP)
        canvas.drawText(ellipsize(config.habitTitle, titleP, inner.width() - badgeR * 2.6f), inner.left, inner.top + titleP.textSize, titleP)
        canvas.drawText("${state.streak} day streak", inner.left, inner.centerY() + streakP.textSize * 0.25f, streakP)
        canvas.drawText(if (doneToday) "Completed today" else "Tap to check in", inner.left, inner.centerY() + streakP.textSize * 0.25f + subP.textSize * 1.4f, subP)
        val dotR = min(inner.width() / 24f, 6f * dp); val dy = inner.bottom - dotR - 2f * dp
        for (i in 6 downTo 0) {
            val filled = (state.completedDaysMask and (1 shl i)) != 0
            canvas.drawCircle(inner.left + dotR + (6 - i) * dotR * 2.8f, dy, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (filled) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 42) })
        }
    }

    private fun drawPomodoro(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, state: PomodoroState) {
        val rem = state.liveRemainingSeconds()
        val timeStr = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)
        val label = if (state.isBreak) "BREAK" else "FOCUS"
        if (isCompactRow(inner, dp)) {
            val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (inner.height() * 0.56f * config.textScale).coerceAtMost(inner.height() * 0.68f) }
            val tfm = timeP.fontMetrics
            canvas.drawText(timeStr, inner.left, inner.centerY() - (tfm.ascent + tfm.descent) * 0.5f, timeP)
            val status = when { rem <= 0 -> "Done"; state.isRunning -> "Running"; else -> "Tap to start" }
            val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = (min(inner.height() * 0.26f, 12f * dp) * config.textScale).coerceAtLeast(9f * dp) }
            val mfm = metaP.fontMetrics
            canvas.drawText("$label · $status", inner.right, inner.centerY() - (mfm.ascent + mfm.descent) * 0.5f, metaP)
            return
        }
        val status = when {
            rem <= 0 -> "Done · Tap to switch"
            state.isRunning -> "Running · Tap to pause"
            else -> "Paused · Tap to start"
        }
        canvas.drawText(label, inner.left, inner.top + 12f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 11f * dp * config.textScale })
        canvas.drawText(timeStr, inner.left, inner.centerY() + 14f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = min(inner.height() * 0.44f, 36f * dp) * config.textScale })
        canvas.drawText(status, inner.left, inner.bottom - 3f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = 10.5f * dp * config.textScale })
    }

    private fun drawChecklist(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val items = config.checklistItems.ifEmpty { listOf("Plan priorities", "Deep work", "Walk") }.take(4)
        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 10.5f * dp * config.textScale }
        canvas.drawText("TODAY'S TASKS  ·  TAP TO CHECK", inner.left, inner.top + headP.textSize, headP)
        val top = inner.top + headP.textSize * 2.1f
        val rowH = (inner.bottom - top) / items.size
        items.forEachIndexed { idx, label ->
            val done = (config.checklistDoneMask and (1 shl idx)) != 0
            val cy = top + idx * rowH + rowH * 0.5f
            val r = 6f * dp
            val box = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = if (done) Paint.Style.FILL else Paint.Style.STROKE
                strokeWidth = 1.6f * dp
                color = if (done) config.accentColor else CanvasSurfaceRenderer.withAlpha(config.textColor, 140)
            }
            canvas.drawCircle(inner.left + r, cy, r, box)
            val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (done) config.secondaryTextColor else config.textColor
                typeface = FontManager.get(context, config.fontId, bold = !done)
                textSize = (min(rowH * 0.48f, 13f * dp) * config.textScale).coerceAtLeast(10f * dp)
                isStrikeThruText = done
            }
            val fm = txtP.fontMetrics
            canvas.drawText(ellipsize(label, txtP, inner.width() - r * 3.2f), inner.left + r * 3f, cy - (fm.ascent + fm.descent) * 0.5f, txtP)
        }
    }

    private fun drawCountdown(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val targetMillis = if (config.countdownEpochMillis > 0L) config.countdownEpochMillis
        else Calendar.getInstance().apply { set(get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
        val daysLeft = ((targetMillis - System.currentTimeMillis()) / 86_400_000L).toInt()
        val display = if (daysLeft >= 0) daysLeft.toString() else "Done"
        val unit = when { daysLeft == 1 -> "day left"; daysLeft > 1 -> "days left"; daysLeft == 0 -> "today!"; else -> "completed" }
        if (isCompactRow(inner, dp)) {
            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.36f, 15f * dp) * config.textScale).coerceAtLeast(10f * dp) }
            val rightP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = (min(inner.height() * 0.42f, 17f * dp) * config.textScale).coerceAtLeast(11f * dp) }
            val y = inner.centerY() - 2f * dp
            val labelText = "$display $unit"
            canvas.drawText(labelText, inner.right, y, rightP)
            canvas.drawText(ellipsize(config.countdownTitle, titleP, (inner.width() - rightP.measureText(labelText) - 12f * dp).coerceAtLeast(40f)), inner.left, y, titleP)
            val barY = inner.centerY() + 8f * dp
            canvas.drawRoundRect(inner.left, barY, inner.right, barY + 4f * dp, 2f * dp, 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) })
            val frac = (1f - (daysLeft.coerceIn(0, 365) / 365f)).coerceIn(0.06f, 1f)
            canvas.drawRoundRect(inner.left, barY, inner.left + inner.width() * frac, barY + 4f * dp, 2f * dp, 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
            return
        }
        canvas.drawText(ellipsize(config.countdownTitle.uppercase(Locale.getDefault()), Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11.5f * dp }, inner.width()), inner.left, inner.top + 12f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 11.5f * dp * config.textScale })
        canvas.drawText(display, inner.left, inner.centerY() + 14f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = min(inner.height() * 0.44f, 40f * dp) * config.textScale })
        canvas.drawText(unit, inner.left, inner.bottom - 12f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 12f * dp * config.textScale })
        val ty = inner.bottom - 3f * dp
        canvas.drawRoundRect(inner.left, ty - 2f * dp, inner.right, ty + 2f * dp, 2f * dp, 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) })
        val frac = (1f - (daysLeft.coerceIn(0, 365) / 365f)).coerceIn(0.06f, 1f)
        canvas.drawRoundRect(inner.left, ty - 2f * dp, inner.left + inner.width() * frac, ty + 2f * dp, 2f * dp, 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
    }

    private fun drawYearProgress(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val cal = Calendar.getInstance()
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_YEAR)
        val yearPct = (dayOfYear * 100f / totalDays).toInt()
        val monthPct = (cal.get(Calendar.DAY_OF_MONTH) * 100f / cal.getActualMaximum(Calendar.DAY_OF_MONTH)).toInt()
        val dayPct = ((cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)) * 100f / 1440f).toInt()

        if (isCompactRow(inner, dp)) {
            val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.34f, 13.5f * dp) * config.textScale).coerceAtLeast(10f * dp) }
            val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = lblP.textSize }
            val topY = inner.centerY() - 2f * dp
            canvas.drawText("${cal.get(Calendar.YEAR)} Progress", inner.left, topY, lblP)
            canvas.drawText("$yearPct%", inner.right, topY, pctP)
            val barY = inner.centerY() + 7f * dp
            canvas.drawRoundRect(inner.left, barY, inner.right, barY + 5f * dp, 2.5f * dp, 2.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 36) })
            canvas.drawRoundRect(inner.left, barY, inner.left + inner.width() * (yearPct / 100f), barY + 5f * dp, 2.5f * dp, 2.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
            return
        }

        if (config.styleVariant == "trio") {
            val rows = listOf("Year" to yearPct, "Month" to monthPct, "Day" to dayPct)
            val rowH = inner.height() / rows.size
            val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 11f * dp * config.textScale }
            val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = 11f * dp * config.textScale }
            rows.forEachIndexed { idx, (name, pct) ->
                val y = inner.top + idx * rowH + 12f * dp
                canvas.drawText(name, inner.left, y, lblP)
                canvas.drawText("$pct%", inner.right, y, pctP)
                val barY = y + 6f * dp
                canvas.drawRoundRect(inner.left, barY, inner.right, barY + 5f * dp, 2.5f * dp, 2.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 36) })
                canvas.drawRoundRect(inner.left, barY, inner.left + inner.width() * (pct / 100f), barY + 5f * dp, 2.5f * dp, 2.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
            }
        } else {
            val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 12f * dp * config.textScale }
            val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = 12f * dp * config.textScale }
            canvas.drawText("${cal.get(Calendar.YEAR)} Progress", inner.left, inner.top + headP.textSize, headP)
            canvas.drawText("$yearPct%", inner.right, inner.top + headP.textSize, pctP)
            val cols = 26; val rows = 14
            val gridTop = inner.top + headP.textSize + 8f * dp
            val cellW = inner.width() / cols; val cellH = (inner.bottom - gridTop) / rows
            val dotR = min(cellW, cellH) * 0.30f
            val activeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
            val emptyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 38) }
            for (d in 0 until totalDays) {
                val r = d / cols; val c = d % cols
                if (r >= rows) break
                canvas.drawCircle(inner.left + c * cellW + cellW * 0.5f, gridTop + r * cellH + cellH * 0.5f, dotR, if (d < dayOfYear) activeP else emptyP)
            }
        }
    }

    private fun drawHydration(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, state: HydrationState) {
        val today = LocalDate.now().toEpochDay()
        val cups = if (state.epochDay == today) state.cupsToday else 0
        val goal = config.hydrationGoal.coerceAtLeast(1)
        val frac = (cups.toFloat() / goal).coerceIn(0f, 1f)
        if (isCompactRow(inner, dp)) {
            val r = min(inner.height() * 0.40f, 16f * dp)
            val cx = inner.left + r + 2f * dp; val cy = inner.centerY()
            val oval = RectF(cx - r, cy - r, cx + r, cy + r)
            canvas.drawOval(oval, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.5f * dp; color = CanvasSurfaceRenderer.withAlpha(config.textColor, 36) })
            canvas.drawArc(oval, -90f, frac * 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.5f * dp; strokeCap = Paint.Cap.ROUND; color = config.accentColor })
            val tx = cx + r + 12f * dp
            canvas.drawText("$cups / $goal glasses", tx, cy - 1f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.34f, 14f * dp) * config.textScale).coerceAtLeast(10f * dp) })
            canvas.drawText("Tap +1 glass", tx, cy + 12f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; textSize = (min(inner.height() * 0.24f, 10.5f * dp) * config.textScale).coerceAtLeast(8.5f * dp) })
            return
        }
        val r = min(inner.width(), inner.height()) * 0.34f
        val cx = inner.centerX(); val cy = inner.centerY() - 8f * dp
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawOval(oval, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f * dp; color = CanvasSurfaceRenderer.withAlpha(config.textColor, 36) })
        canvas.drawArc(oval, -90f, frac * 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f * dp; strokeCap = Paint.Cap.ROUND; color = config.accentColor })
        val cntP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.CENTER; textSize = r * 0.62f * config.textScale }
        val fm = cntP.fontMetrics
        canvas.drawText("$cups/$goal", cx, cy - (fm.ascent + fm.descent) * 0.5f, cntP)
        canvas.drawText("Tap +1 glass", cx, inner.bottom - 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; textAlign = Paint.Align.CENTER; textSize = 10f * dp * config.textScale })
    }

    private fun drawPhotoFrame(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, isPreview: Boolean) {
        val isPolaroid = config.styleVariant == "polaroid"
        val bottomPad = if (isPolaroid) 24f * dp else 0f
        val imgRect = RectF(inner.left, inner.top, inner.right, inner.bottom - bottomPad)
        val clip = Path().apply { addRoundRect(imgRect, 12f * dp, 12f * dp, Path.Direction.CW) }
        val loaded: Bitmap? = if (config.photoUriString.isNotBlank()) {
            decodeSampledBitmap(context, Uri.parse(config.photoUriString), imgRect.width().toInt().coerceAtLeast(120), imgRect.height().toInt().coerceAtLeast(120))
        } else null
        canvas.save()
        canvas.clipPath(clip)
        try {
            if (loaded != null) {
                canvas.drawBitmap(loaded, null, imgRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            } else {
                canvas.drawRect(imgRect, Paint().apply { color = CanvasSurfaceRenderer.withAlpha(config.accentColor, 48) })
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; textAlign = Paint.Align.CENTER; textSize = 12f * dp; typeface = FontManager.get(context, config.fontId, bold = true) }
                canvas.drawText(if (isPreview) "Tap to pick photo" else "Open Loom to set photo", imgRect.centerX(), imgRect.centerY(), p)
            }
        } finally {
            loaded?.recycle()
        }
        canvas.restore()
        if (isPolaroid) {
            canvas.drawText(ellipsize(config.photoCaption, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f * dp }, inner.width()), inner.centerX(), inner.bottom - 4f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; textAlign = Paint.Align.CENTER; textSize = 11f * dp * config.textScale; typeface = FontManager.get(context, FontManager.EDITORIAL_SERIF, bold = false) })
        }
    }

    private fun drawMoonPhase(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig) {
        val info = MoonPhaseHelper.calculate()
        val r = min(inner.height() * 0.36f, inner.width() * 0.24f)
        val cx = inner.left + r + 4f * dp; val cy = inner.centerY()
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.textColor, 34) })
        val litRect = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(litRect, if (info.phaseFraction <= 0.5) -90f else 90f, 180f, true, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
        val tx = cx + r + 14f * dp
        if (isCompactRow(inner, dp)) {
            canvas.drawText(info.phaseName, tx, cy - 1f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.34f, 13.5f * dp) * config.textScale).coerceAtLeast(10f * dp) })
            canvas.drawText("${info.illuminationPercent}% illuminated", tx, cy + 12f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; textSize = (min(inner.height() * 0.24f, 10.5f * dp) * config.textScale).coerceAtLeast(8.5f * dp) })
            return
        }
        canvas.drawText("MOON PHASE", tx, inner.centerY() - 16f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 9.5f * dp })
        canvas.drawText(info.phaseName, tx, inner.centerY() + 2f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = 13.5f * dp * config.textScale })
        canvas.drawText("${info.illuminationPercent}% illuminated", tx, inner.centerY() + 18f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; textSize = 10.5f * dp * config.textScale })
    }

    private fun drawMedia(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, snapshot: MediaListenerService.MediaSnapshot, isPreview: Boolean) {
        val artSize = min(inner.height() * 0.88f, inner.width() * 0.30f)
        val artRect = RectF(inner.left, inner.centerY() - artSize * 0.5f, inner.left + artSize, inner.centerY() + artSize * 0.5f)
        canvas.drawRoundRect(artRect, 12f * dp, 12f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CanvasSurfaceRenderer.withAlpha(config.accentColor, 48) })
        if (snapshot.albumArt != null) {
            canvas.drawBitmap(snapshot.albumArt, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val nP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; textAlign = Paint.Align.CENTER; textSize = artSize * 0.48f }
            val fm = nP.fontMetrics
            canvas.drawText("♪", artRect.centerX(), artRect.centerY() - (fm.ascent + fm.descent) * 0.5f, nP)
        }
        val textX = artRect.right + 12f * dp
        val maxW = (inner.right - textX).coerceAtLeast(40f)
        val title = if (isPreview && snapshot.packageName == null) "Midnight Echo" else snapshot.title
        val artist = if (isPreview && snapshot.packageName == null) "Loom Radio" else snapshot.artist
        canvas.drawText(ellipsize(title, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f * dp }, maxW), textX, inner.top + 22f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = min(inner.height() * 0.19f, 15.5f * dp) * config.textScale })
        canvas.drawText(ellipsize(artist, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f * dp }, maxW), textX, inner.top + 40f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = min(inner.height() * 0.14f, 12.5f * dp) * config.textScale })
        if (isPreview) {
            val cP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; textAlign = Paint.Align.CENTER; textSize = 15f * dp }
            val cy = inner.bottom - 14f * dp; val span = min(maxW, 120f * dp); val start = textX + 16f * dp
            canvas.drawText("⏮", start, cy, cP)
            canvas.drawText("⏸", start + span * 0.42f, cy, Paint(cP).apply { color = config.accentColor })
            canvas.drawText("⏭", start + span * 0.84f, cy, cP)
        }
    }

    private fun drawWeather(context: Context, canvas: Canvas, inner: RectF, dp: Float, config: WidgetConfig, snapshot: WeatherSnapshot?) {
        val tempStr = if (snapshot != null) WeatherRepository.formatTemp(snapshot.tempC, config.weatherUseCelsius) else "24°"
        val city = snapshot?.cityName ?: "Set city in Loom"
        val cond = snapshot?.let { WeatherRepository.conditionLabel(it.weatherCode) } ?: "Clear"
        val hiLo = if (snapshot != null) "H:${WeatherRepository.formatTemp(snapshot.highC, config.weatherUseCelsius)}  L:${WeatherRepository.formatTemp(snapshot.lowC, config.weatherUseCelsius)}" else "H:27°  L:19°"
        if (isCompactRow(inner, dp)) {
            val tempP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (inner.height() * 0.58f * config.textScale).coerceAtMost(inner.height() * 0.70f) }
            val tfm = tempP.fontMetrics
            canvas.drawText(tempStr, inner.left, inner.centerY() - (tfm.ascent + tfm.descent) * 0.5f, tempP)
            val rightX = inner.right
            val condP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textAlign = Paint.Align.RIGHT; textSize = (min(inner.height() * 0.30f, 12.5f * dp) * config.textScale).coerceAtLeast(9.5f * dp) }
            val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; textAlign = Paint.Align.RIGHT; textSize = (min(inner.height() * 0.24f, 10.5f * dp) * config.textScale).coerceAtLeast(8.5f * dp) }
            canvas.drawText("$cond · $hiLo", rightX, inner.centerY() - 2f * dp, condP)
            canvas.drawText(ellipsize(city, metaP, inner.width() * 0.58f), rightX, inner.centerY() + metaP.textSize * 1.25f, metaP)
            return
        }
        val tempP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.textColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (min(inner.height() * 0.44f, 40f * dp) * config.textScale).coerceAtLeast(18f * dp) }
        val condP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor; typeface = FontManager.get(context, config.fontId, bold = true); textSize = (12.5f * dp * config.textScale).coerceAtLeast(9f * dp) }
        val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.secondaryTextColor; typeface = FontManager.get(context, config.fontId, bold = false); textSize = (11f * dp * config.textScale).coerceAtLeast(8.5f * dp) }
        canvas.drawText(tempStr, inner.left, inner.top + tempP.textSize * 0.9f, tempP)
        canvas.drawText(cond, inner.left, inner.top + tempP.textSize * 0.9f + condP.textSize * 1.45f, condP)
        canvas.drawText(ellipsize(city, metaP, inner.width() * 0.56f), inner.left, inner.bottom - metaP.textSize * 1.4f, metaP)
        canvas.drawText(hiLo, inner.left, inner.bottom - 1f * dp, metaP)
        if (config.weatherShowSunArc && inner.width() > 140f * dp) {
            val arcW = min(inner.width() * 0.36f, 110f * dp); val arcH = min(inner.height() * 0.52f, arcW * 0.55f)
            val arcRect = RectF(inner.right - arcW, inner.centerY() - arcH * 0.3f, inner.right, inner.centerY() + arcH * 1.6f)
            canvas.drawArc(arcRect, 180f, 180f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f * dp; color = CanvasSurfaceRenderer.withAlpha(config.textColor, 45) })
            val prog = computeSunProgress(snapshot)
            canvas.drawArc(arcRect, 180f, 180f * prog, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.4f * dp; color = config.accentColor })
            val angle = Math.toRadians(180.0 + 180.0 * prog)
            canvas.drawCircle(arcRect.centerX() + (cos(angle) * arcRect.width() * 0.5f).toFloat(), arcRect.centerY() + (sin(angle) * arcRect.height() * 0.5f).toFloat(), 4.5f * dp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor })
        }
    }

    private fun computeSunProgress(snapshot: WeatherSnapshot?): Float {
        if (snapshot == null || snapshot.sunriseEpochMillis <= 0L || snapshot.sunsetEpochMillis <= snapshot.sunriseEpochMillis) return 0.62f
        return ((System.currentTimeMillis() - snapshot.sunriseEpochMillis).toFloat() / (snapshot.sunsetEpochMillis - snapshot.sunriseEpochMillis).toFloat()).coerceIn(0f, 1f)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) end--
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outHeight / (sample * 2) >= reqH && bounds.outWidth / (sample * 2) >= reqW) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()
}
