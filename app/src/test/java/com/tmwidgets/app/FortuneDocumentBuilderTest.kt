package com.tmwidgets.app

import com.tmwidgets.app.model.AsciiMascot
import com.tmwidgets.app.model.FortuneSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.FortuneDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FortuneDocumentBuilderTest {

    @Test
    fun buildsAllMascotsWithWordWrapAndUniformColumns() {
        for (mascot in AsciiMascot.entries) {
            val snap = FortuneSnapshot(
                text = "Talk is cheap. Show me the code and read the man pages before asking.",
                author = "Linus",
                mascot = mascot
            )
            val doc = FortuneDocumentBuilder.build(snap, WidgetConfig(fortuneMascot = mascot), 38)
            val text = doc.lines.joinToString("\n") { it.plainText }
            assertTrue(text.contains("Linus"))
            doc.lines.forEach { assertEquals(doc.columns, it.length) }
        }
    }
}
