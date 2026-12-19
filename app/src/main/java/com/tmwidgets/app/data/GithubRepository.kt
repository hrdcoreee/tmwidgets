package com.tmwidgets.app.data

import android.content.Context
import com.tmwidgets.app.model.GithubSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class GithubRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val hmFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun getCachedOrPlaceholder(username: String): GithubSnapshot {
        val cleanUser = username.trim().removePrefix("@").ifBlank { "torvalds" }
        val raw = prefs.getString(cacheKey(cleanUser), null)
        if (raw != null) {
            decode(raw)?.let { return it }
        }
        // Deterministic preview pattern until live fetch runs
        val sampleLevels = List(196) { idx ->
            val seed = (idx * 7 + cleanUser.length * 3) % 11
            when {
                seed == 0 || seed == 4 -> 0
                seed in 1..3 -> 1
                seed in 5..7 -> 2
                seed == 8 || seed == 9 -> 3
                else -> 4
            }
        }
        return GithubSnapshot(
            username = cleanUser,
            totalContributions = 0,
            currentStreakDays = 0,
            dailyLevels = sampleLevels,
            updatedAtHm = "--:--"
        )
    }

    suspend fun fetchAndCache(username: String): GithubSnapshot = withContext(Dispatchers.IO) {
        val cleanUser = username.trim().removePrefix("@").ifBlank { "torvalds" }
        try {
            val encoded = URLEncoder.encode(cleanUser, "UTF-8")
            val url = "https://github-contributions-api.jogruber.de/v4/$encoded?y=last"
            val json = JSONObject(httpGet(url))
            val totalObj = json.optJSONObject("total")
            val totalLastYear = totalObj?.optInt("lastYear", 0) ?: 0
            val contribArr = json.optJSONArray("contributions") ?: JSONArray()

            val levels = mutableListOf<Int>()
            val counts = mutableListOf<Int>()
            for (i in 0 until contribArr.length()) {
                val item = contribArr.getJSONObject(i)
                levels.add(item.optInt("level", 0).coerceIn(0, 4))
                counts.add(item.optInt("count", 0))
            }

            // Compute current streak from the end (allow today to be 0 if yesterday had commits)
            var streak = 0
            var idx = counts.lastIndex
            if (idx >= 0 && counts[idx] == 0) {
                idx--
            }
            while (idx >= 0 && counts[idx] > 0) {
                streak++
                idx--
            }

            val updatedAt = LocalTime.now().format(hmFormatter)
            val trimmedLevels = levels.takeLast(210)
            val snapshot = GithubSnapshot(
                username = cleanUser,
                totalContributions = totalLastYear,
                currentStreakDays = streak,
                dailyLevels = trimmedLevels,
                updatedAtHm = updatedAt
            )
            save(snapshot)
            snapshot
        } catch (_: Exception) {
            val cached = prefs.getString(cacheKey(cleanUser), null)?.let { decode(it) }
            cached ?: GithubSnapshot(
                username = cleanUser,
                totalContributions = 0,
                currentStreakDays = 0,
                dailyLevels = emptyList(),
                updatedAtHm = "--:--",
                errorMessage = if (AppLanguageStore.isRussian(appContext)) "не удалось загрузить" else "fetch failed"
            )
        }
    }

    private fun save(snapshot: GithubSnapshot) {
        val obj = JSONObject().apply {
            put("username", snapshot.username)
            put("total", snapshot.totalContributions)
            put("streak", snapshot.currentStreakDays)
            put("updatedAt", snapshot.updatedAtHm)
            put("levels", JSONArray(snapshot.dailyLevels))
        }
        prefs.edit().putString(cacheKey(snapshot.username), obj.toString()).apply()
    }

    private fun decode(raw: String): GithubSnapshot? = runCatching {
        val obj = JSONObject(raw)
        val arr = obj.getJSONArray("levels")
        val levels = buildList {
            for (i in 0 until arr.length()) {
                add(arr.getInt(i))
            }
        }
        GithubSnapshot(
            username = obj.getString("username"),
            totalContributions = obj.getInt("total"),
            currentStreakDays = obj.getInt("streak"),
            dailyLevels = levels,
            updatedAtHm = obj.optString("updatedAt", "--:--")
        )
    }.getOrNull()

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "TMWidgets-Android/2.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun cacheKey(username: String): String = "gh_${username.lowercase(Locale.ROOT)}"

    companion object {
        private const val PREFS_NAME = "tmwidgets_github_cache"
    }
}
