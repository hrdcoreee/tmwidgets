package com.tmwidgets.app.data

import android.content.Context
import com.tmwidgets.app.model.PingHostResult
import com.tmwidgets.app.model.PingSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class PingRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val hmFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun parseHosts(rawHosts: String): List<String> =
        rawHosts.split(Regex("[,;\\n\\s]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(6)

    fun getCachedOrPlaceholder(rawHosts: String): PingSnapshot {
        val hosts = parseHosts(rawHosts)
        val cached = prefs.getString(KEY_CACHE, null)
        if (cached != null) {
            decode(cached)?.let { snap ->
                val matches = snap.results.map { it.host } == hosts
                if (matches && hosts.isNotEmpty()) return snap
            }
        }
        return PingSnapshot(
            results = hosts.map { host ->
                PingHostResult(host = host, latencyMs = null, reachable = false)
            },
            updatedAtHm = "--:--"
        )
    }

    suspend fun pingAndCache(rawHosts: String): PingSnapshot = withContext(Dispatchers.IO) {
        val hosts = parseHosts(rawHosts)
        val results = coroutineScope {
            hosts.map { entry ->
                async { probeHost(entry) }
            }.awaitAll()
        }
        val snapshot = PingSnapshot(
            results = results,
            updatedAtHm = LocalTime.now().format(hmFormatter)
        )
        save(snapshot)
        snapshot
    }

    private fun probeHost(rawEntry: String): PingHostResult {
        val (host, port) = splitHostPort(rawEntry)
        val startNs = System.nanoTime()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 2500)
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            PingHostResult(host = rawEntry, latencyMs = elapsedMs, reachable = true)
        } catch (_: Exception) {
            PingHostResult(host = rawEntry, latencyMs = null, reachable = false)
        }
    }

    private fun splitHostPort(entry: String): Pair<String, Int> {
        val cleaned = entry.removePrefix("https://").removePrefix("http://").substringBefore("/")
        val colonIdx = cleaned.lastIndexOf(':')
        if (colonIdx > 0) {
            val portStr = cleaned.substring(colonIdx + 1)
            val parsedPort = portStr.toIntOrNull()
            if (parsedPort != null && parsedPort in 1..65535) {
                return cleaned.substring(0, colonIdx) to parsedPort
            }
        }
        val isIpv4 = cleaned.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))
        val defaultPort = if (isIpv4) 53 else 443
        return cleaned to defaultPort
    }

    private fun save(snapshot: PingSnapshot) {
        val arr = JSONArray()
        for (res in snapshot.results) {
            arr.put(
                JSONObject().apply {
                    put("host", res.host)
                    if (res.latencyMs != null) put("ms", res.latencyMs)
                    put("ok", res.reachable)
                }
            )
        }
        val obj = JSONObject().apply {
            put("updatedAt", snapshot.updatedAtHm)
            put("results", arr)
        }
        prefs.edit().putString(KEY_CACHE, obj.toString()).apply()
    }

    private fun decode(raw: String): PingSnapshot? = runCatching {
        val obj = JSONObject(raw)
        val arr = obj.getJSONArray("results")
        val list = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                add(
                    PingHostResult(
                        host = item.getString("host"),
                        latencyMs = if (item.has("ms")) item.getInt("ms") else null,
                        reachable = item.optBoolean("ok", false)
                    )
                )
            }
        }
        PingSnapshot(results = list, updatedAtHm = obj.optString("updatedAt", "--:--"))
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "tmwidgets_ping_cache"
        private const val KEY_CACHE = "last_ping_json"
    }
}
