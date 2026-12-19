package com.tmwidgets.app.model

enum class WidgetCategory(val label: String, val labelEn: String) {
    ALL("Все", "All"),
    TIME("Время", "Time"),
    SYSTEM("Система", "System"),
    TOOLS("Инструменты", "Tools"),
    NETWORK("Сеть", "Network");

    fun label(isRussian: Boolean): String = if (isRussian) label else labelEn
}

enum class WidgetType(
    val id: String,
    val displayName: String,
    val displayNameEn: String,
    val subtitle: String,
    val subtitleEn: String,
    val category: WidgetCategory,
    val hasControlsBar: Boolean = false
) {
    CLOCK(
        id = "clock",
        displayName = "ASCII Часы",
        displayNameEn = "ASCII Clock",
        subtitle = "Крупные цифры, дата, аптайм и прогресс дня",
        subtitleEn = "Large ASCII digits, date, uptime, and day progress",
        category = WidgetCategory.TIME
    ),
    SYSTEM_MONITOR(
        id = "sysmon",
        displayName = "Системный монитор",
        displayNameEn = "System Monitor",
        subtitle = "htop / neofetch: батарея, RAM, память, сеть",
        subtitleEn = "htop / neofetch: battery, RAM, storage, network",
        category = WidgetCategory.SYSTEM
    ),
    CALENDAR(
        id = "calendar",
        displayName = "Календарь (cal)",
        displayNameEn = "Calendar (cal)",
        subtitle = "Месяц, выделение today и обратный отсчёт",
        subtitleEn = "Month grid, today highlight, and event countdown",
        category = WidgetCategory.TIME
    ),
    WEATHER(
        id = "weather",
        displayName = "Погода (wttr.in)",
        displayNameEn = "Weather (wttr.in)",
        subtitle = "ASCII-иконки, температура и прогноз (Open-Meteo)",
        subtitleEn = "ASCII weather icons, temperature, and forecast",
        category = WidgetCategory.NETWORK
    ),
    TODO(
        id = "todo",
        displayName = "Задачи (todo.txt)",
        displayNameEn = "Tasks (todo.txt)",
        subtitle = "Интерактивный список дел с отметкой и + задачей",
        subtitleEn = "Interactive checklist with quick toggle and + task",
        category = WidgetCategory.TOOLS,
        hasControlsBar = true
    ),
    POMODORO(
        id = "pomodoro",
        displayName = "Помодоро таймер",
        displayNameEn = "Pomodoro Timer",
        subtitle = "Фокус-таймер WORK/BREAK с кнопками управления",
        subtitleEn = "WORK/BREAK focus timer with inline controls",
        category = WidgetCategory.TIME,
        hasControlsBar = true
    ),
    MEDIA(
        id = "media",
        displayName = "Медиаплеер (cmus)",
        displayNameEn = "Media Player (cmus)",
        subtitle = "Текущий трек, ASCII-эквалайзер и управление",
        subtitleEn = "Current track, ASCII equalizer, and controls",
        category = WidgetCategory.TOOLS,
        hasControlsBar = true
    ),
    FORTUNE(
        id = "fortune",
        displayName = "Fortune | Cowsay",
        displayNameEn = "Fortune | Cowsay",
        subtitle = "IT-цитаты или свои заметки с ASCII-маскотом",
        subtitleEn = "IT quotes or custom notes with an ASCII mascot",
        category = WidgetCategory.TOOLS
    ),
    PING(
        id = "ping",
        displayName = "Ping-монитор",
        displayNameEn = "Ping Monitor",
        subtitle = "Доступность и задержка серверов (TCP RTT)",
        subtitleEn = "Host availability and latency (TCP RTT)",
        category = WidgetCategory.NETWORK
    ),
    GITHUB(
        id = "github",
        displayName = "GitHub граф",
        displayNameEn = "GitHub Graph",
        subtitle = "Тепловая карта коммитов ░▒▓█ и streak",
        subtitleEn = "Commit heatmap in ░▒▓█ blocks and streak",
        category = WidgetCategory.NETWORK
    );

    fun displayName(isRussian: Boolean): String = if (isRussian) displayName else displayNameEn
    fun subtitle(isRussian: Boolean): String = if (isRussian) subtitle else subtitleEn

    companion object {
        fun fromId(id: String?): WidgetType =
            entries.firstOrNull { it.id == id } ?: CLOCK
    }
}
