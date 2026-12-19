package com.tmwidgets.app.model

import com.tmwidgets.app.tui.AsciiDigitFont
import com.tmwidgets.app.tui.BarStyle
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.CustomPaletteColors
import com.tmwidgets.app.tui.TerminalFont
import com.tmwidgets.app.tui.TerminalTheme

enum class SystemLayoutMode(val id: String, val displayName: String, val displayNameEn: String) {
    HTOP(id = "htop", displayName = "htop (шкалы)", displayNameEn = "htop (bars)"),
    NEOFETCH(id = "neofetch", displayName = "neofetch (инфо + лого)", displayNameEn = "neofetch (info + logo)");

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else displayNameEn

    companion object {
        fun fromId(id: String?): SystemLayoutMode =
            entries.firstOrNull { it.id == id } ?: HTOP
    }
}

enum class TapAction(val id: String, val displayName: String, val displayNameEn: String) {
    REFRESH(id = "refresh", displayName = "Обновить виджет", displayNameEn = "Refresh widget"),
    OPEN_APP(id = "open_app", displayName = "Открыть настройки", displayNameEn = "Open settings"),
    OPEN_CLOCK(id = "open_clock", displayName = "Открыть часы", displayNameEn = "Open clock");

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else displayNameEn

    companion object {
        fun fromId(id: String?): TapAction =
            entries.firstOrNull { it.id == id } ?: REFRESH
    }
}

enum class FontScalePreset(val id: String, val displayName: String, val displayNameEn: String, val factor: Float) {
    SMALL(id = "small", displayName = "Мелкий", displayNameEn = "Small", factor = 0.85f),
    NORMAL(id = "normal", displayName = "Обычный", displayNameEn = "Normal", factor = 1.0f),
    LARGE(id = "large", displayName = "Крупный", displayNameEn = "Large", factor = 1.15f);

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else displayNameEn

