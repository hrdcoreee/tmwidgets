package com.tmwidgets.app.widget

import android.appwidget.AppWidgetProvider
import com.tmwidgets.app.model.WidgetType

data class WidgetSpec(
    val type: WidgetType,
    val providerClass: Class<out AppWidgetProvider>,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
    val minCols: Int,
    val maxCols: Int
)

object WidgetRegistry {

    val all: List<WidgetSpec> = listOf(
        WidgetSpec(WidgetType.CLOCK, ClockWidgetProvider::class.java, 280, 130, 26, 56),
        WidgetSpec(WidgetType.SYSTEM_MONITOR, SystemMonitorWidgetProvider::class.java, 300, 190, 28, 58),
        WidgetSpec(WidgetType.CALENDAR, CalendarWidgetProvider::class.java, 280, 200, 30, 48),
        WidgetSpec(WidgetType.WEATHER, WeatherWidgetProvider::class.java, 300, 170, 30, 56),
        WidgetSpec(WidgetType.TODO, TodoWidgetProvider::class.java, 300, 200, 26, 58),
        WidgetSpec(WidgetType.POMODORO, PomodoroWidgetProvider::class.java, 280, 160, 26, 52),
        WidgetSpec(WidgetType.MEDIA, MediaWidgetProvider::class.java, 300, 160, 26, 56),
        WidgetSpec(WidgetType.FORTUNE, FortuneWidgetProvider::class.java, 300, 200, 28, 56),
        WidgetSpec(WidgetType.PING, PingWidgetProvider::class.java, 280, 170, 26, 56),
        WidgetSpec(WidgetType.GITHUB, GithubWidgetProvider::class.java, 300, 170, 28, 54)
    )

    private val byType = all.associateBy { it.type }
    private val byClassName = all.associateBy { it.providerClass.name }

    fun specFor(type: WidgetType): WidgetSpec = byType.getValue(type)

    fun typeForProviderClass(className: String?): WidgetType? =
        className?.let { byClassName[it]?.type }
}
