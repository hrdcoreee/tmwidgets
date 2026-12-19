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
        WidgetSpec(WidgetType.CLOCK, ClockWidgetProvider::class.java, 300, 150, 28, 42),
        WidgetSpec(WidgetType.SYSTEM_MONITOR, SystemMonitorWidgetProvider::class.java, 320, 220, 32, 46),
        WidgetSpec(WidgetType.CALENDAR, CalendarWidgetProvider::class.java, 300, 220, 32, 38),
        WidgetSpec(WidgetType.WEATHER, WeatherWidgetProvider::class.java, 320, 190, 34, 44),
        WidgetSpec(WidgetType.TODO, TodoWidgetProvider::class.java, 320, 230, 30, 44),
        WidgetSpec(WidgetType.POMODORO, PomodoroWidgetProvider::class.java, 300, 180, 28, 40),
        WidgetSpec(WidgetType.MEDIA, MediaWidgetProvider::class.java, 320, 180, 30, 44),
        WidgetSpec(WidgetType.FORTUNE, FortuneWidgetProvider::class.java, 320, 220, 32, 44),
        WidgetSpec(WidgetType.PING, PingWidgetProvider::class.java, 300, 190, 30, 42),
        WidgetSpec(WidgetType.GITHUB, GithubWidgetProvider::class.java, 320, 190, 30, 38)
    )

    private val byType = all.associateBy { it.type }
    private val byClassName = all.associateBy { it.providerClass.name }

    fun specFor(type: WidgetType): WidgetSpec = byType.getValue(type)

    fun typeForProviderClass(className: String?): WidgetType? =
        className?.let { byClassName[it]?.type }
}
