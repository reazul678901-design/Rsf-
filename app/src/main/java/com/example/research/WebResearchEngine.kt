package com.example.research

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ResearchSource(
    val title: String,
    val url: String,
    val snippet: String,
    val provider: String,
    val verified: Boolean = true
)

data class ResearchFetchResult(
    val query: String,
    val sources: List<ResearchSource>,
    val weatherSummary: String? = null,
    val errorNote: String? = null
)

data class WeatherSnapshot(
    val temperatureC: Int,
    val humidityPercent: Int,
    val condition: String,
    val location: String
)

class WebResearchEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun searchMultiSource(query: String, deepMode: Boolean = true): ResearchFetchResult =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val wikiDeferred = async { fetchWikipedia(query) }
                val ddgDeferred = async { fetchDuckDuckGo(query) }
                val hnDeferred = async { if (deepMode) fetchHackerNews(query) else emptyList() }
                val weatherDeferred = async {
                    if (query.contains("weather", ignoreCase = true) ||
                        query.contains("temperature", ignoreCase = true) ||
                        query.contains("forecast", ignoreCase = true)
                    ) {
                        fetchWeatherForQuery(query)
                    } else null
                }

                val sources = mutableListOf<ResearchSource>()
                sources.addAll(wikiDeferred.await())
                sources.addAll(ddgDeferred.await())
                sources.addAll(hnDeferred.await())
                val weather = weatherDeferred.await()

                val errorNote = if (sources.isEmpty() && weather == null) {
                    "No live web snippets matched or network is offline. Any AI answer will be clearly marked as unverified internal knowledge."
                } else null

                ResearchFetchResult(
                    query = query,
                    sources = sources.distinctBy { it.url },
                    weatherSummary = weather,
                    errorNote = errorNote
                )
            }
        }

    suspend fun analyzeWebsite(rawUrl: String): ResearchSource = withContext(Dispatchers.IO) {
        val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ARFIN-AI-Research/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} fetching $url")
            }
            val html = resp.body?.string().orEmpty()
            val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
            val title = titleMatch?.groupValues?.getOrNull(1)?.replace(Regex("\\s+"), " ")?.trim() ?: url
            val cleanedText = html
                .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("&nbsp;|&amp;|&lt;|&gt;|&quot;"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(4000)

            ResearchSource(
                title = title,
                url = url,
                snippet = cleanedText.ifBlank { "No readable text extracted from HTML." },
                provider = "Live Webpage Fetch",
                verified = true
            )
        }
    }

    private fun fetchWikipedia(query: String): List<ResearchSource> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit=4&srsearch=$encoded")
            .header("User-Agent", "ARFIN-AI/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr = root.optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
            (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                val title = item.getString("title")
                val snippet = item.optString("snippet").replace(Regex("<[^>]+>"), "")
                val pageUrl = "https://en.wikipedia.org/wiki/${URLEncoder.encode(title.replace(" ", "_"), "UTF-8")}"
                ResearchSource(title = title, url = pageUrl, snippet = snippet, provider = "Wikipedia")
            }
        }
    }.getOrDefault(emptyList())

    private fun fetchDuckDuckGo(query: String): List<ResearchSource> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
            .header("User-Agent", "ARFIN-AI/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val root = JSONObject(resp.body?.string().orEmpty())
            val results = mutableListOf<ResearchSource>()
            val absText = root.optString("AbstractText")
            val absUrl = root.optString("AbstractURL")
            val heading = root.optString("Heading").ifBlank { query }
            if (absText.isNotBlank() && absUrl.isNotBlank()) {
                results.add(ResearchSource(heading, absUrl, absText, "DuckDuckGo Instant"))
            }
            val topics = root.optJSONArray("RelatedTopics")
            if (topics != null) {
                for (i in 0 until minOf(topics.length(), 4)) {
                    val obj = topics.optJSONObject(i) ?: continue
                    val text = obj.optString("Text")
                    val firstUrl = obj.optString("FirstURL")
                    if (text.isNotBlank() && firstUrl.isNotBlank()) {
                        results.add(
                            ResearchSource(
                                title = text.take(60),
                                url = firstUrl,
                                snippet = text,
                                provider = "Web Reference"
                            )
                        )
                    }
                }
            }
            results
        }
    }.getOrDefault(emptyList())

    private fun fetchHackerNews(query: String): List<ResearchSource> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://hn.algolia.com/api/v1/search?query=$encoded&hitsPerPage=3")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val hits = JSONObject(resp.body?.string().orEmpty()).optJSONArray("hits") ?: return emptyList()
            (0 until hits.length()).mapNotNull { i ->
                val obj = hits.getJSONObject(i)
                val title = obj.optString("title").ifBlank { return@mapNotNull null }
                val url = obj.optString("url").ifBlank { "https://news.ycombinator.com/item?id=${obj.optString("objectID")}" }
                val points = obj.optInt("points", 0)
                val comments = obj.optInt("num_comments", 0)
                ResearchSource(
                    title = title,
                    url = url,
                    snippet = "Tech discussion • $points points, $comments comments (Author: ${obj.optString("author")})",
                    provider = "Tech News (HN)"
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun fetchWeatherForQuery(query: String): String? = runCatching {
        val cityCandidate = query
            .replace(Regex("(?i)weather|forecast|temperature|in|at|for|today|what|is|the"), "")
            .trim()
            .ifBlank { "Dhaka" }
        val encodedCity = URLEncoder.encode(cityCandidate, "UTF-8")
        val geoReq = Request.Builder()
            .url("https://geocoding-api.open-meteo.com/v1/search?name=$encodedCity&count=1&language=en&format=json")
            .build()
        val (lat, lon, resolvedName) = client.newCall(geoReq).execute().use { resp ->
            val first = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results")?.optJSONObject(0)
                ?: return null
            Triple(first.getDouble("latitude"), first.getDouble("longitude"), "${first.getString("name")}, ${first.optString("country")}")
        }
        val weatherReq = Request.Builder()
            .url("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min&timezone=auto")
            .build()
        client.newCall(weatherReq).execute().use { resp ->
            val root = JSONObject(resp.body?.string().orEmpty())
            val current = root.getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val humidity = current.getInt("relative_humidity_2m")
            val wind = current.getDouble("wind_speed_10m")
            "Verified Live Weather ($resolvedName via Open-Meteo): ${temp}°C, Humidity ${humidity}%, Wind ${wind} km/h"
        }
    }.getOrNull()

    suspend fun fetchCurrentWeatherSnapshot(city: String = "Dhaka"): WeatherSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val encodedCity = URLEncoder.encode(city.ifBlank { "Dhaka" }, "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encodedCity&count=1&language=en&format=json")
                .build()
            val (lat, lon, resolvedName) = client.newCall(geoReq).execute().use { resp ->
                val first = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results")?.optJSONObject(0)
                    ?: return@runCatching null
                Triple(first.getDouble("latitude"), first.getDouble("longitude"), first.getString("name"))
            }
            val weatherReq = Request.Builder()
                .url("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code&timezone=auto")
                .build()
            client.newCall(weatherReq).execute().use { resp ->
                val current = JSONObject(resp.body?.string().orEmpty()).getJSONObject("current")
                val temp = current.getDouble("temperature_2m").toInt()
                val humidity = current.getInt("relative_humidity_2m")
                val code = current.optInt("weather_code", 0)
                val condition = when (code) {
                    0 -> "Clear"
                    1, 2, 3 -> "Cloudy"
                    45, 48 -> "Foggy"
                    in 51..67 -> "Rain"
                    in 71..77 -> "Snow"
                    in 80..99 -> "Showers"
                    else -> "Fair"
                }
                WeatherSnapshot(
                    temperatureC = temp,
                    humidityPercent = humidity,
                    condition = condition,
                    location = resolvedName
                )
            }
        }.getOrNull()
    }
}
