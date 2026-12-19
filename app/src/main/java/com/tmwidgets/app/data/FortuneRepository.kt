package com.tmwidgets.app.data

import android.content.Context
import com.tmwidgets.app.model.FortuneSnapshot
import com.tmwidgets.app.model.WidgetConfig

class FortuneRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCurrentSnapshot(widgetId: Int, config: WidgetConfig): FortuneSnapshot {
        if (config.fortuneCustomMode && config.fortuneCustomNote.isNotBlank()) {
            return FortuneSnapshot(
                text = config.fortuneCustomNote.trim(),
                author = config.customUserHost.trim().takeIf { it.isNotEmpty() },
                mascot = config.fortuneMascot
            )
        }
        val idx = prefs.getInt(indexKey(widgetId), 0).mod(quotes.size)
        val (text, author) = quotes[idx]
        return FortuneSnapshot(text = text, author = author, mascot = config.fortuneMascot)
    }

    fun nextQuote(widgetId: Int): Int {
        val next = (prefs.getInt(indexKey(widgetId), 0) + 1).mod(quotes.size)
        prefs.edit().putInt(indexKey(widgetId), next).apply()
        return next
    }

    private fun indexKey(widgetId: Int): String = "fortune_idx_$widgetId"

    companion object {
        private const val PREFS_NAME = "tmwidgets_fortune_prefs"

        private val quotes: List<Pair<String, String>> = listOf(
            "Talk is cheap. Show me the code." to "Linus Torvalds",
            "Make it work, make it right, make it fast." to "Kent Beck",
            "Simplicity is prerequisite for reliability." to "E. W. Dijkstra",
            "Works on my machine — then we ship your machine." to "devops",
            "First, solve the problem. Then, write the code." to "John Johnson",
            "Read the man pages. They are shorter than debugging." to "unix",
            "There is no cloud, just someone else's computer." to "fsf",
            "Premature optimization is the root of all evil." to "Donald Knuth",
            "Хороший код — лучшая документация." to "Steve McConnell",
            "Любую задачу можно решить ещё одним уровнем абстракции." to "David Wheeler",
            "git commit -m 'fixed everything forever'" to "history",
            "sudo make me a sandwich." to "xkcd #149",
            "Debugging is like being a detective in your own crime." to "dev",
            "Done is better than perfect." to "sh",
            "Automate the boring stuff before lunch." to "sysadmin",
            "Weeks of coding can save you hours of planning." to "proverb",
            "Keep calm and check the logs." to "sre",
            "Programs must be written for people to read." to "Abelson & Sussman",
            "Delete unused code. It feels like cleaning your room." to "clean",
            "One more coffee and the architecture will click." to "00:47 AM",
            "Never deploy on Friday unless you love Monday surprises." to "ops",
            "grep -rn TODO . — это план на выходные." to "shell",
            "A good terminal feels like home." to "tui",
            "Test in production? Bold strategy." to "ci/cd",
            "Small functions, clear names, calm mind." to "craft",
            "Cache invalidation and naming things remain hard." to "Phil Karlton",
            "RTFM — Read The Fine Manual." to "unix",
            "rm -rf node_modules — универсальный ресет кармы." to "js",
            "Семь раз проверь git status, один раз git push." to "git",
            "Perfection is achieved when nothing more can be removed." to "Saint-Exupery",
            "Every expert was once stuck on a missing semicolon." to "lore",
            "Focus on one task. Finish it cleanly." to "pomodoro",
            "Logs don't lie. Assumptions do." to "debug",
            "Less chrome, more signal." to "minimal",
            "Exit code 0 is the sweetest poem." to "bash",
            "Stay curious and build things that delight." to "tmwidgets"
        )
    }
}
