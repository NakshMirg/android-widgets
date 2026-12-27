package com.nakshmirg.loom.data

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock

/**
 * Lightweight storage & uptime reader for the Storage & System Info widget.
 */
object StorageStatsRepository {
    data class StorageInfo(
        val usedGb: Float,
        val totalGb: Float,
        val usedPercent: Int,
        val ramUsedPercent: Int,
        val uptimeLabel: String
    )

    fun read(context: Context): StorageInfo {
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalBytes = stat?.totalBytes ?: (128L * 1024 * 1024 * 1024)
        val availBytes = stat?.availableBytes ?: (64L * 1024 * 1024 * 1024)
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val gb = 1024f * 1024f * 1024f
        val usedPct = if (totalBytes > 0) ((usedBytes * 100.0) / totalBytes).toInt().coerceIn(0, 100) else 0

        val ramPct = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            if (mi.totalMem > 0) (((mi.totalMem - mi.availMem) * 100.0) / mi.totalMem).toInt().coerceIn(0, 100) else 0
        }.getOrDefault(0)

        val upHours = (SystemClock.elapsedRealtime() / 3_600_000L).toInt()
        val days = upHours / 24
        val hrs = upHours % 24
        val uptime = if (days > 0) "${days}d ${hrs}h" else "${hrs}h"

        return StorageInfo(
            usedGb = usedBytes / gb,
            totalGb = totalBytes / gb,
            usedPercent = usedPct,
            ramUsedPercent = ramPct,
            uptimeLabel = uptime
        )
    }
}
