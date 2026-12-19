package com.tmwidgets.app

import com.tmwidgets.app.model.WeatherCondition
import com.tmwidgets.app.model.WeatherForecastSlot
import com.tmwidgets.app.model.WeatherSnapshot
import com.tmwidgets.app.model.WidgetConfig
import com.tmwidgets.app.tui.BorderStyle
import com.tmwidgets.app.tui.WeatherDocumentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherDocumentBuilderTest {

    @Test
    fun allIconsAreFiveByThirteen() {
        for (cond in WeatherCondition.entries) {
            val icon = WeatherDocumentBuilder.asciiIcon(cond)
            assertEquals("Row count for $cond", 5, icon.size)
            for (row in icon) {
                assertEquals("Row width for $cond: '$row'", 13, row.length)
            }
        }
    }

    @Test
    fun buildsUniformDocumentWithForecastAndError() {
        val snap = WeatherSnapshot(
            city = "Moscow",
            tempDisplay = -2,
            feelsLikeDisplay = -6,
            unitSymbol = "°C",
            windKmh = 12,
            humidityPercent = 85,
            condition = WeatherCondition.SNOW,
            updatedAtHm = "12:00",
            forecast = listOf(
                WeatherForecastSlot("09h", -3, WeatherCondition.CLOUDY),
                WeatherForecastSlot("15h", 0, WeatherCondition.PARTLY_CLOUDY),
                WeatherForecastSlot("21h", -4, WeatherCondition.SNOW)
            )
        )
        for (border in BorderStyle.entries) {
            val doc = WeatherDocumentBuilder.build(snap, WidgetConfig(borderStyle = border), targetColumns = 38)
            val text = doc.lines.joinToString("\n") { it.plainText }
            assertTrue(text.contains("-2°C"))
            assertTrue(text.contains("09h"))
            for ((i, line) in doc.lines.withIndex()) {
                assertEquals("Line $i border=$border", doc.columns, line.length)
            }
        }

        val errDoc = WeatherDocumentBuilder.build(snap.copy(errorMessage = "offline"), WidgetConfig(), 34)
        assertTrue(errDoc.lines.joinToString("\n") { it.plainText }.contains("offline"))
        errDoc.lines.forEach { assertEquals(errDoc.columns, it.length) }
    }
}
