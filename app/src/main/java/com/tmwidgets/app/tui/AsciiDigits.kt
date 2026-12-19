package com.tmwidgets.app.tui

enum class AsciiDigitFont(
    val id: String,
    val displayName: String,
    val rows: Int
) {
    BLOCK(id = "block", displayName = "Блочный █▀▄", rows = 5),
    SLIM(id = "slim", displayName = "Контурный ┌┐│", rows = 3),
    CLASSIC(id = "classic", displayName = "Классик #/|", rows = 5);

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else when (this) {
        BLOCK -> "Block █▀▄"
        SLIM -> "Slim ┌┐│"
        CLASSIC -> "Classic #/|"
    }

    companion object {
        fun fromId(id: String?): AsciiDigitFont =
            entries.firstOrNull { it.id == id } ?: BLOCK
    }
}

object AsciiDigits {

    private val blockGlyphs: Map<Char, List<String>> = mapOf(
        '0' to listOf(
            "▄███▄",
            "█   █",
            "█   █",
            "█   █",
            "▀███▀"
        ),
        '1' to listOf(
            " ▄█  ",
            "▀ █  ",
            "  █  ",
            "  █  ",
            "█████"
        ),
        '2' to listOf(
            "▄███▄",
            "    █",
            "▄███▀",
            "█    ",
            "█████"
        ),
        '3' to listOf(
            "▄███▄",
            "    █",
            " ▀██▄",
            "    █",
            "▀███▀"
        ),
        '4' to listOf(
            "█   █",
            "█   █",
            "▀████",
            "    █",
            "    █"
        ),
        '5' to listOf(
            "█████",
            "█    ",
            "████▄",
            "    █",
            "▀███▀"
        ),
        '6' to listOf(
            "▄███▄",
            "█    ",
            "████▄",
            "█   █",
            "▀███▀"
        ),
        '7' to listOf(
            "█████",
            "   █ ",
            "  █  ",
            " █   ",
            " █   "
        ),
        '8' to listOf(
            "▄███▄",
            "█   █",
            "▄███▄",
            "█   █",
            "▀███▀"
        ),
        '9' to listOf(
            "▄███▄",
            "█   █",
            "▀████",
            "    █",
            "▀███▀"
        ),
        ':' to listOf(
            "  ",
            "██",
            "  ",
            "██",
            "  "
        ),
        ' ' to listOf(
            "  ",
            "  ",
            "  ",
            "  ",
            "  "
        )
    )

    private val slimGlyphs: Map<Char, List<String>> = mapOf(
        '0' to listOf(
            "┌─┐",
            "│ │",
            "└─┘"
        ),
        '1' to listOf(
            " ┐ ",
            " │ ",
            " ┴ "
        ),
        '2' to listOf(
            "┌─┐",
            "┌─┘",
            "└─┘"
        ),
        '3' to listOf(
            "┌─┐",
            " ─┤",
            "└─┘"
        ),
        '4' to listOf(
            "╷ ╷",
            "└─┤",
            "  ╵"
        ),
        '5' to listOf(
            "┌─┐",
            "└─┐",
            "└─┘"
        ),
        '6' to listOf(
            "┌─┐",
            "├─┐",
            "└─┘"
        ),
        '7' to listOf(
            "┌─┐",
            "  │",
            "  ╵"
        ),
        '8' to listOf(
            "┌─┐",
            "├─┤",
            "└─┘"
        ),
        '9' to listOf(
            "┌─┐",
            "└─┤",
            "└─┘"
        ),
        ':' to listOf(
            " ",
            "·",
            "·"
        ),
        ' ' to listOf(
            " ",
            " ",
            " "
        )
    )

    private val classicGlyphs: Map<Char, List<String>> = mapOf(
        '0' to listOf(
            " ### ",
            "#   #",
            "#   #",
            "#   #",
            " ### "
        ),
        '1' to listOf(
            "  #  ",
            " ##  ",
            "  #  ",
            "  #  ",
            "#####"
        ),
        '2' to listOf(
            " ### ",
            "#   #",
            "  ## ",
            " #   ",
            "#####"
        ),
        '3' to listOf(
            "#### ",
            "    #",
            " ### ",
            "    #",
            "#### "
        ),
        '4' to listOf(
            "#   #",
            "#   #",
            "#####",
            "    #",
            "    #"
        ),
        '5' to listOf(
            "#####",
            "#    ",
            "#### ",
            "    #",
            "#### "
        ),
        '6' to listOf(
            " ### ",
            "#    ",
            "#### ",
            "#   #",
            " ### "
        ),
        '7' to listOf(
            "#####",
            "   # ",
            "  #  ",
            " #   ",
            " #   "
        ),
        '8' to listOf(
            " ### ",
            "#   #",
            " ### ",
            "#   #",
            " ### "
        ),
        '9' to listOf(
            " ### ",
            "#   #",
            " ####",
            "    #",
            " ### "
        ),
        ':' to listOf(
            "  ",
            "##",
            "  ",
            "##",
            "  "
        ),
        ' ' to listOf(
            "  ",
            "  ",
            "  ",
            "  ",
            "  "
        )
    )

    fun glyphMap(font: AsciiDigitFont): Map<Char, List<String>> = when (font) {
        AsciiDigitFont.BLOCK -> blockGlyphs
        AsciiDigitFont.SLIM -> slimGlyphs
        AsciiDigitFont.CLASSIC -> classicGlyphs
    }

    fun renderText(text: String, font: AsciiDigitFont, spacing: Int = 1): List<String> {
        val glyphs = glyphMap(font)
        val fallback = glyphs[' '] ?: List(font.rows) { "  " }
        val gap = " ".repeat(spacing.coerceAtLeast(0))
        val builders = Array(font.rows) { StringBuilder() }

        for ((index, ch) in text.withIndex()) {
            val glyph = glyphs[ch] ?: fallback
            if (index > 0 && spacing > 0) {
                for (r in 0 until font.rows) {
                    builders[r].append(gap)
                }
            }
            for (r in 0 until font.rows) {
                builders[r].append(glyph[r])
            }
        }
        return builders.map { it.toString() }
    }
}
