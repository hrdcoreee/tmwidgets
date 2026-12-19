package com.tmwidgets.app

import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.TerminalColorRole
import com.tmwidgets.app.tui.TerminalSpan
import com.tmwidgets.app.tui.TuiBoxBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class TuiBoxBuilderTest {

    @Test
    fun allLinesHaveExactTotalColumnsAcrossAllBorders() {
        val widths = listOf(18, 28, 36, 48)
        for (style in BorderStyle.entries) {
            for (w in widths) {
                val box = TuiBoxBuilder(w, style)
                box.topBorder(
                    title = "very_long_terminal_window_title",
                    rightTag = "TAG-999"
                )
                box.row(
                    listOf(
                        TerminalSpan("Short ", TerminalColorRole.ACCENT),
                        TerminalSpan("and a very very very long overflow string 1234567890", TerminalColorRole.PRIMARY)
                    )
                )
                box.twoColumnRow(
                    left = listOf(TerminalSpan("LEFT_LABEL_SUPER_LONG", TerminalColorRole.SECONDARY)),
                    right = listOf(TerminalSpan("RIGHT_VAL", TerminalColorRole.PROMPT))
                )
                box.centeredRow("CENTERED_TEXT_THAT_MAY_EXCEED_WIDTH_12345", TerminalColorRole.HIGHLIGHT, bold = true)
                box.divider(label = "section")
                box.blankRow()
                box.bottomBorder(footer = "tap to refresh now")

                val doc = box.build()
                assertEquals(box.totalColumns, doc.columns)
                for ((idx, line) in doc.lines.withIndex()) {
                    assertEquals(
                        "Line $idx length mismatch for border=$style width=$w: '${line.plainText}'",
                        box.totalColumns,
                        line.length
                    )
                }
            }
        }
    }
}
