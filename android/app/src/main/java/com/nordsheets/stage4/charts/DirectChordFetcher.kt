package com.nordsheets.stage4.charts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.util.concurrent.TimeUnit

/**
 * Загружает цифровку по ссылке без CORS.
 *
 * Ultimate Guitar-ссылки сначала пробуются через открытое зеркало freetar.de
 * (у него тот же путь `/tab/<artist>/<song>-<id>`, что и у UG), а если зеркало
 * недоступно — напрямую через `div.js-store` на сайте UG.
 */
object DirectChordFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val URL_RE = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val BARE_URL_RE = Regex(
        """(?:www\.)?(?:ultimate-guitar\.com|tabs\.ultimate-guitar\.com|freetar\.de|amdm\.ru)/[^\s<>"']+""",
        RegexOption.IGNORE_CASE
    )
    private val HTML_ENTITY_RE = Regex("""&(#x?[0-9a-fA-F]{1,8}|[a-zA-Z][a-zA-Z0-9]{1,31});""")
    private val CAPO_RE = Regex("""Capo:\s*(.+?)\s+Tuning:""", RegexOption.IGNORE_CASE)

    suspend fun fetchFromUrl(rawUrl: String): Result<ParsedImportedChart> = withContext(Dispatchers.IO) {
        runCatching { fetchInternal(rawUrl, depth = 0) }
    }

    /**
     * Достаёт первую ссылку из текста «Поделиться» или буфера обмена.
     * Понимает ссылки со схемой и «голые» адреса вида `tabs.ultimate-guitar.com/...`.
     */
    fun extractFirstUrl(rawText: String): String? {
        val text = rawText.trim()
        if (text.isEmpty()) return null
        val found = URL_RE.find(text)?.value
            ?: BARE_URL_RE.find(text)?.value
            ?: return null
        val cleaned = found.trimEnd('.', ',', ';', ')', ']', '}', '"', '\'')
            .replace("&amp;", "&")
        if (cleaned.isBlank()) return null
        return if (cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned
        } else {
            "https://$cleaned"
        }
    }

    private fun fetchInternal(rawUrl: String, depth: Int): ParsedImportedChart {
        val url = normalizeUrl(rawUrl)

        if (isPlainTextUrl(url)) {
            return ChartImportParser.parseImportedChordText(
                fetchPage(url),
                ImportedChartMeta(title = titleFromUrl(url))
            )
        }

        // UG tab -> freetar mirror. Это основной путь: freetar отдаёт простой HTML
        // с тем же tab id и не требует обхода антибот-защиты UG.
        if (isUltimateGuitar(url)) {
            freetarTabUrl(url)?.let { mirrorUrl ->
                val mirrored = runCatching {
                    parseFreetar(Jsoup.parse(fetchPage(mirrorUrl), mirrorUrl))
                }.getOrNull()
                if (mirrored != null) return mirrored
            }
        }

        val doc = Jsoup.parse(fetchPage(url), url)

        if (isSearchUrl(url)) {
            val target = resolveSearchTarget(doc, url)
            if (target != null && target != url && depth < 2) {
                return fetchInternal(target, depth + 1)
            }
            val query = searchQuery(url)
            error(
                if (!query.isNullOrBlank()) {
                    "По запросу «$query» не найдены аккорды. Откройте страницу песни и скопируйте ссылку на неё."
                } else {
                    "На странице поиска не найдены аккорды. Откройте страницу песни и скопируйте ссылку на неё."
                }
            )
        }

        val siteChart = when {
            isUltimateGuitar(url) -> parseUltimateGuitar(doc)
            isFreetar(url) -> parseFreetar(doc)
            isAmDm(url) -> parseAmDm(doc)
            else -> null
        }
        if (siteChart != null) return siteChart

        // Обратный фолбэк: freetar -> UG.
        if (isFreetar(url)) {
            ultimateGuitarTabUrl(url)?.let { ugUrl ->
                val ugChart = runCatching {
                    parseUltimateGuitar(Jsoup.parse(fetchPage(ugUrl), ugUrl))
                }.getOrNull()
                if (ugChart != null) return ugChart
            }
        }

        // Страница могла быть зеркалом/старым доменом UG с тем же js-store.
        parseUltimateGuitar(doc)?.let { return it }

        parseGenericPage(doc)?.let { return it }

        error("На странице не найдены аккорды. Убедитесь, что ссылка ведёт на аккорды Ultimate Guitar, Freetar или AmDm.")
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) error("Введите ссылку на страницу с аккордами")
        return extractFirstUrl(trimmed) ?: if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun fetchPage(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Accept", "text/html,application/xhtml+xml,text/plain;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
            // Зеркало freetar.de иногда «залипает» на переиспользованном keep-alive
            // соединении (ответ приходит только через ~20 с). Новое соединение
            // на каждый запрос решает проблему, а запросов у нас единицы.
            .header("Connection", "close")
            .build()

        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error(httpErrorMessage(resp.code))
            resp.body?.string() ?: error("Пустой ответ сервера")
        }
    }

    private fun httpErrorMessage(code: Int): String = when (code) {
        403, 429 -> "Сайт временно ограничил доступ (HTTP $code). Попробуйте ссылку Freetar."
        404 -> "Страница не найдена (HTTP 404)."
        else -> "Не удалось загрузить страницу (HTTP $code)."
    }

    private fun isPlainTextUrl(url: String): Boolean {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return path.endsWith(".cho") || path.endsWith(".pro") || path.endsWith(".txt")
    }

    private fun titleFromUrl(url: String): String {
        val segment = url.toHttpUrlOrNull()?.pathSegments?.lastOrNull().orEmpty()
        return segment.substringBeforeLast('.').replace('-', ' ').replace('_', ' ').trim()
    }

    private fun hostOf(url: String): String = url.toHttpUrlOrNull()?.host?.lowercase().orEmpty()

    private fun isUltimateGuitar(url: String): Boolean = hostOf(url).endsWith("ultimate-guitar.com")

    private fun isFreetar(url: String): Boolean = hostOf(url) == "freetar.de" || hostOf(url).endsWith(".freetar.de")

    private fun isAmDm(url: String): Boolean = hostOf(url).endsWith("amdm.ru")

    private fun isSearchUrl(url: String): Boolean {
        val http = url.toHttpUrlOrNull() ?: return false
        val path = http.encodedPath.lowercase()
        return when {
            isUltimateGuitar(url) -> path.contains("search.php") || path.startsWith("/search")
            isFreetar(url) -> path == "/search"
            else -> false
        }
    }

    private fun searchQuery(url: String): String? {
        val http = url.toHttpUrlOrNull() ?: return null
        return http.queryParameter("value")
            ?: http.queryParameter("search_term")
            ?: http.queryParameter("q")
    }

    internal fun freetarTabUrl(ugUrl: String): String? {
        val http = ugUrl.toHttpUrlOrNull() ?: return null
        if (!http.host.lowercase().endsWith("ultimate-guitar.com")) return null
        val path = http.encodedPath.trimEnd('/')
        if (!path.startsWith("/tab/")) return null
        return "https://freetar.de$path"
    }

    internal fun ultimateGuitarTabUrl(freetarUrl: String): String? {
        val http = freetarUrl.toHttpUrlOrNull() ?: return null
        val host = http.host.lowercase()
        if (host != "freetar.de" && !host.endsWith(".freetar.de")) return null
        val path = http.encodedPath.trimEnd('/')
        if (!path.startsWith("/tab/")) return null
        return "https://tabs.ultimate-guitar.com$path"
    }

    private fun resolveSearchTarget(doc: Document, pageUrl: String): String? {
        val target = if (isFreetar(pageUrl)) resolveFreetarSearch(doc) else resolveUltimateGuitarSearch(doc)
        if (target.isNullOrBlank()) return null
        return pageUrl.toHttpUrlOrNull()?.resolve(target)?.toString() ?: target
    }

    private fun resolveUltimateGuitarSearch(doc: Document): String? {
        val data = ultimateGuitarData(doc) ?: return null
        val results = data["results"] as? JsonArray ?: return null
        val chords = results.mapNotNull { it as? JsonObject }
            .filter { item ->
                item.str("type")?.equals("Chords", ignoreCase = true) == true &&
                    item.str("tab_url")?.contains("/tab/") == true
            }
        if (chords.isEmpty()) return null
        val best = chords.maxByOrNull { item -> item.num("votes") * 10.0 + item.num("rating") } ?: return null
        return best.str("tab_url")
    }

    private fun resolveFreetarSearch(doc: Document): String? {
        doc.select("#results tbody tr").forEach { row ->
            val type = row.selectFirst("td.type")?.text()?.trim().orEmpty()
            if (!type.contains("Chords", ignoreCase = true)) return@forEach
            val link = row.selectFirst("td.song a[href]") ?: return@forEach
            val href = link.absUrl("href").ifBlank { link.attr("href") }
            if (href.isNotBlank()) return href
        }
        return null
    }

    private fun ultimateGuitarData(doc: Document): JsonObject? {
        val raw = doc.selectFirst("div.js-store[data-content]")?.attr("data-content") ?: return null
        if (raw.isBlank()) return null
        return runCatching {
            json.parseToJsonElement(raw).jsonObject
                .get("store")?.jsonObject
                ?.get("page")?.jsonObject
                ?.get("data")?.jsonObject
        }.getOrNull()
    }

    internal fun parseUltimateGuitar(doc: Document): ParsedImportedChart? {
        val data = ultimateGuitarData(doc) ?: return null
        val tabView = data["tab_view"] as? JsonObject ?: return null
        val wiki = tabView["wiki_tab"] as? JsonObject ?: return null
        val wikiContent = wiki.str("content") ?: return null
        if (wikiContent.isBlank()) return null

        val tab = data["tab"] as? JsonObject
        val meta = tabView["meta"] as? JsonObject
        val songName = tab.str("song_name").orEmpty()
        val artistName = tab.str("artist_name").orEmpty()
        val tonality = tab.str("tonality_name")
            ?: meta.str("tonality")
            ?: tabView.str("tonality")
            ?: ""
        val capo = cleanCapo(tab.str("capo") ?: meta.str("capo") ?: tabView.str("capo"))
        val content = decodeHtmlEntities(wikiContent)
        val prefixed = if (capo.isNotBlank()) "Capo: $capo\n\n$content" else content
        val title = when {
            songName.isNotBlank() && artistName.isNotBlank() -> "$songName — $artistName"
            else -> songName.ifBlank { artistName }
        }

        return ChartImportParser.parseImportedChordText(
            prefixed,
            ImportedChartMeta(
                title = title,
                artist = artistName,
                key = tonality,
                capo = capo
            )
        )
    }

    internal fun parseFreetar(doc: Document): ParsedImportedChart? {
        val tabEl = doc.selectFirst("div.tab")
            ?: doc.selectFirst("#tab-content, .tab-content")
            ?: return null
        val rawText = extractTextWithBreaks(tabEl).trim()
        if (rawText.isBlank()) return null

        val favorite = doc.selectFirst(".favorite[data-song]")
        val song = favorite?.attr("data-song")?.trim().orEmpty()
        val artist = favorite?.attr("data-artist")?.trim().orEmpty()
        val h5 = doc.selectFirst("h5")?.text()?.trim().orEmpty()
        val capo = cleanCapo(
            CAPO_RE.find(doc.body().text())?.groupValues?.getOrNull(1)?.trim()
        )
        val title = when {
            song.isNotBlank() && artist.isNotBlank() -> "$song — $artist"
            h5.isNotBlank() -> h5.substringBefore(" (ver").trim()
            else -> ""
        }
        val prefixed = if (capo.isNotBlank()) "Capo: $capo\n\n$rawText" else rawText

        return ChartImportParser.parseImportedChordText(
            prefixed,
            ImportedChartMeta(
                title = title,
                artist = artist,
                capo = capo
            )
        )
    }

    private fun cleanCapo(value: String?): String {
        val capo = value?.trim().orEmpty()
        return when {
            capo.isBlank() -> ""
            capo.equals("no capo", ignoreCase = true) -> ""
            capo.equals("none", ignoreCase = true) -> ""
            capo == "0" -> ""
            else -> capo
        }
    }

    private fun parseAmDm(doc: Document): ParsedImportedChart? {
        val pre = doc.selectFirst("pre[itemprop=chordsBlock], .b-podbor__text pre, pre") ?: return null
        val rawText = extractTextWithBreaks(pre).trim()
        if (rawText.isBlank()) return null
        val h1 = doc.selectFirst("h1")?.text()?.trim().orEmpty()
            .removeSuffix("аккорды")
            .trim()
        return ChartImportParser.parseImportedChordText(rawText, ImportedChartMeta(title = h1))
    }

    private fun parseGenericPage(doc: Document): ParsedImportedChart? {
        val title = doc.selectFirst("h1")?.text()?.trim().orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:title]")?.attr("content")?.trim().orEmpty() }

        val bestPre = doc.select("pre")
            .map { it.wholeText().trim() }
            .filter { it.length >= 20 }
            .maxByOrNull { it.length }
        if (bestPre != null) {
            return ChartImportParser.parseImportedChordText(bestPre, ImportedChartMeta(title = title))
        }

        val articleText = doc.selectFirst("article, main, .tab-content, .chords")?.wholeText()?.trim()
        if (!articleText.isNullOrBlank() && articleText.length >= 20) {
            return ChartImportParser.parseImportedChordText(articleText, ImportedChartMeta(title = title))
        }
        return null
    }

    /**
     * Freetar/AmDm размещают аккорды в HTML с `<br>` и `<span>`; обычный `text()`
     * склеивает строки и ломает выравнивание. Обходим узлы вручную.
     */
    private fun extractTextWithBreaks(root: Element): String {
        val out = StringBuilder()

        fun appendNode(node: Node) {
            when (node) {
                is TextNode -> out.append(node.wholeText.replace('\u00A0', ' '))
                is Element -> {
                    when (node.normalName()) {
                        "br", "hr" -> out.append('\n')
                        "script", "style" -> Unit
                        "p", "div" -> {
                            if (out.isNotEmpty() && out[out.length - 1] != '\n') out.append('\n')
                            node.childNodes().forEach { appendNode(it) }
                            if (out.isNotEmpty() && out[out.length - 1] != '\n') out.append('\n')
                        }
                        else -> node.childNodes().forEach { appendNode(it) }
                    }
                }
                else -> Unit
            }
        }

        root.childNodes().forEach { appendNode(it) }
        return out.toString().replace(Regex("\n{3,}"), "\n\n")
    }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var text = input
        repeat(2) {
            if (!text.contains('&')) return text
            val next = HTML_ENTITY_RE.replace(text) { match ->
                entityToChar(match.groupValues[1]) ?: match.value
            }
            if (next == text) return text
            text = next
        }
        return text
    }

    private fun entityToChar(token: String): String? {
        val lower = token.lowercase()
        return when {
            lower == "amp" -> "&"
            lower == "lt" -> "<"
            lower == "gt" -> ">"
            lower == "quot" -> "\""
            lower == "apos" -> "'"
            lower == "nbsp" -> " "
            lower == "hellip" -> "…"
            lower == "mdash" -> "—"
            lower == "ndash" -> "–"
            lower.startsWith("#x") -> lower.substring(2).toIntOrNull(16)?.let(::codePointToString)
            lower.startsWith("#") -> lower.substring(1).toIntOrNull()?.let(::codePointToString)
            else -> null
        }
    }

    private fun codePointToString(codePoint: Int): String? =
        if (Character.isValidCodePoint(codePoint)) String(Character.toChars(codePoint)) else null

    private fun JsonObject?.str(key: String): String? =
        ((this?.get(key)) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonObject?.num(key: String): Double =
        ((this?.get(key)) as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull() ?: 0.0
}
