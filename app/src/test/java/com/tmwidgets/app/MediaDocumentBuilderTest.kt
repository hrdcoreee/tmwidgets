package com.tmwidgets.app

import com.tmwidgets.app.model.MediaSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.MediaDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaDocumentBuilderTest {

    @Test
    fun rendersPlayingPausedAndNoAccessStates() {
        val playing = MediaSnapshot(
            title = "Midnight City",
            artist = "M83",
            sourceApp = "Spotify",
            isPlaying = true,
            positionSec = 90,
            durationSec = 240,
            hasNotificationAccess = true
        )
        val doc = MediaDocumentBuilder.build(playing, WidgetConfig(), 36)
        val text = doc.lines.joinToString("\n") { it.plainText }
        assertTrue(text.contains("PLAY"))
        assertTrue(text.contains("Midnight City"))
        assertTrue(text.contains("1:30"))
        doc.lines.forEach { assertEquals(doc.columns, it.length) }

        val noAccess = MediaSnapshot("", "", "", false, 0, 0, false)
        val noAccessRu = MediaDocumentBuilder.build(noAccess, WidgetConfig(), 34, isRussian = true)
        assertTrue(noAccessRu.lines.joinToString("\n") { it.plainText }.contains("нет доступа"))
        noAccessRu.lines.forEach { assertEquals(noAccessRu.columns, it.length) }

        val noAccessEn = MediaDocumentBuilder.build(noAccess, WidgetConfig(), 34, isRussian = false)
        assertTrue(noAccessEn.lines.joinToString("\n") { it.plainText }.contains("no media access"))
        noAccessEn.lines.forEach { assertEquals(noAccessEn.columns, it.length) }
    }
}
