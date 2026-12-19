package com.tmwidgets.app

import com.tmwidgets.app.model.PingHostResult
import com.tmwidgets.app.model.PingSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.PingDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PingDocumentBuilderTest {

    @Test
    fun rendersReachableAndTimeoutHostsWithSummary() {
        val snap = PingSnapshot(
            results = listOf(
                PingHostResult("1.1.1.1", 22, true),
                PingHostResult("8.8.8.8", 120, true),
                PingHostResult("down.local", null, false)
            ),
            updatedAtHm = "14:20"
        )
        val doc = PingDocumentBuilder.build(snap, WidgetConfig(), 36)
        val text = doc.lines.joinToString("\n") { it.plainText }
        assertTrue(text.contains("22ms OK"))
        assertTrue(text.contains("TIMEOUT"))
        assertTrue(text.contains("UP 2/3"))
        doc.lines.forEach { assertEquals(doc.columns, it.length) }

        val emptyEn = PingDocumentBuilder.build(PingSnapshot(emptyList(), "14:20"), WidgetConfig(), 34, isRussian = false)
        assertTrue(emptyEn.lines.joinToString("\n") { it.plainText }.contains("no hosts configured"))
        val emptyRu = PingDocumentBuilder.build(PingSnapshot(emptyList(), "14:20"), WidgetConfig(), 34, isRussian = true)
        assertTrue(emptyRu.lines.joinToString("\n") { it.plainText }.contains("нет хостов"))
    }
}
