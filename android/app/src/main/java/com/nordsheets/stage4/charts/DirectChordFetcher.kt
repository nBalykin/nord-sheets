package com.nordsheets.stage4.charts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.concurrent.TimeUnit

object DirectChordFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    suspend fun fetchFromUrl(rawUrl: String): Result<ParsedImportedChart> = withContext(Dispatchers.IO) {
        runCatching {
            val url = normalizeUrl(rawUrl)
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Accept", "text/html,application/xhtml+xml,text/plain;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
                .build()

            val bodyText = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                resp.body?.string() ?: error("Пустой ответ сервера")
            }

            val lowerUrl = url.lowercase()
            if (lowerUrl.endsWith(".cho") || lowerUrl.endsWith(".pro") || lowerUrl.endsWith(".txt")) {
                return@runCatching ChartImportParser.parseImportedChordText(bodyText)
            }

            val doc = Jsoup.parse(bodyText, url)

            // 1. Ultimate Guitar JSON store
            if (lowerUrl.contains("ultimate-guitar.com")) {
                parseUltimateGuitar(doc)?.let { return@runCatching it }
            }

            // 2. AmDm.ru
            if (lowerUrl.contains("amdm.ru")) {
                parseAmDm(doc)?.let { return@runCatching it }
            }

            // 3. Freetar
            if (lowerUrl.contains("freetar")) {
                parseFreetar(doc)?.let { return@runCatching it }
            }

            // Generic fallback: try UG store first, then largest <pre>, then article/main
            parseUltimateGuitar(doc)?.let { return@runCatching it }

            val preBlocks = doc.select("pre")
                .map { it.wholeText().trim() }
                .filter { it.length >= 20 }
            val bestPre = preBlocks.maxByOrNull { it.length }
            if (bestPre != null) {
                val title = doc.selectFirst("h1")?.text()?.trim().orEmpty()
                return@runCatching ChartImportParser.parseImportedChordText(
                    bestPre,
                    ImportedChartMeta(title = title)
                )
            }

            val articleText = doc.selectFirst("article, main, .tab-content, .chords")?.wholeText()?.trim()
            if (!articleText.isNullOrBlank()) {
                val title = doc.selectFirst("h1")?.text()?.trim().orEmpty()
                return@runCatching ChartImportParser.parseImportedChordText(
                    articleText,
                    ImportedChartMeta(title = title)
                )
            }

            error("На странице не найдены аккорды или текст песни")
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) error("Введите ссылку на страницу с аккордами")
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun parseUltimateGuitar(doc: org.jsoup.nodes.Document): ParsedImportedChart? {
        val storeEl = doc.selectFirst("div.js-store[data-content]") ?: return null
        val dataContent = storeEl.attr("data-content")
        if (dataContent.isBlank()) return null

        return try {
            val root = json.parseToJsonElement(dataContent).jsonObject
            val data = root["store"]?.jsonObject?.get("page")?.jsonObject?.get("data")?.jsonObject
                ?: return null
            val tabView = data["tab_view"]?.jsonObject
            val wikiContent = tabView?.get("wiki_tab")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                ?: return null
            val tab = data["tab"]?.jsonObject
            val songName = tab?.get("song_name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val artistName = tab?.get("artist_name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val tonality = tab?.get("tonality_name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val meta = tabView["meta"]?.jsonObject
            val capoVal = meta?.get("capo")?.jsonPrimitive?.contentOrNull.orEmpty()

            val fullTitle = listOf(songName, artistName).filter { it.isNotBlank() }.joinToString(" — ")
            val prefixed = if (capoVal.isNotBlank() && capoVal != "0") "Capo: $capoVal\n\n$wikiContent" else wikiContent
            ChartImportParser.parseImportedChordText(
                prefixed,
                ImportedChartMeta(
                    title = fullTitle.ifBlank { songName },
                    artist = artistName,
                    key = tonality,
                    capo = capoVal
                )
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseAmDm(doc: org.jsoup.nodes.Document): ParsedImportedChart? {
        val pre = doc.selectFirst("pre[itemprop=chordsBlock], .b-podbor__text pre, pre")
            ?: return null
        val rawText = pre.wholeText().trim()
        if (rawText.isBlank()) return null
        val h1 = doc.selectFirst("h1")?.text()?.trim().orEmpty()
            .removeSuffix("аккорды")
            .trim()
        return ChartImportParser.parseImportedChordText(rawText, ImportedChartMeta(title = h1))
    }

    private fun parseFreetar(doc: org.jsoup.nodes.Document): ParsedImportedChart? {
        val tabEl = doc.selectFirst("pre, .tab, .tab-content, #tab-content, code") ?: return null
        val rawText = tabEl.wholeText().trim()
        if (rawText.isBlank()) return null
        val h1 = doc.selectFirst("h1, .song-title")?.text()?.trim().orEmpty()
        return ChartImportParser.parseImportedChordText(rawText, ImportedChartMeta(title = h1))
    }
}
