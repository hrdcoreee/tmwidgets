package com.tmwidgets.app.tui

import kotlin.math.roundToInt

object TerminalGridSizer {

    /**
     * Computes the ideal terminal column count so the character grid naturally matches
     * the widget container's aspect ratio on any launcher grid (e.g. 4x5, 5x6, 5x7).
     */
    fun computeIdealColumns(
        widthPx: Int,
        heightPx: Int,
        rowCount: Int,
        lineToCharRatio: Float,
        minCols: Int,
        maxCols: Int
    ): Int {
        val safeW = widthPx.coerceAtLeast(1) * 0.92f
        val safeH = heightPx.coerceAtLeast(1) * 0.90f
        val safeRows = rowCount.coerceAtLeast(3)
        val safeRatio = lineToCharRatio.coerceIn(1.2f, 2.8f)
        val ideal = ((safeW / safeH) * safeRows * safeRatio).roundToInt()
        return ideal.coerceIn(minCols, maxCols)
    }
}
