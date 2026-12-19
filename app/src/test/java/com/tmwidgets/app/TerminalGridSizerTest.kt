package com.tmwidgets.app

import com.tmwidgets.app.tui.TerminalGridSizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalGridSizerTest {

    @Test
    fun adaptsColumnsToWideAndTallGridSlots() {
        val wideCols = TerminalGridSizer.computeIdealColumns(
            widthPx = 1000,
            heightPx = 300,
            rowCount = 9,
            lineToCharRatio = 2.0f,
            minCols = 26,
            maxCols = 56
        )
        val narrowTallCols = TerminalGridSizer.computeIdealColumns(
            widthPx = 320,
            heightPx = 500,
            rowCount = 9,
            lineToCharRatio = 2.0f,
            minCols = 26,
            maxCols = 56
        )
        val standard5x2 = TerminalGridSizer.computeIdealColumns(
            widthPx = 950,
            heightPx = 380,
            rowCount = 9,
            lineToCharRatio = 2.0f,
            minCols = 26,
            maxCols = 56
        )
        assertTrue("Wide widget should expand columns: $wideCols vs $standard5x2", wideCols > standard5x2)
        assertEquals(26, narrowTallCols)
        assertTrue(standard5x2 in 38..52)
    }
}
