package com.tmwidgets.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.tmwidgets.app.data.WidgetConfigStore

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            WidgetRendererHelper.updateClockWidget(context, appWidgetId)
        }
        ClockTickerScheduler.scheduleNextMinute(context)
        SystemMonitorWorker.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        WidgetRendererHelper.updateClockWidget(context, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        ClockTickerScheduler.scheduleNextMinute(context)
        SystemMonitorWorker.schedule(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = WidgetConfigStore(context)
        for (id in appWidgetIds) {
            store.deleteWidgetConfig(id)
        }
    }

    override fun onDisabled(context: Context) {
        ClockTickerScheduler.cancel(context)
        if (WidgetRendererHelper.getSystemMonitorWidgetIds(context).isEmpty()) {
            SystemMonitorWorker.cancel(context)
        }
    }
}
