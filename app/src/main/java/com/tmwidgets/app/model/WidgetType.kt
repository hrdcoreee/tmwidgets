package com.tmwidgets.app.model

enum class WidgetCategory(val label: String) {
    ALL("Все"),
    TIME("Время"),
    SYSTEM("Система"),
    TOOLS("Инструменты"),
    NETWORK("Сеть")
}

enum class WidgetType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val category: WidgetCategory,
    val hasControlsBar: Boolean = false
) {
    CLOCK(
        id = "clock",
        displayName = "ASCII Часы",
        subtitle = "Крупные цифры, дата, аптайм и прогресс дня",
        category = WidgetCategory.TIME
    ),
    SYSTEM_MONITOR(
        id = "sysmon",
        displayName = "Системный монитор",
        subtitle = "htop / neofetch: батарея, RAM, память, сеть",
        category = WidgetCategory.SYSTEM
    ),
    CALENDAR(
        id = "calendar",
        displayName = "Календарь (cal)",
        subtitle = "Месяц, выделение today и обратный отсчёт",
        category = WidgetCategory.TIME
    ),
    WEATHER(
        id = "weather",
        displayName = "Погода (wttr.in)",
        subtitle = "ASCII-иконки, температура и прогноз (Open-Meteo)",
        category = WidgetCategory.NETWORK
    ),
    TODO(
        id = "todo",
        displayName = "Задачи (todo.txt)",
        subtitle = "Интерактивный список дел с отметкой и + задачей",
        category = WidgetCategory.TOOLS,
        hasControlsBar = true
    ),
    POMODORO(
        id = "pomodoro",
        displayName = "Помодоро таймер",
        subtitle = "Фокус-таймер WORK/BREAK с кнопками управления",
        category = WidgetCategory.TIME,
        hasControlsBar = true
    ),
    MEDIA(
        id = "media",
        displayName = "Медиаплеер (cmus)",
        subtitle = "Текущий трек, ASCII-эквалайзер и управление",
        category = WidgetCategory.TOOLS,
        hasControlsBar = true
    ),
    FORTUNE(
        id = "fortune",
        displayName = "Fortune | Cowsay",
        subtitle = "IT-цитаты или свои заметки с ASCII-маскотом",
        category = WidgetCategory.TOOLS
    ),
    PING(
        id = "ping",
        displayName = "Ping-монитор",
        subtitle = "Доступность и задержка серверов (TCP RTT)",
        category = WidgetCategory.NETWORK
    ),
    GITHUB(
        id = "github",
        displayName = "GitHub граф",
        subtitle = "Тепловая карта коммитов ░▒▓█ и streak",
        category = WidgetCategory.NETWORK
    );

    companion object {
        fun fromId(id: String?): WidgetType =
            entries.firstOrNull { it.id == id } ?: CLOCK
    }
}
