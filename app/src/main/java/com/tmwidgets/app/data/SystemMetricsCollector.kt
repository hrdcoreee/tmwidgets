package com.tmwidgets.app.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.tmwidgets.app.model.ClockSnapshot
import com.tmwidgets.app.model.SystemMetricsSnapshot
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object SystemMetricsCollector {

    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.getDefault())
    private val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
    private val hmFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    fun collectClockSnapshot(): ClockSnapshot {
        val now = LocalDateTime.now()
        val minutesOfDay = now.hour * 60 + now.minute
        val dayProgress = ((minutesOfDay * 100) / 1440).coerceIn(0, 100)
        val dayShort = now.format(dayFormatter).replace(".", "").trim().uppercase(Locale.getDefault())
        return ClockSnapshot(
            hour24 = now.hour,
            minute = now.minute,
            dayOfWeekShort = dayShort,
            dateFormatted = now.format(dateFormatter),
            dayProgressPercent = dayProgress,
            uptimeFormatted = formatUptime(SystemClock.elapsedRealtime()),
            hostLabel = sanitizeHost(Build.MODEL)
        )
    }

    fun collectSystemMetrics(context: Context): SystemMetricsSnapshot {
        val appContext = context.applicationContext
        val now = LocalDateTime.now()

        val (batPct, batCharging, batTemp) = readBattery(appContext)
        val (ramUsed, ramTotal, ramPct) = readRam(appContext)
        val (dskUsed, dskTotal, dskPct) = readStorage()
        val (netType, netDetail) = readNetwork(appContext)
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"

        return SystemMetricsSnapshot(
            hostName = sanitizeHost(Build.MODEL),
            deviceModel = Build.MODEL.take(20),
            androidVersion = Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString(),
            abi = abi.take(10),
            uptimeFormatted = formatUptime(SystemClock.elapsedRealtime()),
            batteryPercent = batPct,
            batteryCharging = batCharging,
            batteryTempC = batTemp,
            ramUsedGb = ramUsed,
            ramTotalGb = ramTotal,
            ramPercent = ramPct,
            storageUsedGb = dskUsed,
            storageTotalGb = dskTotal,
            storagePercent = dskPct,
            networkType = netType,
            networkDetail = netDetail,
            updatedAtHm = now.format(hmFormatter)
        )
    }

    private fun readBattery(context: Context): Triple<Int, Boolean, Float?> = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (intent == null) return@runCatching Triple(0, false, null)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else 0
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempC = if (rawTemp > -1000 && rawTemp < 2000) rawTemp / 10f else null
        Triple(pct, charging, tempC)
    }.getOrDefault(Triple(0, false, null))

    private fun readRam(context: Context): Triple<Float, Float, Int> = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@runCatching Triple(0f, 1f, 0)
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem.coerceAtLeast(1L)
        val used = (total - info.availMem).coerceIn(0L, total)
        val gb = 1024f * 1024f * 1024f
        val pct = ((used * 100L) / total).toInt().coerceIn(0, 100)
        Triple(used / gb, total / gb, pct)
    }.getOrDefault(Triple(0f, 1f, 0))

    private fun readStorage(): Triple<Float, Float, Int> = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val available = stat.availableBytes.coerceIn(0L, total)
        val used = total - available
        val gb = 1024f * 1024f * 1024f
        val pct = ((used * 100L) / total).toInt().coerceIn(0, 100)
        Triple(used / gb, total / gb, pct)
    }.getOrDefault(Triple(0f, 1f, 0))

    private fun readNetwork(context: Context): Pair<String, String> = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching "OFFLINE" to ""
        val network = cm.activeNetwork ?: return@runCatching "OFFLINE" to ""
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching "OFFLINE" to ""
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETH"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELL"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "ONLINE"
        }
        val downMbps = caps.linkDownstreamBandwidthKbps / 1000
        val detail = if (downMbps > 0) "${downMbps}Mbps" else ""
        type to detail
    }.getOrDefault("OFFLINE" to "")

    fun formatUptime(elapsedMs: Long): String {
        val totalMinutes = (elapsedMs / 60_000L).coerceAtLeast(0L)
        val days = totalMinutes / (60 * 24)
        val hours = (totalMinutes % (60 * 24)) / 60
        val minutes = totalMinutes % 60
        return when {
            days > 0 -> "${days}d %02dh".format(hours)
            hours > 0 -> "${hours}h %02dm".format(minutes)
            else -> "${minutes}m"
        }
    }

    private fun sanitizeHost(model: String?): String {
        val cleaned = (model ?: "android")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")
        return cleaned.ifBlank { "android" }.take(9)
    }
}
