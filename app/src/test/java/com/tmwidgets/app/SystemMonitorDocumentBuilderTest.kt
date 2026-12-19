package com.tmwidgets.app

import com.tmwidgets.app.model.SystemLayoutMode
import com.tmwidgets.app.model.SystemMetricsSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.BarStyle
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.SystemMonitorDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemMonitorDocumentBuilderTest {

    private val snapshot = SystemMetricsSnapshot(
        hostName = "pixel",
        deviceModel = "Pixel 9 Pro",
        androidVersion = "16",
        abi = "arm64-v8a",
        uptimeFormatted = "3d 12h",
        batteryPercent = 76,
        batteryCharging = false,
        batteryTempC = 32.5f,
        ramUsedGb = 5.4f,
        ramTotalGb = 12.0f,
        ramPercent = 45,
        storageUsedGb = 96f,
        storageTotalGb = 256f,
        storagePercent = 37,
        networkType = "Wi-Fi",
        networkDetail = "420Mbps",
        updatedAtHm = "21:45"
    )

    @Test
    fun htopAndNeofetchMaintainExactColumnWidthsAcrossSizes() {
        val widths = listOf(28, 34, 38, 44)
        for (layout in SystemLayoutMode.entries) {
            for (border in BorderStyle.entries) {
                for (barStyle in BarStyle.entries) {
                    for (w in widths) {
                        val config = WidgetConfig(
                            systemLayout = layout,
                            borderStyle = border,
                            barStyle = barStyle
                        )
                        val doc = SystemMonitorDocumentBuilder.build(snapshot, config, targetColumns = w)
                        assertTrue(doc.lines.isNotEmpty())
                        for ((idx, line) in doc.lines.withIndex()) {
                            assertEquals(
                                "Line $idx mismatch layout=$layout border=$border w=$w: '${line.plainText}'",
                                doc.columns,
                                line.length
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun togglingMetricsOffRemovesTheirRows() {
        val config = WidgetConfig(
            systemLayout = SystemLayoutMode.HTOP,
            showBattery = false,
            showRam = true,
            showStorage = false,
            showNetwork = false,
            showUptime = false
        )
        val doc = SystemMonitorDocumentBuilder.build(snapshot, config, targetColumns = 38)
        val text = doc.lines.joinToString("\n") { it.plainText }
        assertTrue(text.contains("MEM"))
        assertFalse(text.contains("BAT "))
        assertFalse(text.contains("DSK "))
        assertFalse(text.contains("NET "))
    }

    @Test
    fun allMetricsOffShowsEmptyPlaceholder() {
        val config = WidgetConfig(
            systemLayout = SystemLayoutMode.HTOP,
            showBattery = false,
            showRam = false,
            showStorage = false,
            showNetwork = false
        )
        val doc = SystemMonitorDocumentBuilder.build(snapshot, config, targetColumns = 36)
        val text = doc.lines.joinToString("\n") { it.plainText }
        assertTrue(text.contains("no metrics enabled"))
    }
}
