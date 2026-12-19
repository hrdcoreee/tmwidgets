package com.tmwidgets.app.tui

import com.tmwidgets.app.model.PomodoroPhase
import com.tmwidgets.app.model.PomodoroRunState
import com.tmwidgets.app.model.PomodoroSnapshot
import com.tmwidgets.app.model.WidgetConfig

object PomodoroDocumentBuilder {

    fun build(
        snapshot: PomodoroSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 34
    ): TerminalDocument {
        val safeTotal = snapshot.totalSeconds.coerceAtLeast(1)
        val safeRem = snapshot.remainingSeconds.coerceIn(0, safeTotal)
        val mm = safeRem / 60
        val ss = safeRem % 60
        val timeString = "%02d:%02d".format(mm, ss)

        val asciiRows = AsciiDigits.renderText(timeString, config.digitFont, spacing = 1)
        val digitsWidth = asciiRows.maxOfOrNull { it.length } ?: 0
        val frameOverhead = if (config.borderStyle == BorderStyle.NONE) 2 else 4
        val columns = targetColumns.coerceAtLeast(digitsWidth + frameOverhead)

        val box = TuiBoxBuilder(columns, config.borderStyle)
        val headerTitle = config.customUserHost.trim().ifBlank { "pomodoro" }
        val phaseTag = "${snapshot.phase.label} #${snapshot.sessionNumber}"

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = phaseTag)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        val digitRole = when {
            snapshot.runState == PomodoroRunState.PAUSED -> TerminalColorRole.WARNING
            snapshot.phase == PomodoroPhase.BREAK -> TerminalColorRole.PROMPT
            else -> TerminalColorRole.ACCENT
        }

        box.blankRow()
        for (line in asciiRows) {
            box.centeredRow(line, digitRole, bold = true)
        }
        box.blankRow()

        val statusLabel = when (snapshot.runState) {
            PomodoroRunState.RUNNING -> "▶ RUN  "
            PomodoroRunState.PAUSED -> "⏸ PAUSE"
            PomodoroRunState.IDLE -> "■ IDLE "
        }
        val statusRole = when (snapshot.runState) {
            PomodoroRunState.RUNNING -> TerminalColorRole.PROMPT
            PomodoroRunState.PAUSED -> TerminalColorRole.WARNING
            PomodoroRunState.IDLE -> TerminalColorRole.MUTED
        }

        val elapsedPct = (((safeTotal - safeRem) * 100) / safeTotal).coerceIn(0, 100)
        val pctText = " %3d%%".format(elapsedPct)
        val barInner = (box.innerWidth - statusLabel.length - 1 - 2 - pctText.length).coerceAtLeast(6)
        val barSpans = AsciiBars.renderBarSpans(elapsedPct, barInner, config.barStyle, digitRole)

        val barRow = buildList {
            add(TerminalSpan(statusLabel, statusRole, bold = true))
            add(TerminalSpan(" ", TerminalColorRole.PRIMARY))
            addAll(barSpans)
            add(TerminalSpan(pctText, TerminalColorRole.PRIMARY, bold = true))
        }
        box.row(barRow)

        val footer = config.customFooter.trim().takeIf { it.isNotEmpty() }
        box.bottomBorder(footer = footer)
        return box.build()
    }
}
