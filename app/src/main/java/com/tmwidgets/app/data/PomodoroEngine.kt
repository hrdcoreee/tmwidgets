package com.tmwidgets.app.data

import android.content.Context
import android.content.SharedPreferences
import com.tmwidgets.app.model.PomodoroPhase
import com.tmwidgets.app.model.PomodoroRunState
import com.tmwidgets.app.model.PomodoroSnapshot
import com.tmwidgets.app.model.WidgetConfig
import org.json.JSONObject

class PomodoroEngine(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private data class StoredState(
        val phase: PomodoroPhase = PomodoroPhase.WORK,
        val runState: PomodoroRunState = PomodoroRunState.IDLE,
        val endEpochMs: Long = 0L,
        val remainingSecWhenPaused: Int = 25 * 60,
        val sessionNumber: Int = 1
    )

    fun getSnapshot(widgetId: Int, config: WidgetConfig, nowMs: Long = System.currentTimeMillis()): PomodoroSnapshot {
        val state = normalizeIfExpired(widgetId, load(widgetId, config), config, nowMs)
        val totalSec = durationSeconds(state.phase, config)
        val remaining = when (state.runState) {
            PomodoroRunState.RUNNING -> ((state.endEpochMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
            PomodoroRunState.PAUSED -> state.remainingSecWhenPaused.coerceIn(0, totalSec)
            PomodoroRunState.IDLE -> totalSec
        }
        return PomodoroSnapshot(
            phase = state.phase,
            runState = state.runState,
            remainingSeconds = remaining,
            totalSeconds = totalSec,
            sessionNumber = state.sessionNumber
        )
    }

    fun toggleStartPause(widgetId: Int, config: WidgetConfig, nowMs: Long = System.currentTimeMillis()): PomodoroSnapshot {
        val state = normalizeIfExpired(widgetId, load(widgetId, config), config, nowMs)
        val totalSec = durationSeconds(state.phase, config)
        val next = when (state.runState) {
            PomodoroRunState.IDLE -> state.copy(
                runState = PomodoroRunState.RUNNING,
                endEpochMs = nowMs + totalSec * 1000L,
                remainingSecWhenPaused = totalSec
            )
            PomodoroRunState.RUNNING -> {
                val rem = ((state.endEpochMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
                state.copy(
                    runState = PomodoroRunState.PAUSED,
                    endEpochMs = 0L,
                    remainingSecWhenPaused = rem.coerceAtLeast(1)
                )
            }
            PomodoroRunState.PAUSED -> {
                val rem = state.remainingSecWhenPaused.coerceIn(1, totalSec)
                state.copy(
                    runState = PomodoroRunState.RUNNING,
                    endEpochMs = nowMs + rem * 1000L
                )
            }
        }
        save(widgetId, next)
        return getSnapshot(widgetId, config, nowMs)
    }

    fun reset(widgetId: Int, config: WidgetConfig): PomodoroSnapshot {
        val current = load(widgetId, config)
        val totalSec = durationSeconds(current.phase, config)
        val next = current.copy(
            runState = PomodoroRunState.IDLE,
            endEpochMs = 0L,
            remainingSecWhenPaused = totalSec
        )
        save(widgetId, next)
        return getSnapshot(widgetId, config)
    }

    fun switchPhase(widgetId: Int, config: WidgetConfig): PomodoroSnapshot {
        val current = load(widgetId, config)
        val nextPhase = if (current.phase == PomodoroPhase.WORK) PomodoroPhase.BREAK else PomodoroPhase.WORK
        val nextSession = if (nextPhase == PomodoroPhase.WORK) current.sessionNumber + 1 else current.sessionNumber
        val nextTotal = durationSeconds(nextPhase, config)
        val next = StoredState(
            phase = nextPhase,
            runState = PomodoroRunState.IDLE,
            endEpochMs = 0L,
            remainingSecWhenPaused = nextTotal,
            sessionNumber = nextSession
        )
        save(widgetId, next)
        return getSnapshot(widgetId, config)
    }

    fun deleteState(widgetId: Int) {
        prefs.edit().remove(key(widgetId)).apply()
    }

    fun hasActiveRunningTimer(widgetIds: IntArray): Boolean {
        return widgetIds.any { id ->
            val raw = prefs.getString(key(id), null) ?: return@any false
            runCatching {
                JSONObject(raw).optString("runState") == PomodoroRunState.RUNNING.name
            }.getOrDefault(false)
        }
    }

    private fun normalizeIfExpired(
        widgetId: Int,
        state: StoredState,
        config: WidgetConfig,
        nowMs: Long
    ): StoredState {
        if (state.runState == PomodoroRunState.RUNNING && nowMs >= state.endEpochMs) {
            val nextPhase = if (state.phase == PomodoroPhase.WORK) PomodoroPhase.BREAK else PomodoroPhase.WORK
            val nextSession = if (nextPhase == PomodoroPhase.WORK) state.sessionNumber + 1 else state.sessionNumber
            val nextTotal = durationSeconds(nextPhase, config)
            val updated = StoredState(
                phase = nextPhase,
                runState = PomodoroRunState.IDLE,
                endEpochMs = 0L,
                remainingSecWhenPaused = nextTotal,
                sessionNumber = nextSession
            )
            save(widgetId, updated)
            return updated
        }
        return state
    }

    private fun durationSeconds(phase: PomodoroPhase, config: WidgetConfig): Int {
        val mins = if (phase == PomodoroPhase.WORK) config.pomodoroWorkMinutes else config.pomodoroBreakMinutes
        return mins.coerceIn(1, 120) * 60
    }

    private fun load(widgetId: Int, config: WidgetConfig): StoredState {
        val raw = prefs.getString(key(widgetId), null)
        if (raw == null) {
            return StoredState(remainingSecWhenPaused = durationSeconds(PomodoroPhase.WORK, config))
        }
        return runCatching {
            val obj = JSONObject(raw)
            val phase = runCatching { PomodoroPhase.valueOf(obj.optString("phase")) }.getOrDefault(PomodoroPhase.WORK)
            val runState = runCatching { PomodoroRunState.valueOf(obj.optString("runState")) }.getOrDefault(PomodoroRunState.IDLE)
            StoredState(
                phase = phase,
                runState = runState,
                endEpochMs = obj.optLong("endEpochMs", 0L),
                remainingSecWhenPaused = obj.optInt("remSec", durationSeconds(phase, config)),
                sessionNumber = obj.optInt("session", 1).coerceAtLeast(1)
            )
        }.getOrElse { StoredState(remainingSecWhenPaused = durationSeconds(PomodoroPhase.WORK, config)) }
    }

    private fun save(widgetId: Int, state: StoredState) {
        val obj = JSONObject().apply {
            put("phase", state.phase.name)
            put("runState", state.runState.name)
            put("endEpochMs", state.endEpochMs)
            put("remSec", state.remainingSecWhenPaused)
            put("session", state.sessionNumber)
        }
        prefs.edit().putString(key(widgetId), obj.toString()).apply()
    }

    private fun key(widgetId: Int): String = "pomo_$widgetId"

    companion object {
        private const val PREFS_NAME = "tmwidgets_pomodoro_prefs"
    }
}
