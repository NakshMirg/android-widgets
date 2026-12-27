package com.nakshmirg.loom.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/**
 * Lightweight system telemetry helper for the Battery & Device Health widget.
 */
object DeviceStatsRepository {

    data class DeviceStats(
        val batteryPercent: Int,
        val isCharging: Boolean,
        val temperatureC: Float,
        val ramUsedPercent: Int
    )

    fun read(context: Context): DeviceStats {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280

        val ramPct = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            if (mi.totalMem > 0) {
                (((mi.totalMem - mi.availMem) * 100.0) / mi.totalMem).toInt().coerceIn(0, 100)
            } else 0
        }.getOrDefault(0)

        return DeviceStats(
            batteryPercent = pct.coerceIn(0, 100),
            isCharging = charging,
            temperatureC = tempTenths / 10f,
            ramUsedPercent = ramPct
        )
    }
}
