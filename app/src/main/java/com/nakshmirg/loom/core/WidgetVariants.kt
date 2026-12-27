package com.nakshmirg.loom.core

/**
 * Curated style variant cards displayed in the Widgets gallery.
 * Each card pre-loads a distinct orientation, font, layout or toggle combination onto its widget type.
 */
data class WidgetVariant(
    val id: String,
    val type: WidgetType,
    val title: String,
    val subtitle: String,
    val transform: (WidgetConfig) -> WidgetConfig
)

object WidgetVariants {

    val gallery: List<WidgetVariant> = listOf(
        // --- CLOCKS: Digital variants ---
        WidgetVariant("dc_classic", WidgetType.DIGITAL_CLOCK, "Digital Clock · Classic", "Crisp horizontal time & date") {
            it.copy(styleVariant = "default", alignment = "left", showDate = true)
        },
        WidgetVariant("dc_stacked", WidgetType.DIGITAL_CLOCK, "Digital Clock · Stacked", "Vertical editorial hours over minutes") {
            it.copy(styleVariant = "stacked", alignment = "center", showDate = true)
        },
        WidgetVariant("dc_split", WidgetType.DIGITAL_CLOCK, "Digital Clock · Split Flip", "Retro twin tile hour/minute cards") {
            it.copy(styleVariant = "split_flip", alignment = "center", showDate = false)
        },
        WidgetVariant("dc_word", WidgetType.DIGITAL_CLOCK, "Digital Clock · Word Clock", "Human-friendly text time display") {
            it.copy(styleVariant = "word", alignment = "left", fontId = FontManager.EDITORIAL_SERIF, showDate = true)
        },
        WidgetVariant("dc_terminal", WidgetType.DIGITAL_CLOCK, "Digital Clock · Terminal", "Crisp monospace status clock") {
            it.copy(styleVariant = "terminal", alignment = "left", fontId = FontManager.CLEAN_MONO, use24Hour = true, showSeconds = true)
        },
        WidgetVariant("dc_pill", WidgetType.DIGITAL_CLOCK, "Digital Clock · Minimal Pill", "Centered ultra-clean capsule clock") {
            it.copy(styleVariant = "default", alignment = "center", cornerRadiusDp = 42f, showDate = false)
        },

        // --- CLOCKS: Analog variants ---
        WidgetVariant("ac_ticks", WidgetType.ANALOG_CLOCK, "Analog Clock · Classic Ticks", "Balanced tick marks & center dot") {
            it.copy(analogDialStyle = "ticks", showSeconds = true)
        },
        WidgetVariant("ac_dots", WidgetType.ANALOG_CLOCK, "Analog Clock · Bauhaus Dots", "Geometric dot dial with accent quarters") {
            it.copy(analogDialStyle = "dots", showSeconds = true)
        },
        WidgetVariant("ac_minimal", WidgetType.ANALOG_CLOCK, "Analog Clock · Minimal Quarters", "Only 12/3/6/9 markers for pure calm") {
            it.copy(analogDialStyle = "minimal", showSeconds = false)
        },
        WidgetVariant("ac_chrono", WidgetType.ANALOG_CLOCK, "Analog Clock · Chrono Ring", "Outer progress ring around precision dial") {
            it.copy(analogDialStyle = "chrono", showSeconds = true)
        },

        // --- CLOCKS: World Clock ---
        WidgetVariant("wc_default", WidgetType.WORLD_CLOCK, "World Clock · Trio", "3 global time zones with day/night dot") {
            it.copy(styleVariant = "default")
        },

        // --- CALENDAR ---
        WidgetVariant("cm_grid", WidgetType.CALENDAR_MONTH, "Calendar Month · Grid", "Full month with today highlight pill") {
            it.copy(styleVariant = "default", weekStartsMonday = true)
        },
        WidgetVariant("cm_sun", WidgetType.CALENDAR_MONTH, "Calendar Month · Sunday Start", "Compact accent header, Sun–Sat layout") {
            it.copy(styleVariant = "accent_header", weekStartsMonday = false)
        },
        WidgetVariant("ca_agenda", WidgetType.CALENDAR_AGENDA, "Calendar Agenda", "Upcoming events with calendar fallback") {
            it.copy(styleVariant = "default")
        },

        // --- SEARCH & AI ---
        WidgetVariant("sb_full", WidgetType.SEARCH_BAR, "Smart Search · Full AI Bar", "Voice, Lens, Google AI Mode & Gemini") {
            it.copy(searchEngine = SearchEngine.GOOGLE.id, searchShowVoice = true, searchShowLens = true, searchShowAiMode = true, searchShowGemini = true)
        },
        WidgetVariant("sb_ai_duo", WidgetType.SEARCH_BAR, "Smart Search · AI Duo", "Clean bar with Google AI Mode & Gemini") {
            it.copy(searchEngine = SearchEngine.GOOGLE.id, searchShowVoice = false, searchShowLens = false, searchShowAiMode = true, searchShowGemini = true)
        },
        WidgetVariant("sb_minimal", WidgetType.SEARCH_BAR, "Smart Search · Pure Minimal", "Distraction-free single search pill") {
            it.copy(searchShowVoice = false, searchShowLens = false, searchShowAiMode = false, searchShowGemini = false, cornerRadiusDp = 36f)
        },
        WidgetVariant("sb_perplexity", WidgetType.SEARCH_BAR, "Smart Search · Perplexity", "Answer-first bar with Voice & Gemini") {
            it.copy(searchEngine = SearchEngine.PERPLEXITY.id, searchPlaceholder = "Ask Perplexity…", searchShowLens = false, searchShowAiMode = false, searchShowVoice = true, searchShowGemini = true)
        },
        WidgetVariant("ai_hub_card", WidgetType.AI_HUB, "AI Prompt Hub", "1-tap Gemini, Google AI Mode, Perplexity & Voice") {
            it.copy(styleVariant = "default")
        },

        // --- SYSTEM ---
        WidgetVariant("bat_full", WidgetType.BATTERY, "Battery Ring · Full Stats", "Ring, charging state, temp & RAM %") {
            it.copy(showRamInBattery = true)
        },
        WidgetVariant("bat_minimal", WidgetType.BATTERY, "Battery Ring · Minimal", "Clean single circular charge gauge") {
            it.copy(showRamInBattery = false)
        },
        WidgetVariant("storage_card", WidgetType.STORAGE_INFO, "Storage & System Info", "Used/free storage bar, RAM & uptime") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("dock_card", WidgetType.QUICK_DOCK, "Quick App Dock", "2–6 app shortcuts across phone & tablet") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("contact_card", WidgetType.QUICK_CONTACT, "Quick Action Card", "One-tap call or message shortcut") {
            it.copy(styleVariant = "default")
        },

        // --- PRODUCTIVITY ---
        WidgetVariant("habit_card", WidgetType.HABIT, "Habit & Streak", "One-tap daily check-in + 7-day dots") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("pomo_card", WidgetType.POMODORO, "Focus / Pomodoro Timer", "Tap to start/pause 25m focus session") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("check_card", WidgetType.CHECKLIST, "Mini Checklist", "Tap to check off daily top tasks") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("count_card", WidgetType.COUNTDOWN, "Event Countdown", "Track days left with progress bar") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("yp_dots", WidgetType.YEAR_PROGRESS, "Year Progress · 365 Dots", "Minimal dot matrix of the year elapsed") {
            it.copy(styleVariant = "dots")
        },
        WidgetVariant("yp_trio", WidgetType.YEAR_PROGRESS, "Progress · Year / Month / Day", "Sleek triple progress bars") {
            it.copy(styleVariant = "trio")
        },

        // --- LIFESTYLE ---
        WidgetVariant("nq_quote", WidgetType.NOTE_QUOTE, "Daily Quote Card", "Curated minimalist rotating wisdom") {
            it.copy(noteMode = "quote")
        },
        WidgetVariant("nq_note", WidgetType.NOTE_QUOTE, "Pinned Personal Note", "Keep a focus note visible all day") {
            it.copy(noteMode = "note")
        },
        WidgetVariant("hyd_card", WidgetType.HYDRATION, "Hydration Tracker", "Tap to log daily glasses of water") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("photo_glass", WidgetType.PHOTO_FRAME, "Photo Frame · Rounded Glass", "Subtle border around your photo") {
            it.copy(styleVariant = "glass")
        },
        WidgetVariant("photo_polaroid", WidgetType.PHOTO_FRAME, "Photo Frame · Polaroid", "Classic instant-film border with caption") {
            it.copy(styleVariant = "polaroid")
        },
        WidgetVariant("moon_card", WidgetType.MOON_PHASE, "Moon & Golden Hour", "Astronomical phase disc & illumination %") {
            it.copy(styleVariant = "default")
        },

        // --- MEDIA & WEATHER ---
        WidgetVariant("media_card", WidgetType.MEDIA, "Media Control", "Now playing & Play/Pause/Skip controls") {
            it.copy(styleVariant = "default")
        },
        WidgetVariant("weather_card", WidgetType.WEATHER, "Weather & Sun Arc", "Open-Meteo forecast & sunrise/sunset arc") {
            it.copy(styleVariant = "default")
        }
    )

    fun variantsFor(type: WidgetType): List<WidgetVariant> =
        gallery.filter { it.type == type }
}
