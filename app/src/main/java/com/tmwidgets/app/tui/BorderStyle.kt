package com.tmwidgets.app.tui

enum class BorderStyle(
    val id: String,
    val displayName: String,
    val topLeft: Char,
    val topRight: Char,
    val bottomLeft: Char,
    val bottomRight: Char,
    val horizontal: Char,
    val vertical: Char,
    val teeLeft: Char,
    val teeRight: Char
) {
    SINGLE(
        id = "single",
        displayName = "Тонкая ┌─┐",
        topLeft = '┌',
        topRight = '┐',
        bottomLeft = '└',
        bottomRight = '┘',
        horizontal = '─',
        vertical = '│',
        teeLeft = '├',
        teeRight = '┤'
    ),
    DOUBLE(
        id = "double",
        displayName = "Двойная ╔═╗",
        topLeft = '╔',
        topRight = '╗',
        bottomLeft = '╚',
        bottomRight = '╝',
        horizontal = '═',
        vertical = '║',
        teeLeft = '╠',
        teeRight = '╣'
    ),
    ROUNDED(
        id = "rounded",
        displayName = "Скруглённая ╭─╮",
        topLeft = '╭',
        topRight = '╮',
        bottomLeft = '╰',
        bottomRight = '╯',
        horizontal = '─',
        vertical = '│',
        teeLeft = '├',
        teeRight = '┤'
    ),
    ASCII(
        id = "ascii",
        displayName = "ASCII +-+",
        topLeft = '+',
        topRight = '+',
        bottomLeft = '+',
        bottomRight = '+',
        horizontal = '-',
        vertical = '|',
        teeLeft = '+',
        teeRight = '+'
    ),
    NONE(
        id = "none",
        displayName = "Без рамки",
        topLeft = ' ',
        topRight = ' ',
        bottomLeft = ' ',
        bottomRight = ' ',
        horizontal = '─',
        vertical = ' ',
        teeLeft = ' ',
        teeRight = ' '
    );

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else when (this) {
        SINGLE -> "Single ┌─┐"
        DOUBLE -> "Double ╔═╗"
        ROUNDED -> "Rounded ╭─╮"
        ASCII -> "ASCII +-+"
        NONE -> "None"
    }

    companion object {
        fun fromId(id: String?): BorderStyle =
            entries.firstOrNull { it.id == id } ?: SINGLE
    }
}
