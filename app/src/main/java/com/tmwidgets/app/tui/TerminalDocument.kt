package com.tmwidgets.app.tui

data class TerminalSpan(
    val text: String,
    val role: TerminalColorRole = TerminalColorRole.PRIMARY,
    val bold: Boolean = false
)

data class TerminalLine(
    val spans: List<TerminalSpan>
) {
    val length: Int
        get() = spans.sumOf { it.text.length }

    val plainText: String
        get() = buildString(length) {
            for (span in spans) {
                append(span.text)
            }
        }
}

data class TerminalDocument(
    val lines: List<TerminalLine>,
    val columns: Int
)
