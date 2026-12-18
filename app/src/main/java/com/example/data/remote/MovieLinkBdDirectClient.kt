package com.example.data.remote

import android.util.Log
import com.example.data.model.CaptionTrack
import com.example.data.model.EpisodeInfo
import com.example.data.model.HomeFeed
import com.example.data.model.HomeSection
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.SeasonInfo
import com.example.data.model.StreamOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private data class MlbdTimedCache<T>(
    val value: T,
    val expiresAtMs: Long
)

private data class MlbdPlayerPayload(
    val title: String,
    val posterUrl: String,
    val languages: String,
    val masterUrl: String,
    val mp4Url: String,
    val subtitles: List<CaptionTrack>,
    val episodes: List<MlbdEpisodeStream>,
    val refererHost: String
)

private data class MlbdEpisodeStream(
    val season: Int,
    val number: Int,
    val label: String,
    val masterUrl: String,
    val mp4Url: String,
    val subtitles: List<CaptionTrack>
)

/**
 * Direct MovieLinkBD client with multi-host failover, zero-dependency HTML rail/card parser,
 * and native window.__PD2 HLS/MP4 stream extraction (works with zero API key).
 */
class MovieLinkBdDirectClient {

    companion object {
        private const val TAG = "MovieLinkBdDirect"
        private const val CACHE_TTL_MS = 180_000L

        val HOSTS = listOf(
            "https://movielinkbd.tv",
            "https://wth3zq.movielinkbd.at"
        )

        const val DEFAULT_REFERER = "https://movielinkbd.tv/"

        private val CARD_START_REGEX = Regex("""<div\s+class="movie-card"[^>]*>""", RegexOption.IGNORE_CASE)
        private val HREF_REGEX = Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val DATA_SRC_REGEX = Regex("""data-src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val IMG_SRC_REGEX = Regex("""<img[^>]*\bsrc=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
        private val TITLE_ATTR_REGEX = Regex("""<img[^>]*\btitle=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val ALT_ATTR_REGEX = Regex("""<img[^>]*\balt=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val QUALITY_REGEX = Regex("""<span\s+class="quality"[^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val LANGUAGE_REGEX = Regex("""<span\s+class="language"[^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val TYPE_REGEX = Regex("""<span\s+class="type[^"]*"[^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val RANK_REGEX = Regex("""<span\s+class="mlbd-rank"[^>]*>(\d+)</span>""", RegexOption.IGNORE_CASE)
        private val YEAR_REGEX = Regex("""\((\d{4})\)""")
        private val RAIL_TITLE_REGEX = Regex("""<h[23]\s+class="mlbd-rail-title"[^>]*>(.*?)</h[23]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val IFRAME_SRC_REGEX = Regex("""<iframe[^>]*\bsrc=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val META_DESC_REGEX = Regex("""<meta\s+name=["']description["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val OG_IMAGE_REGEX = Regex("""<meta\s+property=["']og:image["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val HTML_TITLE_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val TAG_STRIP_REGEX = Regex("""<[^>]+>""")
        private val WHITESPACE_REGEX = Regex("""\s+""")
        private val SEASON_EP_CLEAN_REGEX = Regex("""\b(?:season\s*\d+|s0?\d+|ep(?:isode)?\s*\d+)\b""", RegexOption.IGNORE_CASE)

        fun unescapeHtml(raw: String): String {
            if (raw.isEmpty()) return ""
            return raw
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
                .replace("&#8211;", "–")
                .replace("&#8217;", "'")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }

        private fun stripTags(raw: String): String = unescapeHtml(raw.replace(TAG_STRIP_REGEX, " "))

        private fun cleanRailTitle(raw: String): String {
            val plain = com.example.data.model.BrandSanitizer.cleanText(
                stripTags(raw)
                    .replace(Regex("""^[^\p{L}\p{N}]+"""), "")
                    .trim()
            )
            if (plain.isBlank()) return "Featured Picks"
            return plain.split(" ").joinToString(" ") { word ->
                when {
                    word.equals("TOP", ignoreCase = true) -> "Top"
                    word.equals("TV", ignoreCase = true) -> "TV"
                    word.equals("K/J/C", ignoreCase = true) -> "K/J/C"
                    word.length <= 2 && word.all(Char::isUpperCase) -> word
                    word.all { it.isUpperCase() || !it.isLetter() } ->
                        word.lowercase().replaceFirstChar { it.titlecase() }
                    else -> word
                }
            }
        }

        private fun extractBalancedJson(html: String, marker: String): String {
            val idx = html.indexOf(marker)
            if (idx < 0) return ""
            val braceStart = html.indexOf('{', idx + marker.length)
            if (braceStart < 0) return ""
            var depth = 0
            var inString = false
            var escaped = false
            for (i in braceStart until html.length) {
                val ch = html[i]
                if (inString) {
                    if (escaped) escaped = false
                    else if (ch == '\\') escaped = true
                    else if (ch == '"') inString = false
                } else {
                    when (ch) {
                        '"' -> inString = true
                        '{' -> depth++
                        '}' -> {
                            depth--
                            if (depth == 0) return html.substring(braceStart, i + 1)
                        }
                    }
                }
            }
            return ""
        }
    }

    @Volatile
    private var preferredHostIndex: Int = 0

    private val playerCache = ConcurrentHashMap<String, MlbdTimedCache<MlbdPlayerPayload>>()
    private val homeHtmlCache = ConcurrentHashMap<String, MlbdTimedCache<HomeFeed>>()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(CineNovaNetworkEngine.sharedConnectionPool)
        .dns(CineNovaNetworkEngine.dohDns)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun orderedHosts(): List<Pair<Int, String>> {
        val start = preferredHostIndex.coerceIn(0, HOSTS.lastIndex)
        val rotated = buildList {
            for (offset in HOSTS.indices) {
                val idx = (start + offset) % HOSTS.size
                add(idx to HOSTS[idx])
            }
        }
        return rotated.sortedByDescending { (_, host) -> ServerHealthScorer.getScore(host) }
    }

    private fun activeBaseHost(): String = HOSTS[preferredHostIndex.coerceIn(0, HOSTS.lastIndex)]

    private suspend fun fetchHtml(pathOrUrl: String, referer: String? = null): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val isFullUrl = pathOrUrl.startsWith("http://", ignoreCase = true) ||
                pathOrUrl.startsWith("https://", ignoreCase = true)

            if (isFullUrl) {
                val reqBuilder = Request.Builder()
                    .url(pathOrUrl)
                    .header("User-Agent", MovieBoxDirectClient.CHROME_USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                if (!referer.isNullOrBlank()) reqBuilder.header("Referer", referer)
                httpClient.newCall(reqBuilder.build()).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    if (res.isSuccessful && body.isNotBlank()) {
                        val finalHost = "${res.request.url.scheme}://${res.request.url.host}"
                        return@withContext body to finalHost
                    }
                    throw IOException("Stream server HTTP ${res.code} for $pathOrUrl")
                }
            }

            val cleanPath = if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl"
            var lastErr: Exception? = null
            for ((idx, host) in orderedHosts()) {
                try {
                    val reqBuilder = Request.Builder()
                        .url(host + cleanPath)
                        .header("User-Agent", MovieBoxDirectClient.CHROME_USER_AGENT)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "en-US,en;q=0.9")
                    if (!referer.isNullOrBlank()) {
                        reqBuilder.header("Referer", referer)
                    } else {
                        reqBuilder.header("Referer", "$host/")
                    }
                    httpClient.newCall(reqBuilder.build()).execute().use { res ->
                        val body = res.body?.string().orEmpty()
                        val looksBlocked = res.code == 403 || body.contains("Just a moment...", ignoreCase = true)
                        if (res.isSuccessful && body.isNotBlank() && !looksBlocked) {
                            preferredHostIndex = idx
                            val finalHost = "${res.request.url.scheme}://${res.request.url.host}"
                            return@withContext body to finalHost
                        }
                        lastErr = IOException("Server 2 returned HTTP ${res.code}")
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "Server 2 host $host failed for $cleanPath: ${e.message}")
                    lastErr = e
                }
            }
            throw lastErr ?: IOException("Server 2 temporarily unreachable")
        }

    private fun normalizePosterUrl(raw: String, baseHost: String): String {
        val t = raw.trim()
        if (t.isBlank() || t.startsWith("data:", ignoreCase = true)) return ""
        return when {
            t.startsWith("https://", ignoreCase = true) || t.startsWith("http://", ignoreCase = true) -> t
            t.startsWith("//") -> "https:$t"
            t.startsWith("/") -> baseHost.trimEnd('/') + t
            else -> ""
        }
    }

    private fun parseMovieCards(html: String, baseHost: String, safeMode: Boolean, maxItems: Int = 80): List<MediaItem> {
        val matches = CARD_START_REGEX.findAll(html).toList()
        if (matches.isEmpty()) return emptyList()

        val items = mutableListOf<MediaItem>()
        val seenIds = mutableSetOf<String>()

        for (idx in matches.indices) {
            if (items.size >= maxItems) break
            val start = matches[idx].range.first
            val nextStart = if (idx + 1 < matches.size) matches[idx + 1].range.first else html.length
            val end = minOf(nextStart, start + 2400)
            val cardHtml = html.substring(start, end)

            val openTag = matches[idx].value
            if (safeMode && openTag.contains("""data-18="1"""")) continue

            val hrefRaw = HREF_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (hrefRaw.isBlank()) continue
            val normalizedPath = if (hrefRaw.startsWith("http", ignoreCase = true)) {
                hrefRaw.toHttpUrlOrNull()?.encodedPath ?: hrefRaw
            } else {
                hrefRaw
            }
            if (!normalizedPath.contains("/series/") &&
                !normalizedPath.contains("/movie/") &&
                !normalizedPath.contains("/movies/") &&
                !normalizedPath.contains("/anime/") &&
                !normalizedPath.contains("/drama/")
            ) {
                continue
            }

            val rawTitle = TITLE_ATTR_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)
                ?: ALT_ATTR_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)
                ?: ""
            val title = unescapeHtml(rawTitle)
            if (title.isBlank()) continue
            if (safeMode && !CinePulseJsonParser.isSafeText(title)) continue

            val slugId = normalizedPath.substringAfterLast('/').substringBefore('?').trim()
                .ifBlank { title }
            if (!seenIds.add(slugId.lowercase())) continue

            val rawPoster = DATA_SRC_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)
                ?: IMG_SRC_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)
                ?: ""
            val posterUrl = normalizePosterUrl(rawPoster, baseHost)

            val quality = QUALITY_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)?.let(::stripTags).orEmpty().take(16)
            val language = LANGUAGE_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)?.let(::stripTags).orEmpty().take(28)
            val rawType = TYPE_REGEX.find(cardHtml)?.groupValues?.getOrNull(1)?.let(::stripTags).orEmpty()
            val year = YEAR_REGEX.find(title)?.groupValues?.getOrNull(1).orEmpty()

            // Optional rank badge immediately preceding this movie-card
            val prefixStart = (start - 140).coerceAtLeast(0)
            val rankPrefix = html.substring(prefixStart, start)
            val rankVal = RANK_REGEX.find(rankPrefix)?.groupValues?.getOrNull(1)?.toIntOrNull()

            val lowerPath = normalizedPath.lowercase()
            val mediaType = when {
                rawType.contains("anime", ignoreCase = true) || lowerPath.contains("/anime/") -> MediaCategoryType.ANIME
                rawType.contains("drama", ignoreCase = true) || lowerPath.contains("/drama/") -> MediaCategoryType.DRAMA
                rawType.contains("series", ignoreCase = true) ||
                    rawType.contains("tv", ignoreCase = true) ||
                    lowerPath.contains("/series/") -> MediaCategoryType.SERIES
                else -> MediaCategoryType.MOVIE
            }

            items.add(
                MediaItem(
                    id = slugId,
                    title = title,
                    posterUrl = posterUrl,
                    backdropUrl = posterUrl,
                    mediaType = mediaType,
                    source = "movielinkbd",
                    year = year,
                    rating = "",
                    languageBadge = language,
                    qualityBadge = quality,
                    rank = rankVal,
                    detailPath = normalizedPath
                )
            )
        }
        return items
    }

    suspend fun getHome(safeMode: Boolean): HomeFeed = withContext(Dispatchers.Default) {
        val cacheKey = "home:$safeMode"
        homeHtmlCache[cacheKey]?.takeIf { System.currentTimeMillis() < it.expiresAtMs }?.let {
            return@withContext it.value
        }

        val (html, baseHost) = fetchHtml("/")
        val headingMatches = RAIL_TITLE_REGEX.findAll(html).toList()

        val sections = mutableListOf<HomeSection>()
        val upcoming = mutableListOf<MediaItem>()
        val topRanked = mutableListOf<MediaItem>()

        for (i in headingMatches.indices) {
            val rawTitle = headingMatches[i].groupValues[1]
            val cleanTitle = cleanRailTitle(rawTitle)
            val lowerTitle = cleanTitle.lowercase()
            if (safeMode && (!CinePulseJsonParser.isSafeText(cleanTitle) || lowerTitle.contains("adult") || lowerTitle.contains("18+"))) {
                continue
            }
            if (lowerTitle.contains("faq") || lowerTitle.contains("genre") || lowerTitle.contains("language") || lowerTitle.contains("collection")) {
                continue
            }

            val sliceStart = headingMatches[i].range.last + 1
            val sliceEnd = if (i + 1 < headingMatches.size) headingMatches[i + 1].range.first else html.length
            val chunk = html.substring(sliceStart, sliceEnd)
            val cards = parseMovieCards(chunk, baseHost, safeMode, maxItems = 24)
            if (cards.isEmpty()) continue

            if (lowerTitle.contains("upcoming") || lowerTitle.contains("release soon")) {
                upcoming.addAll(cards)
                continue
            }

            val isRanked = lowerTitle.contains("top 10") || lowerTitle.contains("rank")
            if (isRanked) {
                topRanked.addAll(cards)
            }

            val catPath = when {
                lowerTitle.contains("movie") -> "/category/movies"
                lowerTitle.contains("series") -> "/category/series"
                lowerTitle.contains("drama") -> "/category/k-drama"
                lowerTitle.contains("anime") -> "/category/anime"
                else -> ""
            }
            val displayTitle = com.example.data.model.BrandSanitizer.cleanText(cleanTitle, "Featured Picks")

            sections.add(
                HomeSection(
                    id = "movielinkbd:${lowerTitle.replace(Regex("[^a-z0-9]+"), "_")}",
                    title = displayTitle,
                    items = cards,
                    categoryPath = catPath,
                    isRanked = isRanked
                )
            )
        }

        // Fallback if rail markup changes: parse all cards on the page into a single shelf
        if (sections.isEmpty()) {
            val allCards = parseMovieCards(html, baseHost, safeMode, maxItems = 30)
            if (allCards.isNotEmpty()) {
                sections.add(
                    HomeSection(
                        id = "movielinkbd:latest",
                        title = "Latest Releases",
                        items = allCards
                    )
                )
            }
        }

        val banners = (topRanked + sections.flatMap { it.items })
            .filter { it.posterUrl.isNotBlank() }
            .distinctBy { it.id }
            .take(8)

        val newPopular = sections.firstOrNull {
            it.title.contains("new", ignoreCase = true) || it.title.contains("popular", ignoreCase = true)
        }?.items.orEmpty()
        val moviesShelf = sections.firstOrNull {
            it.title.equals("Movies", ignoreCase = true)
        }?.items.orEmpty()
        val trending = (topRanked + newPopular + moviesShelf + sections.firstOrNull()?.items.orEmpty())
            .distinctBy { it.id }
            .take(28)

        val feed = HomeFeed(
            banners = banners,
            sections = sections,
            upcomingItems = upcoming.distinctBy { it.id }.take(16),
            trendingItems = trending
        )
        if (feed.sections.isNotEmpty() || feed.banners.isNotEmpty()) {
            homeHtmlCache[cacheKey] = MlbdTimedCache(feed, System.currentTimeMillis() + CACHE_TTL_MS)
        }
        feed
    }

    suspend fun search(query: String, page: Int = 1, safeMode: Boolean = true): List<MediaItem> =
        withContext(Dispatchers.Default) {
            val cleanQuery = query.trim()
            if (cleanQuery.isBlank()) return@withContext emptyList()

            suspend fun runQuery(q: String): List<MediaItem> {
                val encoded = URLEncoder.encode(q, "UTF-8")
                val pageSuffix = if (page > 1) "&page=$page" else ""
                val (html, baseHost) = fetchHtml("/search?q=$encoded$pageSuffix")
                return parseMovieCards(html, baseHost, safeMode, maxItems = 40)
            }

            val primary = runCatching { runQuery(cleanQuery) }.getOrDefault(emptyList())
            if (primary.isNotEmpty()) return@withContext primary

            // Smart retry: strip "season X / episode Y" if overly specific query returned 0
            val simplified = cleanQuery
                .replace(SEASON_EP_CLEAN_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
            if (simplified.isNotBlank() && !simplified.equals(cleanQuery, ignoreCase = true) && simplified.length >= 2) {
                return@withContext runCatching { runQuery(simplified) }.getOrDefault(emptyList())
            }
            emptyList()
        }

    suspend fun getTrending(safeMode: Boolean = true): List<MediaItem> = withContext(Dispatchers.Default) {
        val mostWatched = runCatching {
            val (html, baseHost) = fetchHtml("/mostwatch/7d")
            parseMovieCards(html, baseHost, safeMode, maxItems = 30)
        }.getOrDefault(emptyList())
        if (mostWatched.isNotEmpty()) return@withContext mostWatched
        runCatching { getHome(safeMode).trendingItems }.getOrDefault(emptyList())
    }

    suspend fun getCatalog(path: String, page: Int = 1, safeMode: Boolean = true): List<MediaItem> =
        withContext(Dispatchers.Default) {
            val cleanPath = path.trim().let { p ->
                if (p.startsWith("http", ignoreCase = true)) {
                    p.toHttpUrlOrNull()?.encodedPath ?: "/category/movies"
                } else if (p.startsWith("/")) {
                    p
                } else {
                    "/category/$p"
                }
            }
            val paged = if (page > 1) {
                val sep = if (cleanPath.contains("?")) "&" else "?"
                "$cleanPath${sep}page=$page"
            } else {
                cleanPath
            }
            val (html, baseHost) = fetchHtml(paged)
            parseMovieCards(html, baseHost, safeMode, maxItems = 40)
        }

    suspend fun getPlatformCatalog(platform: String, page: Int = 1, safeMode: Boolean = true): List<MediaItem> =
        withContext(Dispatchers.Default) {
            val key = platform.lowercase().replace(" ", "").replace("+", "").replace("-", "")
            val ottSlug = when (key) {
                "netflix" -> "netflix"
                "prime", "primevideo", "amazonprime" -> "prime"
                "disney", "disneyplus" -> "disney"
                "hotstar", "jiohotstar", "disneyhotstar" -> "jiohotstar"
                "zee5" -> "zee5"
                "hoichoi" -> "hoichoi"
                "chorki" -> "chorki"
                "bongo", "bongobd" -> "bongo"
                "sonyliv" -> "sonyliv"
                "mxplayer" -> "mxplayer"
                "crunchyroll" -> "crunchyroll"
                "hbomax", "max" -> "hbomax"
                "paramount", "paramountplus" -> "paramount"
                "deepto" -> "deepto"
                "iscreen" -> "iscreen"
                else -> key
            }
            val items = runCatching {
                getCatalog("/ott/$ottSlug", page, safeMode)
            }.getOrDefault(emptyList())
            if (items.isNotEmpty()) items else search(platform, page, safeMode)
        }

    private fun parseOnlyAdultCards(html: String, baseHost: String, maxItems: Int = 80): List<MediaItem> {
        val matches = CARD_START_REGEX.findAll(html).toList()
        if (matches.isEmpty()) return emptyList()
        val adultBlocks = StringBuilder()
        for (idx in matches.indices) {
            val openTag = matches[idx].value
            val start = matches[idx].range.first
            val nextStart = if (idx + 1 < matches.size) matches[idx + 1].range.first else html.length
            val end = minOf(nextStart, start + 2400)
            val cardHtml = html.substring(start, end)
            val looksAdult = openTag.contains("""data-18="1"""") ||
                !CinePulseJsonParser.isSafeText(cardHtml)
            if (looksAdult) {
                adultBlocks.append(cardHtml).append('\n')
            }
        }
        if (adultBlocks.isEmpty()) return emptyList()
        return parseMovieCards(adultBlocks.toString(), baseHost, safeMode = false, maxItems = maxItems)
    }

    suspend fun getAdultCatalog(page: Int = 1, safeMode: Boolean = false): List<MediaItem> =
        withContext(Dispatchers.Default) {
            if (safeMode) return@withContext emptyList()
            supervisorScope {
                val primaryPaths = listOf(
                    "/category/18+",
                    "/category/18plus",
                    "/category/adult",
                    "/genre/18+",
                    "/genre/adult",
                    "/genre/erotic",
                    "/category/uncut"
                )
                val ottPaths = listOf(
                    "/ott/ullu",
                    "/ott/altbalaji",
                    "/ott/kooku",
                    "/ott/primeshots",
                    "/ott/vivamax",
                    "/ott/atrangii"
                )
                val searchQueries = when ((page - 1) % 4) {
                    0 -> listOf("18+", "Ullu", "Uncut", "Vivamax")
                    1 -> listOf("Adult", "Erotic", "AltBalaji", "Kooku")
                    2 -> listOf("18+ Web Series", "Desi", "Uncensored", "Hot")
                    else -> listOf("Korean 18+", "Hollywood 18+", "Primeshots", "Bold")
                }

                val catJobs = primaryPaths.map { path ->
                    async {
                        runCatching { getCatalog(path, page, safeMode = false) }.getOrDefault(emptyList())
                    }
                }
                val ottJobs = ottPaths.map { path ->
                    async {
                        runCatching { getCatalog(path, page, safeMode = false) }.getOrDefault(emptyList())
                    }
                }
                val searchJobs = searchQueries.map { q ->
                    async {
                        val searchPage = ((page - 1) / 4) + 1
                        runCatching { search(q, searchPage, safeMode = false) }.getOrDefault(emptyList())
                    }
                }
                val homeAdultJob = if (page == 1) {
                    async {
                        runCatching {
                            val (html, baseHost) = fetchHtml("/")
                            val data18 = parseOnlyAdultCards(html, baseHost, maxItems = 60)
                            val railAdult = getHome(safeMode = false).sections
                                .filter { sec ->
                                    val t = sec.title.lowercase()
                                    t.contains("18+") || t.contains("adult") || t.contains("hot") ||
                                        t.contains("uncut") || t.contains("erotic") || t.contains("ullu")
                                }
                                .flatMap { it.items }
                            (data18 + railAdult)
                        }.getOrDefault(emptyList())
                    }
                } else {
                    null
                }

                val collected = mutableListOf<MediaItem>()
                catJobs.forEach { collected.addAll(it.await()) }
                ottJobs.forEach { collected.addAll(it.await()) }
                homeAdultJob?.let { collected.addAll(it.await()) }
                searchJobs.forEach { collected.addAll(it.await()) }

                collected
                    .filter { it.title.isNotBlank() && it.posterUrl.isNotBlank() }
                    .distinctBy { it.id.lowercase() }
                    .distinctBy { it.title.lowercase().trim() }
            }
        }

    suspend fun filter(
        category: String,
        genre: String,
        year: String,
        page: Int = 1,
        safeMode: Boolean = true
    ): List<MediaItem> = withContext(Dispatchers.Default) {
        if (category.equals("adult", ignoreCase = true) || category.equals("18+", ignoreCase = true)) {
            if (safeMode) return@withContext emptyList()
            return@withContext getAdultCatalog(page, safeMode = false)
        }
        val path = when {
            genre.isNotBlank() && !genre.equals("All", ignoreCase = true) -> {
                val slug = genre.lowercase().trim().replace(" ", "-")
                "/genre/$slug"
            }
            category.equals("anime", ignoreCase = true) -> "/anime"
            category.equals("drama", ignoreCase = true) || category.equals("dramas", ignoreCase = true) -> "/category/k-drama"
            category.equals("series", ignoreCase = true) || category.equals("tv", ignoreCase = true) -> "/category/series"
            category.equals("bangla", ignoreCase = true) -> "/category/bangla"
            else -> "/category/movies"
        }
        val items = runCatching { getCatalog(path, page, safeMode) }.getOrDefault(emptyList())
        if (year.isNotBlank() && !year.equals("All", ignoreCase = true)) {
            items.filter { it.year == year || it.title.contains(year) }.ifEmpty { items }
        } else {
            items
        }
    }

    private fun resolveDetailPath(item: MediaItem): String {
        val rawPath = item.detailPath.trim()
        if (rawPath.startsWith("http://", ignoreCase = true) || rawPath.startsWith("https://", ignoreCase = true)) {
            return rawPath
        }
        if (rawPath.startsWith("/")) {
            return rawPath
        }
        val cleanId = item.id.trim().trimStart('/')
        if (cleanId.startsWith("series/") || cleanId.startsWith("movie/") || cleanId.startsWith("anime/")) {
            return "/$cleanId"
        }
        val prefix = when (item.mediaType) {
            MediaCategoryType.MOVIE -> "/movie/"
            MediaCategoryType.ANIME -> "/anime/"
            else -> "/series/"
        }
        return "$prefix$cleanId"
    }

    private suspend fun fetchHtmlWithPrefixFallback(detailPath: String): Pair<String, String> {
        return try {
            fetchHtml(detailPath)
        } catch (firstErr: Exception) {
            val slug = detailPath.trim().substringAfterLast('/')
            val fallbacks = listOf("/anime/$slug", "/series/$slug", "/movie/$slug")
                .filterNot { it.equals(detailPath, ignoreCase = true) }
            for (alt in fallbacks) {
                val res = runCatching { fetchHtml(alt) }.getOrNull()
                if (res != null) return res
            }
            throw firstErr
        }
    }

    private fun parseSubtitles(arr: JSONArray?, baseHost: String): List<CaptionTrack> {
        if (arr == null) return emptyList()
        val out = mutableListOf<CaptionTrack>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawUrl = obj.optString("url").ifBlank { obj.optString("src") }.ifBlank { obj.optString("file") }.trim()
            if (rawUrl.isBlank()) continue
            val url = when {
                rawUrl.startsWith("http", ignoreCase = true) -> rawUrl
                rawUrl.startsWith("//") -> "https:$rawUrl"
                rawUrl.startsWith("/") -> baseHost.trimEnd('/') + rawUrl
                else -> continue
            }
            val label = obj.optString("label").ifBlank { obj.optString("lang") }.ifBlank { "Subtitle ${i + 1}" }
            val lang = obj.optString("srclang").ifBlank { obj.optString("lang") }.ifBlank { "en" }
            out.add(CaptionTrack(id = "mlbd_sub_$i", language = lang, label = label, url = url))
        }
        return out
    }

    private fun parsePlayerPayload(playerHtml: String, baseHost: String): MlbdPlayerPayload? {
        val jsonRaw = extractBalancedJson(playerHtml, "window.__PD2")
        if (jsonRaw.isBlank()) return null
        val obj = runCatching { JSONObject(jsonRaw) }.getOrNull() ?: return null

        val topSubs = parseSubtitles(obj.optJSONArray("subs") ?: obj.optJSONArray("subtitles"), baseHost)
        val episodes = mutableListOf<MlbdEpisodeStream>()
        val epArr = obj.optJSONArray("episodes")
        if (epArr != null) {
            for (i in 0 until epArr.length()) {
                val ep = epArr.optJSONObject(i) ?: continue
                val seasonNum = ep.optInt("season", 1).coerceAtLeast(1)
                val epNum = ep.optInt("number", i + 1).coerceAtLeast(1)
                val label = ep.optString("label").ifBlank { "Episode $epNum" }
                val master = ep.optString("master").trim()
                val mp4 = ep.optString("mp4").trim()
                val epSubs = parseSubtitles(ep.optJSONArray("subs") ?: ep.optJSONArray("subtitles"), baseHost)
                    .ifEmpty { topSubs }
                if (master.isNotBlank() || mp4.isNotBlank()) {
                    episodes.add(
                        MlbdEpisodeStream(
                            season = seasonNum,
                            number = epNum,
                            label = label,
                            masterUrl = master,
                            mp4Url = mp4,
                            subtitles = epSubs
                        )
                    )
                }
            }
        }

        return MlbdPlayerPayload(
            title = obj.optString("title").trim(),
            posterUrl = normalizePosterUrl(obj.optString("poster"), baseHost),
            languages = obj.optString("langs").trim(),
            masterUrl = obj.optString("master").trim(),
            mp4Url = obj.optString("mp4").trim(),
            subtitles = topSubs,
            episodes = episodes,
            refererHost = baseHost
        )
    }

    private fun buildStreamOptions(
        masterUrl: String,
        mp4Url: String,
        refererHost: String,
        langsLabel: String
    ): List<StreamOption> {
        val headers = linkedMapOf(
            "User-Agent" to MovieBoxDirectClient.CHROME_USER_AGENT,
            "Referer" to "${refererHost.trimEnd('/')}/"
        )
        val langTag = langsLabel.takeIf { it.isNotBlank() }?.let { " • ${it.take(18)}" }.orEmpty()
        val list = mutableListOf<StreamOption>()
        // Direct MP4 first (HTTP 206 video/mp4 — instant start + native offline downloads!)
        if (mp4Url.startsWith("http", ignoreCase = true)) {
            list.add(
                StreamOption(
                    id = "mlbd_mp4",
                    label = "720p HD • Original$langTag",
                    quality = "720p",
                    url = mp4Url,
                    format = "MP4",
                    headers = headers
                )
            )
        }
        // Adaptive 1080p HLS second (explicit format = "HLS" so Media3 sets APPLICATION_M3U8)
        if (masterUrl.startsWith("http", ignoreCase = true)) {
            list.add(
                StreamOption(
                    id = "mlbd_hls",
                    label = "1080p Full HD • Adaptive$langTag",
                    quality = "1080p",
                    url = masterUrl,
                    format = "HLS",
                    headers = headers
                )
            )
        }
        return list
    }

    private suspend fun fetchAndCachePlayerPayload(
        detailPath: String,
        detailHtml: String,
        baseHost: String
    ): MlbdPlayerPayload? {
        val iframeSrc = IFRAME_SRC_REGEX.find(detailHtml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        if (iframeSrc.isBlank()) return null

        val playerUrl = when {
            iframeSrc.startsWith("http://", ignoreCase = true) || iframeSrc.startsWith("https://", ignoreCase = true) -> iframeSrc
            iframeSrc.startsWith("//") -> "https:$iframeSrc"
            else -> baseHost.trimEnd('/') + if (iframeSrc.startsWith("/")) iframeSrc else "/$iframeSrc"
        }
        val detailReferer = if (detailPath.startsWith("http", ignoreCase = true)) {
            detailPath
        } else {
            baseHost.trimEnd('/') + detailPath
        }

        val (playerHtml, playerHost) = fetchHtml(playerUrl, referer = detailReferer)
        val payload = parsePlayerPayload(playerHtml, playerHost) ?: return null
        val cacheKey = detailPath.substringAfterLast('/').substringBefore('?').lowercase()
        playerCache[cacheKey] = MlbdTimedCache(payload, System.currentTimeMillis() + CACHE_TTL_MS)
        return payload
    }

    suspend fun getDetails(item: MediaItem, safeMode: Boolean = true): MediaDetail = withContext(Dispatchers.Default) {
        val detailPath = resolveDetailPath(item)
        val (detailHtml, baseHost) = fetchHtmlWithPrefixFallback(detailPath)

        val payload = runCatching { fetchAndCachePlayerPayload(detailPath, detailHtml, baseHost) }.getOrNull()

        val rawPageTitle = HTML_TITLE_REGEX.find(detailHtml)?.groupValues?.getOrNull(1)
            ?.let(::unescapeHtml)
            ?.substringBefore(" Download |")
            ?.substringBefore(" | MovieLinkBD")
            ?.trim()
            .orEmpty()
        val resolvedTitle = item.title
            .takeIf { it.isNotBlank() && !it.startsWith("mKs_", ignoreCase = true) }
            ?: payload?.title?.takeIf { it.isNotBlank() }
            ?: rawPageTitle.ifBlank { item.title }

        val synopsis = META_DESC_REGEX.find(detailHtml)?.groupValues?.getOrNull(1)
            ?.let(::unescapeHtml)
            .orEmpty()
        val ogPoster = OG_IMAGE_REGEX.find(detailHtml)?.groupValues?.getOrNull(1)
            ?.let { normalizePosterUrl(it, baseHost) }
            .orEmpty()
        val finalPoster = item.posterUrl.ifBlank { payload?.posterUrl.orEmpty() }.ifBlank { ogPoster }
        val year = item.year.ifBlank { YEAR_REGEX.find(resolvedTitle)?.groupValues?.getOrNull(1).orEmpty() }
        val langBadge = item.languageBadge.ifBlank { payload?.languages.orEmpty() }

        val realEpisodes = payload?.episodes
            ?.filterNot { it.season <= 0 && it.number <= 0 }
            .orEmpty()
        val seasons = if (realEpisodes.isNotEmpty()) {
            realEpisodes
                .groupBy { it.season.coerceAtLeast(1) }
                .toSortedMap()
                .map { (seasonNum, eps) ->
                    val sortedEps = eps.sortedBy { it.number }.distinctBy { it.number }
                    SeasonInfo(
                        seasonNumber = seasonNum,
                        title = "Season ${seasonNum.toString().padStart(2, '0')}",
                        episodes = sortedEps.map { ep ->
                            EpisodeInfo(
                                season = seasonNum,
                                episode = ep.number,
                                title = ep.label
                            )
                        }
                    )
                }
        } else {
            emptyList()
        }

        val resolvedType = when {
            seasons.isNotEmpty() -> if (item.mediaType == MediaCategoryType.ANIME || item.mediaType == MediaCategoryType.DRAMA) {
                item.mediaType
            } else {
                MediaCategoryType.SERIES
            }
            detailPath.contains("/series/", ignoreCase = true) -> MediaCategoryType.SERIES
            else -> item.mediaType
        }

        val initialStreams = if (payload != null) {
            val firstEp = payload.episodes.firstOrNull()
            if (firstEp != null) {
                buildStreamOptions(firstEp.masterUrl, firstEp.mp4Url, payload.refererHost, payload.languages)
            } else {
                buildStreamOptions(payload.masterUrl, payload.mp4Url, payload.refererHost, payload.languages)
            }
        } else {
            emptyList()
        }

        val initialCaptions = payload?.episodes?.firstOrNull()?.subtitles
            ?: payload?.subtitles.orEmpty()

        val related = parseMovieCards(detailHtml, baseHost, safeMode, maxItems = 18)
            .filterNot { it.id.equals(item.id, ignoreCase = true) }

        val updatedItem = item.copy(
            title = resolvedTitle,
            posterUrl = finalPoster,
            backdropUrl = item.backdropUrl.ifBlank { finalPoster },
            mediaType = resolvedType,
            source = "movielinkbd",
            year = year,
            languageBadge = langBadge,
            detailPath = if (detailPath.startsWith("http", ignoreCase = true)) {
                detailPath.toHttpUrlOrNull()?.encodedPath ?: detailPath
            } else {
                detailPath
            },
            description = item.description.ifBlank { synopsis }
        )

        MediaDetail(
            item = updatedItem,
            synopsis = synopsis,
            seasons = seasons,
            streams = initialStreams,
            captions = initialCaptions,
            related = related
        )
    }

    suspend fun getStreams(
        item: MediaItem,
        isMovie: Boolean,
        season: Int,
        episode: Int
    ): Pair<List<StreamOption>, List<CaptionTrack>> = withContext(Dispatchers.Default) {
        val detailPath = resolveDetailPath(item)
        val cacheKey = detailPath.substringAfterLast('/').substringBefore('?').lowercase()
        val payload = playerCache[cacheKey]
            ?.takeIf { System.currentTimeMillis() < it.expiresAtMs }
            ?.value
            ?: run {
                val (detailHtml, baseHost) = fetchHtmlWithPrefixFallback(detailPath)
                fetchAndCachePlayerPayload(detailPath, detailHtml, baseHost)
            }
            ?: return@withContext emptyList<StreamOption>() to emptyList()

        if (!isMovie && payload.episodes.isNotEmpty()) {
            val matched = payload.episodes.firstOrNull { it.season == season && it.number == episode }
                ?: payload.episodes.firstOrNull { it.number == episode }
                ?: payload.episodes.getOrNull((episode - 1).coerceIn(0, payload.episodes.lastIndex))
                ?: payload.episodes.first()
            val streams = buildStreamOptions(
                masterUrl = matched.masterUrl,
                mp4Url = matched.mp4Url,
                refererHost = payload.refererHost,
                langsLabel = payload.languages
            )
            return@withContext streams to matched.subtitles
        }

        val streams = buildStreamOptions(
            masterUrl = payload.masterUrl,
            mp4Url = payload.mp4Url,
            refererHost = payload.refererHost,
            langsLabel = payload.languages
        )
        streams to payload.subtitles
    }
}
