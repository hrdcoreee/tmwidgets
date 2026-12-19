package com.tmwidgets.app.tui

import com.tmwidgets.app.model.CalendarSnapshot
import com.tmwidgets.app.model.WidgetConfig

object CalendarDocumentBuilder {

    fun build(
        snapshot: CalendarSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 34
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(30)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val headerTitle = config.customUserHost.trim()
            .ifBlank { "cal %02d/%04d".format(snapshot.month, snapshot.year) }

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = "W${snapshot.weekOfYear}")
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        box.centeredRow(snapshot.monthLabel, TerminalColorRole.ACCENT, bold = true)

        val headers = when {
            config.calendarRussianHeaders && config.calendarMondayStart ->
                listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
            config.calendarRussianHeaders && !config.calendarMondayStart ->
                listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
            !config.calendarRussianHeaders && config.calendarMondayStart ->
                listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
            else ->
                listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
        }

        // 7 cells × 4 chars (e.g. " Пн ") = 28 chars, nicely centered in box.innerWidth
        val gridWidth = 28
        val leftPad = ((box.innerWidth - gridWidth) / 2).coerceAtLeast(0)
        val padStr = " ".repeat(leftPad)

        val headerSpans = buildList {
            if (leftPad > 0) add(TerminalSpan(padStr, TerminalColorRole.PRIMARY))
            for ((idx, label) in headers.withIndex()) {
                val isWeekend = if (config.calendarMondayStart) idx >= 5 else (idx == 0 || idx == 6)
                val role = if (isWeekend) TerminalColorRole.SECONDARY else TerminalColorRole.MUTED
                add(TerminalSpan(" $label ", role, bold = true))
            }
        }
        box.row(headerSpans)

        // Offset of day 1 inside the 0..6 weekday grid
        val startOffset = if (config.calendarMondayStart) {
            (snapshot.firstDayIsoWeekday - 1).coerceIn(0, 6)
        } else {
            (snapshot.firstDayIsoWeekday % 7).coerceIn(0, 6)
        }

        val totalCells = startOffset + snapshot.daysInMonth
        val numWeeks = ((totalCells + 6) / 7).coerceIn(4, 6)

        for (week in 0 until numWeeks) {
            val rowSpans = mutableListOf<TerminalSpan>()
            if (leftPad > 0) rowSpans.add(TerminalSpan(padStr, TerminalColorRole.PRIMARY))
            for (col in 0 until 7) {
                val cellIndex = week * 7 + col
                val day = cellIndex - startOffset + 1
                if (day < 1 || day > snapshot.daysInMonth) {
                    rowSpans.add(TerminalSpan("    ", TerminalColorRole.PRIMARY))
                } else {
                    val isToday = day == snapshot.todayDay
                    val isWeekend = if (config.calendarMondayStart) col >= 5 else (col == 0 || col == 6)
                    if (isToday) {
                        rowSpans.add(TerminalSpan("[%2d]".format(day), TerminalColorRole.HIGHLIGHT, bold = true))
                    } else {
                        val role = if (isWeekend) TerminalColorRole.SECONDARY else TerminalColorRole.PRIMARY
                        rowSpans.add(TerminalSpan(" %2d ".format(day), role))
                    }
                }
            }
            box.row(rowSpans)
        }

        val cdLabel = snapshot.countdownLabel?.trim().orEmpty()
        val cdDays = snapshot.daysUntilCountdown
        if (cdLabel.isNotEmpty() && cdDays != null) {
            box.divider()
            val badge = when {
                cdDays > 0L -> "D-$cdDays"
                cdDays == 0L -> "TODAY"
                else -> "D+${-cdDays}"
            }
            val role = when {
                cdDays == 0L -> TerminalColorRole.HIGHLIGHT
                cdDays in 1L..7L -> TerminalColorRole.WARNING
                cdDays > 7L -> TerminalColorRole.PROMPT
                else -> TerminalColorRole.MUTED
            }
            box.twoColumnRow(
                left = listOf(
                    TerminalSpan(badge, role, bold = true),
                    TerminalSpan(" → ", TerminalColorRole.MUTED),
                    TerminalSpan(cdLabel, TerminalColorRole.PRIMARY)
                ),
                right = emptyList()
            )
        }

        val footer = config.customFooter.trim().takeIf { it.isNotEmpty() }
        box.bottomBorder(footer = footer)
        return box.build()
    }
}
