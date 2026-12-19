package com.tmwidgets.app.tui

import com.tmwidgets.app.model.ClockSnapshot
import com.tmwidgets.app.model.WidgetConfig

object ClockDocumentBuilder {

    fun build(
        snapshot: ClockSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 34
    ): TerminalDocument {
        val displayHour = if (config.use24Hour) {
            snapshot.hour24
        } else {
            val h = snapshot.hour24 % 12
            if (h == 0) 12 else h
        }
        val amPmTag = if (config.use24Hour) {
            "24H"
        } else {
            if (snapshot.hour24 < 12) "AM" else "PM"
        }
        val timeString = "%02d:%02d".format(displayHour, snapshot.minute)
        val asciiRows = AsciiDigits.renderText(timeString, config.digitFont, spacing = 1)
        val digitsWidth = asciiRows.maxOfOrNull { it.length } ?: 0

        val frameOverhead = if (config.borderStyle == BorderStyle.NONE) 2 else 4
        val minColumnsForDigits = digitsWidth + frameOverhead
        val columns = targetColumns.coerceAtLeast(minColumnsForDigits)

        val box = TuiBoxBuilder(columns, config.borderStyle)
        val host = snapshot.hostLabel.ifBlank { "android" }
        val customUserHost = config.customUserHost.trim()
        val headerTitle = customUserHost.ifBlank { "clock@$host" }
        val promptLabel = customUserHost.ifBlank { "user@$host" }

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = amPmTag)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        if (config.showPromptLine) {
            val formatFlag = if (config.use24Hour) "+%H:%M" else "+%I:%M %p"
            box.row(
                listOf(
                    TerminalSpan(promptLabel, TerminalColorRole.PROMPT, bold = true),
                    TerminalSpan(":~$ ", TerminalColorRole.MUTED),
                    TerminalSpan("date $formatFlag", TerminalColorRole.SECONDARY)
                )
            )
        }

        box.blankRow()
        for (artLine in asciiRows) {
            box.centeredRow(artLine, TerminalColorRole.ACCENT, bold = true)
        }
        box.blankRow()

        if (config.showDateAndUptime) {
            val left = listOf(
                TerminalSpan(snapshot.dayOfWeekShort.uppercase(), TerminalColorRole.HIGHLIGHT, bold = true),
                TerminalSpan(" ${snapshot.dateFormatted}", TerminalColorRole.PRIMARY)
            )
            val right = listOf(
                TerminalSpan("up ", TerminalColorRole.MUTED),
                TerminalSpan(snapshot.uptimeFormatted, TerminalColorRole.SECONDARY)
            )
            box.twoColumnRow(left, right)
        }

        if (config.showDayProgress) {
            val pct = snapshot.dayProgressPercent.coerceIn(0, 100)
            val pctText = " %3d%%".format(pct)
            val labelText = "DAY "
            val barInnerWidth = (box.innerWidth - labelText.length - 2 - pctText.length).coerceAtLeast(6)
            val fillRole = when {
                pct >= 90 -> TerminalColorRole.HIGHLIGHT
                pct >= 70 -> TerminalColorRole.WARNING
                else -> TerminalColorRole.ACCENT
            }
            val barSpans = AsciiBars.renderBarSpans(pct, barInnerWidth, config.barStyle, fillRole)
            val lineSpans = buildList {
                add(TerminalSpan(labelText, TerminalColorRole.MUTED))
                addAll(barSpans)
                add(TerminalSpan(pctText, TerminalColorRole.PRIMARY, bold = true))
            }
            box.row(lineSpans)
        }

        val footer = config.customFooter.trim().takeIf { it.isNotEmpty() }
        box.bottomBorder(footer = footer)
        return box.build()
    }
}
