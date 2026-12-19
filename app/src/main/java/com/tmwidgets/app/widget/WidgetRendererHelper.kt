package com.tmwidgets.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.os.BundleCompat
import com.tmwidgets.app.R
import com.tmwidgets.app.data.AppLanguageStore
import com.tmwidgets.app.data.CalendarSnapshotCollector
import com.tmwidgets.app.data.FortuneRepository
import com.tmwidgets.app.data.GithubRepository
import com.tmwidgets.app.data.PingRepository
import com.tmwidgets.app.data.PomodoroEngine
import com.tmwidgets.app.data.SystemMetricsCollector
import com.tmwidgets.app.data.TodoStore
import com.tmwidgets.app.data.WeatherRepository
import com.tmwidgets.app.data.WidgetConfigStore
import com.tmwidgets.app.media.MediaControlHelper
import com.tmwidgets.app.model.PomodoroRunState
import com.tmwidgets.app.model.TapAction
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.model.WidgetType
import com.tmwidgets.app.render.TerminalBitmapRenderer
import com.tmwidgets.app.render.TerminalFontLoader
import com.tmwidgets.app.render.TerminalPaletteResolver
import com.tmwidgets.app.render.TerminalRenderOptions
import com.tmwidgets.app.tui.CalendarDocumentBuilder
import com.tmwidgets.app.tui.ClockDocumentBuilder
import com.tmwidgets.app.tui.FortuneDocumentBuilder
import com.tmwidgets.app.tui.GithubDocumentBuilder
import com.tmwidgets.app.tui.MediaDocumentBuilder
import com.tmwidgets.app.tui.PingDocumentBuilder
import com.tmwidgets.app.tui.PomodoroDocumentBuilder
import com.tmwidgets.app.tui.ResolvedTerminalPalette
import com.tmwidgets.app.tui.SystemMonitorDocumentBuilder
import com.tmwidgets.app.tui.TerminalDocument
import com.tmwidgets.app.tui.TerminalGridSizer
import com.tmwidgets.app.tui.TodoDocumentBuilder
import com.tmwidgets.app.tui.WeatherDocumentBuilder
import com.tmwidgets.app.ui.MainActivity
import com.tmwidgets.app.ui.QuickTodoAddActivity
import com.tmwidgets.app.ui.WidgetConfigActivity
import java.util.Locale
import kotlin.math.roundToInt

object WidgetRendererHelper {

    fun updateClockWidget(context: Context, appWidgetId: Int) =
        updateWidget(context, appWidgetId, WidgetType.CLOCK)

    fun updateSystemMonitorWidget(context: Context, appWidgetId: Int) =
        updateWidget(context, appWidgetId, WidgetType.SYSTEM_MONITOR)

