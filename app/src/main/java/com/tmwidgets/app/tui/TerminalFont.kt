package com.tmwidgets.app.tui

enum class TerminalFont(val id: String, val displayName: String) {
    SYSTEM(id = "system", displayName = "Системный"),
    JETBRAINS_MONO(id = "jetbrains_mono", displayName = "JetBrains Mono"),
    FIRA_CODE(id = "fira_code", displayName = "Fira Code"),
    IBM_PLEX_MONO(id = "ibm_plex_mono", displayName = "IBM Plex Mono"),
    VT323(id = "vt323", displayName = "VT323 Retro");

    fun displayName(isRussian: Boolean): String =
        if (this == SYSTEM && !isRussian) "System" else displayName

    companion object {
        fun fromId(id: String?): TerminalFont =
            entries.firstOrNull { it.id == id } ?: JETBRAINS_MONO
    }
}
