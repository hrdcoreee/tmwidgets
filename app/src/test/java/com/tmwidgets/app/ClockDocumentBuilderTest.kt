package com.tmwidgets.app

import com.tmwidgets.app.model.ClockSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.AsciiDigitFont
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.ClockDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockDocumentBuilderTest {

    private val snapshot = ClockSnapshot(
        hour24 = 21,
        minute = 45,
        dayOfWeekShort = "СБ",
        dateFormatted = "20.12.2026",
        dayProgressPercent = 90,
        uptimeFormatted = "2d 04h",
        hostLabel = "pixel"
    )

    @Test
    fun buildsRectangularDocumentForAllFontsAndBorders() {
        for (font in AsciiDigitFont.entries) {
            for (border in BorderStyle.entries) {
                val config = WidgetConfig(digitFont = font, borderStyle = border)
                val doc = ClockDocumentBuilder.build(snapshot, config, targetColumns = 34)
                assertTrue(doc.lines.isNotEmpty())
                for ((idx, line) in doc.lines.withIndex()) {
                    assertEquals(
                        "Line $idx mismatch for font=$font border=$border",
                        doc.columns,
                        line.length
                    )
                }
            }
        }
    }

    @Test
    fun respects24HourAnd12HourAndOptionalSections() {
        val doc24 = ClockDocumentBuilder.build(
            snapshot,
            WidgetConfig(use24Hour = true, showDayProgress = true)
        )
        val text24 = doc24.lines.joinToString("\n") { it.plainText }
        assertTrue(text24.contains("24H"))
        assertTrue(text24.contains("DAY "))

        val doc12 = ClockDocumentBuilder.build(
            snapshot,
            WidgetConfig(use24Hour = false, showDayProgress = false, showPromptLine = false)
        )
        val text12 = doc12.lines.joinToString("\n") { it.plainText }
        assertTrue(text12.contains("PM"))
        assertFalse(text12.contains("DAY "))
        assertFalse(text12.contains("date +"))
    }
}
