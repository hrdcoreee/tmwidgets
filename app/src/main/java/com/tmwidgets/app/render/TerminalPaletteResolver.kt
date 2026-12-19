package com.tmwidgets.app.render

import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.ResolvedTerminalPalette
import com.tmwidgets.app.tui.TerminalTheme

object TerminalPaletteResolver {

    fun resolve(context: Context, config: WidgetConfig): ResolvedTerminalPalette {
        return when (config.theme) {
            TerminalTheme.CUSTOM -> config.customPalette.toResolvedPalette()
            TerminalTheme.DYNAMIC -> resolveDynamic(context)
            else -> config.theme.toResolvedPalette()
        }
    }

    private fun resolveDynamic(context: Context): ResolvedTerminalPalette {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return TerminalTheme.DRACULA.toResolvedPalette()
        }
        return runCatching {
            ResolvedTerminalPalette(
                background = ContextCompat.getColor(context, android.R.color.system_neutral1_900),
                surface = ContextCompat.getColor(context, android.R.color.system_neutral1_800),
                primary = ContextCompat.getColor(context, android.R.color.system_neutral1_50),
                accent = ContextCompat.getColor(context, android.R.color.system_accent1_200),
                secondary = ContextCompat.getColor(context, android.R.color.system_accent2_200),
                muted = ContextCompat.getColor(context, android.R.color.system_neutral2_400),
                border = ContextCompat.getColor(context, android.R.color.system_accent1_400),
                warning = 0xFFF5C76B.toInt(),
                danger = 0xFFFF6B6B.toInt(),
                prompt = ContextCompat.getColor(context, android.R.color.system_accent3_200),
                highlight = ContextCompat.getColor(context, android.R.color.system_accent1_100)
            )
        }.getOrElse { TerminalTheme.DRACULA.toResolvedPalette() }
    }
}
