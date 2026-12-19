package com.tmwidgets.app.tui

import com.tmwidgets.app.model.GithubSnapshot
import com.tmwidgets.app.model.WidgetConfig

object GithubDocumentBuilder {

    fun build(
        snapshot: GithubSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 36
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(28)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val user = snapshot.username.ifBlank { config.githubUsername.ifBlank { "github" } }
        val headerTitle = config.customUserHost.trim().ifBlank { "git@$user" }
        val totalTag = snapshot.totalContributions.toString()

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = totalTag)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        if (!snapshot.errorMessage.isNullOrBlank()) {
            box.blankRow()
            box.centeredRow(snapshot.errorMessage, TerminalColorRole.DANGER, bold = true)
            box.centeredRow("tap ↻ to retry", TerminalColorRole.MUTED)
            box.blankRow()
            box.bottomBorder(footer = config.customFooter.trim().ifBlank { "github" })
            return box.build()
        }

        // Determine how many week columns fit cleanly in innerWidth
        val weeksToShow = box.innerWidth.coerceIn(14, 28)
        val neededDays = weeksToShow * 7
        val levels = snapshot.dailyLevels
        val paddedLevels = if (levels.size >= neededDays) {
            levels.takeLast(neededDays)
        } else {
            List(neededDays - levels.size) { 0 } + levels
        }

        // Draw 7 rows (Sun..Sat / day index in week) × weeksToShow columns
        for (row in 0 until 7) {
            val spans = mutableListOf<TerminalSpan>()
            val leftPad = ((box.innerWidth - weeksToShow) / 2).coerceAtLeast(0)
            if (leftPad > 0) spans.add(TerminalSpan(" ".repeat(leftPad), TerminalColorRole.PRIMARY))

            for (week in 0 until weeksToShow) {
                val idx = week * 7 + row
                val level = paddedLevels.getOrElse(idx) { 0 }.coerceIn(0, 4)
                val (ch, role) = cellForLevel(level)
                spans.add(TerminalSpan(ch.toString(), role))
            }
            box.row(spans)
        }

        box.divider()
        box.twoColumnRow(
            left = listOf(
                TerminalSpan("streak: ", TerminalColorRole.MUTED),
                TerminalSpan("${snapshot.currentStreakDays}d", TerminalColorRole.PROMPT, bold = true)
            ),
            right = listOf(
                TerminalSpan("·", TerminalColorRole.MUTED),
                TerminalSpan("░", TerminalColorRole.SECONDARY),
                TerminalSpan("▒", TerminalColorRole.PRIMARY),
                TerminalSpan("▓", TerminalColorRole.ACCENT),
                TerminalSpan("█", TerminalColorRole.HIGHLIGHT)
            )
        )

        val footer = config.customFooter.trim().ifBlank { snapshot.updatedAtHm }
        box.bottomBorder(footer = footer)
        return box.build()
    }

    private fun cellForLevel(level: Int): Pair<Char, TerminalColorRole> = when (level) {
        0 -> '·' to TerminalColorRole.MUTED
        1 -> '░' to TerminalColorRole.SECONDARY
        2 -> '▒' to TerminalColorRole.PRIMARY
        3 -> '▓' to TerminalColorRole.ACCENT
        else -> '█' to TerminalColorRole.HIGHLIGHT
    }
}
