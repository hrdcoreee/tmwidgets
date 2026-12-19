package com.tmwidgets.app.data

import com.tmwidgets.app.model.CalendarSnapshot
import com.tmwidgets.app.model.WidgetConfig
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

object CalendarSnapshotCollector {

    fun collect(config: WidgetConfig, today: LocalDate = LocalDate.now()): CalendarSnapshot {
        val locale = if (config.calendarRussianHeaders) Locale.forLanguageTag("ru") else Locale.ENGLISH
        val monthName = today.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        val firstOfMonth = today.withDayOfMonth(1)
        val weekField = if (config.calendarMondayStart) WeekFields.ISO else WeekFields.SUNDAY_START
        val weekOfYear = today.get(weekField.weekOfWeekBasedYear())

        val cdLabel = config.countdownLabel.trim().takeIf { it.isNotEmpty() }
        val cdDays = config.countdownDateIso.trim().takeIf { it.isNotEmpty() }?.let { iso ->
            runCatching {
                val target = LocalDate.parse(iso)
                ChronoUnit.DAYS.between(today, target)
            }.getOrNull()
        }

        return CalendarSnapshot(
            year = today.year,
            month = today.monthValue,
            monthLabel = "$monthName ${today.year}",
            todayDay = today.dayOfMonth,
            daysInMonth = today.lengthOfMonth(),
            firstDayIsoWeekday = firstOfMonth.dayOfWeek.value,
            weekOfYear = weekOfYear,
            countdownLabel = if (cdDays != null) cdLabel else null,
            daysUntilCountdown = cdDays
        )
    }
}