    fun updateWidget(context: Context, appWidgetId: Int, type: WidgetType) {
        val localizedContext = AppLanguageStore.wrapContext(context)
        val locale = AppLanguageStore.resolveLocale(localizedContext)
        val isRussian = locale.language.equals("ru", ignoreCase = true)

        val manager = AppWidgetManager.getInstance(localizedContext)
        val store = WidgetConfigStore(localizedContext)
        val config = store.getWidgetConfig(appWidgetId, type)
        val spec = WidgetRegistry.specFor(type)
        val options = manager.getAppWidgetOptions(appWidgetId)
        val (widthDp, heightDp) = resolveBoundsDp(localizedContext, options, spec.defaultWidthDp, spec.defaultHeightDp)
        val density = localizedContext.resources.displayMetrics.density
        val controlsHeightDp = if (type.hasControlsBar) 36 else 0
        val widthPx = (widthDp * density).roundToInt()
        val heightPx = ((heightDp - controlsHeightDp).coerceAtLeast(60) * density).roundToInt()

        val palette = TerminalPaletteResolver.resolve(localizedContext, config)
        val (regularTf, boldTf) = TerminalFontLoader.load(localizedContext, config.terminalFont)
        val lineToCharRatio = TerminalBitmapRenderer.measureLineToCharRatio(regularTf)

        // 2-pass exact column solve so the terminal grid fills dense 5x6 / wide / tall launcher cells naturally
        val seedCols = spec.minCols.coerceAtLeast(34).coerceAtMost(spec.maxCols)
        val pass1Doc = buildDocument(localizedContext, appWidgetId, type, config, seedCols, locale, isRussian)
        val idealCols = TerminalGridSizer.computeIdealColumns(
            widthPx = widthPx,
            heightPx = heightPx,
            rowCount = pass1Doc.lines.size,
            lineToCharRatio = lineToCharRatio,
            minCols = spec.minCols,
            maxCols = spec.maxCols
        )
        val document = if (idealCols != pass1Doc.columns) {
            buildDocument(localizedContext, appWidgetId, type, config, idealCols, locale, isRussian)
        } else {
            pass1Doc
        }

        val bitmap = TerminalBitmapRenderer.render(
            document = document,
            options = TerminalRenderOptions(
                palette = palette,
                opacity = config.backgroundOpacity,
                fontScale = config.fontScale,
                regularTypeface = regularTf,
                boldTypeface = boldTf,
                crtEnabled = config.crtEnabled,
                crtScanlines = config.crtScanlines,
                crtGlow = config.crtGlow
            ),
            widthPx = widthPx,
            heightPx = heightPx,
            cornerRadiusPx = 16f * density
        )

        val layoutRes = if (type.hasControlsBar) R.layout.widget_terminal_controls else R.layout.widget_terminal
        val views = RemoteViews(localizedContext.packageName, layoutRes)
        views.setImageViewBitmap(R.id.widget_image, bitmap)
        views.setOnClickPendingIntent(
            R.id.widget_image,
            buildTapIntent(localizedContext, appWidgetId, type, config)
        )

        if (type.hasControlsBar) {
            bindControlsBar(localizedContext, views, appWidgetId, type, config, palette, isRussian)
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    private fun buildDocument(
        context: Context,
        appWidgetId: Int,
        type: WidgetType,
        config: WidgetConfig,
        targetCols: Int,
        locale: Locale,
        isRussian: Boolean
    ): TerminalDocument = when (type) {
        WidgetType.CLOCK -> {
            val snap = SystemMetricsCollector.collectClockSnapshot(locale)
            ClockDocumentBuilder.build(snap, config, targetCols)
        }
        WidgetType.SYSTEM_MONITOR -> {
            val snap = SystemMetricsCollector.collectSystemMetrics(context)
            SystemMonitorDocumentBuilder.build(snap, config, targetCols)
        }
        WidgetType.CALENDAR -> {
            val snap = CalendarSnapshotCollector.collect(config)
            CalendarDocumentBuilder.build(snap, config, targetCols)
        }
        WidgetType.WEATHER -> {
            val snap = WeatherRepository(context).getCachedOrPlaceholder(config.weatherCity, config.weatherUseFahrenheit)
            WeatherDocumentBuilder.build(snap, config, targetCols, isRussian = isRussian)
        }
        WidgetType.TODO -> {
            val snap = TodoStore(context).getSnapshot()
            TodoDocumentBuilder.build(snap, config, targetCols, isRussian = isRussian)
        }
        WidgetType.POMODORO -> {
            val snap = PomodoroEngine(context).getSnapshot(appWidgetId, config)
            PomodoroDocumentBuilder.build(snap, config, targetCols)
        }
        WidgetType.MEDIA -> {
            val snap = MediaControlHelper.getSnapshot(context)
            MediaDocumentBuilder.build(snap, config, targetCols, isRussian = isRussian)
        }
        WidgetType.FORTUNE -> {
            val snap = FortuneRepository(context).getCurrentSnapshot(appWidgetId, config)
            FortuneDocumentBuilder.build(snap, config, targetCols)
        }
        WidgetType.PING -> {
            val snap = PingRepository(context).getCachedOrPlaceholder(config.pingHosts)
            PingDocumentBuilder.build(snap, config, targetCols, isRussian = isRussian)
        }
        WidgetType.GITHUB -> {
            val snap = GithubRepository(context).getCachedOrPlaceholder(config.githubUsername)
            GithubDocumentBuilder.build(snap, config, targetCols)
        }
    }

    private fun bindControlsBar(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        type: WidgetType,
        config: WidgetConfig,
        palette: ResolvedTerminalPalette,
        isRussian: Boolean
    ) {
        val bgColor = Color.argb(
            ((config.backgroundOpacity.coerceIn(0.35f, 1f)) * 255f).roundToInt(),
            Color.red(palette.surface),
            Color.green(palette.surface),
            Color.blue(palette.surface)
        )
        val buttons = listOf(R.id.btn_action_1, R.id.btn_action_2, R.id.btn_action_3)
        for (btnId in buttons) {
            views.setInt(btnId, "setBackgroundColor", bgColor)
            views.setTextColor(btnId, palette.accent)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        when (type) {
            WidgetType.TODO -> {
                views.setTextViewText(R.id.btn_action_1, "[ v DONE ]")
                views.setTextViewText(R.id.btn_action_2, if (isRussian) "[ + ДЕЛО ]" else "[ + TASK ]")
                views.setTextViewText(R.id.btn_action_3, "[ * EDIT ]")
                views.setOnClickPendingIntent(
                    R.id.btn_action_1,
                    PendingIntent.getBroadcast(
                        context,
                        appWidgetId * 20 + 1,
                        Intent(context, WidgetSystemReceiver::class.java).apply {
                            action = WidgetSystemReceiver.ACTION_TODO_TOGGLE_NEXT
                        },
                        flags
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_action_2,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 20 + 2,
                        Intent(context, QuickTodoAddActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                        flags
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_action_3,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 20 + 3,
                        Intent(context, WidgetConfigActivity::class.java).apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            putExtra(WidgetConfigActivity.EXTRA_WIDGET_TYPE, WidgetType.TODO.id)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        },
                        flags
                    )
                )
            }
            WidgetType.POMODORO -> {
                val snap = PomodoroEngine(context).getSnapshot(appWidgetId, config)
                val playLabel = if (snap.runState == PomodoroRunState.RUNNING) "[ || PAUSE ]" else "[ > START ]"
                views.setTextViewText(R.id.btn_action_1, playLabel)
                views.setTextViewText(R.id.btn_action_2, "[ RESET ]")
                views.setTextViewText(R.id.btn_action_3, "[ MODE ]")
                views.setTextColor(R.id.btn_action_1, palette.prompt)

                views.setOnClickPendingIntent(
                    R.id.btn_action_1,
                    broadcastForWidget(context, WidgetSystemReceiver.ACTION_POMODORO_TOGGLE, appWidgetId, 1, flags)
                )
                views.setOnClickPendingIntent(
                    R.id.btn_action_2,
                    broadcastForWidget(context, WidgetSystemReceiver.ACTION_POMODORO_RESET, appWidgetId, 2, flags)
                )
                views.setOnClickPendingIntent(
                    R.id.btn_action_3,
                    broadcastForWidget(context, WidgetSystemReceiver.ACTION_POMODORO_SWITCH, appWidgetId, 3, flags)
                )
            }
            WidgetType.MEDIA -> {
                val snap = MediaControlHelper.getSnapshot(context)
                val playLabel = if (snap.isPlaying) "[ || PAUSE ]" else "[ > PLAY ]"
                views.setTextViewText(R.id.btn_action_1, "[ << PREV ]")
                views.setTextViewText(R.id.btn_action_2, playLabel)
                views.setTextViewText(R.id.btn_action_3, "[ NEXT >> ]")
                views.setTextColor(R.id.btn_action_2, palette.prompt)

                views.setOnClickPendingIntent(
                    R.id.btn_action_1,
                    broadcastForWidget(context, WidgetSystemReceiver.ACTION_MEDIA_PREV, appWidgetId, 4, flags)
                )
                views.setOnClickPendingIntent(
                    R.id.btn_action_2,
                    broadcastForWidget(context, WidgetSystemReceiver.ACTION_MEDIA_PLAY_PAUSE, appWidgetId, 5, flags)
                )
                views.setOnClickPendingIntent(
                    R.id.btn_action_3,
                    broadcastForWidget(context, WidgetSystemReceiver.ACTION_MEDIA_NEXT, appWidgetId, 6, flags)
                )
            }
            else -> Unit
        }
    }

    private fun broadcastForWidget(
        context: Context,
        action: String,
        appWidgetId: Int,
        slot: Int,
        flags: Int
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        appWidgetId * 20 + slot,
        Intent(context, WidgetSystemReceiver::class.java).apply {
            this.action = action
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        },
        flags
    )

    fun updateAllClockWidgets(context: Context) = updateAllWidgetsOfType(context, WidgetType.CLOCK)
    fun updateAllSystemMonitorWidgets(context: Context) = updateAllWidgetsOfType(context, WidgetType.SYSTEM_MONITOR)
    fun updateAllTodoWidgets(context: Context) = updateAllWidgetsOfType(context, WidgetType.TODO)

    fun updateAllWidgetsOfType(context: Context, type: WidgetType) {
        for (id in getWidgetIds(context, type)) {
            updateWidget(context, id, type)
        }
    }

    fun updateAllWidgets(context: Context) {
        for ((id, type) in getAllActiveWidgetPairs(context)) {
            updateWidget(context, id, type)
        }
    }

    fun updateWidgetById(context: Context, appWidgetId: Int) {
        val type = typeForWidgetId(context, appWidgetId)
        if (type != null) {
            updateWidget(context, appWidgetId, type)
        } else {
            updateAllWidgets(context)
        }
    }

    fun typeForWidgetId(context: Context, appWidgetId: Int): WidgetType? {
        val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
        return WidgetRegistry.typeForProviderClass(info?.provider?.className)
    }

    fun getClockWidgetIds(context: Context): IntArray = getWidgetIds(context, WidgetType.CLOCK)
    fun getSystemMonitorWidgetIds(context: Context): IntArray = getWidgetIds(context, WidgetType.SYSTEM_MONITOR)

    fun getWidgetIds(context: Context, type: WidgetType): IntArray {
        val manager = AppWidgetManager.getInstance(context)
        val spec = WidgetRegistry.specFor(type)
        return manager.getAppWidgetIds(ComponentName(context, spec.providerClass))
    }

    fun getAllActiveWidgetPairs(context: Context): List<Pair<Int, WidgetType>> = buildList {
        for (spec in WidgetRegistry.all) {
            val ids = getWidgetIds(context, spec.type)
            for (id in ids) {
                add(id to spec.type)
            }
        }
    }

    private fun resolveBoundsDp(
        context: Context,
        options: Bundle?,
        defaultW: Int,
        defaultH: Int
    ): Pair<Int, Int> {
        if (options == null) return defaultW to defaultH
        val isPortrait = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

        // Android 12+ exact per-orientation sizes reported by launcher (fixes 5x6 / 5x7 distortion)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes = BundleCompat.getParcelableArrayList(
                options,
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                SizeF::class.java
            )
            if (!sizes.isNullOrEmpty()) {
                val chosen = if (isPortrait) {
                    sizes.minByOrNull { it.width }
                } else {
                    sizes.maxByOrNull { it.width }
                }
                if (chosen != null && chosen.width > 40f && chosen.height > 30f) {
                    return chosen.width.roundToInt().coerceIn(100, 600) to
                        chosen.height.roundToInt().coerceIn(60, 600)
                }
            }
        }

        // Legacy fallback: portrait uses (MIN_WIDTH, MAX_HEIGHT); landscape uses (MAX_WIDTH, MIN_HEIGHT)
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

        val rawW = if (isPortrait) minW else (if (maxW > 40) maxW else minW)
        val rawH = if (isPortrait) (if (maxH > 30) maxH else minH) else minH

        val widthDp = (if (rawW > 40) rawW else defaultW).coerceIn(100, 600)
        val heightDp = (if (rawH > 30) rawH else defaultH).coerceIn(60, 600)
        return widthDp to heightDp
    }

    private fun buildTapIntent(
        context: Context,
        appWidgetId: Int,
        type: WidgetType,
        config: WidgetConfig
    ): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        if (type == WidgetType.FORTUNE && config.tapAction == TapAction.REFRESH && !config.fortuneCustomMode) {
            return broadcastForWidget(context, WidgetSystemReceiver.ACTION_FORTUNE_NEXT, appWidgetId, 7, flags)
        }

        return when (config.tapAction) {
            TapAction.REFRESH -> {
                val intent = Intent(context, WidgetSystemReceiver::class.java).apply {
                    action = WidgetSystemReceiver.ACTION_REFRESH_WIDGET
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                PendingIntent.getBroadcast(context, appWidgetId * 20 + 11, intent, flags)
            }
            TapAction.OPEN_APP -> {
                val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(WidgetConfigActivity.EXTRA_WIDGET_TYPE, type.id)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                PendingIntent.getActivity(context, appWidgetId * 20 + 12, intent, flags)
            }
            TapAction.OPEN_CLOCK -> {
                val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val resolved = alarmIntent.resolveActivity(context.packageManager)
                val targetIntent = if (resolved != null) {
                    alarmIntent
                } else {
                    Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                }
                PendingIntent.getActivity(context, appWidgetId * 20 + 13, targetIntent, flags)
            }
        }
    }
}
