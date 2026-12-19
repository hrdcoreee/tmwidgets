package com.tmwidgets.app.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.model.WidgetType
import com.tmwidgets.app.ui.components.WidgetConfigControls
import com.tmwidgets.app.ui.components.WidgetPreviewCard
import com.tmwidgets.app.ui.components.WidgetPreviewData
import com.tmwidgets.app.ui.theme.TMWidgetsTheme
import com.tmwidgets.app.widget.ClockTickerScheduler
import com.tmwidgets.app.widget.SystemMonitorWorker
import com.tmwidgets.app.widget.WidgetRendererHelper
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguageStore.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val widgetType = resolveWidgetType(appWidgetId, intent?.getStringExtra(EXTRA_WIDGET_TYPE))
        val isPlacedWidget = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        val stateWidgetKey = if (isPlacedWidget) appWidgetId else 0
        val isRussian = AppLanguageStore.isRussian(this)
        val locale = AppLanguageStore.resolveLocale(this)

        val store = WidgetConfigStore(this)
        val todoStore = TodoStore(this)
        val weatherRepo = WeatherRepository(this)
        val pingRepo = PingRepository(this)
        val githubRepo = GithubRepository(this)
        val fortuneRepo = FortuneRepository(this)
        val pomodoroEngine = PomodoroEngine(this)

        val initialConfig = if (isPlacedWidget) {
            store.getWidgetConfig(appWidgetId, widgetType)
        } else {
            store.getDefaultConfig(widgetType)
        }

        setContent {
            TMWidgetsTheme {
                val scope = rememberCoroutineScope()
                val lifecycleOwner = LocalLifecycleOwner.current

                var config by remember { mutableStateOf(initialConfig) }
                var todoItems by remember { mutableStateOf(todoStore.getTasks()) }
                var hasMediaAccess by remember { mutableStateOf(MediaControlHelper.hasNotificationListenerAccess(this)) }
                var isNetworkBusy by remember { mutableStateOf(false) }

                var weatherSnap by remember {
                    mutableStateOf(weatherRepo.getCachedOrPlaceholder(config.weatherCity, config.weatherUseFahrenheit))
                }
                var pingSnap by remember {
                    mutableStateOf(pingRepo.getCachedOrPlaceholder(config.pingHosts))
                }
                var githubSnap by remember {
                    mutableStateOf(githubRepo.getCachedOrPlaceholder(config.githubUsername))
                }
                var fortuneSnap by remember {
                    mutableStateOf(fortuneRepo.getCurrentSnapshot(stateWidgetKey, config))
                }

                val clockSnap = remember { SystemMetricsCollector.collectClockSnapshot(locale) }
                val sysSnap = remember { SystemMetricsCollector.collectSystemMetrics(this) }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasMediaAccess = MediaControlHelper.hasNotificationListenerAccess(this@WidgetConfigActivity)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val previewData = WidgetPreviewData(
                    clock = clockSnap,
                    system = sysSnap,
                    calendar = CalendarSnapshotCollector.collect(config),
                    weather = weatherSnap,
                    todo = todoStore.getSnapshot(),
                    pomodoro = pomodoroEngine.getSnapshot(stateWidgetKey, config),
                    media = MediaControlHelper.getSnapshot(this),
                    fortune = fortuneRepo.getCurrentSnapshot(stateWidgetKey, config).copy(
                        text = if (config.fortuneCustomMode && config.fortuneCustomNote.isNotBlank())
                            config.fortuneCustomNote.trim()
                        else fortuneSnap.text
                    ),
                    ping = pingSnap,
                    github = githubSnap
                )

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                val titleSuffix = if (isPlacedWidget) " #$appWidgetId" else stringResource(R.string.config_default_suffix)
                                Text(widgetType.displayName(isRussian) + titleSuffix, style = MaterialTheme.typography.titleMedium)
                            },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    },
                    bottomBar = {
                        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(onClick = { finish() }, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.btn_cancel))
                                }
                                Button(
                                    onClick = { saveAndFinish(store, appWidgetId, widgetType, config) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.btn_save))
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            WidgetPreviewCard(
                                widgetType = widgetType,
                                config = config,
                                data = previewData,
                                height = 186.dp
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                WidgetConfigControls(
                                    widgetType = widgetType,
                                    config = config,
                                    onChange = { next ->
                                        config = next
                                        fortuneSnap = fortuneRepo.getCurrentSnapshot(stateWidgetKey, next)
                                    },
                                    todoItems = todoItems,
                                    onAddTodo = { text ->
                                        todoStore.addTask(text)
                                        todoItems = todoStore.getTasks()
                                        WidgetRendererHelper.updateAllTodoWidgets(this@WidgetConfigActivity)
                                    },
                                    onToggleTodo = { id ->
                                        todoStore.toggleTask(id)
                                        todoItems = todoStore.getTasks()
                                        WidgetRendererHelper.updateAllTodoWidgets(this@WidgetConfigActivity)
                                    },
                                    onDeleteTodo = { id ->
                                        todoStore.deleteTask(id)
                                        todoItems = todoStore.getTasks()
                                        WidgetRendererHelper.updateAllTodoWidgets(this@WidgetConfigActivity)
                                    },
                                    onClearCompletedTodo = {
                                        todoStore.clearCompleted()
                                        todoItems = todoStore.getTasks()
                                        WidgetRendererHelper.updateAllTodoWidgets(this@WidgetConfigActivity)
                                    },
                                    hasMediaAccess = hasMediaAccess,
                                    onOpenNotificationSettings = {
                                        runCatching {
                                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                        }
                                    },
                                    onRefreshNetworkNow = {
                                        scope.launch {
                                            isNetworkBusy = true
                                            when (widgetType) {
                                                WidgetType.WEATHER -> {
                                                    weatherSnap = weatherRepo.fetchAndCache(config.weatherCity, config.weatherUseFahrenheit)
                                                }
                                                WidgetType.PING -> {
                                                    pingSnap = pingRepo.pingAndCache(config.pingHosts)
                                                }
                                                WidgetType.GITHUB -> {
                                                    githubSnap = githubRepo.fetchAndCache(config.githubUsername)
                                                }
                                                else -> Unit
                                            }
                                            isNetworkBusy = false
                                        }
                                    },
                                    isNetworkBusy = isNetworkBusy,
                                    onNextFortuneQuote = {
                                        fortuneRepo.nextQuote(stateWidgetKey)
                                        fortuneSnap = fortuneRepo.getCurrentSnapshot(stateWidgetKey, config)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun resolveWidgetType(appWidgetId: Int, extraTypeId: String?): WidgetType {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetRendererHelper.typeForWidgetId(this, appWidgetId)?.let { return it }
        }
        return WidgetType.fromId(extraTypeId)
    }

    private fun saveAndFinish(
        store: WidgetConfigStore,
        appWidgetId: Int,
        widgetType: WidgetType,
        config: WidgetConfig
    ) {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            store.saveWidgetConfig(appWidgetId, config)
            WidgetRendererHelper.updateWidget(this, appWidgetId, widgetType)
            if (widgetType == WidgetType.CLOCK) {
                ClockTickerScheduler.scheduleNextMinute(this)
            }
            SystemMonitorWorker.schedule(this)

            val resultValue = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(Activity.RESULT_OK, resultValue)
        } else {
            store.saveDefaultConfig(widgetType, config)
            setResult(Activity.RESULT_OK)
        }
        finish()
    }

    companion object {
        const val EXTRA_WIDGET_TYPE = "extra_widget_type"
    }
}
