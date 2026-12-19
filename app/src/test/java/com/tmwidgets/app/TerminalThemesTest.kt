package com.tmwidgets.app

import com.tmwidgets.app.tui.CustomPaletteColors
import com.tmwidgets.app.tui.TerminalColorRole
import com.tmwidgets.app.tui.TerminalFont
import com.tmwidgets.app.tui.TerminalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalThemesTest {

    @Test
    fun hasTwelveThemesAndResolvesEveryRole() {
        assertEquals(12, TerminalTheme.entries.size)
        for (theme in TerminalTheme.entries) {
            val palette = theme.toResolvedPalette()
            for (role in TerminalColorRole.entries) {
                assertEquals(theme.colorFor(role), palette.colorFor(role))
            }
            assertEquals(theme, TerminalTheme.fromId(theme.id))
        }
    }

    @Test
    fun customPaletteAndFontsResolveCleanly() {
        val custom = CustomPaletteColors().toResolvedPalette()
        assertTrue(custom.surface != 0)
        assertTrue(custom.primary != 0)
        for (font in TerminalFont.entries) {
            assertEquals(font, TerminalFont.fromId(font.id))
        }
    }
}
