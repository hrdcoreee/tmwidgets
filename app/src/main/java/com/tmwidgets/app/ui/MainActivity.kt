package com.tmwidgets.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.tmwidgets.app.model.FontScalePreset
import com.tmwidgets.app.model.WidgetCategory
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.model.WidgetType
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.CustomPaletteColors
import com.tmwidgets.app.tui.TerminalFont
import com.tmwidgets.app.tui.TerminalTheme
import com.tmwidgets.app.ui.components.BorderStyleRow
import com.tmwidgets.app.ui.components.ClockPreviewCard
import com.tmwidgets.app.ui.components.CrtControlsSection
import com.tmwidgets.app.ui.components.CustomPaletteEditor
import com.tmwidgets.app.ui.components.FontScaleRow
import com.tmwidgets.app.ui.components.OpacitySliderSection
import com.tmwidgets.app.ui.components.SectionCard
import com.tmwidgets.app.ui.components.TerminalFontRow
import com.tmwidgets.app.ui.components.ThemeSelectorRow
import com.tmwidgets.app.ui.components.WidgetPreviewCard
import com.tmwidgets.app.ui.components.WidgetPreviewData
import com.tmwidgets.app.ui.theme.TMWidgetsTheme
import com.tmwidgets.app.widget.WidgetRegistry
import com.tmwidgets.app.widget.WidgetRendererHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TMWidgetsTheme {
                MainScreen()
            }
        }
    }
}

private enum class MainTab(val label: String) {
    CATALOG("Виджеты"),
    ACTIVE("Активные"),
    STYLE("Стиль")
}

