package com.tmwidgets.app

import com.tmwidgets.app.model.CalendarSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.CalendarDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarDocumentBuilderTest {

    private val snap = CalendarSnapshot(
        year = 2026,
        month = 12,
        monthLabel = "Декабрь 2026",
        todayDay = 20,
        daysInMonth = 31,
        firstDayIsoWeekday = 2,
        weekOfYear = 51,
        countdownLabel = "Новый год",
        daysUntilCountdown = 11
    )

    @Test
    fun buildsUniformWidthAndHighlightsTodayAndCountdown() {
        for (border in BorderStyle.entries) {
            for (monStart in listOf(true, false)) {
                val cfg = WidgetConfig(borderStyle = border, calendarMondayStart = monStart)
                val doc = CalendarDocumentBuilder.build(snap, cfg, targetColumns = 34)
                val text = doc.lines.joinToString("\n") { it.plainText }
                assertTrue(text.contains("[20]"))
                assertTrue(text.contains("D-11"))
                for ((i, line) in doc.lines.withIndex()) {
                    assertEquals("Line $i border=$border mon=$monStart", doc.columns, line.length)
                }
            }
        }
    }
}
