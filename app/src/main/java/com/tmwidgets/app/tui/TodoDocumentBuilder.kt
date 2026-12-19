package com.tmwidgets.app.tui

import com.tmwidgets.app.model.TodoSnapshot
import com.tmwidgets.app.model.WidgetConfig

object TodoDocumentBuilder {

    fun build(
        snapshot: TodoSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 38,
        isRussian: Boolean = false
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(28)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val headerTitle = config.customUserHost.trim().ifBlank { "todo.txt" }
        val progressTag = "${snapshot.doneCount}/${snapshot.totalCount}"

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = progressTag)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        val pct = if (snapshot.totalCount > 0) {
            ((snapshot.doneCount * 100) / snapshot.totalCount).coerceIn(0, 100)
        } else {
            0
        }
        val pctText = " %3d%%".format(pct)
        val barWidth = (box.innerWidth - 5 - 2 - pctText.length).coerceAtLeast(6)
        val fillRole = when {
            pct == 100 && snapshot.totalCount > 0 -> TerminalColorRole.PROMPT
            pct >= 50 -> TerminalColorRole.ACCENT
            else -> TerminalColorRole.WARNING
        }
        val barSpans = buildList {
            add(TerminalSpan("DONE ", TerminalColorRole.MUTED))
            addAll(AsciiBars.renderBarSpans(pct, barWidth, config.barStyle, fillRole))
            add(TerminalSpan(pctText, TerminalColorRole.PRIMARY, bold = true))
        }
        box.row(barSpans)
        box.divider()

        val visibleSource = if (config.todoShowCompleted) {
            snapshot.items
        } else {
            snapshot.items.filter { !it.done }
        }
        val maxItems = config.todoMaxItems.coerceIn(1, 10)
        val shown = visibleSource.take(maxItems)

        if (shown.isEmpty()) {
            val emptyText = if (isRussian) "(список пуст — нажмите +)" else "(empty — tap +)"
            box.centeredRow(emptyText, TerminalColorRole.MUTED)
        } else {
            var markedFirstPending = false
            for (item in shown) {
                val isNext = !item.done && !markedFirstPending
                if (isNext) markedFirstPending = true

                val check = if (item.done) "[x] " else "[ ] "
                val checkRole = when {
                    item.done -> TerminalColorRole.PROMPT
                    isNext -> TerminalColorRole.HIGHLIGHT
                    else -> TerminalColorRole.MUTED
                }
                val textRole = when {
                    item.done -> TerminalColorRole.MUTED
                    isNext -> TerminalColorRole.ACCENT
                    else -> TerminalColorRole.PRIMARY
                }
                box.row(
                    listOf(
                        TerminalSpan(check, checkRole, bold = isNext),
                        TerminalSpan(item.text, textRole, bold = isNext)
                    )
                )
            }
            val hiddenCount = visibleSource.size - shown.size
            if (hiddenCount > 0) {
                val moreText = if (isRussian) "... +$hiddenCount ещё" else "... +$hiddenCount more"
                box.row(listOf(TerminalSpan(moreText, TerminalColorRole.MUTED)))
            }
        }

        val footer = config.customFooter.trim().takeIf { it.isNotEmpty() }
        box.bottomBorder(footer = footer)
        return box.build()
    }
}
