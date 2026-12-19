package com.tmwidgets.app.render

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.tmwidgets.app.R
import com.tmwidgets.app.tui.TerminalFont
import java.util.concurrent.ConcurrentHashMap

object TerminalFontLoader {

    private val cache = ConcurrentHashMap<TerminalFont, Pair<Typeface, Typeface>>()

    fun load(context: Context, font: TerminalFont): Pair<Typeface, Typeface> {
        cache[font]?.let { return it }
        val appContext = context.applicationContext
        val pair = runCatching {
            when (font) {
                TerminalFont.SYSTEM ->
                    Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL) to
                        Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                TerminalFont.JETBRAINS_MONO -> {
                    val reg = ResourcesCompat.getFont(appContext, R.font.jetbrains_mono_regular)
                        ?: Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                    val bold = ResourcesCompat.getFont(appContext, R.font.jetbrains_mono_bold)
                        ?: Typeface.create(reg, Typeface.BOLD)
                    reg to bold
                }
                TerminalFont.FIRA_CODE -> {
                    val reg = ResourcesCompat.getFont(appContext, R.font.fira_code_regular)
                        ?: Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                    reg to Typeface.create(reg, Typeface.BOLD)
                }
                TerminalFont.IBM_PLEX_MONO -> {
                    val reg = ResourcesCompat.getFont(appContext, R.font.ibm_plex_mono_regular)
                        ?: Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                    val bold = ResourcesCompat.getFont(appContext, R.font.ibm_plex_mono_bold)
                        ?: Typeface.create(reg, Typeface.BOLD)
                    reg to bold
                }
                TerminalFont.VT323 -> {
                    val reg = ResourcesCompat.getFont(appContext, R.font.vt323_regular)
                        ?: Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                    reg to Typeface.create(reg, Typeface.BOLD)
                }
            }
        }.getOrElse {
            Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL) to
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        cache[font] = pair
        return pair
    }
}
