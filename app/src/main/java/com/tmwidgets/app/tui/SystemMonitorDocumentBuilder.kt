package com.tmwidgets.app.tui

import com.tmwidgets.app.model.SystemLayoutMode
import com.tmwidgets.app.model.SystemMetricsSnapshot
import com.tmwidgets.app.model.WidgetConfig
import java.util.Locale

object SystemMonitorDocumentBuilder {

    private val defaultNeofetchLogo = listOf(
        "  ▄   ▄  ",
        " ▄█████▄ ",
        " █ ▀ ▀ █ ",
        "▄███████▄",
        "█ █████ █",
        "▀ █   █ ▀",
        "  ▀▀ ▀▀  "
    )

    fun build(
        snapshot: SystemMetricsSnapshot,
        config: WidgetConfig,
        targetColumns: Int = 38
    ): TerminalDocument {
        val safeCols = targetColumns.coerceAtLeast(28)
        return when (config.systemLayout) {
            SystemLayoutMode.HTOP -> buildHtop(snapshot, config, safeCols)
            SystemLayoutMode.NEOFETCH -> buildNeofetch(snapshot, config, safeCols)
        }
    }

    private fun buildHtop(
        snapshot: SystemMetricsSnapshot,
        config: WidgetConfig,
        columns: Int
    ): TerminalDocument {
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val host = snapshot.hostName.ifBlank { "android" }
        val headerTitle = config.customUserHost.trim().ifBlank { "htop@$host" }

        if (config.showHeader) {
            box.topBorder(title = headerTitle, rightTag = snapshot.updatedAtHm)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        val osLeft = listOf(
            TerminalSpan("OS ", TerminalColorRole.MUTED),
            TerminalSpan("Android ${snapshot.androidVersion}", TerminalColorRole.SECONDARY),
            if (columns >= 38) TerminalSpan(" (${snapshot.abi})", TerminalColorRole.MUTED) else TerminalSpan("", TerminalColorRole.MUTED)
        )
        val uptimeRight = if (config.showUptime) {
            listOf(
                TerminalSpan("UP ", TerminalColorRole.MUTED),
                TerminalSpan(snapshot.uptimeFormatted, TerminalColorRole.PROMPT)
            )
        } else {
            emptyList()
        }
        box.twoColumnRow(osLeft, uptimeRight)

        val hasAnyMetric = config.showBattery || config.showRam || config.showStorage || config.showNetwork
        if (hasAnyMetric) {
            box.divider()
        }

        if (config.showBattery) {
            val tempPart = if (snapshot.batteryCharging) {
                "CHG"
            } else {
                snapshot.batteryTempC?.let { "%.0f°C".format(Locale.US, it) } ?: "BAT"
            }
            box.row(
                metricBarRow(
                    innerWidth = box.innerWidth,
                    label = "BAT",
                    percent = snapshot.batteryPercent,
                    detail = tempPart,
                    barStyle = config.barStyle,
                    fillRole = batteryColorRole(snapshot.batteryPercent, snapshot.batteryCharging)
                )
            )
        }

        if (config.showRam) {
            val detail = "%.1f/%.0fG".format(Locale.US, snapshot.ramUsedGb, snapshot.ramTotalGb)
            box.row(
                metricBarRow(
                    innerWidth = box.innerWidth,
                    label = "MEM",
                    percent = snapshot.ramPercent,
                    detail = detail,
                    barStyle = config.barStyle,
                    fillRole = usageColorRole(snapshot.ramPercent)
                )
            )
        }

        if (config.showStorage) {
            val detail = "%.0f/%.0fG".format(Locale.US, snapshot.storageUsedGb, snapshot.storageTotalGb)
            box.row(
                metricBarRow(
                    innerWidth = box.innerWidth,
                    label = "DSK",
                    percent = snapshot.storagePercent,
                    detail = detail,
                    barStyle = config.barStyle,
                    fillRole = usageColorRole(snapshot.storagePercent)
                )
            )
        }

        if (config.showNetwork) {
            val isOffline = snapshot.networkType.equals("OFFLINE", ignoreCase = true)
            val dotRole = if (isOffline) TerminalColorRole.DANGER else TerminalColorRole.PROMPT
            val left = listOf(
                TerminalSpan("NET ", TerminalColorRole.MUTED),
                TerminalSpan("● ", dotRole),
                TerminalSpan(snapshot.networkType, if (isOffline) TerminalColorRole.DANGER else TerminalColorRole.PRIMARY, bold = true)
            )
            val right = if (snapshot.networkDetail.isNotBlank()) {
                listOf(TerminalSpan(snapshot.networkDetail, TerminalColorRole.SECONDARY))
            } else {
                emptyList()
            }
            box.twoColumnRow(left, right)
        }

        if (!hasAnyMetric) {
            box.centeredRow("no metrics enabled", TerminalColorRole.MUTED)
        }

        val footer = config.customFooter.trim().ifBlank { "tap: sync" }
        box.bottomBorder(footer = footer)
        return box.build()
    }

    private fun buildNeofetch(
        snapshot: SystemMetricsSnapshot,
        config: WidgetConfig,
        columns: Int
    ): TerminalDocument {
        val box = TuiBoxBuilder(columns, config.borderStyle)
        val host = snapshot.hostName.ifBlank { "android" }
        val userHostLabel = config.customUserHost.trim().ifBlank { "user@$host" }

        if (config.showHeader) {
            box.topBorder(title = "neofetch", rightTag = snapshot.updatedAtHm)
        } else if (config.borderStyle != BorderStyle.NONE) {
            box.topBorder()
        }

        val logoLines = resolveLogoLines(config.customNeofetchArt)
        val logoWidth = logoLines.maxOfOrNull { it.length } ?: 9

        val infoLines = mutableListOf<List<TerminalSpan>>()
        infoLines.add(listOf(TerminalSpan(userHostLabel, TerminalColorRole.PROMPT, bold = true)))
        infoLines.add(
            listOf(
                TerminalSpan("os: ", TerminalColorRole.ACCENT, bold = true),
                TerminalSpan("Android ${snapshot.androidVersion}", TerminalColorRole.PRIMARY)
            )
        )
        infoLines.add(
            listOf(
                TerminalSpan("dev: ", TerminalColorRole.ACCENT, bold = true),
                TerminalSpan(snapshot.deviceModel, TerminalColorRole.PRIMARY)
            )
        )
        if (config.showUptime) {
            infoLines.add(
                listOf(
                    TerminalSpan("up: ", TerminalColorRole.ACCENT, bold = true),
                    TerminalSpan(snapshot.uptimeFormatted, TerminalColorRole.SECONDARY)
                )
            )
        }
        if (config.showBattery) {
            val chg = if (snapshot.batteryCharging) " +" else ""
            val temp = snapshot.batteryTempC?.let { " %.0f°C".format(Locale.US, it) } ?: ""
            infoLines.add(
                listOf(
                    TerminalSpan("bat: ", TerminalColorRole.ACCENT, bold = true),
                    TerminalSpan("${snapshot.batteryPercent}%$chg$temp", batteryColorRole(snapshot.batteryPercent, snapshot.batteryCharging))
                )
            )
        }
        if (config.showRam) {
            infoLines.add(
                listOf(
                    TerminalSpan("mem: ", TerminalColorRole.ACCENT, bold = true),
                    TerminalSpan(
                        "%.1f/%.1fG (%d%%)".format(Locale.US, snapshot.ramUsedGb, snapshot.ramTotalGb, snapshot.ramPercent),
                        usageColorRole(snapshot.ramPercent)
                    )
                )
            )
        }
        if (config.showStorage) {
            infoLines.add(
                listOf(
                    TerminalSpan("dsk: ", TerminalColorRole.ACCENT, bold = true),
                    TerminalSpan(
                        "%.0f/%.0fG (%d%%)".format(Locale.US, snapshot.storageUsedGb, snapshot.storageTotalGb, snapshot.storagePercent),
                        usageColorRole(snapshot.storagePercent)
                    )
                )
            )
        }
        if (config.showNetwork) {
            val isOffline = snapshot.networkType.equals("OFFLINE", ignoreCase = true)
            val detail = if (snapshot.networkDetail.isNotBlank()) " ${snapshot.networkDetail}" else ""
            infoLines.add(
                listOf(
                    TerminalSpan("net: ", TerminalColorRole.ACCENT, bold = true),
                    TerminalSpan("${snapshot.networkType}$detail", if (isOffline) TerminalColorRole.DANGER else TerminalColorRole.SECONDARY)
                )
            )
        }

        val showSideLogo = columns >= (logoWidth + 25)
        if (showSideLogo) {
            val totalRows = maxOf(logoLines.size, infoLines.size)
            for (i in 0 until totalRows) {
                val logoPart = (logoLines.getOrNull(i) ?: "").padEnd(logoWidth, ' ')
                val infoPart = infoLines.getOrNull(i).orEmpty()
                val spans = buildList {
                    add(TerminalSpan(logoPart, TerminalColorRole.PROMPT, bold = true))
                    add(TerminalSpan("  ", TerminalColorRole.PRIMARY))
                    addAll(infoPart)
                }
                box.row(spans)
            }
        } else {
            for (infoPart in infoLines) {
                box.row(infoPart)
            }
        }

        box.row(
            listOf(
                if (showSideLogo) TerminalSpan(" ".repeat(logoWidth + 2), TerminalColorRole.PRIMARY) else TerminalSpan("", TerminalColorRole.PRIMARY),
                TerminalSpan("██ ", TerminalColorRole.PRIMARY),
                TerminalSpan("██ ", TerminalColorRole.ACCENT),
                TerminalSpan("██ ", TerminalColorRole.SECONDARY),
                TerminalSpan("██ ", TerminalColorRole.WARNING),
                TerminalSpan("██", TerminalColorRole.DANGER)
            )
        )

        val footer = config.customFooter.trim().takeIf { it.isNotEmpty() }
        box.bottomBorder(footer = footer)
        return box.build()
    }

    private fun resolveLogoLines(customArt: String): List<String> {
        val trimmedLines = customArt
            .lines()
            .map { it.trimEnd() }
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }
            .take(7)
        if (trimmedLines.isEmpty()) return defaultNeofetchLogo
        val width = trimmedLines.maxOf { it.length }.coerceIn(1, 12)
        return trimmedLines.map { it.take(width).padEnd(width, ' ') }
    }

