package com.nakshmirg.loom

import com.nakshmirg.loom.core.PomodoroState
import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.SearchEngine
import com.nakshmirg.loom.core.SearchIntentHelper
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.core.WidgetConfig
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.core.WidgetVariants
import com.nakshmirg.loom.data.MoonPhaseHelper
import com.nakshmirg.loom.data.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoomCoreUnitTest {

    @Test
    fun widgetConfigJsonRoundTripPreservesAllFields() {
        val original = WidgetConfig(
            themeId = "nothing_mono",
            bgColor = 0xFF111111.toInt(),
            bgAlpha = 140,
            accentColor = 0xFFFF3B30.toInt(),
            cornerRadiusDp = 28f,
            borderWidthDp = 1.5f,
            styleVariant = "split_flip",
            searchEngine = SearchEngine.BRAVE.id,
            searchShowVoice = false,
            searchShowLens = true,
            searchShowAiMode = true,
            searchShowGemini = true,
            dockPackages = listOf("com.android.chrome", "com.spotify.music"),
            habitTitle = "Read 20 pages",
            hydrationGoal = 10,
            use24Hour = true
        )
        val decoded = WidgetConfig.fromJson(original.toJson())
        assertEquals(original.themeId, decoded.themeId)
        assertEquals("split_flip", decoded.styleVariant)
        assertEquals(original.bgAlpha, decoded.bgAlpha)
        assertEquals(original.accentColor, decoded.accentColor)
        assertEquals(original.searchEngine, decoded.searchEngine)
        assertFalse(decoded.searchShowVoice)
        assertTrue(decoded.searchShowAiMode)
        assertTrue(decoded.searchShowGemini)
        assertEquals(original.dockPackages, decoded.dockPackages)
        assertEquals(10, decoded.hydrationGoal)
        assertTrue(decoded.use24Hour)
    }

    @Test
    fun applyThemePreservesWidgetSpecificSettings() {
        val base = WidgetConfig(
            habitTitle = "Morning Run",
            styleVariant = "word",
            searchShowAiMode = true,
            searchShowGemini = true,
            searchEngine = SearchEngine.PERPLEXITY.id
        )
        val paper = ThemePresets.byId("retro_terminal")
        val themed = base.applyTheme(paper)
        assertEquals("retro_terminal", themed.themeId)
        assertEquals(paper.bgColor, themed.bgColor)
        assertEquals("Morning Run", themed.habitTitle)
        assertEquals("word", themed.styleVariant)
        assertTrue(themed.searchShowAiMode)
        assertTrue(themed.searchShowGemini)
    }

    @Test
    fun responsiveSizerCapsLargeTabletDimensionsWhilePreservingAspect() {
        val size = ResponsiveSizer.computeSafePixels(800f, 400f, 3.0f, 960)
        assertEquals(960, size.widthPx)
        assertEquals(480, size.heightPx)
        assertEquals(2.0f, size.widthPx.toFloat() / size.heightPx.toFloat(), 0.02f)
    }

    @Test
    fun searchIntentUrlsSupportAllEnginesAndGoogleAiMode() {
        assertEquals("https://www.google.com/search?udm=50", SearchIntentHelper.buildGoogleAiModeUrl())
        assertEquals("https://duckduckgo.com/?q=android+widgets", SearchIntentHelper.buildSearchUrl(SearchEngine.DUCKDUCKGO.id, "android widgets"))
        assertEquals("https://search.brave.com/search?q=loom", SearchIntentHelper.buildSearchUrl(SearchEngine.BRAVE.id, "loom"))
        assertEquals("https://www.perplexity.ai/search?q=kotlin", SearchIntentHelper.buildSearchUrl(SearchEngine.PERPLEXITY.id, "kotlin"))
    }

    @Test
    fun expandedCountsAndHelpersAreValid() {
        assertEquals(22, WidgetType.entries.size)
        assertEquals(16, ThemePresets.all.size)
        assertEquals(10, com.nakshmirg.loom.core.AppThemes.all.size)
        assertEquals("midnight_studio", com.nakshmirg.loom.core.AppThemes.byId("nonexistent").id)
        assertTrue(WidgetVariants.gallery.size >= 38)
        assertEquals("20°", WeatherRepository.formatTemp(20.0, useCelsius = true))
        assertEquals("68°", WeatherRepository.formatTemp(20.0, useCelsius = false))

        val moon = MoonPhaseHelper.calculate(947182440000L)
        assertEquals("New Moon", moon.phaseName)
        assertEquals(0, moon.illuminationPercent)

        val pomo = PomodoroState(isRunning = true, remainingSeconds = 100, updatedAtMillis = 10_000L)
        assertEquals(70, pomo.liveRemainingSeconds(40_000L))
    }
}
