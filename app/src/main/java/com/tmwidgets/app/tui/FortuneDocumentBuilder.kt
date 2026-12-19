package com.tmwidgets.app.tui

import com.tmwidgets.app.model.AsciiMascot
import com.tmwidgets.app.model.FortuneSnapshot
import com.tmwidgets.app.model.WidgetConfig

object FortuneDocumentBuilder {

    fun mascotArt(mascot: AsciiMascot): List<String> = when (mascot) {
        AsciiMascot.COW -> listOf(
            "\\   ^__^",
            " \\  (oo)\\_______",
            "    (__)\\       )\\/\\",
            "        ||----w |",
            "        ||     ||"
        )
        AsciiMascot.TUX -> listOf(
            "\\    .--.",
            " \\  |o_o |",
            "    |:_/ |",
            "   //   \\ \\",
            "  (|     | )"
        )
        AsciiMascot.CAT -> listOf(
            "\\   /\\_/\\",
            " \\ ( o.o )",
            "    > ^ <",
            "   /|   |\\",
            "  (_|   |_)"
        )
    }

    fun build(
        snapshot: FortuneSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 38
    ): TerminalDocument {
        val columns = targetColumns.coerceAtLeast(30)
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val headerTitle = config.customUserHost.trim()
            .ifBlank { if (config.fortuneCustomMode) "note | say" else "fortune | ${snapshot.mascot.id}" }

        if (config.showHeader) {
            box.topBorder(title = headerTitle)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        val bubbleTextWidth = (box.innerWidth - 4).coerceAtLeast(16)
        val wrapped = wrapText(snapshot.text.ifBlank { "Stay curious. Read man pages." }, bubbleTextWidth)
            .take(4)

        val borderH = "-".repeat(bubbleTextWidth + 2)
        box.centeredRow("+$borderH+", TerminalColorRole.BORDER)
        for (line in wrapped) {
            val padded = line.padEnd(bubbleTextWidth, ' ')
            box.centeredRow("| $padded |", TerminalColorRole.HIGHLIGHT)
        }
        box.centeredRow("+$borderH+", TerminalColorRole.BORDER)

        val mascotLines = mascotArt(snapshot.mascot)
        for (mLine in mascotLines) {
            box.row(listOf(TerminalSpan("  $mLine", TerminalColorRole.PROMPT, bold = true)))
        }

        if (!snapshot.author.isNullOrBlank()) {
            box.twoColumnRow(
                left = emptyList(),
                right = listOf(TerminalSpan("— ${snapshot.author}", TerminalColorRole.MUTED))
            )
        }

        val footer = config.customFooter.trim().ifBlank { "tap: next" }
        box.bottomBorder(footer = footer)
        return box.build()
    }

    private fun wrapText(text: String, maxWidth: Int): List<String> {
        val words = text.trim().replace("\n", " ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val safeWord = if (word.length > maxWidth) word.substring(0, maxWidth) else word
            if (current.isEmpty()) {
                current.append(safeWord)
            } else if (current.length + 1 + safeWord.length <= maxWidth) {
                current.append(' ').append(safeWord)
            } else {
                lines.add(current.toString())
                current = StringBuilder(safeWord)
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines
    }
}
