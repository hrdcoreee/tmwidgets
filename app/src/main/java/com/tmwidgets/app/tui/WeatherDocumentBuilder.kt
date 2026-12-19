package com.tmwidgets.app.tui

import com.tmwidgets.app.model.WeatherCondition
import com.tmwidgets.app.model.WeatherSnapshot
import com.tmwidgets.app.model.WidgetConfig

object WeatherDocumentBuilder {

    // Every icon is exactly 5 rows × 13 chars
    fun asciiIcon(condition: WeatherCondition): List<String> = when (condition) {
        WeatherCondition.CLEAR -> listOf(
            "    \\   /    ",
            "     .-.     ",
            "  ― (   ) ―  ",
            "     `-'     ",
            "    /   \\    "
        )
        WeatherCondition.PARTLY_CLOUDY -> listOf(
            "   \\  /      ",
            " _ /\"\".-.    ",
            "   \\_(   ).  ",
            "   /(___(__) ",
            "             "
        )
        WeatherCondition.CLOUDY -> listOf(
            "             ",
            "     .--.    ",
            "  .-(    ).  ",
            " (___.__)__) ",
            "             "
        )
        WeatherCondition.FOG -> listOf(
            "             ",
            " _ - _ - _ - ",
            "  _ - _ - _  ",
            " _ - _ - _ - ",
            "             "
        )
        WeatherCondition.RAIN -> listOf(
            "     .-.     ",
            "    (   ).   ",
            "   (___(__)  ",
            "    ' ' ' '  ",
            "   ' ' ' '   "
        )
        WeatherCondition.SNOW -> listOf(
            "     .-.     ",
            "    (   ).   ",
            "   (___(__)  ",
            "    *  *  *  ",
            "   *  *  *   "
        )
        WeatherCondition.STORM -> listOf(
            "     .-.     ",
            "    (   ).   ",
            "   (___(__)  ",
            "   / ' / '   ",
            "   '   '     "
        )
    }

    private fun iconRole(condition: WeatherCondition): TerminalColorRole = when (condition) {
        WeatherCondition.CLEAR -> TerminalColorRole.WARNING
        WeatherCondition.PARTLY_CLOUDY -> TerminalColorRole.ACCENT
        WeatherCondition.CLOUDY, WeatherCondition.FOG -> TerminalColorRole.MUTED
        WeatherCondition.RAIN -> TerminalColorRole.SECONDARY
        WeatherCondition.SNOW -> TerminalColorRole.HIGHLIGHT
        WeatherCondition.STORM -> TerminalColorRole.DANGER
    }

    fun build(
        snapshot: WeatherSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 38,
        isRussian: Boolean = false
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(30)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val cityLabel = snapshot.city.ifBlank { config.weatherCity.ifBlank { "Moscow" } }
        val headerTitle = config.customUserHost.trim().ifBlank { "wttr.in/$cityLabel" }

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = snapshot.updatedAtHm)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        if (!snapshot.errorMessage.isNullOrBlank()) {
            box.blankRow()
            box.centeredRow(snapshot.errorMessage, TerminalColorRole.DANGER, bold = true)
            box.centeredRow("tap to retry", TerminalColorRole.MUTED)
            box.blankRow()
            box.bottomBorder(footer = config.customFooter.trim().ifBlank { "wttr" })
            return box.build()
        }

        val tempPrefix = if (snapshot.tempDisplay > 0) "+" else ""
        val feelsPrefix = if (snapshot.feelsLikeDisplay > 0) "+" else ""

        val infoRows = listOf(
            listOf(
                TerminalSpan("$tempPrefix${snapshot.tempDisplay}${snapshot.unitSymbol}", TerminalColorRole.HIGHLIGHT, bold = true),
                TerminalSpan("  ${snapshot.condition.label(isRussian)}", TerminalColorRole.PRIMARY)
            ),
            listOf(
                TerminalSpan("feels ", TerminalColorRole.MUTED),
                TerminalSpan("$feelsPrefix${snapshot.feelsLikeDisplay}${snapshot.unitSymbol}", TerminalColorRole.SECONDARY)
            ),
            listOf(
                TerminalSpan("wind  ", TerminalColorRole.MUTED),
                TerminalSpan("${snapshot.windKmh} km/h", TerminalColorRole.PRIMARY)
            ),
            listOf(
                TerminalSpan("hum   ", TerminalColorRole.MUTED),
                TerminalSpan("${snapshot.humidityPercent}%", TerminalColorRole.ACCENT)
            ),
            listOf(
                TerminalSpan("city  ", TerminalColorRole.MUTED),
                TerminalSpan(cityLabel, TerminalColorRole.PROMPT)
            )
        )

        val showIconSideBySide = columns >= 32
        if (showIconSideBySide) {
            val icon = asciiIcon(snapshot.condition)
            val tint = iconRole(snapshot.condition)
            for (i in 0 until 5) {
                val spans = buildList {
                    add(TerminalSpan(icon[i], tint, bold = true))
                    add(TerminalSpan(" ", TerminalColorRole.PRIMARY))
                    addAll(infoRows[i])
                }
                box.row(spans)
            }
        } else {
            for (row in infoRows) {
                box.row(row)
            }
        }

        if (snapshot.forecast.isNotEmpty()) {
            box.divider()
            val forecastSpans = mutableListOf<TerminalSpan>()
            snapshot.forecast.take(3).forEachIndexed { idx, slot ->
                if (idx > 0) forecastSpans.add(TerminalSpan("  │  ", TerminalColorRole.MUTED))
                val sign = if (slot.tempDisplay > 0) "+" else ""
                forecastSpans.add(TerminalSpan("${slot.hourLabel} ", TerminalColorRole.MUTED))
                forecastSpans.add(TerminalSpan("$sign${slot.tempDisplay}°", TerminalColorRole.ACCENT, bold = true))
            }
            box.row(forecastSpans)
        }

        val footer = config.customFooter.trim().ifBlank { "open-meteo" }
        box.bottomBorder(footer = footer)
        return box.build()
    }
}
