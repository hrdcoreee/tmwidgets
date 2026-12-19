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
            val doc = TodoDocumentBuilder.build(snap, WidgetConfig(borderStyle = border, todoMaxItems = 2), 36)
            val text = doc.lines.joinToString("\n") { it.plainText }
            assertTrue(text.contains("1/4"))
            assertTrue(text.contains("[x]"))
            assertTrue(text.contains("+2 ещё"))
            doc.lines.forEach { assertEquals(doc.columns, it.length) }
        }

        val empty = TodoDocumentBuilder.build(TodoSnapshot(emptyList(), 0, 0), WidgetConfig(), 34)
        assertTrue(empty.lines.joinToString("\n") { it.plainText }.contains("список пуст"))
        empty.lines.forEach { assertEquals(empty.columns, it.length) }
    }
}