private data class ActiveWidgetItem(
    val appWidgetId: Int,
    val type: WidgetType,
    val config: WidgetConfig
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val store = remember { WidgetConfigStore(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(MainTab.CATALOG) }
    var selectedCategory by remember { mutableStateOf(WidgetCategory.ALL) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var defaultsMap by remember { mutableStateOf(loadDefaults(store)) }
    var previewThemeOverride by remember { mutableStateOf<TerminalTheme?>(null) }
    var previewFontOverride by remember { mutableStateOf<TerminalFont?>(null) }
    var previewCrtOverride by remember { mutableStateOf<Boolean?>(null) }

    var previewData by remember { mutableStateOf(collectPreviewData(context, defaultsMap)) }
    var activeWidgets by remember { mutableStateOf(loadActiveWidgets(context, store)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                defaultsMap = loadDefaults(store)
                previewData = collectPreviewData(context, defaultsMap)
                activeWidgets = loadActiveWidgets(context, store)
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            previewData = collectPreviewData(context, defaultsMap)
        }
    }

    fun requestPin(type: WidgetType) {
        val manager = AppWidgetManager.getInstance(context)
        val spec = WidgetRegistry.specFor(type)
        val provider = ComponentName(context, spec.providerClass)
        if (manager.isRequestPinAppWidgetSupported) {
            val requested = manager.requestPinAppWidget(provider, null, null)
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (requested) "Подтвердите добавление «${type.displayName}» на рабочем столе"
                    else "Не удалось запросить добавление виджета"
                )
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Удерживайте палец на рабочем столе → Виджеты → TMWidgets"
                )
            }
        }
    }

    fun openConfig(type: WidgetType, appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID) {
        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
            putExtra(WidgetConfigActivity.EXTRA_WIDGET_TYPE, type.id)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
        }
        context.startActivity(intent)
    }

    val clockDefault = defaultsMap.getValue(WidgetType.CLOCK)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("tmwidgets:~$", style = MaterialTheme.typography.titleLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                MainTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        MainTab.CATALOG -> Icons.Outlined.Widgets
                        MainTab.ACTIVE -> Icons.Outlined.DashboardCustomize
                        MainTab.STYLE -> Icons.Outlined.Palette
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when (selectedTab) {
            MainTab.CATALOG -> CatalogTabContent(
                modifier = Modifier.padding(innerPadding),
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                defaultsMap = defaultsMap,
                previewTheme = previewThemeOverride,
                previewFont = previewFontOverride,
                previewCrt = previewCrtOverride,
                onSelectTheme = { previewThemeOverride = it },
                onSelectFont = { previewFontOverride = it },
                onToggleCrt = { previewCrtOverride = it },
                previewData = previewData,
                onCustomize = { openConfig(it) },
                onAddToHome = { requestPin(it) }
            )

            MainTab.ACTIVE -> ActiveWidgetsTabContent(
                modifier = Modifier.padding(innerPadding),
                items = activeWidgets,
                previewData = previewData,
                onEditWidget = { openConfig(it.type, it.appWidgetId) },
                onGoToCatalog = { selectedTab = MainTab.CATALOG }
            )

            MainTab.STYLE -> GlobalStyleTabContent(
                modifier = Modifier.padding(innerPadding),
                initialConfig = clockDefault,
                activeCount = activeWidgets.size,
                refreshKey = refreshTick,
                previewData = previewData,
                onApplyAll = { theme, border, opacity, fontScale, termFont, crt, scan, glow, customPal ->
                    val pairs = WidgetRendererHelper.getAllActiveWidgetPairs(context)
                    store.applyStyleToAll(
                        pairs, theme, border, opacity, fontScale, termFont, crt, scan, glow, customPal
                    )
                    previewThemeOverride = null
                    previewFontOverride = null
                    previewCrtOverride = null
                    defaultsMap = loadDefaults(store)
                    activeWidgets = loadActiveWidgets(context, store)
                    WidgetRendererHelper.updateAllWidgets(context)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (pairs.isEmpty()) "Глобальный стиль сохранён"
                            else "Применено ко всем виджетам (${pairs.size})"
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun CatalogTabContent(
    modifier: Modifier,
    selectedCategory: WidgetCategory,
    onSelectCategory: (WidgetCategory) -> Unit,
    defaultsMap: Map<WidgetType, WidgetConfig>,
    previewTheme: TerminalTheme?,
    previewFont: TerminalFont?,
    previewCrt: Boolean?,
    onSelectTheme: (TerminalTheme) -> Unit,
    onSelectFont: (TerminalFont) -> Unit,
    onToggleCrt: (Boolean) -> Unit,
    previewData: WidgetPreviewData,
    onCustomize: (WidgetType) -> Unit,
    onAddToHome: (WidgetType) -> Unit
) {
    val visibleTypes = remember(selectedCategory) {
        if (selectedCategory == WidgetCategory.ALL) WidgetType.entries
        else WidgetType.entries.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Категории (${WidgetType.entries.size} виджетов)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                ThemeSelectorRow(
                    selected = previewTheme ?: TerminalTheme.GREEN,
                    onSelect = onSelectTheme
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TerminalFontRow(
                        selected = previewFont ?: TerminalFont.JETBRAINS_MONO,
                        onSelect = onSelectFont,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = previewCrt == true,
                        onClick = { onToggleCrt(previewCrt != true) },
                        label = { Text("CRT", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        items(visibleTypes, key = { it.id }) { type ->
            val baseConfig = defaultsMap.getValue(type)
            val effectiveConfig = baseConfig.copy(
                theme = previewTheme ?: baseConfig.theme,
                terminalFont = previewFont ?: baseConfig.terminalFont,
                crtEnabled = previewCrt ?: baseConfig.crtEnabled
            )
            CatalogWidgetCard(
                type = type,
                config = effectiveConfig,
                previewData = previewData,
                onCustomize = { onCustomize(type) },
                onAddToHome = { onAddToHome(type) }
            )
        }
    }
}

@Composable
private fun CatalogWidgetCard(
    type: WidgetType,
    config: WidgetConfig,
    previewData: WidgetPreviewData,
    onCustomize: () -> Unit,
    onAddToHome: () -> Unit
) {
    val previewHeight = when (type) {
        WidgetType.CLOCK, WidgetType.POMODORO -> 170.dp
        WidgetType.CALENDAR, WidgetType.FORTUNE, WidgetType.SYSTEM_MONITOR, WidgetType.TODO -> 208.dp
        else -> 186.dp
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = type.displayName, style = MaterialTheme.typography.titleMedium)
                if (type.hasControlsBar) {
                    Text(
                        text = "[интерактивный]",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = type.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            WidgetPreviewCard(
                widgetType = type,
                config = config,
                data = previewData,
                height = previewHeight
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onCustomize, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Настроить")
                }
                Button(onClick = onAddToHome, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.AddBox, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("На экран")
                }
            }
        }
    }
}

@Composable
private fun ActiveWidgetsTabContent(
    modifier: Modifier,
    items: List<ActiveWidgetItem>,
    previewData: WidgetPreviewData,
    onEditWidget: (ActiveWidgetItem) -> Unit,
    onGoToCatalog: () -> Unit
) {
    if (items.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$ ls widgets/", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "(пусто) — на рабочем столе пока нет виджетов",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onGoToCatalog) { Text("Перейти в каталог") }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items, key = { it.appWidgetId }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${item.type.displayName} #${item.appWidgetId}", style = MaterialTheme.typography.titleMedium)
                        Text(item.config.theme.displayName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(10.dp))
                    WidgetPreviewCard(widgetType = item.type, config = item.config, data = previewData, height = 160.dp)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.config.terminalFont.displayName} · ${item.config.borderStyle.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { onEditWidget(item) }) { Text("Изменить") }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalStyleTabContent(
    modifier: Modifier,
    initialConfig: WidgetConfig,
    activeCount: Int,
    refreshKey: Int,
    previewData: WidgetPreviewData,
    onApplyAll: (
        TerminalTheme, BorderStyle, Float, FontScalePreset,
        TerminalFont, Boolean, Boolean, Boolean, CustomPaletteColors
    ) -> Unit
) {
    var theme by remember(refreshKey) { mutableStateOf(initialConfig.theme) }
    var border by remember(refreshKey) { mutableStateOf(initialConfig.borderStyle) }
    var opacity by remember(refreshKey) { mutableStateOf(initialConfig.backgroundOpacity) }
    var fontScale by remember(refreshKey) { mutableStateOf(initialConfig.fontScale) }
    var terminalFont by remember(refreshKey) { mutableStateOf(initialConfig.terminalFont) }
    var crtEnabled by remember(refreshKey) { mutableStateOf(initialConfig.crtEnabled) }
    var crtScanlines by remember(refreshKey) { mutableStateOf(initialConfig.crtScanlines) }
    var crtGlow by remember(refreshKey) { mutableStateOf(initialConfig.crtGlow) }
    var customPalette by remember(refreshKey) { mutableStateOf(initialConfig.customPalette) }

    val sampleConfig = remember(
        theme, border, opacity, fontScale, terminalFont, crtEnabled, crtScanlines, crtGlow, customPalette
    ) {
        WidgetConfig(
            theme = theme,
            borderStyle = border,
            backgroundOpacity = opacity,
            fontScale = fontScale,
            terminalFont = terminalFont,
            crtEnabled = crtEnabled,
            crtScanlines = crtScanlines,
            crtGlow = crtGlow,
            customPalette = customPalette
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClockPreviewCard(snapshot = previewData.clock, config = sampleConfig, height = 166.dp)
        }
        item {
            SectionCard(title = "[ ЕДИНЫЙ СТИЛЬ ]") {
                Text("Цветовая тема (12 тем)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                ThemeSelectorRow(selected = theme, onSelect = { theme = it })
                if (theme == TerminalTheme.CUSTOM) {
                    Spacer(Modifier.height(10.dp))
                    CustomPaletteEditor(palette = customPalette, onChange = { customPalette = it })
                }

                Spacer(Modifier.height(10.dp))
                Text("Терминальный шрифт", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                TerminalFontRow(selected = terminalFont, onSelect = { terminalFont = it })

                Spacer(Modifier.height(10.dp))
                Text("Стиль рамки", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                BorderStyleRow(selected = border, onSelect = { border = it })

                Spacer(Modifier.height(10.dp))
                OpacitySliderSection(opacity = opacity, onOpacityChange = { opacity = it })

                Spacer(Modifier.height(6.dp))
                Text("Размер текста", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FontScaleRow(selected = fontScale, onSelect = { fontScale = it })

                Spacer(Modifier.height(6.dp))
                CrtControlsSection(
                    crtEnabled = crtEnabled,
                    crtScanlines = crtScanlines,
                    crtGlow = crtGlow,
                    onToggleEnabled = { crtEnabled = it },
                    onToggleScanlines = { crtScanlines = it },
                    onToggleGlow = { crtGlow = it }
                )
            }
        }
        item {
            Button(
                onClick = {
                    onApplyAll(theme, border, opacity, fontScale, terminalFont, crtEnabled, crtScanlines, crtGlow, customPalette)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                val suffix = if (activeCount > 0) " ($activeCount)" else ""
                Text("Применить ко всем виджетам$suffix")
            }
        }
    }
}

private fun loadDefaults(store: WidgetConfigStore): Map<WidgetType, WidgetConfig> =
    WidgetType.entries.associateWith { store.getDefaultConfig(it) }

private fun loadActiveWidgets(context: Context, store: WidgetConfigStore): List<ActiveWidgetItem> =
    WidgetRendererHelper.getAllActiveWidgetPairs(context).map { (id, type) ->
        ActiveWidgetItem(appWidgetId = id, type = type, config = store.getWidgetConfig(id, type))
    }

private fun collectPreviewData(
    context: Context,
    defaults: Map<WidgetType, WidgetConfig>
): WidgetPreviewData {
    val calCfg = defaults[WidgetType.CALENDAR] ?: WidgetConfig()
    val weatherCfg = defaults[WidgetType.WEATHER] ?: WidgetConfig()
    val pomoCfg = defaults[WidgetType.POMODORO] ?: WidgetConfig()
    val fortuneCfg = defaults[WidgetType.FORTUNE] ?: WidgetConfig()
    val pingCfg = defaults[WidgetType.PING] ?: WidgetConfig()
    val ghCfg = defaults[WidgetType.GITHUB] ?: WidgetConfig()

    return WidgetPreviewData(
        clock = SystemMetricsCollector.collectClockSnapshot(),
        system = SystemMetricsCollector.collectSystemMetrics(context),
        calendar = CalendarSnapshotCollector.collect(calCfg),
        weather = WeatherRepository(context).getCachedOrPlaceholder(weatherCfg.weatherCity, weatherCfg.weatherUseFahrenheit),
        todo = TodoStore(context).getSnapshot(),
        pomodoro = PomodoroEngine(context).getSnapshot(0, pomoCfg),
        media = MediaControlHelper.getSnapshot(context),
        fortune = FortuneRepository(context).getCurrentSnapshot(0, fortuneCfg),
        ping = PingRepository(context).getCachedOrPlaceholder(pingCfg.pingHosts),
        github = GithubRepository(context).getCachedOrPlaceholder(ghCfg.githubUsername)
    )
}
