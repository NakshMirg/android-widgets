package com.nakshmirg.loom.data

import kotlin.math.cos
import kotlin.math.floor

/**
 * Pure astronomical moon phase calculator (zero network, zero deps).
 */
object MoonPhaseHelper {
    data class MoonInfo(
        val phaseFraction: Double, // 0.0 = New, 0.5 = Full, 1.0 = New
        val illuminationPercent: Int,
        val phaseName: String
    )

    private const val SYNODIC_MONTH = 29.53058867
    // Known new moon reference: 2000-01-06 18:14 UTC (epoch ms = 947182440000L)
    private const val REF_NEW_MOON_MS = 947182440000L

    fun calculate(epochMillis: Long = System.currentTimeMillis()): MoonInfo {
        val daysSince = (epochMillis - REF_NEW_MOON_MS) / 86_400_000.0
        val cycles = daysSince / SYNODIC_MONTH
        val frac = (cycles - floor(cycles)).let { if (it < 0) it + 1.0 else it }
        val illum = ((1.0 - cos(frac * 2.0 * Math.PI)) * 0.5 * 100.0).toInt().coerceIn(0, 100)
        val name = when {
            frac < 0.03 || frac >= 0.97 -> "New Moon"
            frac < 0.22 -> "Waxing Crescent"
            frac < 0.28 -> "First Quarter"
            frac < 0.47 -> "Waxing Gibbous"
            frac < 0.53 -> "Full Moon"
            frac < 0.72 -> "Waning Gibbous"
            frac < 0.78 -> "Last Quarter"
            else -> "Waning Crescent"
        }
        return MoonInfo(frac, illum, name)
    }
}
