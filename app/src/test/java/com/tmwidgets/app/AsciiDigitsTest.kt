package com.tmwidgets.app

import com.tmwidgets.app.tui.AsciiDigitFont
import com.tmwidgets.app.tui.AsciiDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AsciiDigitsTest {

    @Test
    fun allGlyphsHaveExactRowCountAndUniformWidth() {
        val supported = "0123456789: "
        for (font in AsciiDigitFont.entries) {
            val map = AsciiDigits.glyphMap(font)
            for (ch in supported) {
                val glyph = map[ch] ?: error("Missing glyph '$ch' in $font")
                assertEquals("Row count mismatch for '$ch' in $font", font.rows, glyph.size)
                val expectedWidth = glyph.first().length
                assertTrue("Width must be positive for '$ch' in $font", expectedWidth > 0)
                for ((rowIdx, row) in glyph.withIndex()) {
                    assertEquals(
                        "Width mismatch for '$ch' in $font at row $rowIdx",
                        expectedWidth,
                        row.length
                    )
                }
            }
        }
    }

    @Test
    fun renderTextProducesRectangularNonEmptyOutput() {
        for (font in AsciiDigitFont.entries) {
            val lines = AsciiDigits.renderText("12:34", font, spacing = 1)
            assertEquals(font.rows, lines.size)
            val width = lines.first().length
            assertTrue(width > 10)
            for (line in lines) {
                assertEquals("Non-uniform line length for $font", width, line.length)
            }
        }
    }
}
