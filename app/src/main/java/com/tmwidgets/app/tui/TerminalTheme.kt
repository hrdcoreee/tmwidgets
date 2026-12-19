package com.tmwidgets.app.tui

import kotlin.math.roundToInt

enum class TerminalColorRole {
    PRIMARY,
    ACCENT,
    SECONDARY,
    MUTED,
    BORDER,
    WARNING,
    DANGER,
    PROMPT,
    HIGHLIGHT
}

data class ResolvedTerminalPalette(
    val background: Int,
    val surface: Int,
    val primary: Int,
    val accent: Int,
    val secondary: Int,
    val muted: Int,
    val border: Int,
    val warning: Int,
    val danger: Int,
    val prompt: Int,
    val highlight: Int
) {
    fun colorFor(role: TerminalColorRole): Int = when (role) {
        TerminalColorRole.PRIMARY -> primary
        TerminalColorRole.ACCENT -> accent
        TerminalColorRole.SECONDARY -> secondary
        TerminalColorRole.MUTED -> muted
        TerminalColorRole.BORDER -> border
        TerminalColorRole.WARNING -> warning
        TerminalColorRole.DANGER -> danger
        TerminalColorRole.PROMPT -> prompt
        TerminalColorRole.HIGHLIGHT -> highlight
    }
}

