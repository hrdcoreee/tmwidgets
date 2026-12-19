package com.tmwidgets.app.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tmwidgets.app.data.GithubRepository
import com.tmwidgets.app.data.PingRepository
import com.tmwidgets.app.data.PomodoroEngine
import com.tmwidgets.app.data.WeatherRepository
import com.tmwidgets.app.data.WidgetConfigStore
import com.tmwidgets.app.model.WidgetType
import java.util.concurrent.TimeUnit

class SystemMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = WidgetConfigStore(applicationContext)
        val active = WidgetRendererHelper.getAllActiveWidgetPairs(applicationContext)

        // Refresh network-backed caches first
        val weatherRepo = WeatherRepository(applicationContext)
        val pingRepo = PingRepository(applicationContext)
        val githubRepo = GithubRepository(applicationContext)

        for ((id, type) in active) {
            val config = store.getWidgetConfig(id, type)
            when (type) {
                WidgetType.WEATHER -> weatherRepo.fetchAndCache(config.weatherCity, config.weatherUseFahrenheit)
                WidgetType.PING -> pingRepo.pingAndCache(config.pingHosts)
                WidgetType.GITHUB -> githubRepo.fetchAndCache(config.githubUsername)
                else -> Unit
            }
        }

        // Redraw all active widgets
        for ((id, type) in active) {
            WidgetRendererHelper.updateWidget(applicationContext, id, type)
        }

        if (WidgetRendererHelper.getClockWidgetIds(applicationContext).isNotEmpty()) {
            ClockTickerScheduler.scheduleNextMinute(applicationContext)
        }

        val pomoIds = WidgetRendererHelper.getWidgetIds(applicationContext, WidgetType.POMODORO)
        if (pomoIds.isNotEmpty() && PomodoroEngine(applicationContext).hasActiveRunningTimer(pomoIds)) {
            ClockTickerScheduler.schedulePomodoroTick(applicationContext)
        }

        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "tmwidgets_periodic_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SystemMonitorWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
