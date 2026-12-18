package com.example.data.remote

import android.util.Log
import com.example.data.model.ApiStatusInfo
import com.example.data.model.CaptionTrack
import com.example.data.model.CommentItem
import com.example.data.model.DubOption
import com.example.data.model.EpisodeInfo
import com.example.data.model.FilterOptions
import com.example.data.model.HomeFeed
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.ReelItem
import com.example.data.model.SeasonInfo
import com.example.data.model.SportsMatch
import com.example.data.model.StreamOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Direct MovieBox + Sports API engine with sticky fastest-host selection, 4-host failover,
 * warm HTTP/2 connection pooling, MD5 X-Client-Token signing, and Bangladesh geo headers.
 */
class MovieBoxDirectClient {

    companion object {
        private const val TAG = "MovieBoxDirect"

        val PRIMARY_HOSTS = listOf(
            "https://themoviebox.xyz",
            "https://movie-box.co",
            "https://moviebox01.com",
            "https://h5-api.aoneroom.com",
            "https://moviebox.ph"
        )

        const val SPORTS_HOST = "https://h5-sport-api.aoneroom.com"

        const val CHROME_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        // Verified primary playback Referer per MovieBox upstream spec
        const val DEFAULT_REFERER = "https://movie-box.co/"

        // Verified whitelisted Referers accepted by hakunaymatata.com / Tengine video CDN (returns HTTP 206)
        val WHITELISTED_STREAM_REFERERS = listOf(
            "https://movie-box.co/",
            "https://moviebox01.com/",
            "https://123movienow.cc/",
            "https://themoviebox.xyz/"
        )

        // Verified global EdgeNext POP IPs for *.hakunaymatata.com (all serve valid TLS + HTTP 206 video/mp4)
        val EDGENEXT_FALLBACK_POPS = listOf(
            "103.137.168.117", // Singapore
            "154.85.94.28",    // US
            "103.120.202.253", // Bangladesh / South Asia
            "148.222.161.58",  // Japan
            "156.238.128.62"   // Taiwan / APAC
        )

        // Full browser <video> request headers matching real Chrome playback requests
        val CHROME_VIDEO_HEADERS = linkedMapOf(
            "Accept" to "*/*",
            "Accept-Language" to "en-US,en;q=0.9",
            "Sec-Fetch-Dest" to "video",
            "Sec-Fetch-Mode" to "no-cors",
            "Sec-Fetch-Site" to "cross-site",
            "sec-ch-ua" to "\"Google Chrome\";v=\"131\", \"Chromium\";v=\"131\", \"Not_A Brand\";v=\"24\"",
            "sec-ch-ua-mobile" to "?0",
            "sec-ch-ua-platform" to "\"Windows\""
        )

        /**
         * Primary CDN DNS: uses fast system resolution without wasting time on NXDOMAIN .w.cdngslb.com
         * lookups for bcdnxw/bcdnw, while still preferring Alibaba Cloud GSLB for valiw when needed.
         */
        val TENGINE_CDN_DNS: Dns = CineNovaNetworkEngine.dohDns

        /**
         * Alternate global EdgeNext POP DNS: routes *.hakunaymatata.com through verified SG/US/BD/JP
         * EdgeNext POPs (preserving exact TLS SNI, Host header, and signed URL) when the local POP
         * returns HTTP 426/429.
         */
        val EDGE_POP_FALLBACK_DNS: Dns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                if (hostname.endsWith(".hakunaymatata.com", ignoreCase = true) &&
                    !hostname.startsWith("valiw.", ignoreCase = true) &&
                    !hostname.startsWith("cacdn.", ignoreCase = true)
                ) {
                    val popAddrs = EDGENEXT_FALLBACK_POPS.mapNotNull { ip ->
                        runCatching { InetAddress.getByName(ip) }.getOrNull()
                    }
                    if (popAddrs.isNotEmpty()) return popAddrs
                }
                return CineNovaNetworkEngine.dohDns.lookup(hostname)
            }
        }

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun buildDetailReferer(subjectId: String, detailPath: String): String {
            val cleanPath = detailPath.trim().trimStart('/').ifBlank { "movie" }
            return if (subjectId.isNotBlank()) {
                "https://movie-box.co/movies/$cleanPath?id=$subjectId"
            } else {
                DEFAULT_REFERER
            }
        }

        fun attachPlaybackHeaders(
            streams: List<StreamOption>,
            subjectId: String,
            detailPath: String,
            preferredReferer: String = DEFAULT_REFERER
        ): List<StreamOption> {
            return streams.map { option ->
                val merged = LinkedHashMap<String, String>()
                merged["User-Agent"] = CHROME_USER_AGENT
                if (preferredReferer.isNotBlank()) {
                    merged["Referer"] = preferredReferer
                }
                merged.putAll(CHROME_VIDEO_HEADERS)
                option.headers.forEach { (k, v) ->
                    // Never send unsolicited Origin or blocked referers on <video> GET requests (triggers CDN 429/426/403)
                    val isBlockedRef = k.equals("Referer", ignoreCase = true) && (
                        v.contains("fmoviesunblocked", ignoreCase = true) ||
                            v.contains("aoneroom.com", ignoreCase = true) ||
                            v.contains("moviebox.ph", ignoreCase = true)
                        )
                    if (!k.equals("Origin", ignoreCase = true) && !isBlockedRef && v.isNotBlank()) {
                        merged[k] = v
                    }
                }
                option.copy(headers = merged)
            }
        }

        fun cleanSearchTitle(rawTitle: String): String {
            return rawTitle
                .replace(Regex("\\[[^\\]]*]"), " ")
                .replace(Regex("\\(\\d{4}\\)"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun cleanDubBaseTitle(rawTitle: String): String {
            return cleanSearchTitle(rawTitle)
                .replace(Regex("""(?i)\b(?:season|s)\s*\d+(?:\s*[-–to]+\s*(?:season|s)?\s*\d+)?\b"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .lowercase()
        }
    }

    @Volatile
    private var preferredHostIndex: Int = 0

    @Volatile
    private var sessionBearerToken: String = ""

    private val probedSeasonsCache = ConcurrentHashMap<String, List<SeasonInfo>>()
    private val dubsCache = ConcurrentHashMap<String, List<DubOption>>()

    fun rotatePreferredHost() {
        preferredHostIndex = (preferredHostIndex + 1) % PRIMARY_HOSTS.size
    }

    private fun captureSessionToken(res: okhttp3.Response) {
        val xUser = res.header("x-user").orEmpty()
        if (xUser.isNotBlank()) {
            val tok = runCatching { JSONObject(xUser).optString("token") }.getOrDefault("")
            if (tok.isNotBlank()) {
                sessionBearerToken = tok
                return
            }
        }
        val cookies = res.headers("Set-Cookie")
        for (c in cookies) {
            val match = Regex("""(?:^|;\s*)token=([^;]+)""").find(c)
            val tok = match?.groupValues?.getOrNull(1).orEmpty()
            if (tok.isNotBlank()) {
                sessionBearerToken = tok
                return
            }
        }
    }

    private suspend fun bootstrapSessionToken(lang: String = "en") = withContext(Dispatchers.IO) {
        val hostList = orderedHosts()
        val won = CompletableDeferred<Boolean>()
        supervisorScope {
            val jobs = hostList.take(3).map { (hostIdx, host) ->
                launch(Dispatchers.IO) {
                    try {
                        val req = Request.Builder()
                            .url("$host/wefeed-h5api-bff/subject/everyone-search")
                            .header("User-Agent", CHROME_USER_AGENT)
                            .header("Accept", "application/json")
                            .header("Referer", DEFAULT_REFERER)
                            .header("Origin", "https://movie-box.co")
                            .header("X-Client-Info", """{"timezone":"Asia/Dhaka"}""")
                            .header("X-Vip-Restrict", "0")
                            .header("X-No-High-Risk-Restrict", "1")
                            .header("X-Request-Lang", lang.ifBlank { "en" })
                            .header("X-Client-Token", generateClientToken())
                            .header("X-Forwarded-For", "103.106.238.10")
                            .header("X-Real-IP", "103.106.238.10")
                            .get()
                            .build()
                        httpClient.newCall(req).execute().use { res ->
                            captureSessionToken(res)
                            if (sessionBearerToken.isNotBlank()) {
                                preferredHostIndex = hostIdx
                                won.complete(true)
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Session bootstrap failed on $host: ${e.message}")
                    }
                }
            }
            launch {
                jobs.forEach { it.join() }
                if (!won.isCompleted) won.complete(false)
            }
            won.await()
            jobs.forEach { it.cancel() }
        }
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(CineNovaNetworkEngine.sharedConnectionPool)
        .dns(CineNovaNetworkEngine.dohDns)
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(4500, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    fun generateClientToken(clockOffsetSec: Long = 0L): String {
        val ts = (System.currentTimeMillis() / 1000L) + clockOffsetSec
        val reversed = ts.toString().reversed()
        val digest = MessageDigest.getInstance("MD5")
            .digest(reversed.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "$ts,$digest"
    }

    private fun orderedHosts(): List<Pair<Int, String>> {
        val start = preferredHostIndex.coerceIn(0, PRIMARY_HOSTS.lastIndex)
        val rotated = buildList {
            for (offset in PRIMARY_HOSTS.indices) {
                val idx = (start + offset) % PRIMARY_HOSTS.size
                add(idx to PRIMARY_HOSTS[idx])
            }
        }
        return rotated.sortedByDescending { (_, host) -> ServerHealthScorer.getScore(host) }
    }

    private suspend fun mbRequest(
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        method: String = "GET",
        jsonBody: JSONObject? = null,
        lang: String = "en",
        referer: String = DEFAULT_REFERER,
        sports: Boolean = false,
        useRealIp: Boolean = false,
        requireBearer: Boolean = false,
        customHosts: List<String>? = null
    ): Pair<String, Long> = withContext(Dispatchers.IO) {
        if (requireBearer && !sports && sessionBearerToken.isBlank()) {
            bootstrapSessionToken(lang)
        }

        val hosts = when {
            customHosts != null -> customHosts.mapIndexed { idx, h -> idx to h }
            sports -> listOf(0 to SPORTS_HOST)
            else -> orderedHosts()
        }
        var lastError: Exception? = null
        var retriedTokenRefresh = false
        val terminalNotFound = AtomicBoolean(false)

        fun buildReq(host: String): Request {
            val urlBuilder = (host + path).toHttpUrl().newBuilder()
            queryParams.forEach { (k, v) ->
                if (v.isNotBlank()) urlBuilder.addQueryParameter(k, v)
            }

            val reqBuilder = Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", CHROME_USER_AGENT)
                .header("Accept", "application/json")
                .header("Referer", referer)
                .header("Origin", if (referer.startsWith("https://")) {
                    runCatching {
                        val u = referer.toHttpUrl()
                        "${u.scheme}://${u.host}"
                    }.getOrDefault("https://moviebox01.com")
                } else "https://moviebox01.com")
                .header("X-Client-Info", """{"timezone":"Asia/Dhaka"}""")
                .header("X-Vip-Restrict", "0")
                .header("X-No-High-Risk-Restrict", "1")
                .header("X-Request-Lang", lang.ifBlank { "en" })

            val bearer = sessionBearerToken
            if (!sports && bearer.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $bearer")
            } else {
                reqBuilder.header("X-Client-Token", generateClientToken())
            }

            if (!useRealIp) {
                reqBuilder
                    .header("X-Forwarded-For", "103.106.238.10")
                    .header("X-Real-IP", "103.106.238.10")
            }

            if (method.equals("POST", ignoreCase = true)) {
                val payload = (jsonBody ?: JSONObject()).toString()
                reqBuilder.post(payload.toRequestBody(JSON_MEDIA_TYPE))
            } else {
                reqBuilder.get()
            }
            return reqBuilder.build()
        }

        suspend fun tryHost(hostIdx: Int, host: String): Pair<String, Long>? {
            try {
                var attempt = 0
                while (attempt < 2) {
                    attempt++
                    val start = System.currentTimeMillis()
                    var shouldRetryWithFreshToken = false
                    var hit: Pair<String, Long>? = null
                    httpClient.newCall(buildReq(host)).execute().use { res ->
                        val latency = System.currentTimeMillis() - start
                        captureSessionToken(res)
                        val body = res.body?.string().orEmpty()
                        if (!res.isSuccessful || body.isBlank()) {
                            val tokenRejected = !sports &&
                                res.code in setOf(400, 401) &&
                                body.contains("invalid token", ignoreCase = true)
                            if (tokenRejected && !retriedTokenRefresh) {
                                retriedTokenRefresh = true
                                sessionBearerToken = ""
                                shouldRetryWithFreshToken = true
                            } else {
                                if (res.code == 404 && body.contains("TARGET_NOT_FOUND", ignoreCase = true)) {
                                    terminalNotFound.set(true)
                                }
                                lastError = IOException("Host $host returned HTTP ${res.code}")
                            }
                            return@use
                        }
                        val parsed = runCatching { JSONObject(body) }.getOrNull()
                        if (parsed != null && (parsed.optInt("code", -1) == 0 || parsed.has("data"))) {
                            if (!sports && customHosts == null) preferredHostIndex = hostIdx
                            hit = body to latency
                        } else {
                            lastError = IOException("Host $host returned unexpected payload")
                        }
                    }
                    if (hit != null) return hit
                    if (shouldRetryWithFreshToken) {
                        bootstrapSessionToken(lang)
                        if (sessionBearerToken.isBlank()) break
                    } else {
                        break
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "MovieBox host $host failed for $path: ${e.message}")
                lastError = e
            }
            return null
        }

        // Hedged fastest-mirror race: tries primary host immediately; if >700ms slow, races backup mirror in parallel
        if (hosts.size >= 2) {
            val winner = CompletableDeferred<Pair<String, Long>?>()
            val racedWinner = supervisorScope {
                val primaryJob = launch(Dispatchers.IO) {
                    val res = tryHost(hosts[0].first, hosts[0].second)
                    if (res != null) winner.complete(res)
                }
                val hedgeJob = launch(Dispatchers.IO) {
                    delay(700L)
                    if (!winner.isCompleted) {
                        val res = tryHost(hosts[1].first, hosts[1].second)
                        if (res != null) winner.complete(res)
                    }
                }
                val watcher = launch {
                    primaryJob.join()
                    hedgeJob.join()
                    if (!winner.isCompleted) winner.complete(null)
                }
                val firstWin = winner.await()
                primaryJob.cancel()
                hedgeJob.cancel()
                watcher.cancel()
                firstWin
            }
            if (racedWinner != null) return@withContext racedWinner
            if (!terminalNotFound.get()) {
                for ((hostIdx, host) in hosts.drop(2)) {
                    val res = tryHost(hostIdx, host)
                    if (res != null) return@withContext res
                    if (terminalNotFound.get()) break
                }
            }
        } else {
            for ((hostIdx, host) in hosts) {
                val res = tryHost(hostIdx, host)
                if (res != null) return@withContext res
            }
        }

        throw lastError ?: IOException("All MovieBox hosts failed for $path")
    }

    suspend fun getHome(lang: String, safeMode: Boolean): HomeFeed = supervisorScope {
        val homeDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/home",
                    queryParams = mapOf("host" to "movie-box.co"),
                    lang = lang
                )
                CinePulseJsonParser.parseHomeFeed(body, safeMode)
            }.getOrNull()
        }
        val sportsDeferred = async { runCatching { getSportsMatches() }.getOrDefault(emptyList()) }
        val upcomingDeferred = async { runCatching { getUpcoming(1, lang, safeMode) }.getOrDefault(emptyList()) }
        val trendingDeferred = async { runCatching { getTrending(1, lang, safeMode) }.getOrDefault(emptyList()) }

        val parsed = homeDeferred.await()
        val hasPrimaryHome = parsed != null && (parsed.banners.isNotEmpty() || parsed.sections.isNotEmpty())
        // Allow enough parallel window so Trending, Sports, and Upcoming land reliably on 4G
        val sharedDeadlineAt = System.currentTimeMillis() + if (hasPrimaryHome) 1350L else 2600L
        fun remainingMs(minMs: Long = 120L): Long =
            (sharedDeadlineAt - System.currentTimeMillis()).coerceAtLeast(minMs)

        val trending = withTimeoutOrNull(remainingMs(320L)) { trendingDeferred.await() }.orEmpty()
            .ifEmpty {
                runCatching { withTimeoutOrNull(1200L) { getRanking(1, lang, safeMode) }.orEmpty() }.getOrDefault(emptyList())
            }
        val sports = parsed?.sportsMatches.orEmpty().ifEmpty {
            withTimeoutOrNull(remainingMs(60L)) { sportsDeferred.await() }.orEmpty()
        }
        val upcoming = parsed?.upcomingItems.orEmpty().ifEmpty {
            withTimeoutOrNull(remainingMs(60L)) { upcomingDeferred.await() }.orEmpty()
        }

        if (parsed != null && (parsed.banners.isNotEmpty() || parsed.sections.isNotEmpty())) {
            parsed.copy(
                sportsMatches = sports,
                upcomingItems = upcoming,
                trendingItems = trending
            )
        } else if (trending.isNotEmpty()) {
            HomeFeed(
                banners = trending.take(6),
                sportsMatches = sports,
                upcomingItems = upcoming,
                trendingItems = trending
            )
        } else {
            throw IOException("Direct MovieBox hosts returned empty feed")
        }
    }

    suspend fun getTrending(page: Int = 1, lang: String = "en", safeMode: Boolean = true): List<MediaItem> {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/trending",
            queryParams = mapOf("page" to page.toString(), "perPage" to "28"),
            lang = lang
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    suspend fun getRanking(page: Int = 1, lang: String = "en", safeMode: Boolean = true): List<MediaItem> {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/ranking-list/content",
            queryParams = mapOf("id" to "872031290915189720", "page" to page.toString(), "perPage" to "20"),
            lang = lang
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    suspend fun getUpcoming(page: Int = 1, lang: String = "en", safeMode: Boolean = true): List<MediaItem> {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/upcoming-subject-list",
            queryParams = mapOf("page" to page.toString(), "perPage" to "24"),
            lang = lang
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    suspend fun getReels(page: Int = 1, lang: String = "en", safeMode: Boolean = true): List<ReelItem> = supervisorScope {
        val trendingDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/subject/trending",
                    queryParams = mapOf("page" to page.toString(), "perPage" to "24"),
                    lang = lang
                )
                CinePulseJsonParser.parseDirectReels(body, safeMode)
            }.getOrDefault(emptyList())
        }
        val upcomingDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/upcoming-subject-list",
                    queryParams = mapOf("page" to page.toString(), "perPage" to "20"),
                    lang = lang
                )
                CinePulseJsonParser.parseDirectReels(body, safeMode)
            }.getOrDefault(emptyList())
        }
        (trendingDeferred.await() + upcomingDeferred.await()).distinctBy { it.videoUrl }
    }

    suspend fun getSportsMatches(): List<SportsMatch> {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/live/match-list-v5",
            sports = true
        )
        return CinePulseJsonParser.parseSportsMatches(body)
    }

    suspend fun getHotSearch(lang: String = "en", safeMode: Boolean = true): List<String> {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/everyone-search",
            lang = lang
        )
        return CinePulseJsonParser.parseSuggestions(body, safeMode)
    }

    suspend fun search(keyword: String, page: Int = 1, lang: String = "en", safeMode: Boolean = true): List<MediaItem> {
        val payload = JSONObject().apply {
            put("keyword", keyword)
            put("page", page)
            put("perPage", 24)
            put("subjectType", 0)
        }
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/search",
            method = "POST",
            jsonBody = payload,
            lang = lang,
            requireBearer = true
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    suspend fun suggest(keyword: String, lang: String = "en", safeMode: Boolean = true): List<String> {
        val payload = JSONObject().apply {
            put("keyword", keyword)
            put("perPage", 10)
        }
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/search-suggest",
            method = "POST",
            jsonBody = payload,
            lang = lang,
            requireBearer = true
        )
        return CinePulseJsonParser.parseSuggestions(body, safeMode)
    }

    suspend fun getAdultCatalog(page: Int = 1, lang: String = "en", safeMode: Boolean = false): List<MediaItem> =
        supervisorScope {
            if (safeMode) return@supervisorScope emptyList()
            val vmxBasePage = ((page - 1) * 2) + 1
            val vmx1Def = async {
                runCatching { getPlatformCatalog("Vivamax", vmxBasePage, lang, safeMode = false) }.getOrDefault(emptyList())
            }
            val vmx2Def = async {
                runCatching { getPlatformCatalog("Vivamax", vmxBasePage + 1, lang, safeMode = false) }.getOrDefault(emptyList())
            }
            val movieFilterDef = async {
                runCatching {
                    val payload = JSONObject().apply {
                        put("channelId", 1)
                        put("page", page)
                        put("perPage", 24)
                        put("sort", "Hottest")
                        put("genre", "Erotic")
                    }
                    val (body, _) = mbRequest(
                        path = "/wefeed-h5api-bff/subject/filter",
                        method = "POST",
                        jsonBody = payload,
                        lang = lang
                    )
                    CinePulseJsonParser.parseMediaList(body, safeMode = false, defaultSource = "moviebox")
                }.getOrDefault(emptyList())
            }
            val seriesFilterDef = async {
                runCatching {
                    val payload = JSONObject().apply {
                        put("channelId", 2)
                        put("page", page)
                        put("perPage", 24)
                        put("sort", "Hottest")
                        put("genre", "Erotic")
                    }
                    val (body, _) = mbRequest(
                        path = "/wefeed-h5api-bff/subject/filter",
                        method = "POST",
                        jsonBody = payload,
                        lang = lang
                    )
                    CinePulseJsonParser.parseMediaList(body, safeMode = false, defaultSource = "moviebox")
                }.getOrDefault(emptyList())
            }
            val searchBatch = when ((page - 1) % 4) {
                0 -> listOf("18+", "Vivamax", "Ullu", "Erotic")
                1 -> listOf("Adult", "Uncensored", "AltBalaji", "Steamy")
                2 -> listOf("Uncut", "Desi", "Kooku", "Korean 18+")
                else -> listOf("Taboo", "Sensual", "Pinoy", "Ecchi")
            }
            val searchPage = ((page - 1) / 4) + 1
            val searchJobs = searchBatch.map { q ->
                async {
                    runCatching { search(q, searchPage, lang, safeMode = false) }.getOrDefault(emptyList())
                }
            }

            val merged = mutableListOf<MediaItem>()
            merged.addAll(vmx1Def.await())
            merged.addAll(vmx2Def.await())
            merged.addAll(movieFilterDef.await())
            merged.addAll(seriesFilterDef.await())
            searchJobs.forEach { merged.addAll(it.await()) }

            merged
                .filter { it.title.isNotBlank() && it.posterUrl.isNotBlank() }
                .distinctBy { it.id.lowercase() }
                .distinctBy { it.title.lowercase().trim() }
        }

    suspend fun filter(
        category: String,
        genre: String,
        year: String,
        page: Int = 1,
        lang: String = "en",
        safeMode: Boolean = true,
        country: String = ""
    ): List<MediaItem> {
        val catLower = category.trim().lowercase()
        if (catLower in setOf("adult", "18+", "adult18plus")) {
            if (safeMode) return emptyList()
            return getAdultCatalog(page = page, lang = lang, safeMode = false)
        }
        val rawGenre = genre.trim().takeUnless { it.equals("All", ignoreCase = true) }.orEmpty()
        var effectiveCountry = country.trim().takeUnless { it.equals("All", ignoreCase = true) }.orEmpty()
        var effectiveGenre = rawGenre

        var channelId = when (catLower) {
            "tv", "series", "drama", "dramas", "kdrama", "k-drama", "anime" -> 2
            "podcast", "podcasts" -> 4
            "kids", "education", "family" -> 5
            "music", "song", "songs" -> 6
            "short", "shorts", "shorttv" -> 7
            "gaming", "clips", "funny" -> 8
            "sports", "wrestling", "highlights" -> 9
            "lifestyle", "food", "cooking" -> 10
            else -> 1
        }

        when (catLower) {
            "anime" -> {
                if (effectiveGenre.isBlank()) effectiveGenre = "Anime"
            }
            "kdrama", "k-drama" -> {
                if (effectiveCountry.isBlank()) effectiveCountry = "Korea"
                if (effectiveGenre.isBlank()) effectiveGenre = "Drama"
            }
            "drama", "dramas" -> {
                if (effectiveGenre.isBlank()) effectiveGenre = "Drama"
            }
        }

        // MovieBox uses country filters for Bollywood/Bengali and channelId=2 for Anime; Fantasy maps to Adventure
        when (effectiveGenre.lowercase()) {
            "bollywood", "hindi" -> {
                effectiveGenre = if (catLower in setOf("drama", "dramas")) "Drama" else ""
                if (effectiveCountry.isBlank()) effectiveCountry = "India"
            }
            "bengali", "bangla" -> {
                effectiveGenre = ""
                if (effectiveCountry.isBlank()) effectiveCountry = "Bangladesh"
            }
            "anime" -> {
                channelId = 2
                effectiveGenre = "Anime"
            }
            "fantasy" -> {
                effectiveGenre = "Adventure"
            }
        }

        val payload = JSONObject().apply {
            put("channelId", channelId)
            put("page", page)
            put("perPage", 24)
            put("sort", "Hottest")
            if (effectiveGenre.isNotBlank()) {
                put("genre", effectiveGenre)
            }
            if (effectiveCountry.isNotBlank()) {
                put("country", effectiveCountry)
            }
            if (year.isNotBlank() && !year.equals("All", ignoreCase = true)) {
                put("year", year)
            }
        }
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/filter",
            method = "POST",
            jsonBody = payload,
            lang = lang
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    suspend fun getFilterOptions(lang: String = "en", safeMode: Boolean = true): FilterOptions {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/filter",
            lang = lang
        )
        return CinePulseJsonParser.parseFilterOptions(body, safeMode)
    }

    suspend fun getPlatformCatalog(platform: String, page: Int = 1, lang: String = "en", safeMode: Boolean = true): List<MediaItem> {
        val displayPlatform = when (platform.lowercase().replace(" ", "").replace("+", "")) {
            "netflix" -> "Netflix"
            "prime", "primevideo" -> "PrimeVideo"
            "disney" -> "Disney"
            "apple", "appletv" -> "AppleTV"
            "viu" -> "Viu"
            "hulu" -> "Hulu"
            "zee5" -> "Zee5"
            "vivamax" -> "Vivamax"
            "hoichoi" -> "Hoichoi"
            "showmax" -> "Showmax"
            else -> platform
        }
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/platform/play-list",
            queryParams = mapOf(
                "page" to page.toString(),
                "perPage" to "6", // Upstream strict max: perPage > 6 returns HTTP 400
                "platform" to displayPlatform
            ),
            lang = lang
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    private suspend fun probeEpisodeExists(
        subjectId: String,
        cleanPath: String,
        se: Int,
        ep: Int,
        lang: String,
        hostIndex: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val host = PRIMARY_HOSTS.getOrElse(hostIndex) { PRIMARY_HOSTS[0] }
        val referer = buildDetailReferer(subjectId, cleanPath)
        val url = (host + "/wefeed-h5api-bff/subject/play").toHttpUrl().newBuilder()
            .addQueryParameter("subjectId", subjectId)
            .addQueryParameter("se", se.toString())
            .addQueryParameter("ep", ep.toString())
            .addQueryParameter("detailPath", cleanPath)
            .addQueryParameter("streamSignType", "1")
            .build()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", CHROME_USER_AGENT)
            .header("Accept", "application/json")
            .header("Referer", referer)
            .header("Origin", "https://movie-box.co")
            .header("X-Client-Info", """{"timezone":"Asia/Dhaka"}""")
            .header("X-Vip-Restrict", "0")
            .header("X-No-High-Risk-Restrict", "1")
            .header("X-Request-Lang", lang.ifBlank { "en" })
            .apply {
                val bearer = sessionBearerToken
                if (bearer.isNotBlank()) header("Authorization", "Bearer $bearer")
                else header("X-Client-Token", generateClientToken())
            }
            .header("X-Forwarded-For", "103.106.238.10")
            .header("X-Real-IP", "103.106.238.10")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use false
                val body = res.body?.string().orEmpty()
                val data = JSONObject(body).optJSONObject("data") ?: return@use false
                data.optBoolean("hasResource", false) ||
                    (data.optJSONArray("streams")?.length() ?: 0) > 0
            }
        }.getOrDefault(false)
    }

    private fun parseSeasonRangeHint(title: String): IntRange? {
        val rangeMatch = Regex("""(?i)\b(?:season|s)\s*(\d{1,2})\s*[-–to]+\s*(?:season|s)?\s*(\d{1,2})\b""").find(title)
        if (rangeMatch != null) {
            val start = rangeMatch.groupValues[1].toIntOrNull() ?: return null
            val end = rangeMatch.groupValues[2].toIntOrNull() ?: return null
            if (start in 1..40 && end in start..40) return start..end
        }
        val singleMatch = Regex("""(?i)\b(?:season|s)\s*(\d{1,2})\b""").find(title)
        val sNum = singleMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (sNum != null && sNum in 2..40) return sNum..sNum
        return null
    }

    private suspend fun expandRangeFromHit(
        subjectId: String,
        cleanPath: String,
        se: Int,
        firstHit: Int,
        lastHit: Int,
        lang: String,
        hostIdx: Int
    ): IntRange = coroutineScope {
        var loBound = (firstHit - 60).coerceAtLeast(1)
        var minEp = firstHit
        while (loBound >= 1) {
            var lo = loBound
            var hi = minEp - 1
            var foundLower = minEp
            while (lo <= hi) {
                val mid = (lo + hi) / 2
                if (probeEpisodeExists(subjectId, cleanPath, se, mid, lang, hostIdx)) {
                    foundLower = mid
                    hi = mid - 1
                } else {
                    lo = mid + 1
                }
            }
            minEp = foundLower
            if (minEp == loBound && loBound > 1 && probeEpisodeExists(subjectId, cleanPath, se, loBound - 1, lang, hostIdx)) {
                loBound = (loBound - 60).coerceAtLeast(1)
            } else {
                break
            }
        }

        var hiBound = (lastHit + 65).coerceAtMost(1500)
        var maxEp = lastHit
        while (hiBound <= 1500) {
            var lo = maxEp + 1
            var hi = hiBound
            var foundHigher = maxEp
            while (lo <= hi) {
                val mid = (lo + hi) / 2
                if (probeEpisodeExists(subjectId, cleanPath, se, mid, lang, hostIdx)) {
                    foundHigher = mid
                    lo = mid + 1
                } else {
                    hi = mid - 1
                }
            }
            maxEp = foundHigher
            if (maxEp == hiBound && hiBound < 1500 && probeEpisodeExists(subjectId, cleanPath, se, hiBound + 1, lang, hostIdx)) {
                hiBound = (hiBound + 65).coerceAtMost(1500)
            } else {
                break
            }
        }
        minEp..maxEp
    }

    /**
     * Reconstructs Season/Episode lists via `/wefeed-h5api-bff/subject/play` when MovieBox's
     * `/detail` endpoint returns HTTP 404 ("high risk" / "subject not found") even though streams are live.
     * Handles BOTH standard per-season numbering (ep 1..N) AND cumulative/offset seasons (e.g. S10-S16 Ep 197..360).
     */
    suspend fun probePlaySeasons(
        subjectId: String,
        detailPath: String,
        lang: String = "en",
        titleHint: String = "",
        maxSeHint: Int = 0,
        maxEpHint: Int = 0
    ): List<SeasonInfo> = coroutineScope {
        if (subjectId.isBlank()) return@coroutineScope emptyList()
        val cleanPath = detailPath.trim().trimStart('/').ifBlank { "movie" }
        val cacheKey = "$subjectId|$cleanPath"
        probedSeasonsCache[cacheKey]?.let { return@coroutineScope it }

        if (sessionBearerToken.isBlank()) {
            bootstrapSessionToken(lang)
        }
        val hostIdx = preferredHostIndex.coerceIn(0, PRIMARY_HOSTS.lastIndex)

        val rangeHint = parseSeasonRangeHint(titleHint)
        val expectedStartSe = rangeHint?.first ?: 1
        val expectedEndSe = maxOf(rangeHint?.last ?: 0, maxSeHint).coerceAtMost(35)

        val ep1Candidates = buildList {
            if (expectedStartSe > 1 && expectedEndSe >= expectedStartSe) {
                addAll(expectedStartSe..expectedEndSe)
            } else {
                addAll(1..5)
            }
        }
        val ep1Hits = ep1Candidates.map { se ->
            async { se to probeEpisodeExists(subjectId, cleanPath, se, 1, lang, hostIdx) }
        }.awaitAll().filter { it.second }.map { it.first }.toMutableList()

        if (expectedStartSe == 1 && ep1Hits.contains(5)) {
            val moreSeasons = (6..15).map { se ->
                async { se to probeEpisodeExists(subjectId, cleanPath, se, 1, lang, hostIdx) }
            }.awaitAll().filter { it.second }.map { it.first }
            ep1Hits.addAll(moreSeasons)
        }
        if (expectedStartSe == 1 && ep1Hits.contains(15)) {
            val extraSeasons = (16..25).map { se ->
                async { se to probeEpisodeExists(subjectId, cleanPath, se, 1, lang, hostIdx) }
            }.awaitAll().filter { it.second }.map { it.first }
            ep1Hits.addAll(extraSeasons)
        }
        val activeEp1Seasons = ep1Hits.distinct().sorted()

        val anchors = listOf(12, 24, 50, 100, 220, 400, 700, 1000, 1200, 1500)
        val resultMap = java.util.TreeMap<Int, SeasonInfo>()

        val ep1SeasonInfos = activeEp1Seasons.map { se ->
            async {
                val anchorHits = anchors.map { ep ->
                    async { ep to probeEpisodeExists(subjectId, cleanPath, se, ep, lang, hostIdx) }
                }.awaitAll()
                var lo = 1
                var hi = 1500
                for ((ep, ok) in anchorHits) {
                    if (ok) lo = ep else {
                        hi = ep - 1
                        break
                    }
                }
                while (lo < hi) {
                    val span = hi - lo
                    if (span <= 4) {
                        val probes = ((lo + 1)..hi).map { ep ->
                            async { ep to probeEpisodeExists(subjectId, cleanPath, se, ep, lang, hostIdx) }
                        }.awaitAll()
                        lo = probes.filter { it.second }.maxOfOrNull { it.first } ?: lo
                        break
                    } else {
                        val mids = listOf(
                            lo + span / 4,
                            lo + (span * 2) / 4,
                            lo + (span * 3) / 4
                        ).distinct().filter { it in (lo + 1)..hi }
                        val res = mids.map { ep ->
                            async { ep to probeEpisodeExists(subjectId, cleanPath, se, ep, lang, hostIdx) }
                        }.awaitAll()
                        var nextLo = lo
                        var nextHi = hi
                        for ((ep, ok) in res) {
                            if (ok) nextLo = ep else {
                                nextHi = ep - 1
                                break
                            }
                        }
                        lo = nextLo
                        hi = nextHi
                    }
                }
                SeasonInfo(
                    seasonNumber = se,
                    title = "Season ${se.toString().padStart(2, '0')}",
                    episodes = (1..lo).map { ep ->
                        EpisodeInfo(season = se, episode = ep, title = "Episode $ep")
                    }
                )
            }
        }.awaitAll()
        ep1SeasonInfos.forEach { resultMap[it.seasonNumber] = it }

        // Stage 2: Cumulative / offset-numbered seasons (e.g. S10-S16 Ep 197..360, or Tamil S21 Ep 892..943)
        val missingSeasons = if (expectedEndSe >= expectedStartSe) {
            (expectedStartSe..expectedEndSe).filter { it !in resultMap.keys }
        } else {
            emptyList()
        }
        if (missingSeasons.isNotEmpty() && (maxEpHint > 0 || rangeHint != null)) {
            val totalSe = expectedEndSe.coerceAtLeast(1)
            val totalEp = maxOf(maxEpHint, totalSe * 24, 360)
            val initialProbes = missingSeasons.map { se ->
                async {
                    val est = (((se - 0.5) * totalEp) / totalSe).toInt().coerceAtLeast(1)
                    val pts = buildList {
                        for (d in listOf(-28, -12, 0, 12, 28)) {
                            add((est + d).coerceAtLeast(1))
                        }
                        if (se == totalSe && maxEpHint > 0) add(maxEpHint)
                    }.distinct()
                    val hits = pts.map { ep ->
                        async { ep to probeEpisodeExists(subjectId, cleanPath, se, ep, lang, hostIdx) }
                    }.awaitAll().filter { it.second }.map { it.first }
                    se to hits
                }
            }.awaitAll().toMap()

            val expanded = missingSeasons.reversed().map { se ->
                se to initialProbes[se].orEmpty()
            }
            val foundRanges = mutableMapOf<Int, IntRange>()
            // Expand all initial hits in parallel first
            val parallelRanges = expanded.filter { it.second.isNotEmpty() }.map { (se, hits) ->
                async {
                    se to expandRangeFromHit(subjectId, cleanPath, se, hits.min(), hits.max(), lang, hostIdx)
                }
            }.awaitAll().toMap()
            foundRanges.putAll(parallelRanges)

            // Neighbor fallback for any missed boundary season (e.g. S10 right below S11)
            for (se in missingSeasons.reversed()) {
                if (se in foundRanges) continue
                val nextMin = foundRanges[se + 1]?.first ?: resultMap[se + 1]?.episodes?.firstOrNull()?.episode
                if (nextMin != null && nextMin > 1) {
                    val backPts = listOf(nextMin - 1, nextMin - 2, nextMin - 4, nextMin - 8, nextMin - 16)
                        .filter { it >= 1 }
                    val backHits = backPts.map { ep ->
                        async { ep to probeEpisodeExists(subjectId, cleanPath, se, ep, lang, hostIdx) }
                    }.awaitAll().filter { it.second }.map { it.first }
                    if (backHits.isNotEmpty()) {
                        foundRanges[se] = expandRangeFromHit(subjectId, cleanPath, se, backHits.min(), backHits.max(), lang, hostIdx)
                    }
                }
            }

            foundRanges.forEach { (se, epRange) ->
                resultMap[se] = SeasonInfo(
                    seasonNumber = se,
                    title = "Season ${se.toString().padStart(2, '0')}",
                    episodes = epRange.map { ep ->
                        EpisodeInfo(season = se, episode = ep, title = "Episode $ep")
                    }
                )
            }
        }

        val seasons = resultMap.values.sortedBy { it.seasonNumber }
        if (seasons.isNotEmpty()) {
            probedSeasonsCache[cacheKey] = seasons
        }
        seasons
    }

    /**
     * Discovers all language/dub sibling subjects (Original, English, Hindi, Bengali, Tamil, Telugu,
     * Malayalam, Kannada, Spanish) via fast parallel search when MovieBox's `/detail` returns 404 or omits `dubs`.
     */
    suspend fun discoverSiblingDubs(
        item: MediaItem,
        lang: String = "en",
        safeMode: Boolean = true
    ): List<DubOption> = supervisorScope {
        val baseTitle = cleanDubBaseTitle(item.title)
        if (baseTitle.length < 2) return@supervisorScope emptyList()

        val itemIsMovie = item.mediaType == MediaCategoryType.MOVIE
        val itemIsNetflix = item.title.contains("netflix", ignoreCase = true)
        val itemIsAnimeKnown = item.mediaType == MediaCategoryType.ANIME ||
            item.genres.any { it.equals("anime", ignoreCase = true) }

        val cacheKey = "$baseTitle|$itemIsMovie|$itemIsNetflix|$itemIsAnimeKnown"
        dubsCache[cacheKey]?.let { cached ->
            if (cached.size > 1) {
                return@supervisorScope cached.map { it.copy(isCurrent = it.subjectId == item.id) }
            }
        }

        if (sessionBearerToken.isBlank()) {
            runCatching { withTimeoutOrNull(2500L) { bootstrapSessionToken(lang) } }
        }
        val queries = listOf(
            baseTitle,
            "$baseTitle Hindi",
            "$baseTitle English",
            "$baseTitle Bengali",
            "$baseTitle Tamil",
            "$baseTitle Telugu",
            "$baseTitle Malayalam",
            "$baseTitle Kannada",
            "$baseTitle Spanish"
        )
        val allCandidates = queries.map { q ->
            async {
                withTimeoutOrNull(3600L) {
                    runCatching { search(q, 1, lang, safeMode) }.getOrDefault(emptyList())
                }.orEmpty()
            }
        }.awaitAll()
            .flatten()
            .distinctBy { it.id }

        val selfFromSearch = allCandidates.firstOrNull { it.id == item.id }
        val effectiveIsAnime = itemIsAnimeKnown ||
            (selfFromSearch?.let {
                it.mediaType == MediaCategoryType.ANIME ||
                    it.genres.any { g -> g.equals("anime", ignoreCase = true) }
            } == true)

        val matched = allCandidates.filter { cand ->
            val candBase = cleanDubBaseTitle(cand.title)
            val candIsMovie = cand.mediaType == MediaCategoryType.MOVIE
            val candIsNetflix = cand.title.contains("netflix", ignoreCase = true)
            val candIsAnime = cand.mediaType == MediaCategoryType.ANIME ||
                cand.genres.any { it.equals("anime", ignoreCase = true) }
            candBase == baseTitle &&
                candIsMovie == itemIsMovie &&
                candIsNetflix == itemIsNetflix &&
                (if (effectiveIsAnime) candIsAnime else !candIsAnime)
        }

        val byLabel = LinkedHashMap<String, DubOption>()
        fun register(cand: MediaItem) {
            val label = CinePulseJsonParser.inferDubLabel(cand.title, cand.languageBadge)
            val existing = byLabel[label]
            if (existing == null || cand.id == item.id) {
                byLabel[label] = DubOption(
                    subjectId = cand.id,
                    label = label,
                    languageCode = label.substringBefore(' ').lowercase(),
                    detailPath = cand.detailPath,
                    isCurrent = cand.id == item.id
                )
            }
        }
        register(item)
        matched.forEach(::register)

        val order = listOf(
            "Original audio", "English dub", "Hindi dub", "Bengali dub",
            "Tamil dub", "Telugu dub", "Malayalam dub", "Kannada dub", "Spanish dub"
        )
        val sorted = byLabel.values.sortedWith(
            compareBy<DubOption> { opt ->
                val idx = order.indexOfFirst { it.equals(opt.label, ignoreCase = true) }
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.label.lowercase() }
        )

        if (sorted.size > 1) {
            dubsCache[cacheKey] = sorted
            sorted
        } else {
            emptyList()
        }
    }

    suspend fun getDetails(item: MediaItem, lang: String = "en", safeMode: Boolean = true): MediaDetail = supervisorScope {
        val cleanPath = item.detailPath.trim().trimStart('/').ifBlank { "movie" }
        val detailDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/detail",
                    queryParams = mapOf(
                        "detailPath" to cleanPath,
                        "subjectId" to item.id
                    ),
                    lang = lang,
                    referer = buildDetailReferer(item.id, cleanPath)
                )
                CinePulseJsonParser.parseMediaDetail(body, item)
            }.getOrNull()
        }
        val relatedDeferred = async {
            if (item.id.isNotBlank()) runCatching { getRelated(item.id, safeMode) }.getOrDefault(emptyList())
            else emptyList()
        }
        val commentsDeferred = async {
            if (item.id.isNotBlank()) runCatching { getCommentsWithTotal(item.id, cleanPath) }.getOrDefault(emptyList<CommentItem>() to 0)
            else emptyList<CommentItem>() to 0
        }
        val dubsDeferred = async {
            if (item.title.isNotBlank()) runCatching { discoverSiblingDubs(item, lang, safeMode) }.getOrDefault(emptyList())
            else emptyList()
        }

        val parsedDetail = detailDeferred.await()
        val baseDetail = parsedDetail ?: MediaDetail(item = item, synopsis = item.description)
        val withSeasons = if (
            item.id.isNotBlank() &&
            item.mediaType != MediaCategoryType.MOVIE &&
            baseDetail.seasons.isEmpty()
        ) {
            val probed = runCatching {
                probePlaySeasons(
                    subjectId = item.id,
                    detailPath = cleanPath,
                    lang = lang,
                    titleHint = item.title,
                    maxSeHint = item.maxSeasonHint,
                    maxEpHint = item.maxEpisodeHint
                )
            }.getOrDefault(emptyList())
            if (probed.isNotEmpty()) {
                baseDetail.copy(seasons = probed, seasonCount = probed.size)
            } else {
                baseDetail
            }
        } else {
            baseDetail
        }
        val finalDubs = if (withSeasons.dubs.size > 1) {
            withSeasons.dubs
        } else {
            dubsDeferred.await().ifEmpty { withSeasons.dubs }
        }
        val (commentsList, commentsTotal) = commentsDeferred.await()
        withSeasons.copy(
            dubs = finalDubs,
            related = if (withSeasons.related.isNotEmpty()) withSeasons.related else relatedDeferred.await(),
            comments = commentsList,
            totalCommentsCount = maxOf(withSeasons.totalCommentsCount, commentsTotal, commentsList.size)
        )
    }

    suspend fun getStreams(
        subjectId: String,
        detailPath: String,
        se: Int,
        ep: Int,
        lang: String = "en"
    ): Pair<List<StreamOption>, List<CaptionTrack>> = supervisorScope {
        val cleanPath = detailPath.trim().trimStart('/').ifBlank { "movie" }
        val detailReferer = buildDetailReferer(subjectId, cleanPath)
        val queryParams = mapOf(
            "subjectId" to subjectId,
            "se" to se.toString(),
            "ep" to ep.toString(),
            "detailPath" to cleanPath,
            "streamSignType" to "1"
        )

        // Query /subject/play and /subject/download in parallel using verified upstream Referer: https://movie-box.co/
        val playDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/subject/play",
                    queryParams = queryParams,
                    lang = lang,
                    referer = detailReferer,
                    useRealIp = false
                )
                val (raw, caps) = CinePulseJsonParser.parseStreams(body)
                attachPlaybackHeaders(raw, subjectId, cleanPath, "https://movie-box.co/") to caps
            }.getOrNull()
        }

        val downloadDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/subject/download",
                    queryParams = queryParams,
                    lang = lang,
                    referer = detailReferer,
                    useRealIp = false
                )
                val (raw, caps) = CinePulseJsonParser.parseStreams(body)
                attachPlaybackHeaders(
                    raw.map { it.copy(label = "${it.quality} • Fast CDN") },
                    subjectId,
                    cleanPath,
                    "https://movie-box.co/"
                ) to caps
            }.getOrNull()
        }

        val allStreams = mutableListOf<StreamOption>()
        val allCaptions = mutableListOf<CaptionTrack>()

        // Return immediately when /subject/play already returns HD streams; cap extra /download wait at 180ms
        val playRes = playDeferred.await()
        if (playRes != null) {
            allStreams.addAll(playRes.first)
            allCaptions.addAll(playRes.second)
        }
        val downloadRes = if (allStreams.isNotEmpty()) {
            withTimeoutOrNull(180L) { downloadDeferred.await() }
        } else {
            downloadDeferred.await()
        }
        if (downloadRes != null) {
            allStreams.addAll(downloadRes.first)
            allCaptions.addAll(downloadRes.second)
        }

        val streams = allStreams.distinctBy { it.url }
        val captions = allCaptions.distinctBy { it.url }
        streams to captions
    }

    suspend fun getCaptions(subjectId: String, streamId: String, detailPath: String = "movie"): List<CaptionTrack> {
        val cleanPath = detailPath.trim().trimStart('/').ifBlank { "movie" }
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/caption",
            queryParams = mapOf(
                "format" to "MP4",
                "id" to streamId,
                "subjectId" to subjectId,
                "detailPath" to cleanPath
            ),
            referer = buildDetailReferer(subjectId, cleanPath)
        )
        return CinePulseJsonParser.parseCaptions(body)
    }

    suspend fun getRelated(subjectId: String, safeMode: Boolean = true): List<MediaItem> {
        val (body, _) = mbRequest(
            path = "/wefeed-h5api-bff/subject/detail-rec",
            queryParams = mapOf(
                "subjectId" to subjectId,
                "page" to "1",
                "perPage" to "18"
            )
        )
        return CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
    }

    suspend fun getStaffDetail(
        member: com.example.data.model.CastMember,
        safeMode: Boolean = true
    ): com.example.data.model.StaffDetail = supervisorScope {
        val worksDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/staff/subject-list",
                    queryParams = mapOf(
                        "perPage" to "24",
                        "page" to "1",
                        "staffId" to member.id
                    )
                )
                CinePulseJsonParser.parseMediaList(body, safeMode, "moviebox")
            }.getOrDefault(emptyList())
        }
        val infoDeferred = async {
            runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/staff/staff-related",
                    queryParams = mapOf("staffId" to member.id)
                )
                CinePulseJsonParser.parseStaffDetail(body, member, safeMode)
            }.getOrNull()
        }
        val works = worksDeferred.await()
        val info = infoDeferred.await()
        if (info != null) {
            info.copy(works = works.ifEmpty { info.works })
        } else {
            com.example.data.model.StaffDetail(member = member, works = works)
        }
    }

    suspend fun getComments(subjectId: String): List<CommentItem> =
        getCommentsWithTotal(subjectId).first

    suspend fun getCommentsWithTotal(
        subjectId: String,
        detailPath: String = "movie"
    ): Pair<List<CommentItem>, Int> {
        val referer = buildDetailReferer(subjectId, detailPath)
        val collected = mutableListOf<CommentItem>()
        var total = 0
        var hasMoreBeyondPages = false

        // MovieBox /post/list/subject uses cursor pagination starting at page="0" -> pager.nextPage
        var cursor = "0"
        val visitedCursors = HashSet<String>()
        for (step in 0 until 4) {
            if (!visitedCursors.add(cursor)) break
            val rawPair = runCatching {
                val (body, _) = mbRequest(
                    path = "/wefeed-h5api-bff/post/list/subject",
                    queryParams = mapOf(
                        "id" to subjectId,
                        "subjectId" to subjectId,
                        "page" to cursor,
                        "perPage" to "30"
                    ),
                    referer = referer
                )
                val rootData = runCatching { JSONObject(body).optJSONObject("data") }.getOrNull()
                val pager = rootData?.optJSONObject("pager")
                val hasMore = pager?.optBoolean("hasMore", false) == true
                val nextPage = pager?.optString("nextPage", "").orEmpty().trim()
                Triple(CinePulseJsonParser.parseCommentsWithTotal(body), hasMore, nextPage)
            }.getOrNull()

            if (rawPair == null) {
                if (step == 0 && cursor == "0") {
                    cursor = "1"
                    continue
                }
                break
            }

            val (parsed, hasMore, nextPage) = rawPair
            if (parsed.second > total) total = parsed.second
            if (parsed.first.isNotEmpty()) {
                collected.addAll(parsed.first)
            } else if (step == 0 && cursor == "0") {
                cursor = "1"
                continue
            }

            if (hasMore && nextPage.isNotBlank() && nextPage != "0") {
                hasMoreBeyondPages = true
                cursor = nextPage
            } else {
                hasMoreBeyondPages = false
                break
            }
        }

        val deduped = collected.distinctBy { "${it.author.lowercase()}|${it.text.take(64).lowercase()}" }
        val finalTotal = maxOf(
            total,
            deduped.size,
            if (hasMoreBeyondPages && deduped.size >= 60) 100 else 0
        )
        return deduped to finalTotal
    }

    suspend fun ping(): ApiStatusInfo {
        val (_, latency) = mbRequest(
            path = "/wefeed-h5api-bff/subject/everyone-search"
        )
        return ApiStatusInfo(
            isOnline = true,
            statusText = "CineNova Direct Active",
            version = "19-API Upstream",
            latencyMs = latency
        )
    }
}
