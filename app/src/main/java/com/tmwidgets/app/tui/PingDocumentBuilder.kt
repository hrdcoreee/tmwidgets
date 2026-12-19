package com.tmwidgets.app.tui

import com.tmwidgets.app.model.PingSnapshot
import com.tmwidgets.app.model.WidgetConfig

object PingDocumentBuilder {

    fun build(
        snapshot: PingSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 38,
        isRussian: Boolean = false
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(28)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val headerTitle = config.customUserHost.trim().ifBlank { "ping" }

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = snapshot.updatedAtHm)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        if (snapshot.results.isEmpty()) {
            box.centeredRow(
                if (isRussian) "нет хостов для проверки" else "no hosts configured",
                TerminalColorRole.MUTED
            )
        } else {
            for (res in snapshot.results.take(6)) {
                val rtt = res.latencyMs
                val statusRole = when {
                    !res.reachable || rtt == null -> TerminalColorRole.DANGER
                    rtt < 80 -> TerminalColorRole.PROMPT
                    rtt <= 250 -> TerminalColorRole.WARNING
                    else -> TerminalColorRole.DANGER
                }
                val rightText = if (res.reachable && rtt != null) {
                    "${rtt}ms OK"
                } else {
                    "TIMEOUT"
                }
                box.twoColumnRow(
                    left = listOf(
                        TerminalSpan("● ", statusRole),
                        TerminalSpan(res.host, TerminalColorRole.PRIMARY, bold = res.reachable)
                    ),
                    right = listOf(TerminalSpan(rightText, statusRole, bold = true))
                )
            }

            box.divider()
            val upCount = snapshot.results.count { it.reachable }
            val totalCount = snapshot.results.size
            val rtts = snapshot.results.mapNotNull { if (it.reachable) it.latencyMs else null }
            val avgText = if (rtts.isNotEmpty()) "avg ${rtts.average().toInt()}ms" else "avg --"
            val summaryRole = when (upCount) {
                totalCount -> TerminalColorRole.PROMPT
                0 -> TerminalColorRole.DANGER
                else -> TerminalColorRole.WARNING
            }
            box.twoColumnRow(
                left = listOf(TerminalSpan("UP $upCount/$totalCount", summaryRole, bold = true)),
                right = listOf(TerminalSpan(avgText, TerminalColorRole.SECONDARY))
            )
        }

        val footer = config.customFooter.trim().ifBlank { "tap: sync" }
        box.bottomBorder(footer = footer)
        return box.build()
    }
}
