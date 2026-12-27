package com.nakshmirg.loom.data

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.widgets.WidgetUpdater
import java.util.concurrent.Executors

/**
 * Battery-friendly JobScheduler task for periodic Open-Meteo weather refreshes.
 */
class WeatherJobService : JobService() {

    private val executor = Executors.newSingleThreadExecutor()

    override fun onStartJob(params: JobParameters?): Boolean {
        executor.execute {
            val updated = WeatherRepository.refreshIfNeeded(applicationContext, force = true)
            if (updated != null) {
                WidgetUpdater.refreshType(applicationContext, WidgetType.WEATHER)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val JOB_ID = 4101

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val minutes = ConfigStore.getWeatherRefreshMinutes(context).coerceAtLeast(15)
            val component = ComponentName(context, WeatherJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(minutes * 60_000L)
                .setPersisted(false)
                .build()
            scheduler.schedule(info)
        }
    }
}