    companion object {
        fun fromId(id: String?): FontScalePreset =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class AsciiMascot(val id: String, val displayName: String, val displayNameEn: String) {
    COW(id = "cow", displayName = "Коровка", displayNameEn = "Cow"),
    TUX(id = "tux", displayName = "Tux", displayNameEn = "Tux"),
    CAT(id = "cat", displayName = "Кот", displayNameEn = "Cat");

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else displayNameEn

    companion object {
        fun fromId(id: String?): AsciiMascot =
            entries.firstOrNull { it.id == id } ?: COW
    }
}

enum class WeatherCondition(val labelRu: String, val labelEn: String) {
    CLEAR("Ясно", "Clear"),
    PARTLY_CLOUDY("Облачно с проясн.", "Partly cloudy"),
    CLOUDY("Пасмурно", "Overcast"),
    FOG("Туман", "Fog"),
    RAIN("Дождь", "Rain"),
    SNOW("Снег", "Snow"),
    STORM("Гроза", "Thunderstorm");

    fun label(isRussian: Boolean): String = if (isRussian) labelRu else labelEn
}

enum class PomodoroPhase(val label: String) {
    WORK("WORK"),
    BREAK("BREAK")
}

enum class PomodoroRunState {
    IDLE,
    RUNNING,
    PAUSED
}

data class WidgetConfig(
    // Common
    val theme: TerminalTheme = TerminalTheme.GREEN,
    val borderStyle: BorderStyle = BorderStyle.SINGLE,
    val backgroundOpacity: Float = 0.88f,
    val fontScale: FontScalePreset = FontScalePreset.NORMAL,
    val showHeader: Boolean = true,
    val tapAction: TapAction = TapAction.REFRESH,

    // Visual upgrade
    val terminalFont: TerminalFont = TerminalFont.JETBRAINS_MONO,
    val crtEnabled: Boolean = false,
    val crtScanlines: Boolean = true,
    val crtGlow: Boolean = true,
    val customPalette: CustomPaletteColors = CustomPaletteColors(),
    val customUserHost: String = "",
    val customFooter: String = "",
    val customNeofetchArt: String = "",

    // Clock-specific
    val digitFont: AsciiDigitFont = AsciiDigitFont.BLOCK,
    val use24Hour: Boolean = true,
    val showDayProgress: Boolean = true,
    val showDateAndUptime: Boolean = true,
    val showPromptLine: Boolean = true,

    // System Monitor-specific
    val systemLayout: SystemLayoutMode = SystemLayoutMode.HTOP,
    val barStyle: BarStyle = BarStyle.BLOCKS,
    val showBattery: Boolean = true,
    val showRam: Boolean = true,
    val showStorage: Boolean = true,
    val showNetwork: Boolean = true,
    val showUptime: Boolean = true,

    // Calendar-specific
    val calendarMondayStart: Boolean = true,
    val calendarRussianHeaders: Boolean = true,
    val countdownLabel: String = "",
    val countdownDateIso: String = "",

    // Weather-specific
    val weatherCity: String = "Moscow",
    val weatherUseFahrenheit: Boolean = false,

    // Todo-specific
    val todoMaxItems: Int = 6,
    val todoShowCompleted: Boolean = true,

    // Pomodoro-specific
    val pomodoroWorkMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,

    // Media-specific
    val mediaShowVisualizer: Boolean = true,

    // Fortune-specific
    val fortuneMascot: AsciiMascot = AsciiMascot.COW,
    val fortuneCustomMode: Boolean = false,
    val fortuneCustomNote: String = "",

    // Ping-specific
    val pingHosts: String = "1.1.1.1, 8.8.8.8, github.com",

    // GitHub-specific
    val githubUsername: String = "torvalds"
)

data class ClockSnapshot(
    val hour24: Int,
    val minute: Int,
    val dayOfWeekShort: String,
    val dateFormatted: String,
    val dayProgressPercent: Int,
    val uptimeFormatted: String,
    val hostLabel: String
)

data class SystemMetricsSnapshot(
    val hostName: String,
    val deviceModel: String,
    val androidVersion: String,
    val abi: String,
    val uptimeFormatted: String,
    val batteryPercent: Int,
    val batteryCharging: Boolean,
    val batteryTempC: Float?,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val ramPercent: Int,
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val storagePercent: Int,
    val networkType: String,
    val networkDetail: String,
    val updatedAtHm: String
)

data class CalendarSnapshot(
    val year: Int,
    val month: Int,
    val monthLabel: String,
    val todayDay: Int,
    val daysInMonth: Int,
    val firstDayIsoWeekday: Int, // 1 = Monday .. 7 = Sunday
    val weekOfYear: Int,
    val countdownLabel: String? = null,
    val daysUntilCountdown: Long? = null
)

data class WeatherForecastSlot(
    val hourLabel: String,
    val tempDisplay: Int,
    val condition: WeatherCondition
)

data class WeatherSnapshot(
    val city: String,
    val tempDisplay: Int,
    val feelsLikeDisplay: Int,
    val unitSymbol: String, // "°C" or "°F"
    val windKmh: Int,
    val humidityPercent: Int,
    val condition: WeatherCondition,
    val updatedAtHm: String,
    val forecast: List<WeatherForecastSlot> = emptyList(),
    val errorMessage: String? = null
)

data class TodoItem(
    val id: Long,
    val text: String,
    val done: Boolean
)

data class TodoSnapshot(
    val items: List<TodoItem>,
    val totalCount: Int,
    val doneCount: Int
)

data class PomodoroSnapshot(
    val phase: PomodoroPhase,
    val runState: PomodoroRunState,
    val remainingSeconds: Int,
    val totalSeconds: Int,
    val sessionNumber: Int
)

data class MediaSnapshot(
    val title: String,
    val artist: String,
    val sourceApp: String,
    val isPlaying: Boolean,
    val positionSec: Int,
    val durationSec: Int,
    val hasNotificationAccess: Boolean
)

data class FortuneSnapshot(
    val text: String,
    val author: String?,
    val mascot: AsciiMascot
)

data class PingHostResult(
    val host: String,
    val latencyMs: Int?,
    val reachable: Boolean
)

data class PingSnapshot(
    val results: List<PingHostResult>,
    val updatedAtHm: String
)

data class GithubSnapshot(
    val username: String,
    val totalContributions: Int,
    val currentStreakDays: Int,
    /** Chronological daily levels 0..4 (last element is most recent day). */
    val dailyLevels: List<Int>,
    val updatedAtHm: String,
    val errorMessage: String? = null
)
