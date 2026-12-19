package com.tmwidgets.app

import com.tmwidgets.app.tui.AsciiBars
import com.tmwidgets.app.tui.BarStyle
import com.tmwidgets.app.tui.TerminalColorRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AsciiBarsTest {

    @Test
    fun barRespectsExactLengthAndClamping() {
        val width = 10
        for (style in BarStyle.entries) {
            val empty = AsciiBars.renderBar(-25, width, style)
            val zero = AsciiBars.renderBar(0, width, style)
            val half = AsciiBars.renderBar(50, width, style)
            val full = AsciiBars.renderBar(100, width, style)
            val over = AsciiBars.renderBar(150, width, style)

            assertEquals(width + 2, empty.length)
            assertEquals(empty, zero)
            assertEquals(width + 2, half.length)
            assertEquals(width + 2, full.length)
            assertEquals(full, over)

            assertFalse(zero.substring(1, width + 1).contains(style.filled))
            assertFalse(full.substring(1, width + 1).contains(style.empty))
        }
    }

    @Test
    fun renderBarSpansMatchesPlainRenderBar() {
        for (style in BarStyle.entries) {
            for (pct in listOf(-5, 0, 23, 50, 77, 100, 120)) {
                val plain = AsciiBars.renderBar(pct, 12, style)
                val spansText = AsciiBars.renderBarSpans(pct, 12, style, TerminalColorRole.ACCENT)
                    .joinToString("") { it.text }
                assertEquals(plain, spansText)
            }
        }
    }
}
