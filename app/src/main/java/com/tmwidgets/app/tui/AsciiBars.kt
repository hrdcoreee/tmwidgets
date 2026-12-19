package com.tmwidgets.app.tui

import kotlin.math.roundToInt

enum class BarStyle(
    val id: String,
    val displayName: String,
    val filled: Char,
    val empty: Char,
    val leftBracket: Char,
    val rightBracket: Char
) {
    BLOCKS(
        id = "blocks",
        displayName = "Блоки [██░░]",
        filled = '█',
        empty = '░',
        leftBracket = '[',
        rightBracket = ']'
    ),
    HASH(
        id = "hash",
        displayName = "Решётка [##..]",
        filled = '#',
        empty = '.',
        leftBracket = '[',
        rightBracket = ']'
    ),
    EQUALS(
        id = "equals",
        displayName = "Символы [==--]",
        filled = '=',
        empty = '-',
        leftBracket = '[',
        rightBracket = ']'
    );

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else when (this) {
        BLOCKS -> "Blocks [██░░]"
        HASH -> "Hash [##..]"
        EQUALS -> "Equals [==--]"
    }

    companion object {
        fun fromId(id: String?): BarStyle =
            entries.firstOrNull { it.id == id } ?: BLOCKS
    }
}

object AsciiBars {

    fun renderBar(percent: Int, innerWidth: Int, style: BarStyle): String {
        val safeWidth = innerWidth.coerceAtLeast(1)
        val clamped = percent.coerceIn(0, 100)
        val filledCount = ((clamped / 100.0) * safeWidth).roundToInt().coerceIn(0, safeWidth)
        val emptyCount = safeWidth - filledCount

        return buildString(safeWidth + 2) {
            append(style.leftBracket)
            repeat(filledCount) { append(style.filled) }
            repeat(emptyCount) { append(style.empty) }
            append(style.rightBracket)
        }
    }

    fun renderBarSpans(
        percent: Int,
        innerWidth: Int,
        style: BarStyle,
        fillRole: TerminalColorRole
    ): List<TerminalSpan> {
        val safeWidth = innerWidth.coerceAtLeast(1)
        val clamped = percent.coerceIn(0, 100)
        val filledCount = ((clamped / 100.0) * safeWidth).roundToInt().coerceIn(0, safeWidth)
        val emptyCount = safeWidth - filledCount

        val result = ArrayList<TerminalSpan>(4)
        result.add(TerminalSpan(style.leftBracket.toString(), TerminalColorRole.MUTED))
        if (filledCount > 0) {
            result.add(TerminalSpan(style.filled.toString().repeat(filledCount), fillRole))
        }
        if (emptyCount > 0) {
            result.add(TerminalSpan(style.empty.toString().repeat(emptyCount), TerminalColorRole.MUTED))
        }
        result.add(TerminalSpan(style.rightBracket.toString(), TerminalColorRole.MUTED))
        return result
    }
}
