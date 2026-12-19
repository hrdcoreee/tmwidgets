package com.tmwidgets.app.tui

import com.tmwidgets.app.model.MediaSnapshot
import com.tmwidgets.app.model.WidgetConfig

object MediaDocumentBuilder {

    private val activeEqFrames = listOf(
        "▁▃▆█▅▂▇▄▅█▃▂▆▄▁▃",
        "▃▆▄▁█▅▂▆█▃▄▂▅▇▃▁",
        "▆▂█▅▃▇▁▄▆▂█▅▃▁▄▆"
    )

    fun build(
        snapshot: MediaSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 36,
        eqFrameIndex: Int = 0,
        isRussian: Boolean = false
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(28)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val headerTitle = config.customUserHost.trim().ifBlank { "cmus" }
        val stateTag = when {
            snapshot.isPlaying -> "> PLAY"
            snapshot.title.isNotBlank() -> "|| PAUSE"
            else -> "[] IDLE"
        }

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = stateTag)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        if (!snapshot.hasNotificationAccess && snapshot.title.isBlank()) {
            if (isRussian) {
                box.centeredRow("нет доступа к трекам", TerminalColorRole.WARNING, bold = true)
                box.centeredRow("включите в настройках", TerminalColorRole.MUTED)
                box.centeredRow("уведомлений Android", TerminalColorRole.MUTED)
            } else {
                box.centeredRow("no media access", TerminalColorRole.WARNING, bold = true)
                box.centeredRow("enable in Android", TerminalColorRole.MUTED)
                box.centeredRow("notification settings", TerminalColorRole.MUTED)
            }
        } else if (snapshot.title.isBlank()) {
            box.centeredRow(if (isRussian) "ничего не играет" else "nothing playing", TerminalColorRole.MUTED)
        } else {
            box.row(listOf(TerminalSpan(snapshot.title, TerminalColorRole.HIGHLIGHT, bold = true)))
            if (snapshot.artist.isNotBlank()) {
                box.row(listOf(TerminalSpan(snapshot.artist, TerminalColorRole.SECONDARY)))
            }
            if (snapshot.sourceApp.isNotBlank()) {
                box.row(listOf(TerminalSpan("src: ${snapshot.sourceApp}", TerminalColorRole.MUTED)))
            }
        }

        if (config.mediaShowVisualizer) {
            val baseEq = if (snapshot.isPlaying) {
                activeEqFrames[eqFrameIndex.mod(activeEqFrames.size)]
            } else {
                "▁".repeat(16)
            }
            val eqRole = if (snapshot.isPlaying) TerminalColorRole.PROMPT else TerminalColorRole.MUTED
            box.centeredRow(baseEq, eqRole, bold = snapshot.isPlaying)
        }

        if (snapshot.durationSec > 0) {
            val pos = snapshot.positionSec.coerceIn(0, snapshot.durationSec)
            val pct = ((pos * 100) / snapshot.durationSec).coerceIn(0, 100)
            val leftTime = formatSeconds(pos)
            val rightTime = formatSeconds(snapshot.durationSec)
            val barInner = (box.innerWidth - leftTime.length - rightTime.length - 4).coerceAtLeast(6)
            val fillRole = if (snapshot.isPlaying) TerminalColorRole.ACCENT else TerminalColorRole.MUTED
            val barSpans = AsciiBars.renderBarSpans(pct, barInner, config.barStyle, fillRole)
            val rowSpans = buildList {
                add(TerminalSpan("$leftTime ", TerminalColorRole.MUTED))
                addAll(barSpans)
                add(TerminalSpan(" $rightTime", TerminalColorRole.MUTED))
            }
            box.row(rowSpans)
        }

        val footer = config.customFooter.trim().takeIf { it.isNotEmpty() }
        box.bottomBorder(footer = footer)
        return box.build()
    }

    private fun formatSeconds(totalSec: Int): String {
        val m = totalSec / 60
        val s = totalSec % 60
        return "%d:%02d".format(m, s)
    }
}