data class CustomPaletteColors(
    val background: Int = 0xFF0E141B.toInt(),
    val primary: Int = 0xFFE6EDF3.toInt(),
    val accent: Int = 0xFF00E5FF.toInt(),
    val border: Int = 0xFF2D4059.toInt()
) {
    fun toResolvedPalette(): ResolvedTerminalPalette {
        val surface = blendColors(background, primary, 0.08f)
        val muted = blendColors(background, primary, 0.45f)
        val secondary = blendColors(primary, accent, 0.45f)
        val prompt = accent
        val highlight = blendColors(accent, 0xFFFFFFFF.toInt(), 0.3f)
        return ResolvedTerminalPalette(
            background = background,
            surface = surface,
            primary = primary,
            accent = accent,
            secondary = secondary,
            muted = muted,
            border = border,
            warning = 0xFFF5C76B.toInt(),
            danger = 0xFFFF6B6B.toInt(),
            prompt = prompt,
            highlight = highlight
        )
    }

    private fun blendColors(base: Int, target: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val r = (((base ushr 16) and 0xFF) * inv + ((target ushr 16) and 0xFF) * t).roundToInt().coerceIn(0, 255)
        val g = (((base ushr 8) and 0xFF) * inv + ((target ushr 8) and 0xFF) * t).roundToInt().coerceIn(0, 255)
        val b = ((base and 0xFF) * inv + (target and 0xFF) * t).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

enum class TerminalTheme(
    val id: String,
    val displayName: String,
    val background: Int,
    val surface: Int,
    val primary: Int,
    val accent: Int,
    val secondary: Int,
    val muted: Int,
    val border: Int,
    val warning: Int,
    val danger: Int,
    val prompt: Int,
    val highlight: Int
) {
    GREEN(
        id = "green",
        displayName = "Phosphor Green",
        background = 0xFF091009.toInt(),
        surface = 0xFF111C11.toInt(),
        primary = 0xFF33FF33.toInt(),
        accent = 0xFF8CFF8C.toInt(),
        secondary = 0xFF24CC24.toInt(),
        muted = 0xFF1F6B1F.toInt(),
        border = 0xFF289428.toInt(),
        warning = 0xFFD4FF33.toInt(),
        danger = 0xFFFF5555.toInt(),
        prompt = 0xFF5CFF5C.toInt(),
        highlight = 0xFFB8FFB8.toInt()
    ),
    AMBER(
        id = "amber",
        displayName = "Amber CRT",
        background = 0xFF120C04.toInt(),
        surface = 0xFF1E1508.toInt(),
        primary = 0xFFFFB000.toInt(),
        accent = 0xFFFFD966.toInt(),
        secondary = 0xFFE09100.toInt(),
        muted = 0xFF7D5200.toInt(),
        border = 0xFFA66D00.toInt(),
        warning = 0xFFFFE066.toInt(),
        danger = 0xFFFF5C33.toInt(),
        prompt = 0xFFFFC940.toInt(),
        highlight = 0xFFFFF0B3.toInt()
    ),
    DRACULA(
        id = "dracula",
        displayName = "Dracula",
        background = 0xFF282A36.toInt(),
        surface = 0xFF343746.toInt(),
        primary = 0xFFF8F8F2.toInt(),
        accent = 0xFFBD93F9.toInt(),
        secondary = 0xFF8BE9FD.toInt(),
        muted = 0xFF6272A4.toInt(),
        border = 0xFF6272A4.toInt(),
        warning = 0xFFF1FA8C.toInt(),
        danger = 0xFFFF5555.toInt(),
        prompt = 0xFF50FA7B.toInt(),
        highlight = 0xFFFF79C6.toInt()
    ),
    GRUVBOX(
        id = "gruvbox",
        displayName = "Gruvbox",
        background = 0xFF282828.toInt(),
        surface = 0xFF3C3836.toInt(),
        primary = 0xFFEBDBB2.toInt(),
        accent = 0xFFB8BB26.toInt(),
        secondary = 0xFF83A598.toInt(),
        muted = 0xFF928374.toInt(),
        border = 0xFF665C54.toInt(),
        warning = 0xFFFABD2F.toInt(),
        danger = 0xFFFB4934.toInt(),
        prompt = 0xFFFE8019.toInt(),
        highlight = 0xFFD3869B.toInt()
    ),
    MONOCHROME(
        id = "monochrome",
        displayName = "Monochrome",
        background = 0xFF0D0D0D.toInt(),
        surface = 0xFF1A1A1A.toInt(),
        primary = 0xFFF0F0F0.toInt(),
        accent = 0xFFFFFFFF.toInt(),
        secondary = 0xFFC8C8C8.toInt(),
        muted = 0xFF737373.toInt(),
        border = 0xFF595959.toInt(),
        warning = 0xFFD9D9D9.toInt(),
        danger = 0xFFFFFFFF.toInt(),
        prompt = 0xFFE0E0E0.toInt(),
        highlight = 0xFFFFFFFF.toInt()
    ),
    TOKYO_NIGHT(
        id = "tokyo_night",
        displayName = "Tokyo Night",
        background = 0xFF1A1B26.toInt(),
        surface = 0xFF24283B.toInt(),
        primary = 0xFFC0CAF5.toInt(),
        accent = 0xFF7AA2F7.toInt(),
        secondary = 0xFF7DCFFF.toInt(),
        muted = 0xFF565F89.toInt(),
        border = 0xFF414868.toInt(),
        warning = 0xFFE0AF68.toInt(),
        danger = 0xFFF7768E.toInt(),
        prompt = 0xFF9ECE6A.toInt(),
        highlight = 0xFFBB9AF7.toInt()
    ),
    CATPPUCCIN(
        id = "catppuccin",
        displayName = "Catppuccin",
        background = 0xFF1E1E2E.toInt(),
        surface = 0xFF313244.toInt(),
        primary = 0xFFCDD6F4.toInt(),
        accent = 0xFFCBA6F7.toInt(),
        secondary = 0xFF89DCEB.toInt(),
        muted = 0xFF6C7086.toInt(),
        border = 0xFF585B70.toInt(),
        warning = 0xFFF9E2AF.toInt(),
        danger = 0xFFF38BA8.toInt(),
        prompt = 0xFFA6E3A1.toInt(),
        highlight = 0xFFF5C2E7.toInt()
    ),
    NORD(
        id = "nord",
        displayName = "Nord",
        background = 0xFF2E3440.toInt(),
        surface = 0xFF3B4252.toInt(),
        primary = 0xFFECEFF4.toInt(),
        accent = 0xFF88C0D0.toInt(),
        secondary = 0xFF81A1C1.toInt(),
        muted = 0xFF616E88.toInt(),
        border = 0xFF4C566A.toInt(),
        warning = 0xFFEBCB8B.toInt(),
        danger = 0xFFBF616A.toInt(),
        prompt = 0xFFA3BE8C.toInt(),
        highlight = 0xFFB48EAD.toInt()
    ),
    SOLARIZED_DARK(
        id = "solarized",
        displayName = "Solarized",
        background = 0xFF002B36.toInt(),
        surface = 0xFF073642.toInt(),
        primary = 0xFF93A1A1.toInt(),
        accent = 0xFF268BD2.toInt(),
        secondary = 0xFF2AA198.toInt(),
        muted = 0xFF586E75.toInt(),
        border = 0xFF586E75.toInt(),
        warning = 0xFFB58900.toInt(),
        danger = 0xFFDC322F.toInt(),
        prompt = 0xFF859900.toInt(),
        highlight = 0xFFD33682.toInt()
    ),
    CYBERPUNK(
        id = "cyberpunk",
        displayName = "Cyberpunk",
        background = 0xFF0B0614.toInt(),
        surface = 0xFF1A0D2E.toInt(),
        primary = 0xFFE0FFFF.toInt(),
        accent = 0xFF00F0FF.toInt(),
        secondary = 0xFFFCEE09.toInt(),
        muted = 0xFF7B4B94.toInt(),
        border = 0xFFFF007F.toInt(),
        warning = 0xFFFCEE09.toInt(),
        danger = 0xFFFF2A6D.toInt(),
        prompt = 0xFF05FFA1.toInt(),
        highlight = 0xFFFF71CE.toInt()
    ),
    DYNAMIC(
        id = "dynamic",
        displayName = "Material You",
        background = 0xFF1C1B1F.toInt(),
        surface = 0xFF2B2930.toInt(),
        primary = 0xFFE6E1E5.toInt(),
        accent = 0xFFD0BCFF.toInt(),
        secondary = 0xFFCCC2DC.toInt(),
        muted = 0xFF938F99.toInt(),
        border = 0xFF7A757F.toInt(),
        warning = 0xFFF5C76B.toInt(),
        danger = 0xFFFF6B6B.toInt(),
        prompt = 0xFFEFB8C8.toInt(),
        highlight = 0xFFEADDFF.toInt()
    ),
    CUSTOM(
        id = "custom",
        displayName = "Своя палитра",
        background = 0xFF0E141B.toInt(),
        surface = 0xFF17212B.toInt(),
        primary = 0xFFE6EDF3.toInt(),
        accent = 0xFF00E5FF.toInt(),
        secondary = 0xFF7CE8FF.toInt(),
        muted = 0xFF6E7681.toInt(),
        border = 0xFF2D4059.toInt(),
        warning = 0xFFF5C76B.toInt(),
        danger = 0xFFFF6B6B.toInt(),
        prompt = 0xFF00E5FF.toInt(),
        highlight = 0xFFA5F3FF.toInt()
    );

    fun displayName(isRussian: Boolean): String =
        if (this == CUSTOM && !isRussian) "Custom" else displayName

    fun colorFor(role: TerminalColorRole): Int = when (role) {
        TerminalColorRole.PRIMARY -> primary
        TerminalColorRole.ACCENT -> accent
        TerminalColorRole.SECONDARY -> secondary
        TerminalColorRole.MUTED -> muted
        TerminalColorRole.BORDER -> border
        TerminalColorRole.WARNING -> warning
        TerminalColorRole.DANGER -> danger
        TerminalColorRole.PROMPT -> prompt
        TerminalColorRole.HIGHLIGHT -> highlight
    }

    fun toResolvedPalette(): ResolvedTerminalPalette = ResolvedTerminalPalette(
        background = background,
        surface = surface,
        primary = primary,
        accent = accent,
        secondary = secondary,
        muted = muted,
        border = border,
        warning = warning,
        danger = danger,
        prompt = prompt,
        highlight = highlight
    )

    companion object {
        fun fromId(id: String?): TerminalTheme =
            entries.firstOrNull { it.id == id } ?: GREEN
    }
}
