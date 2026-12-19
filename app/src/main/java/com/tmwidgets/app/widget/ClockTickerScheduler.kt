package com.tmwidgets.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object ClockTickerScheduler {

    private const val CLOCK_REQUEST_CODE = 42001
    private const val POMODORO_REQUEST_CODE = 42002

    fun scheduleNextMinute(context: Context) {
        val nextMinuteMs = ((System.currentTimeMillis() / 60_000L) + 1L) * 60_000L
        scheduleAlarm(context, WidgetSystemReceiver.ACTION_CLOCK_TICK, CLOCK_REQUEST_CODE, nextMinuteMs)
    }

    fun cancel(context: Context) {
        cancelAlarm(context, WidgetSystemReceiver.ACTION_CLOCK_TICK, CLOCK_REQUEST_CODE)
    }

    fun schedulePomodoroTick(context: Context) {
        val nextTickMs = System.currentTimeMillis() + 60_000L
        scheduleAlarm(context, WidgetSystemReceiver.ACTION_POMODORO_TICK, POMODORO_REQUEST_CODE, nextTickMs)
    }

    fun cancelPomodoro(context: Context) {
        cancelAlarm(context, WidgetSystemReceiver.ACTION_POMODORO_TICK, POMODORO_REQUEST_CODE)
    }

    private fun scheduleAlarm(context: Context, action: String, requestCode: Int, triggerAtMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = createPendingIntent(context, action, requestCode)
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAtMs, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAtMs, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAtMs, pi)
        }
    }

    private fun cancelAlarm(context: Context, action: String, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(createPendingIntent(context, action, requestCode))
    }

    private fun createPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WidgetSystemReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
