package com.tmwidgets.app

import com.tmwidgets.app.model.GithubSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.GithubDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubDocumentBuilderTest {

    @Test
    fun rendersHeatmapAndStreakWithExactWidth() {
        val snap = GithubSnapshot(
            username = "torvalds",
            totalContributions = 3944,
            currentStreakDays = 14,
            dailyLevels = List(200) { it % 5 },
            updatedAtHm = "22:00"
        )
        val doc = GithubDocumentBuilder.build(snap, WidgetConfig(), 34)
        val text = doc.lines.joinToString("\n") { it.plainText }
        assertTrue(text.contains("3944"))
        assertTrue(text.contains("streak: 14d"))
        doc.lines.forEach { assertEquals(doc.columns, it.length) }
    }
}
