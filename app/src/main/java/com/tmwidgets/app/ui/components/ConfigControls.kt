package com.tmwidgets.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tmwidgets.app.R
import com.tmwidgets.app.data.AppLanguageStore
import com.tmwidgets.app.model.AsciiMascot
import com.tmwidgets.app.model.FontScalePreset
import com.tmwidgets.app.model.SystemLayoutMode
import com.tmwidgets.app.model.TapAction
import com.tmwidgets.app.model.TodoItem
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.model.WidgetType
import com.tmwidgets.app.tui.AsciiDigitFont
import com.tmwidgets.app.tui.BarStyle
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.CustomPaletteColors
import com.tmwidgets.app.tui.TerminalFont
import com.tmwidgets.app.tui.TerminalTheme
import kotlin.math.roundToInt

private val customColorSwatchesBg = listOf(
    0xFF0E141B.toInt(),
    0xFF091009.toInt(),
    0xFF1A1B26.toInt(),
    0xFF1E1E2E.toInt(),
    0xFF282828.toInt(),
    0xFF002B36.toInt(),
    0xFF0B0614.toInt(),
    0xFF18120B.toInt()
)

private val customColorSwatchesFg = listOf(
    0xFFE6EDF3.toInt(),
    0xFF33FF33.toInt(),
    0xFFFFB000.toInt(),
    0xFF00E5FF.toInt(),
    0xFFBD93F9.toInt(),
    0xFFFF79C6.toInt(),
    0xFFFCEE09.toInt(),
    0xFFFF5555.toInt(),
    0xFF88C0D0.toInt(),
    0xFFB8BB26.toInt()
)

@Composable
fun ThemeSelectorRow(
    selected: TerminalTheme,
    onSelect: (TerminalTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TerminalTheme.entries.forEach { theme ->
            FilterChip(
                selected = theme == selected,
                onClick = { onSelect(theme) },
                label = { Text(text = theme.displayName(isRu), style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(theme.primary))
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}

@Composable
fun CustomPaletteEditor(
    palette: CustomPaletteColors,
    onChange: (CustomPaletteColors) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwatchPickerRow(stringResource(R.string.label_custom_bg), customColorSwatchesBg, palette.background) {
            onChange(palette.copy(background = it))
        }
        SwatchPickerRow(stringResource(R.string.label_custom_primary), customColorSwatchesFg, palette.primary) {
            onChange(palette.copy(primary = it))
        }
        SwatchPickerRow(stringResource(R.string.label_custom_accent), customColorSwatchesFg, palette.accent) {
            onChange(palette.copy(accent = it))
        }
        SwatchPickerRow(stringResource(R.string.label_custom_border), customColorSwatchesFg, palette.border) {
            onChange(palette.copy(border = it))
        }
    }
}

@Composable
private fun SwatchPickerRow(
    label: String,
    swatches: List<Int>,
    selectedColor: Int,
    onSelect: (Int) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (c in swatches) {
                val isSelected = c == selectedColor
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.Gray.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(c) }
                )
            }
        }
    }
}

