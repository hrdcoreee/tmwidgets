package com.tmwidgets.app

import com.tmwidgets.app.model.TodoItem
import com.tmwidgets.app.model.TodoSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.TodoDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoDocumentBuilderTest {

    @Test
    fun rendersTasksAndHandlesEmptyAndOverflow() {
        val items = listOf(
            TodoItem(1, "Done task", true),
            TodoItem(2, "Next task", false),
            TodoItem(3, "Another task", false),
            TodoItem(4, "Hidden task", false)
        )
        val snap = TodoSnapshot(items = items, totalCount = 4, doneCount = 1)
        for (border in BorderStyle.entries) {
            val doc = TodoDocumentBuilder.build(snap, WidgetConfig(borderStyle = border, todoMaxItems = 2), 36, isRussian = true)
            val text = doc.lines.joinToString("\n") { it.plainText }
            assertTrue(text.contains("1/4"))
            assertTrue(text.contains("[x]"))
            assertTrue(text.contains("+2 ещё"))
            doc.lines.forEach { assertEquals(doc.columns, it.length) }
        }

        val docEn = TodoDocumentBuilder.build(snap, WidgetConfig(todoMaxItems = 2), 36, isRussian = false)
        assertTrue(docEn.lines.joinToString("\n") { it.plainText }.contains("+2 more"))

        val emptyRu = TodoDocumentBuilder.build(TodoSnapshot(emptyList(), 0, 0), WidgetConfig(), 34, isRussian = true)
        assertTrue(emptyRu.lines.joinToString("\n") { it.plainText }.contains("список пуст"))
        emptyRu.lines.forEach { assertEquals(emptyRu.columns, it.length) }

        val emptyEn = TodoDocumentBuilder.build(TodoSnapshot(emptyList(), 0, 0), WidgetConfig(), 34, isRussian = false)
        assertTrue(emptyEn.lines.joinToString("\n") { it.plainText }.contains("empty"))
        emptyEn.lines.forEach { assertEquals(emptyEn.columns, it.length) }
    }
}
