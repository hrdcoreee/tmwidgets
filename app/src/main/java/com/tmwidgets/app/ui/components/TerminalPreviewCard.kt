package com.tmwidgets.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tmwidgets.app.R
import com.tmwidgets.app.data.AppLanguageStore
import com.tmwidgets.app.model.CalendarSnapshot
import com.tmwidgets.app.model.ClockSnapshot
import com.tmwidgets.app.model.FortuneSnapshot
import com.tmwidgets.app.model.GithubSnapshot
import com.tmwidgets.app.model.MediaSnapshot
import com.tmwidgets.app.model.PingSnapshot
import com.tmwidgets.app.model.PomodoroSnapshot
import com.tmwidgets.app.model.SystemMetricsSnapshot
import com.tmwidgets.app.model.TodoSnapshot
import com.tmwidgets.app.model.WeatherSnapshot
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
import com.tmwidgets.app.tui.SystemMonitorDocumentBuilder
import com.tmwidgets.app.tui.TerminalDocument
import com.tmwidgets.app.tui.TerminalGridSizer
import com.tmwidgets.app.tui.TodoDocumentBuilder
import com.tmwidgets.app.tui.WeatherDocumentBuilder
import com.tmwidgets.app.widget.WidgetRegistry
import kotlin.math.roundToInt

data class WidgetPreviewData(
    val clock: ClockSnapshot,
    val system: SystemMetricsSnapshot,
    val calendar: CalendarSnapshot,
    val weather: WeatherSnapshot,
    val todo: TodoSnapshot,
    val pomodoro: PomodoroSnapshot,
    val media: MediaSnapshot,
    val fortune: FortuneSnapshot,
    val ping: PingSnapshot,
    val github: GithubSnapshot
)

@Composable
fun WidgetPreviewCard(
    widgetType: WidgetType,
    config: WidgetConfig,
    data: WidgetPreviewData,
    modifier: Modifier = Modifier,
    height: Dp = 188.dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isRussian = AppLanguageStore.isRussian(context)
    val widthPx = with(density) { 360.dp.toPx().roundToInt() }
    val heightPx = with(density) { height.toPx().roundToInt() }
    val cornerPx = with(density) { 14.dp.toPx() }

    val bitmap = remember(widgetType, config, data, widthPx, heightPx, isRussian) {
        val spec = WidgetRegistry.specFor(widgetType)
        val palette = TerminalPaletteResolver.resolve(context, config)
        val (regularTf, boldTf) = TerminalFontLoader.load(context, config.terminalFont)
        val ratio = TerminalBitmapRenderer.measureLineToCharRatio(regularTf)

        val seedCols = spec.minCols.coerceAtLeast(34).coerceAtMost(spec.maxCols)
        val pass1 = buildPreviewDoc(widgetType, config, data, seedCols, isRussian)
        val idealCols = TerminalGridSizer.computeIdealColumns(
            widthPx = widthPx,
            heightPx = heightPx,
            rowCount = pass1.lines.size,
            lineToCharRatio = ratio,
            minCols = spec.minCols,
            maxCols = spec.maxCols
        )
        val doc = if (idealCols != pass1.columns) {
            buildPreviewDoc(widgetType, config, data, idealCols, isRussian)
        } else {
            pass1
        }

        TerminalBitmapRenderer.render(
            document = doc,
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
            cornerRadiusPx = cornerPx
        )
    }

    PreviewBackdrop(modifier = modifier.fillMaxWidth().height(height)) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.preview_cd, widgetType.displayName(isRussian)),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    }
}

@Composable
fun ClockPreviewCard(
    snapshot: ClockSnapshot,
    config: WidgetConfig,
    modifier: Modifier = Modifier,
    height: Dp = 176.dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isRussian = AppLanguageStore.isRussian(context)
    val widthPx = with(density) { 360.dp.toPx().roundToInt() }
    val heightPx = with(density) { height.toPx().roundToInt() }
    val cornerPx = with(density) { 14.dp.toPx() }

    val bitmap = remember(snapshot, config, widthPx, heightPx) {
        val spec = WidgetRegistry.specFor(WidgetType.CLOCK)
        val palette = TerminalPaletteResolver.resolve(context, config)
        val (regularTf, boldTf) = TerminalFontLoader.load(context, config.terminalFont)
        val ratio = TerminalBitmapRenderer.measureLineToCharRatio(regularTf)
        val pass1 = ClockDocumentBuilder.build(snapshot, config, targetColumns = 34)
        val idealCols = TerminalGridSizer.computeIdealColumns(
            widthPx = widthPx,
            heightPx = heightPx,
            rowCount = pass1.lines.size,
            lineToCharRatio = ratio,
            minCols = spec.minCols,
            maxCols = spec.maxCols
        )
        val doc = if (idealCols != pass1.columns) {
            ClockDocumentBuilder.build(snapshot, config, targetColumns = idealCols)
        } else {
            pass1
        }
        TerminalBitmapRenderer.render(
            document = doc,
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
            cornerRadiusPx = cornerPx
        )
    }

    PreviewBackdrop(modifier = modifier.fillMaxWidth().height(height)) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.preview_cd, WidgetType.CLOCK.displayName(isRussian)),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    }
}

private fun buildPreviewDoc(
    widgetType: WidgetType,
    config: WidgetConfig,
    data: WidgetPreviewData,
    columns: Int,
    isRussian: Boolean
): TerminalDocument = when (widgetType) {
    WidgetType.CLOCK -> ClockDocumentBuilder.build(data.clock, config, targetColumns = columns)
    WidgetType.SYSTEM_MONITOR -> SystemMonitorDocumentBuilder.build(data.system, config, targetColumns = columns)
    WidgetType.CALENDAR -> CalendarDocumentBuilder.build(data.calendar, config, targetColumns = columns)
    WidgetType.WEATHER -> WeatherDocumentBuilder.build(data.weather, config, targetColumns = columns, isRussian = isRussian)
    WidgetType.TODO -> TodoDocumentBuilder.build(data.todo, config, targetColumns = columns, isRussian = isRussian)
    WidgetType.POMODORO -> PomodoroDocumentBuilder.build(data.pomodoro, config, targetColumns = columns)
    WidgetType.MEDIA -> MediaDocumentBuilder.build(data.media, config, targetColumns = columns, isRussian = isRussian)
    WidgetType.FORTUNE -> FortuneDocumentBuilder.build(data.fortune, config, targetColumns = columns)
    WidgetType.PING -> PingDocumentBuilder.build(data.ping, config, targetColumns = columns, isRussian = isRussian)
    WidgetType.GITHUB -> GithubDocumentBuilder.build(data.github, config, targetColumns = columns)
}

@Composable
private fun PreviewBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1A2233),
                        Color(0xFF281E38),
                        Color(0xFF13262E)
                    )
                )
            )
            val cell = 14.dp.toPx()
            val cols = (size.width / cell).toInt() + 1
            val rows = (size.height / cell).toInt() + 1
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.045f),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
        content()
    }
}
