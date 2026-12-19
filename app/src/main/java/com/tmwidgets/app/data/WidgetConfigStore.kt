package com.tmwidgets.app.data

import android.content.Context
import android.content.SharedPreferences
import com.tmwidgets.app.model.AsciiMascot
import com.tmwidgets.app.model.FontScalePreset
import com.tmwidgets.app.model.SystemLayoutMode
import com.tmwidgets.app.model.TapAction
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.model.WidgetType
import com.tmwidgets.app.tui.AsciiDigitFont
import com.tmwidgets.app.tui.BarStyle
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.CustomPaletteColors
import com.tmwidgets.app.tui.TerminalFont
import com.tmwidgets.app.tui.TerminalTheme
import org.json.JSONObject

class WidgetConfigStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDefaultConfig(type: WidgetType): WidgetConfig {
        val raw = prefs.getString(defaultKey(type), null)
        return raw?.let { decode(it, baseDefaultFor(type)) } ?: baseDefaultFor(type)
    }

    fun saveDefaultConfig(type: WidgetType, config: WidgetConfig) {
        prefs.edit().putString(defaultKey(type), encode(config)).apply()
    }

    fun getWidgetConfig(appWidgetId: Int, type: WidgetType): WidgetConfig {
        val raw = prefs.getString(widgetKey(appWidgetId), null)
        val fallback = getDefaultConfig(type)
        return raw?.let { decode(it, fallback) } ?: fallback
    }

    fun saveWidgetConfig(appWidgetId: Int, config: WidgetConfig) {
        prefs.edit().putString(widgetKey(appWidgetId), encode(config)).apply()
    }

    fun deleteWidgetConfig(appWidgetId: Int) {
        prefs.edit().remove(widgetKey(appWidgetId)).apply()
    }

    fun applyStyleToAll(
        activeWidgets: List<Pair<Int, WidgetType>>,
        theme: TerminalTheme,
        borderStyle: BorderStyle,
        opacity: Float,
        fontScale: FontScalePreset,
        terminalFont: TerminalFont,
        crtEnabled: Boolean,
        crtScanlines: Boolean,
        crtGlow: Boolean,
        customPalette: CustomPaletteColors
    ) {
        val clampedOpacity = opacity.coerceIn(0f, 1f)
        val editor = prefs.edit()
        for (type in WidgetType.entries) {
            val updated = getDefaultConfig(type).copy(
                theme = theme,
                borderStyle = borderStyle,
                backgroundOpacity = clampedOpacity,
                fontScale = fontScale,
                terminalFont = terminalFont,
                crtEnabled = crtEnabled,
                crtScanlines = crtScanlines,
                crtGlow = crtGlow,
                customPalette = customPalette
            )
            editor.putString(defaultKey(type), encode(updated))
        }
        for ((id, type) in activeWidgets) {
            val updated = getWidgetConfig(id, type).copy(
                theme = theme,
                borderStyle = borderStyle,
                backgroundOpacity = clampedOpacity,
                fontScale = fontScale,
                terminalFont = terminalFont,
                crtEnabled = crtEnabled,
                crtScanlines = crtScanlines,
                crtGlow = crtGlow,
                customPalette = customPalette
            )
            editor.putString(widgetKey(id), encode(updated))
        }
        editor.apply()
    }

    private fun baseDefaultFor(type: WidgetType): WidgetConfig = when (type) {
        WidgetType.CLOCK -> WidgetConfig(
            theme = TerminalTheme.GREEN,
            terminalFont = TerminalFont.JETBRAINS_MONO,
            digitFont = AsciiDigitFont.BLOCK,
            use24Hour = true,
            showDayProgress = true,
            showDateAndUptime = true,
            showPromptLine = true
        )
        WidgetType.SYSTEM_MONITOR -> WidgetConfig(
            theme = TerminalTheme.GREEN,
            terminalFont = TerminalFont.JETBRAINS_MONO,
            systemLayout = SystemLayoutMode.HTOP,
            barStyle = BarStyle.BLOCKS
        )
        WidgetType.CALENDAR -> WidgetConfig(
            theme = TerminalTheme.TOKYO_NIGHT,
            terminalFont = TerminalFont.JETBRAINS_MONO,
            borderStyle = BorderStyle.ROUNDED,
            calendarMondayStart = true,
            calendarRussianHeaders = AppLanguageStore.isRussian(appContext)
        )
        WidgetType.WEATHER -> WidgetConfig(
            theme = TerminalTheme.CATPPUCCIN,
            terminalFont = TerminalFont.JETBRAINS_MONO,
            borderStyle = BorderStyle.ROUNDED,
            weatherCity = "Moscow"
        )
        WidgetType.TODO -> WidgetConfig(
            theme = TerminalTheme.GRUVBOX,
            terminalFont = TerminalFont.IBM_PLEX_MONO,
            borderStyle = BorderStyle.SINGLE,
            todoMaxItems = 6,
            todoShowCompleted = true
        )
        WidgetType.POMODORO -> WidgetConfig(
            theme = TerminalTheme.AMBER,
            terminalFont = TerminalFont.VT323,
            borderStyle = BorderStyle.DOUBLE,
            digitFont = AsciiDigitFont.SLIM,
            pomodoroWorkMinutes = 25,
            pomodoroBreakMinutes = 5
        )
        WidgetType.MEDIA -> WidgetConfig(
            theme = TerminalTheme.CYBERPUNK,
            terminalFont = TerminalFont.FIRA_CODE,
            borderStyle = BorderStyle.ROUNDED,
            mediaShowVisualizer = true
        )
        WidgetType.FORTUNE -> WidgetConfig(
            theme = TerminalTheme.GREEN,
            terminalFont = TerminalFont.IBM_PLEX_MONO,
            borderStyle = BorderStyle.ASCII,
            fortuneMascot = AsciiMascot.COW
        )
        WidgetType.PING -> WidgetConfig(
            theme = TerminalTheme.NORD,
            terminalFont = TerminalFont.JETBRAINS_MONO,
            borderStyle = BorderStyle.SINGLE,
            pingHosts = "1.1.1.1, 8.8.8.8, github.com"
        )
        WidgetType.GITHUB -> WidgetConfig(
            theme = TerminalTheme.DRACULA,
            terminalFont = TerminalFont.JETBRAINS_MONO,
            borderStyle = BorderStyle.ROUNDED,
            githubUsername = "torvalds"
        )
    }

    private fun encode(config: WidgetConfig): String = JSONObject().apply {
        put("theme", config.theme.id)
        put("borderStyle", config.borderStyle.id)
        put("backgroundOpacity", config.backgroundOpacity.toDouble())
        put("fontScale", config.fontScale.id)
        put("showHeader", config.showHeader)
        put("tapAction", config.tapAction.id)

        put("terminalFont", config.terminalFont.id)
        put("crtEnabled", config.crtEnabled)
        put("crtScanlines", config.crtScanlines)
        put("crtGlow", config.crtGlow)
        put("customBg", config.customPalette.background)
        put("customPrimary", config.customPalette.primary)
        put("customAccent", config.customPalette.accent)
        put("customBorder", config.customPalette.border)
        put("customUserHost", config.customUserHost)
        put("customFooter", config.customFooter)
        put("customNeofetchArt", config.customNeofetchArt)

        put("digitFont", config.digitFont.id)
        put("use24Hour", config.use24Hour)
        put("showDayProgress", config.showDayProgress)
        put("showDateAndUptime", config.showDateAndUptime)
        put("showPromptLine", config.showPromptLine)

        put("systemLayout", config.systemLayout.id)
        put("barStyle", config.barStyle.id)
        put("showBattery", config.showBattery)
        put("showRam", config.showRam)
        put("showStorage", config.showStorage)
        put("showNetwork", config.showNetwork)
        put("showUptime", config.showUptime)

        put("calendarMondayStart", config.calendarMondayStart)
        put("calendarRussianHeaders", config.calendarRussianHeaders)
        put("countdownLabel", config.countdownLabel)
        put("countdownDateIso", config.countdownDateIso)

        put("weatherCity", config.weatherCity)
        put("weatherUseFahrenheit", config.weatherUseFahrenheit)

        put("todoMaxItems", config.todoMaxItems)
        put("todoShowCompleted", config.todoShowCompleted)

        put("pomodoroWorkMinutes", config.pomodoroWorkMinutes)
        put("pomodoroBreakMinutes", config.pomodoroBreakMinutes)

        put("mediaShowVisualizer", config.mediaShowVisualizer)

        put("fortuneMascot", config.fortuneMascot.id)
        put("fortuneCustomMode", config.fortuneCustomMode)
        put("fortuneCustomNote", config.fortuneCustomNote)

        put("pingHosts", config.pingHosts)
        put("githubUsername", config.githubUsername)
    }.toString()

    private fun decode(raw: String, fallback: WidgetConfig): WidgetConfig = runCatching {
        val json = JSONObject(raw)
        val defaultPalette = fallback.customPalette
        WidgetConfig(
            theme = TerminalTheme.fromId(json.optString("theme", fallback.theme.id)),
            borderStyle = BorderStyle.fromId(json.optString("borderStyle", fallback.borderStyle.id)),
            backgroundOpacity = json.optDouble("backgroundOpacity", fallback.backgroundOpacity.toDouble())
                .toFloat().coerceIn(0f, 1f),
            fontScale = FontScalePreset.fromId(json.optString("fontScale", fallback.fontScale.id)),
            showHeader = json.optBoolean("showHeader", fallback.showHeader),
            tapAction = TapAction.fromId(json.optString("tapAction", fallback.tapAction.id)),

            terminalFont = TerminalFont.fromId(json.optString("terminalFont", fallback.terminalFont.id)),
            crtEnabled = json.optBoolean("crtEnabled", fallback.crtEnabled),
            crtScanlines = json.optBoolean("crtScanlines", fallback.crtScanlines),
            crtGlow = json.optBoolean("crtGlow", fallback.crtGlow),
            customPalette = CustomPaletteColors(
                background = json.optInt("customBg", defaultPalette.background),
                primary = json.optInt("customPrimary", defaultPalette.primary),
                accent = json.optInt("customAccent", defaultPalette.accent),
                border = json.optInt("customBorder", defaultPalette.border)
            ),
            customUserHost = json.optString("customUserHost", fallback.customUserHost),
            customFooter = json.optString("customFooter", fallback.customFooter),
            customNeofetchArt = json.optString("customNeofetchArt", fallback.customNeofetchArt),

            digitFont = AsciiDigitFont.fromId(json.optString("digitFont", fallback.digitFont.id)),
            use24Hour = json.optBoolean("use24Hour", fallback.use24Hour),
            showDayProgress = json.optBoolean("showDayProgress", fallback.showDayProgress),
            showDateAndUptime = json.optBoolean("showDateAndUptime", fallback.showDateAndUptime),
            showPromptLine = json.optBoolean("showPromptLine", fallback.showPromptLine),

            systemLayout = SystemLayoutMode.fromId(json.optString("systemLayout", fallback.systemLayout.id)),
            barStyle = BarStyle.fromId(json.optString("barStyle", fallback.barStyle.id)),
            showBattery = json.optBoolean("showBattery", fallback.showBattery),
            showRam = json.optBoolean("showRam", fallback.showRam),
            showStorage = json.optBoolean("showStorage", fallback.showStorage),
            showNetwork = json.optBoolean("showNetwork", fallback.showNetwork),
            showUptime = json.optBoolean("showUptime", fallback.showUptime),

            calendarMondayStart = json.optBoolean("calendarMondayStart", fallback.calendarMondayStart),
            calendarRussianHeaders = json.optBoolean("calendarRussianHeaders", fallback.calendarRussianHeaders),
            countdownLabel = json.optString("countdownLabel", fallback.countdownLabel),
            countdownDateIso = json.optString("countdownDateIso", fallback.countdownDateIso),

            weatherCity = json.optString("weatherCity", fallback.weatherCity),
            weatherUseFahrenheit = json.optBoolean("weatherUseFahrenheit", fallback.weatherUseFahrenheit),

            todoMaxItems = json.optInt("todoMaxItems", fallback.todoMaxItems).coerceIn(1, 10),
            todoShowCompleted = json.optBoolean("todoShowCompleted", fallback.todoShowCompleted),

            pomodoroWorkMinutes = json.optInt("pomodoroWorkMinutes", fallback.pomodoroWorkMinutes).coerceIn(1, 120),
            pomodoroBreakMinutes = json.optInt("pomodoroBreakMinutes", fallback.pomodoroBreakMinutes).coerceIn(1, 60),

            mediaShowVisualizer = json.optBoolean("mediaShowVisualizer", fallback.mediaShowVisualizer),

            fortuneMascot = AsciiMascot.fromId(json.optString("fortuneMascot", fallback.fortuneMascot.id)),
            fortuneCustomMode = json.optBoolean("fortuneCustomMode", fallback.fortuneCustomMode),
            fortuneCustomNote = json.optString("fortuneCustomNote", fallback.fortuneCustomNote),

            pingHosts = json.optString("pingHosts", fallback.pingHosts),
            githubUsername = json.optString("githubUsername", fallback.githubUsername)
        )
    }.getOrDefault(fallback)

    private fun defaultKey(type: WidgetType): String = "default_${type.id}"
    private fun widgetKey(appWidgetId: Int): String = "widget_$appWidgetId"

    companion object {
        private const val PREFS_NAME = "tmwidgets_prefs"
    }
}