@Composable
fun TerminalFontRow(
    selected: TerminalFont,
    onSelect: (TerminalFont) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TerminalFont.entries.forEach { font ->
            FilterChip(
                selected = font == selected,
                onClick = { onSelect(font) },
                label = { Text(font.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
fun BorderStyleRow(
    selected: BorderStyle,
    onSelect: (BorderStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BorderStyle.entries.forEach { style ->
            FilterChip(
                selected = style == selected,
                onClick = { onSelect(style) },
                label = { Text(style.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
fun FontScaleRow(
    selected: FontScalePreset,
    onSelect: (FontScalePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FontScalePreset.entries.forEach { preset ->
            FilterChip(
                selected = preset == selected,
                onClick = { onSelect(preset) },
                modifier = Modifier.weight(1f),
                label = { Text(preset.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
fun OpacitySliderSection(
    opacity: Float,
    onOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val sliderState = rememberSliderState(value = opacity.coerceIn(0f, 1f))
    LaunchedEffect(opacity) {
        if (kotlin.math.abs(sliderState.value - opacity) > 0.01f) {
            sliderState.value = opacity.coerceIn(0f, 1f)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.label_opacity), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${(sliderState.value * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { next ->
                val clamped = next.coerceIn(0f, 1f)
                sliderState.value = clamped
                onOpacityChange(clamped)
            },
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun CrtControlsSection(
    crtEnabled: Boolean,
    crtScanlines: Boolean,
    crtGlow: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleScanlines: (Boolean) -> Unit,
    onToggleGlow: (Boolean) -> Unit
) {
    ToggleRow(stringResource(R.string.toggle_crt), crtEnabled, onToggleEnabled)
    if (crtEnabled) {
        ToggleRow(stringResource(R.string.toggle_crt_scanlines), crtScanlines, onToggleScanlines)
        ToggleRow(stringResource(R.string.toggle_crt_glow), crtGlow, onToggleGlow)
    }
}

@Composable
fun WidgetConfigControls(
    widgetType: WidgetType,
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    todoItems: List<TodoItem> = emptyList(),
    onAddTodo: (String) -> Unit = {},
    onToggleTodo: (Long) -> Unit = {},
    onDeleteTodo: (Long) -> Unit = {},
    onClearCompletedTodo: () -> Unit = {},
    hasMediaAccess: Boolean = false,
    onOpenNotificationSettings: () -> Unit = {},
    onRefreshNetworkNow: () -> Unit = {},
    isNetworkBusy: Boolean = false,
    onNextFortuneQuote: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard(title = stringResource(R.string.section_appearance)) {
            FieldLabel(stringResource(R.string.label_theme))
            ThemeSelectorRow(
                selected = config.theme,
                onSelect = { onChange(config.copy(theme = it)) }
            )

            if (config.theme == TerminalTheme.CUSTOM) {
                Spacer(Modifier.height(10.dp))
                CustomPaletteEditor(
                    palette = config.customPalette,
                    onChange = { onChange(config.copy(customPalette = it)) }
                )
            }

            Spacer(Modifier.height(10.dp))
            FieldLabel(stringResource(R.string.label_terminal_font))
            TerminalFontRow(
                selected = config.terminalFont,
                onSelect = { onChange(config.copy(terminalFont = it)) }
            )

            Spacer(Modifier.height(10.dp))
            FieldLabel(stringResource(R.string.label_border_style))
            BorderStyleRow(
                selected = config.borderStyle,
                onSelect = { onChange(config.copy(borderStyle = it)) }
            )

            Spacer(Modifier.height(10.dp))
            OpacitySliderSection(
                opacity = config.backgroundOpacity,
                onOpacityChange = { onChange(config.copy(backgroundOpacity = it)) }
            )

            Spacer(Modifier.height(4.dp))
            FieldLabel(stringResource(R.string.label_font_scale))
            FontScaleRow(
                selected = config.fontScale,
                onSelect = { onChange(config.copy(fontScale = it)) }
            )

            Spacer(Modifier.height(6.dp))
            CrtControlsSection(
                crtEnabled = config.crtEnabled,
                crtScanlines = config.crtScanlines,
                crtGlow = config.crtGlow,
                onToggleEnabled = { onChange(config.copy(crtEnabled = it)) },
                onToggleScanlines = { onChange(config.copy(crtScanlines = it)) },
                onToggleGlow = { onChange(config.copy(crtGlow = it)) }
            )

            ToggleRow(stringResource(R.string.toggle_show_header), config.showHeader) {
                onChange(config.copy(showHeader = it))
            }

            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = config.customUserHost,
                onValueChange = { onChange(config.copy(customUserHost = it.take(24))) },
                label = { Text(stringResource(R.string.label_custom_userhost)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = config.customFooter,
                onValueChange = { onChange(config.copy(customFooter = it.take(24))) },
                label = { Text(stringResource(R.string.label_custom_footer)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (widgetType) {
            WidgetType.CLOCK -> ClockSpecificSection(config, onChange)
            WidgetType.SYSTEM_MONITOR -> SystemMonitorSpecificSection(config, onChange)
            WidgetType.CALENDAR -> CalendarSpecificSection(config, onChange)
            WidgetType.WEATHER -> WeatherSpecificSection(config, onChange, onRefreshNetworkNow, isNetworkBusy)
            WidgetType.TODO -> TodoSpecificSection(
                config, onChange, todoItems, onAddTodo, onToggleTodo, onDeleteTodo, onClearCompletedTodo
            )
            WidgetType.POMODORO -> PomodoroSpecificSection(config, onChange)
            WidgetType.MEDIA -> MediaSpecificSection(config, onChange, hasMediaAccess, onOpenNotificationSettings)
            WidgetType.FORTUNE -> FortuneSpecificSection(config, onChange, onNextFortuneQuote)
            WidgetType.PING -> PingSpecificSection(config, onChange, onRefreshNetworkNow, isNetworkBusy)
            WidgetType.GITHUB -> GithubSpecificSection(config, onChange, onRefreshNetworkNow, isNetworkBusy)
        }

        SectionCard(title = stringResource(R.string.section_tap_action)) {
            val actions = if (widgetType == WidgetType.CLOCK) {
                TapAction.entries
            } else {
                listOf(TapAction.REFRESH, TapAction.OPEN_APP)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.forEach { action ->
                    FilterChip(
                        selected = config.tapAction == action,
                        onClick = { onChange(config.copy(tapAction = action)) },
                        label = { Text(action.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockSpecificSection(config: WidgetConfig, onChange: (WidgetConfig) -> Unit) {
    SectionCard(title = stringResource(R.string.section_clock)) {
        FieldLabel(stringResource(R.string.label_digit_font))
        DigitFontRow(config.digitFont) { onChange(config.copy(digitFont = it)) }
        Spacer(Modifier.height(6.dp))
        ToggleRow(stringResource(R.string.toggle_24h), config.use24Hour) { onChange(config.copy(use24Hour = it)) }
        ToggleRow(stringResource(R.string.toggle_day_progress), config.showDayProgress) { onChange(config.copy(showDayProgress = it)) }
        if (config.showDayProgress) {
            FieldLabel(stringResource(R.string.label_bar_style))
            BarStyleRow(config.barStyle) { onChange(config.copy(barStyle = it)) }
        }
        ToggleRow(stringResource(R.string.toggle_date_uptime), config.showDateAndUptime) { onChange(config.copy(showDateAndUptime = it)) }
        ToggleRow(stringResource(R.string.toggle_prompt_line), config.showPromptLine) { onChange(config.copy(showPromptLine = it)) }
    }
}

@Composable
private fun SystemMonitorSpecificSection(config: WidgetConfig, onChange: (WidgetConfig) -> Unit) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    SectionCard(title = stringResource(R.string.section_sysmon)) {
        FieldLabel(stringResource(R.string.label_layout_mode))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SystemLayoutMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.systemLayout == mode,
                    onClick = { onChange(config.copy(systemLayout = mode)) },
                    modifier = Modifier.weight(1f),
                    label = { Text(mode.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        if (config.systemLayout == SystemLayoutMode.HTOP) {
            Spacer(Modifier.height(8.dp))
            FieldLabel(stringResource(R.string.label_bar_style))
            BarStyleRow(config.barStyle) { onChange(config.copy(barStyle = it)) }
        } else {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = config.customNeofetchArt,
                onValueChange = { onChange(config.copy(customNeofetchArt = it)) },
                label = { Text(stringResource(R.string.label_custom_neofetch)) },
                minLines = 3,
                maxLines = 7,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(6.dp))
        ToggleRow(stringResource(R.string.toggle_battery), config.showBattery) { onChange(config.copy(showBattery = it)) }
        ToggleRow(stringResource(R.string.toggle_ram), config.showRam) { onChange(config.copy(showRam = it)) }
        ToggleRow(stringResource(R.string.toggle_storage), config.showStorage) { onChange(config.copy(showStorage = it)) }
        ToggleRow(stringResource(R.string.toggle_network), config.showNetwork) { onChange(config.copy(showNetwork = it)) }
        ToggleRow(stringResource(R.string.toggle_uptime), config.showUptime) { onChange(config.copy(showUptime = it)) }
    }
}

@Composable
private fun CalendarSpecificSection(config: WidgetConfig, onChange: (WidgetConfig) -> Unit) {
    SectionCard(title = stringResource(R.string.section_calendar)) {
        ToggleRow(stringResource(R.string.toggle_cal_monday), config.calendarMondayStart) {
            onChange(config.copy(calendarMondayStart = it))
        }
        ToggleRow(stringResource(R.string.toggle_cal_ru_headers), config.calendarRussianHeaders) {
            onChange(config.copy(calendarRussianHeaders = it))
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = config.countdownLabel,
            onValueChange = { onChange(config.copy(countdownLabel = it.take(24))) },
            label = { Text(stringResource(R.string.label_countdown_event)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = config.countdownDateIso,
            onValueChange = { onChange(config.copy(countdownDateIso = it.take(10))) },
            label = { Text(stringResource(R.string.label_countdown_date)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WeatherSpecificSection(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    onRefreshNow: () -> Unit,
    isBusy: Boolean
) {
    SectionCard(title = stringResource(R.string.section_weather)) {
        OutlinedTextField(
            value = config.weatherCity,
            onValueChange = { onChange(config.copy(weatherCity = it.take(36))) },
            label = { Text(stringResource(R.string.label_weather_city)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        ToggleRow(stringResource(R.string.toggle_weather_f), config.weatherUseFahrenheit) {
            onChange(config.copy(weatherUseFahrenheit = it))
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onRefreshNow, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (isBusy) R.string.state_loading else R.string.btn_weather_refresh))
        }
    }
}

@Composable
private fun TodoSpecificSection(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    items: List<TodoItem>,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (Long) -> Unit,
    onDeleteTodo: (Long) -> Unit,
    onClearCompleted: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    SectionCard(title = stringResource(R.string.section_todo)) {
        ToggleRow(stringResource(R.string.toggle_todo_completed), config.todoShowCompleted) {
            onChange(config.copy(todoShowCompleted = it))
        }
        FieldLabel(stringResource(R.string.label_todo_max_rows, config.todoMaxItems))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(4, 6, 8).forEach { count ->
                FilterChip(
                    selected = config.todoMaxItems == count,
                    onClick = { onChange(config.copy(todoMaxItems = count)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("$count") }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text(stringResource(R.string.todo_new_task)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = {
                if (draft.isNotBlank()) {
                    onAddTodo(draft)
                    draft = ""
                }
            }) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.btn_add), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(8.dp))
        for (item in items) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = item.done, onCheckedChange = { onToggleTodo(item.id) })
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onDeleteTodo(item.id) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.btn_delete), tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (items.any { it.done }) {
            OutlinedButton(onClick = onClearCompleted, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.btn_todo_clear_done))
            }
        }
    }
}

@Composable
private fun PomodoroSpecificSection(config: WidgetConfig, onChange: (WidgetConfig) -> Unit) {
    SectionCard(title = stringResource(R.string.section_pomodoro)) {
        FieldLabel(stringResource(R.string.label_pomo_work, config.pomodoroWorkMinutes))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 25, 30, 45, 50).forEach { mins ->
                FilterChip(
                    selected = config.pomodoroWorkMinutes == mins,
                    onClick = { onChange(config.copy(pomodoroWorkMinutes = mins)) },
                    label = { Text(stringResource(R.string.unit_min_short, mins)) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel(stringResource(R.string.label_pomo_break, config.pomodoroBreakMinutes))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15).forEach { mins ->
                FilterChip(
                    selected = config.pomodoroBreakMinutes == mins,
                    onClick = { onChange(config.copy(pomodoroBreakMinutes = mins)) },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.unit_min_short, mins)) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel(stringResource(R.string.label_digit_font))
        DigitFontRow(config.digitFont) { onChange(config.copy(digitFont = it)) }
    }
}

@Composable
private fun MediaSpecificSection(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    hasAccess: Boolean,
    onOpenSettings: () -> Unit
) {
    SectionCard(title = stringResource(R.string.section_media)) {
        ToggleRow(stringResource(R.string.toggle_media_eq), config.mediaShowVisualizer) {
            onChange(config.copy(mediaShowVisualizer = it))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(if (hasAccess) R.string.media_access_ok else R.string.media_access_missing),
            style = MaterialTheme.typography.bodySmall,
            color = if (hasAccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (hasAccess) R.string.btn_media_settings_open else R.string.btn_media_settings_grant))
        }
    }
}

@Composable
private fun FortuneSpecificSection(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    onNextQuote: () -> Unit
) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    SectionCard(title = stringResource(R.string.section_fortune)) {
        FieldLabel(stringResource(R.string.label_mascot))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AsciiMascot.entries.forEach { mascot ->
                FilterChip(
                    selected = config.fortuneMascot == mascot,
                    onClick = { onChange(config.copy(fortuneMascot = mascot)) },
                    modifier = Modifier.weight(1f),
                    label = { Text(mascot.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        ToggleRow(stringResource(R.string.toggle_fortune_custom), config.fortuneCustomMode) {
            onChange(config.copy(fortuneCustomMode = it))
        }
        if (config.fortuneCustomMode) {
            OutlinedTextField(
                value = config.fortuneCustomNote,
                onValueChange = { onChange(config.copy(fortuneCustomNote = it.take(140))) },
                label = { Text(stringResource(R.string.label_fortune_note)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onNextQuote, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.btn_fortune_next))
            }
        }
    }
}

@Composable
private fun PingSpecificSection(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    onRefreshNow: () -> Unit,
    isBusy: Boolean
) {
    SectionCard(title = stringResource(R.string.section_ping)) {
        OutlinedTextField(
            value = config.pingHosts,
            onValueChange = { onChange(config.copy(pingHosts = it.take(180))) },
            label = { Text(stringResource(R.string.label_ping_hosts)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = onRefreshNow, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (isBusy) R.string.state_checking else R.string.btn_ping_now))
        }
    }
}

@Composable
private fun GithubSpecificSection(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit,
    onRefreshNow: () -> Unit,
    isBusy: Boolean
) {
    SectionCard(title = stringResource(R.string.section_github)) {
        OutlinedTextField(
            value = config.githubUsername,
            onValueChange = { onChange(config.copy(githubUsername = it.take(39))) },
            label = { Text(stringResource(R.string.label_github_user)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = onRefreshNow, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (isBusy) R.string.state_loading else R.string.btn_github_load))
        }
    }
}

@Composable
private fun DigitFontRow(selected: AsciiDigitFont, onSelect: (AsciiDigitFont) -> Unit) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AsciiDigitFont.entries.forEach { font ->
            FilterChip(
                selected = font == selected,
                onClick = { onSelect(font) },
                label = { Text(font.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
private fun BarStyleRow(selected: BarStyle, onSelect: (BarStyle) -> Unit) {
    val isRu = AppLanguageStore.isRussian(LocalContext.current)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BarStyle.entries.forEach { style ->
            FilterChip(
                selected = style == selected,
                onClick = { onSelect(style) },
                label = { Text(style.displayName(isRu), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
