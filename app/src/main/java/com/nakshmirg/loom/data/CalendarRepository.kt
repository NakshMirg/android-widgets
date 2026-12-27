package com.nakshmirg.loom.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat

/**
 * Permission-aware reader for upcoming device calendar events.
 */
object CalendarRepository {

    data class EventItem(
        val title: String,
        val startMillis: Long,
        val endMillis: Long,
        val allDay: Boolean
    )

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun getUpcomingEvents(context: Context, maxCount: Int = 4): List<EventItem> {
        if (!hasPermission(context)) return emptyList()
        val now = System.currentTimeMillis()
        val endWindow = now + 14L * 24 * 60 * 60 * 1000 // next 14 days
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, endWindow)

        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )

        val list = mutableListOf<EventItem>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                while (cursor.moveToNext() && list.size < maxCount) {
                    val title = cursor.getString(titleIdx) ?: "Untitled event"
                    list.add(
                        EventItem(
                            title = title,
                            startMillis = cursor.getLong(beginIdx),
                            endMillis = cursor.getLong(endIdx),
                            allDay = cursor.getInt(allDayIdx) != 0
                        )
                    )
                }
            }
        }
        return list
    }
}
