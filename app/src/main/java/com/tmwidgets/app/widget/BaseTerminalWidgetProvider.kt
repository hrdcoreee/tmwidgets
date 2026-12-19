package com.tmwidgets.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.tmwidgets.app.data.PomodoroEngine
import com.tmwidgets.app.data.WidgetConfigStore
import com.tmwidgets.app.model.WidgetType

abstract class BaseTerminalWidgetProvider(
    private val widgetType: WidgetType
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            WidgetRendererHelper.updateWidget(context, appWidgetId, widgetType)
        }
        SystemMonitorWorker.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        WidgetRendererHelper.updateWidget(context, appWidgetId, widgetType)
    }

    override fun onEnabled(context: Context) {
        SystemMonitorWorker.schedule(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = WidgetConfigStore(context)
        val pomo = if (widgetType == WidgetType.POMODORO) PomodoroEngine(context) else null
        for (id in appWidgetIds) {
            store.deleteWidgetConfig(id)
            pomo?.deleteState(id)
        }
    }

    override fun onDisabled(context: Context) {
        if (widgetType == WidgetType.POMODORO) {
            ClockTickerScheduler.cancelPomodoro(context)
        }
        if (WidgetRendererHelper.getAllActiveWidgetPairs(context).isEmpty()) {
            SystemMonitorWorker.cancel(context)
        }
    }
}

class CalendarWidgetProvider : BaseTerminalWidgetProvider(WidgetType.CALENDAR)
class WeatherWidgetProvider : BaseTerminalWidgetProvider(WidgetType.WEATHER)
class TodoWidgetProvider : BaseTerminalWidgetProvider(WidgetType.TODO)
class PomodoroWidgetProvider : BaseTerminalWidgetProvider(WidgetType.POMODORO)
class MediaWidgetProvider : BaseTerminalWidgetProvider(WidgetType.MEDIA)
class FortuneWidgetProvider : BaseTerminalWidgetProvider(WidgetType.FORTUNE)
class PingWidgetProvider : BaseTerminalWidgetProvider(WidgetType.PING)
class GithubWidgetProvider : BaseTerminalWidgetProvider(WidgetType.GITHUB)
