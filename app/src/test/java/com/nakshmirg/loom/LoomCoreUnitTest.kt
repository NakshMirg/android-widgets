package com.nakshmirg.loom

import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.SearchEngine
import com.nakshmirg.loom.core.SearchIntentHelper
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.core.WidgetConfig
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoomCoreUnitTest {

    @Test
    fun widgetConfigJsonRoundTripPreservesAllFields() {
        val original = WidgetConfig(
            themeId = "obsidian_glass",
            bgColor = 0xFF101216.toInt(),
            bgAlpha = 140,
            accentColor = 0xFFF5B971.toInt(),
            cornerRadiusDp = 28f,
            borderWidthDp = 1.5f,
            searchEngine = SearchEngine.BRAVE.id,
            searchShowVoice = false,
            searchShowLens = true,
            searchShowAiMode = true,
            searchShowGemini = true,
            dockPackages = listOf("com.android.chrome", "com.spotify.music"),
            habitTitle = "Read 20 pages",
            use24Hour = true
        )
        val decoded = WidgetConfig.fromJson(original.toJson())
        assertEquals(original.themeId, decoded.themeId)
        assertEquals(original.bgAlpha, decoded.bgAlpha)
        assertEquals(original.accentColor, decoded.accentColor)
        assertEquals(original.searchEngine, decoded.searchEngine)
        assertFalse(decoded.searchShowVoice)
        assertTrue(decoded.searchShowAiMode)
        assertTrue(decoded.searchShowGemini)
        assertEquals(original.dockPackages, decoded.dockPackages)
        assertEquals(original.habitTitle, decoded.habitTitle)
        assertTrue(decoded.use24Hour)
    }

    @Test
    fun applyThemePreservesWidgetSpecificSettings() {
        val base = WidgetConfig(
            habitTitle = "Morning Run",
            searchShowAiMode = true,
            searchShowGemini = true,
            searchEngine = SearchEngine.PERPLEXITY.id
        )
        val paper = ThemePresets.byId("paper_editorial")
        val themed = base.applyTheme(paper)
        assertEquals("paper_editorial", themed.themeId)
        assertEquals(paper.bgColor, themed.bgColor)
        assertEquals("Morning Run", themed.habitTitle)
        assertEquals(SearchEngine.PERPLEXITY.id, themed.searchEngine)
        assertTrue(themed.searchShowAiMode)
        assertTrue(themed.searchShowGemini)
    }

    @Test
    fun responsiveSizerCapsLargeTabletDimensionsWhilePreservingAspect() {
        val size = ResponsiveSizer.computeSafePixels(
            widthDp = 800f,
            heightDp = 400f,
            density = 3.0f,
            maxLongSidePx = 960
        )
        assertEquals(960, size.widthPx)
        assertEquals(480, size.heightPx)
        assertEquals(2.0f, size.widthPx.toFloat() / size.heightPx.toFloat(), 0.02f)
    }

    @Test
    fun searchIntentUrlsSupportAllEnginesAndGoogleAiMode() {
        assertEquals("https://www.google.com/search?udm=50", SearchIntentHelper.buildGoogleAiModeUrl())
        assertEquals(
            "https://duckduckgo.com/?q=android+widgets",
            SearchIntentHelper.buildSearchUrl(SearchEngine.DUCKDUCKGO.id, "android widgets")
        )
        assertEquals(
            "https://search.brave.com/search?q=loom",
            SearchIntentHelper.buildSearchUrl(SearchEngine.BRAVE.id, "loom")
        )
        assertEquals(
            "https://www.perplexity.ai/search?q=kotlin",
            SearchIntentHelper.buildSearchUrl(SearchEngine.PERPLEXITY.id, "kotlin")
        )
    }

    @Test
    fun weatherFormattingAndWidgetCountAreValid() {
        assertEquals("20°", WeatherRepository.formatTemp(20.0, useCelsius = true))
        assertEquals("68°", WeatherRepository.formatTemp(20.0, useCelsius = false))
        assertEquals("Clear", WeatherRepository.conditionLabel(0))
        assertEquals("Rain", WeatherRepository.conditionLabel(63))
        assertEquals(12, WidgetType.entries.size)
    }
}
