package com.tmwidgets.app

import com.tmwidgets.app.model.PomodoroPhase
import com.tmwidgets.app.model.PomodoroRunState
import com.tmwidgets.app.model.PomodoroSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.AsciiDigitFont
import com.tmwidgets.app.tui.PomodoroDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroDocumentBuilderTest {

    @Test
    fun buildsForAllDigitFontsAndStates() {
        for (font in AsciiDigitFont.entries) {
            for (state in PomodoroRunState.entries) {
                val snap = PomodoroSnapshot(
                    phase = if (state == PomodoroRunState.PAUSED) PomodoroPhase.BREAK else PomodoroPhase.WORK,
                    runState = state,
                    remainingSeconds = 750,
                    totalSeconds = 1500,
                    sessionNumber = 2
                )
                val doc = PomodoroDocumentBuilder.build(snap, WidgetConfig(digitFont = font), 34)
                assertTrue(doc.lines.isNotEmpty())
                doc.lines.forEach { assertEquals(doc.columns, it.length) }
            }
        }
    }
}