    private fun metricBarRow(
        innerWidth: Int,
        label: String,
        percent: Int,
        detail: String,
        barStyle: BarStyle,
        fillRole: TerminalColorRole
    ): List<TerminalSpan> {
        val pct = percent.coerceIn(0, 100)
        val labelText = "$label "
        val pctText = " %3d%%".format(pct)
        val showDetail = innerWidth >= 32 && detail.isNotBlank()
        val detailText = if (showDetail) " ${detail.padStart(8)}" else ""
        val reserved = labelText.length + 2 + pctText.length + detailText.length
        val barInnerWidth = (innerWidth - reserved).coerceAtLeast(5)

        val barSpans = AsciiBars.renderBarSpans(pct, barInnerWidth, barStyle, fillRole)
        return buildList {
            add(TerminalSpan(labelText, TerminalColorRole.ACCENT, bold = true))
            addAll(barSpans)
            add(TerminalSpan(pctText, fillRole, bold = true))
            if (detailText.isNotEmpty()) {
                add(TerminalSpan(detailText, TerminalColorRole.MUTED))
            }
        }
    }

    fun usageColorRole(percent: Int): TerminalColorRole = when {
        percent >= 90 -> TerminalColorRole.DANGER
        percent >= 70 -> TerminalColorRole.WARNING
        else -> TerminalColorRole.ACCENT
    }

    fun batteryColorRole(percent: Int, charging: Boolean): TerminalColorRole = when {
        charging -> TerminalColorRole.PROMPT
        percent <= 15 -> TerminalColorRole.DANGER
        percent <= 30 -> TerminalColorRole.WARNING
        else -> TerminalColorRole.ACCENT
    }
}
