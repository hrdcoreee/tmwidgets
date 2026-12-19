package com.tmwidgets.app.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import com.tmwidgets.app.data.FortuneRepository
import com.tmwidgets.app.data.GithubRepository
import com.tmwidgets.app.data.PingRepository
import com.tmwidgets.app.data.PomodoroEngine
import com.tmwidgets.app.data.TodoStore
import com.tmwidgets.app.data.WeatherRepository
import com.tmwidgets.app.data.WidgetConfigStore
import com.tmwidgets.app.media.MediaControlHelper
import com.tmwidgets.app.model.WidgetType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class WidgetSystemReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )

        when (action) {
            ACTION_CLOCK_TICK -> {
                val clockIds = WidgetRendererHelper.getClockWidgetIds(context)
                if (clockIds.isNotEmpty()) {
                    WidgetRendererHelper.updateAllClockWidgets(context)
                    ClockTickerScheduler.scheduleNextMinute(context)
                } else {
                    ClockTickerScheduler.cancel(context)
                }
            }
            ACTION_REFRESH_WIDGET -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val type = WidgetRendererHelper.typeForWidgetId(context, widgetId)
                    if (type == WidgetType.WEATHER || type == WidgetType.PING || type == WidgetType.GITHUB) {
                        val pendingResult = goAsync()
                        val appCtx = context.applicationContext
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val config = WidgetConfigStore(appCtx).getWidgetConfig(widgetId, type)
                                when (type) {
                                    WidgetType.WEATHER -> WeatherRepository(appCtx).fetchAndCache(config.weatherCity, config.weatherUseFahrenheit)
                                    WidgetType.PING -> PingRepository(appCtx).pingAndCache(config.pingHosts)
                                    WidgetType.GITHUB -> GithubRepository(appCtx).fetchAndCache(config.githubUsername)
                                    else -> Unit
                                }
                                WidgetRendererHelper.updateWidget(appCtx, widgetId, type)
                            } finally {
                                pendingResult.finish()
                            }
                        }
                    } else {
                        WidgetRendererHelper.updateWidgetById(context, widgetId)
                    }
                } else {
                    WidgetRendererHelper.updateAllWidgets(context)
                }
            }
            ACTION_TODO_TOGGLE_NEXT -> {
                TodoStore(context).toggleFirstPending()
                WidgetRendererHelper.updateAllTodoWidgets(context)
            }
            ACTION_POMODORO_TOGGLE -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val config = WidgetConfigStore(context).getWidgetConfig(widgetId, WidgetType.POMODORO)
                    PomodoroEngine(context).toggleStartPause(widgetId, config)
                    WidgetRendererHelper.updateWidget(context, widgetId, WidgetType.POMODORO)
                    reschedulePomodoroIfNeeded(context)
                }
            }
            ACTION_POMODORO_RESET -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val config = WidgetConfigStore(context).getWidgetConfig(widgetId, WidgetType.POMODORO)
                    PomodoroEngine(context).reset(widgetId, config)
                    WidgetRendererHelper.updateWidget(context, widgetId, WidgetType.POMODORO)
                    reschedulePomodoroIfNeeded(context)
                }
            }
            ACTION_POMODORO_SWITCH -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val config = WidgetConfigStore(context).getWidgetConfig(widgetId, WidgetType.POMODORO)
                    PomodoroEngine(context).switchPhase(widgetId, config)
                    WidgetRendererHelper.updateWidget(context, widgetId, WidgetType.POMODORO)
                    reschedulePomodoroIfNeeded(context)
                }
            }
            ACTION_POMODORO_TICK -> {
                WidgetRendererHelper.updateAllWidgetsOfType(context, WidgetType.POMODORO)
                reschedulePomodoroIfNeeded(context)
            }
            ACTION_MEDIA_PREV,
            ACTION_MEDIA_PLAY_PAUSE,
            ACTION_MEDIA_NEXT -> {
                val keyCode = when (action) {
                    ACTION_MEDIA_PREV -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    ACTION_MEDIA_NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
                    else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                }
                MediaControlHelper.sendMediaKey(context, keyCode)
                val pendingResult = goAsync()
                val appCtx = context.applicationContext
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        delay(350L)
                        WidgetRendererHelper.updateAllWidgetsOfType(appCtx, WidgetType.MEDIA)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_FORTUNE_NEXT -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    FortuneRepository(context).nextQuote(widgetId)
                    WidgetRendererHelper.updateWidget(context, widgetId, WidgetType.FORTUNE)
                }
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                WidgetRendererHelper.updateAllWidgets(context)
                if (WidgetRendererHelper.getClockWidgetIds(context).isNotEmpty()) {
                    ClockTickerScheduler.scheduleNextMinute(context)
                }
                reschedulePomodoroIfNeeded(context)
                if (WidgetRendererHelper.getAllActiveWidgetPairs(context).isNotEmpty()) {
                    SystemMonitorWorker.schedule(context)
                }
            }
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED -> {
                WidgetRendererHelper.updateAllSystemMonitorWidgets(context)
            }
        }
    }

    private fun reschedulePomodoroIfNeeded(context: Context) {
        val pomoIds = WidgetRendererHelper.getWidgetIds(context, WidgetType.POMODORO)
        if (pomoIds.isNotEmpty() && PomodoroEngine(context).hasActiveRunningTimer(pomoIds)) {
            ClockTickerScheduler.schedulePomodoroTick(context)
        } else {
            ClockTickerScheduler.cancelPomodoro(context)
        }
    }

    companion object {
        const val ACTION_CLOCK_TICK = "com.tmwidgets.app.action.CLOCK_TICK"
        const val ACTION_REFRESH_WIDGET = "com.tmwidgets.app.action.REFRESH_WIDGET"
        const val ACTION_TODO_TOGGLE_NEXT = "com.tmwidgets.app.action.TODO_TOGGLE_NEXT"
        const val ACTION_POMODORO_TOGGLE = "com.tmwidgets.app.action.POMODORO_TOGGLE"
        const val ACTION_POMODORO_RESET = "com.tmwidgets.app.action.POMODORO_RESET"
        const val ACTION_POMODORO_SWITCH = "com.tmwidgets.app.action.POMODORO_SWITCH"
        const val ACTION_POMODORO_TICK = "com.tmwidgets.app.action.POMODORO_TICK"
        const val ACTION_MEDIA_PREV = "com.tmwidgets.app.action.MEDIA_PREV"
        const val ACTION_MEDIA_PLAY_PAUSE = "com.tmwidgets.app.action.MEDIA_PLAY_PAUSE"
        const val ACTION_MEDIA_NEXT = "com.tmwidgets.app.action.MEDIA_NEXT"
        const val ACTION_FORTUNE_NEXT = "com.tmwidgets.app.action.FORTUNE_NEXT"
    }
}
