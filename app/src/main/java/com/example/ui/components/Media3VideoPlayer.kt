package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import java.io.File
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.example.R
import com.example.data.local.BackgroundPlaybackService
import com.example.data.model.CaptionTrack
import com.example.data.model.StreamOption
import com.example.data.remote.BanglaSubtitleEngine
import com.example.data.remote.CineNovaNetworkEngine
import com.example.data.remote.CinePulseApiClient
import com.example.data.remote.MovieBoxDirectClient
import com.example.data.remote.ServerHealthScorer
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassPillSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.CipherSuite
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.TlsVersion
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val PLAYER_TAG = "CinePulsePlayer"

// Remembers the last proven-working CDN transport so subsequent videos connect immediately on attempt #1
@Volatile
private var lastWorkingHakunaEngine: TransportEngine? = null

@OptIn(UnstableApi::class)
private object Media3PlaybackCache {
    @Volatile
    private var cache: SimpleCache? = null

    fun get(context: Context): SimpleCache? {
        cache?.let { return it }
        return synchronized(this) {
            cache?.let { return@synchronized it }
            runCatching {
                SimpleCache(
                    File(context.applicationContext.cacheDir, "cinedor_media_cache"),
                    LeastRecentlyUsedCacheEvictor(120L * 1024L * 1024L),
                    StandaloneDatabaseProvider(context.applicationContext)
                )
            }.getOrNull()?.also { cache = it }
        }
    }
}

object PipPlaybackBridge {
    @Volatile var onTogglePlayPause: (() -> Unit)? = null
    @Volatile var onSeekBy: ((Long) -> Unit)? = null
    @Volatile var onSeekTo: ((Long) -> Unit)? = null
    @Volatile var onNextEpisode: (() -> Unit)? = null
    @Volatile var onPlaybackStateChanged: ((Boolean) -> Unit)? = null
    @Volatile var onStopBackgroundPlayback: (() -> Unit)? = null
}

/**
 * Chrome-like TLS 1.2 cipher suite specification that avoids Android Conscrypt's default
 * TLS 1.3 + OkHttp JA3/HTTP2 fingerprint rejected with HTTP 426 on EdgeNext (enacdn.net) POPs.
 */
internal val chromeTls12Spec: ConnectionSpec by lazy {
    ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
        .tlsVersions(TlsVersion.TLS_1_2)
        .cipherSuites(
            CipherSuite.TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256,
            CipherSuite.TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256,
            CipherSuite.TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384,
            CipherSuite.TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384,
            CipherSuite.TLS_ECDHE_ECDSA_WITH_CHACHA20_POLY1305_SHA256,
            CipherSuite.TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256
        )
        .build()
}

@Volatile
internal var lastCdnErrorDiagnostic: String = ""

/**
 * Matches real Chrome <video> GET behavior on media CDNs:
 * - Always sends Range: bytes=0- when missing (ExoPlayer omits Range at position=0)
 * - Uses Chrome's Accept-Encoding: identity;q=1, *;q=0 instead of bare identity
 * - Strips unsolicited Origin header on video CDNs
 * - Captures exact CDN Server/Upgrade/Via headers on 4xx/5xx responses for clear diagnostics
 */
private val chromeVideoNetworkInterceptor = Interceptor { chain ->
    val original = chain.request()
    val host = original.url.host.lowercase()
    val isMediaCdn = host.contains("hakunaymatata.com") || host.contains("aoneroom.com")
    val builder = original.newBuilder()
    if (isMediaCdn) {
        if (original.header("Range") == null) {
            builder.header("Range", "bytes=0-")
        }
        builder.header("Accept-Encoding", "identity;q=1, *;q=0")
        builder.removeHeader("Origin")
    }
    val response = chain.proceed(builder.build())
    if (response.code >= 400) {
        val srv = response.header("Server").orEmpty().ifBlank { "unknown" }
        val upg = response.header("Upgrade").orEmpty()
        val via = response.header("Via").orEmpty()
        val snippet = runCatching {
            response.peekBody(256).string().replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim().take(90)
        }.getOrDefault("")
        val diag = buildString {
            append("HTTP ${response.code} ($host • Server: $srv")
            if (upg.isNotBlank()) append(" • Upgrade: $upg")
            if (via.isNotBlank()) append(" • Via: $via")
            append(")")
            if (snippet.isNotBlank()) append(" — $snippet")
        }
        lastCdnErrorDiagnostic = diag
        Log.w(PLAYER_TAG, "CDN error diagnostic: $diag")
    }
    response
}

private fun buildMediaOkHttpClient(
    dns: Dns,
    protocols: List<Protocol>,
    useChromeTls12: Boolean
): OkHttpClient {
    return OkHttpClient.Builder()
        .connectionPool(CineNovaNetworkEngine.sharedConnectionPool)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .protocols(protocols)
        .apply {
            if (useChromeTls12) {
                connectionSpecs(listOf(chromeTls12Spec, ConnectionSpec.MODERN_TLS, ConnectionSpec.CLEARTEXT))
            }
        }
        .dns(dns)
        .addNetworkInterceptor(chromeVideoNetworkInterceptor)
        .build()
}

// Primary streaming OkHttp client: Chrome TLS 1.2 + HTTP/1.1 + Chrome <video> Range interceptor
internal val sharedMediaOkHttpClient: OkHttpClient by lazy {
    buildMediaOkHttpClient(
        dns = MovieBoxDirectClient.TENGINE_CDN_DNS,
        protocols = listOf(Protocol.HTTP_1_1),
        useChromeTls12 = true
    )
}

// Global EdgeNext POP failover OkHttp client (SG / US / BD / JP POPs with Chrome TLS 1.2 + HTTP/1.1)
internal val edgePopMediaOkHttpClient: OkHttpClient by lazy {
    buildMediaOkHttpClient(
        dns = MovieBoxDirectClient.EDGE_POP_FALLBACK_DNS,
        protocols = listOf(Protocol.HTTP_1_1),
        useChromeTls12 = true
    )
}

// HTTP/2 fallback OkHttp client for servers that prefer H2
internal val h2MediaOkHttpClient: OkHttpClient by lazy {
    buildMediaOkHttpClient(
        dns = MovieBoxDirectClient.TENGINE_CDN_DNS,
        protocols = listOf(Protocol.HTTP_2, Protocol.HTTP_1_1),
        useChromeTls12 = true
    )
}

private enum class TransportEngine {
    LOCAL_FILE,
    OKHTTP_CHROME_H1,
    NATIVE_HTTP_URL_CONN,
    OKHTTP_EDGE_POP_H1,
    OKHTTP_H2,
    CHROMIUM_WEBVIEW,
    YOUTUBE_EMBED
}

private data class PlaybackProfile(
    val name: String,
    val url: String,
    val referer: String?,
    val userAgent: String,
    val engine: TransportEngine
)

private fun isBlockedCdnReferer(ref: String?): Boolean {
    if (ref.isNullOrBlank()) return false
    return ref.contains("fmoviesunblocked", ignoreCase = true) ||
        ref.contains("aoneroom.com", ignoreCase = true) ||
        ref.contains("moviebox.ph", ignoreCase = true)
}

private fun buildPlaybackProfiles(stream: StreamOption): List<PlaybackProfile> {
    val trimmedUrl = stream.url.trim()
    if (stream.format.equals("YOUTUBE", ignoreCase = true) ||
        trimmedUrl.contains("youtube.com/embed/", ignoreCase = true) ||
        trimmedUrl.contains("youtube-nocookie.com/embed/", ignoreCase = true)
    ) {
        return listOf(
            PlaybackProfile(
                name = "YouTube Official",
                url = trimmedUrl,
                referer = "https://www.youtube.com/",
                userAgent = MovieBoxDirectClient.CHROME_USER_AGENT,
                engine = TransportEngine.YOUTUBE_EMBED
            )
        )
    }
    if (trimmedUrl.startsWith("file://", ignoreCase = true) || trimmedUrl.startsWith("/")) {
        val fileUri = if (trimmedUrl.startsWith("/")) Uri.fromFile(File(trimmedUrl)).toString() else trimmedUrl
        return listOf(
            PlaybackProfile(
                name = "Offline",
                url = fileUri,
                referer = null,
                userAgent = MovieBoxDirectClient.CHROME_USER_AGENT,
                engine = TransportEngine.LOCAL_FILE
            )
        )
    }

    val ua = stream.headers["User-Agent"] ?: MovieBoxDirectClient.CHROME_USER_AGENT
    val isHakunaCdn = stream.url.contains(".hakunaymatata.com", ignoreCase = true) ||
        stream.url.contains(".aoneroom.com", ignoreCase = true)
    val explicitReferer = stream.headers["Referer"]?.let { ref ->
        if (isHakunaCdn && isBlockedCdnReferer(ref)) null else ref
    }
    // Only inject MovieBox's movie-box.co Referer on MovieBox/Hakuna CDNs — NEVER corrupt MovieLinkBD streams!
    val primaryRef = if (isHakunaCdn) {
        explicitReferer ?: MovieBoxDirectClient.DEFAULT_REFERER
    } else {
        explicitReferer
    }
    val secondaryRef = if (isHakunaCdn) {
        MovieBoxDirectClient.WHITELISTED_STREAM_REFERERS
            .firstOrNull { !it.equals(primaryRef, ignoreCase = true) }
            ?: "https://movie-box.co/"
    } else {
        explicitReferer
    }
    val isLiveOrAdaptive = stream.format.equals("HLS", ignoreCase = true) ||
        stream.format.equals("DASH", ignoreCase = true) ||
        stream.format.equals("LIVE", ignoreCase = true) ||
        stream.url.contains(".m3u8", ignoreCase = true) ||
        stream.url.contains("/hls/", ignoreCase = true) ||
        stream.url.contains(".mpd", ignoreCase = true) ||
        stream.url.contains("/live/", ignoreCase = true)
    val isProgressiveMp4 = !isLiveOrAdaptive

    val baseProfiles = buildList {
        // 1. Chrome TLS 1.2 + HTTP/1.1 + Range: bytes=0- via OkHttp (fastest & avoids Conscrypt TLS 1.3 426)
        add(
            PlaybackProfile(
                name = "Direct HD",
                url = stream.url,
                referer = primaryRef,
                userAgent = ua,
                engine = TransportEngine.OKHTTP_CHROME_H1
            )
        )
        // 2. Android native HttpsURLConnection (DefaultHttpDataSource — separate TLS stack)
        add(
            PlaybackProfile(
                name = "Standard Stream",
                url = stream.url,
                referer = secondaryRef,
                userAgent = ua,
                engine = TransportEngine.NATIVE_HTTP_URL_CONN
            )
        )
        // 3. Global EdgeNext POP failover (SG/US/BD/JP POPs) for hakunaymatata.com streams
        if (isHakunaCdn) {
            add(
                PlaybackProfile(
                    name = "Global CDN",
                    url = stream.url,
                    referer = primaryRef,
                    userAgent = ua,
                    engine = TransportEngine.OKHTTP_EDGE_POP_H1
                )
            )
        }
        // 4. HTTP/2 fallback
        add(
            PlaybackProfile(
                name = "Fast Mirror",
                url = stream.url,
                referer = if (isHakunaCdn) "https://123movienow.cc/" else primaryRef,
                userAgent = ua,
                engine = TransportEngine.OKHTTP_H2
            )
        )
        // 5. Real Chromium Blink HTML5 <video> fallback (genuine Chrome TLS/JA3/HTTP2 + Referer)
        if (isProgressiveMp4) {
            add(
                PlaybackProfile(
                    name = "Web Engine",
                    url = stream.url,
                    referer = primaryRef,
                    userAgent = ua,
                    engine = TransportEngine.CHROMIUM_WEBVIEW
                )
            )
        }
    }

    val preferredEngine = if (isHakunaCdn) lastWorkingHakunaEngine else null
    return if (preferredEngine != null) {
        val hit = baseProfiles.firstOrNull { it.engine == preferredEngine }
        if (hit != null) listOf(hit) + baseProfiles.filterNot { it === hit } else baseProfiles
    } else {
        baseProfiles
    }
}

/**
 * Prevents ExoPlayer from stalling on HTTP 426/428/429/401/403/404/410 CDN rejections,
 * handing control immediately to our multi-transport failover.
 */
@OptIn(UnstableApi::class)
class CinedorLoadErrorHandlingPolicy : DefaultLoadErrorHandlingPolicy(4) {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val httpCode = findHttpStatusCode(loadErrorInfo.exception)
        if (httpCode in setOf(426, 428, 429, 403, 401, 404, 410)) {
            return C.TIME_UNSET
        }
        return super.getRetryDelayMsFor(loadErrorInfo)
    }
}

@OptIn(UnstableApi::class)
internal fun findHttpStatusCode(throwable: Throwable?): Int? {
    var cause: Throwable? = throwable
    while (cause != null) {
        if (cause is HttpDataSource.InvalidResponseCodeException) {
            return cause.responseCode
        }
        cause = cause.cause
    }
    return null
}

@OptIn(UnstableApi::class)
private fun findFailedRequestUrl(throwable: Throwable?): String? {
    var cause: Throwable? = throwable
    while (cause != null) {
        if (cause is HttpDataSource.HttpDataSourceException) {
            return cause.dataSpec.uri.toString()
        }
        cause = cause.cause
    }
    return null
}

private fun describePlaybackError(error: PlaybackException): Triple<String, String, Int?> {
    val httpCode = findHttpStatusCode(error)
    return when (httpCode) {
        429, 428, 426 -> Triple(
            "CDN Mirror Rejected Link (HTTP $httpCode)",
            "This CDN edge requires a fresh signed link. Tap Refresh Stream or switch quality below.",
            httpCode
        )
        403, 401 -> Triple(
            "Stream Access Restricted (HTTP $httpCode)",
            "This CDN mirror rejected the signed link. Tap Refresh Stream to fetch a fresh mirror.",
            httpCode
        )
        else -> {
            val rootMsg = error.cause?.localizedMessage?.takeIf { it.isNotBlank() }
            val title = if (httpCode != null) "CDN returned HTTP $httpCode" else (error.localizedMessage ?: error.errorCodeName)
            val subtitle = rootMsg ?: "Try switching server/quality below or tap Refresh Stream."
            Triple(title, subtitle, httpCode)
        }
    }
}

private data class ParsedSubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

private fun parseSubtitleTimestampMs(raw: String): Long? {
    val clean = raw.trim().replace(',', '.')
    val parts = clean.split(":")
    return when (parts.size) {
        3 -> {
            val h = parts[0].toLongOrNull() ?: return null
            val m = parts[1].toLongOrNull() ?: return null
            val secParts = parts[2].split(".")
            val s = secParts[0].toLongOrNull() ?: return null
            val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
            ((h * 3600L) + (m * 60L) + s) * 1000L + ms
        }
        2 -> {
            val m = parts[0].toLongOrNull() ?: return null
            val secParts = parts[1].split(".")
            val s = secParts[0].toLongOrNull() ?: return null
            val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
            ((m * 60L) + s) * 1000L + ms
        }
        else -> null
    }
}

private fun parseSrtOrVttCues(rawText: String): List<ParsedSubtitleCue> {
    if (rawText.isBlank()) return emptyList()
    val cues = ArrayList<ParsedSubtitleCue>(256)
    val lines = rawText.replace("\r\n", "\n").replace("\r", "\n").split("\n")
    var idx = 0
    while (idx < lines.size) {
        val line = lines[idx].trim()
        if (line.contains("-->")) {
            val halves = line.split("-->", limit = 2)
            val startMs = parseSubtitleTimestampMs(halves[0])
            val endToken = halves.getOrNull(1)?.trim()?.substringBefore(" ")?.substringBefore("\t").orEmpty()
            val endMs = parseSubtitleTimestampMs(endToken)
            idx++
            val body = StringBuilder()
            while (idx < lines.size && lines[idx].isNotBlank()) {
                val cleaned = lines[idx]
                    .replace(Regex("<[^>]+>"), "")
                    .replace(Regex("\\{\\\\[^}]+\\}"), "")
                    .trim()
                if (cleaned.isNotBlank()) {
                    if (body.isNotEmpty()) body.append('\n')
                    body.append(cleaned)
                }
                idx++
            }
            if (startMs != null && endMs != null && endMs > startMs && body.isNotEmpty()) {
                cues.add(ParsedSubtitleCue(startMs, endMs, body.toString()))
            }
        } else {
            idx++
        }
    }
    return cues.sortedBy { it.startMs }
}

private suspend fun loadExternalSubtitleCues(context: Context, captionUrl: String): List<ParsedSubtitleCue> =
    withContext(Dispatchers.IO) {
        val trimmed = captionUrl.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val rawText = runCatching {
            when {
                trimmed.startsWith("file://", ignoreCase = true) -> {
                    val path = Uri.parse(trimmed).path ?: return@runCatching ""
                    File(path).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()
                }
                trimmed.startsWith("content://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(trimmed))?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    }.orEmpty()
                }
                trimmed.startsWith("http", ignoreCase = true) -> {
                    val req = Request.Builder()
                        .url(trimmed)
                        .header("User-Agent", MovieBoxDirectClient.CHROME_USER_AGENT)
                        .get()
                        .build()
                    sharedMediaOkHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                    }
                }
                else -> ""
            }
        }.getOrDefault("")
        parseSrtOrVttCues(rawText)
    }

private fun findActiveCueText(cues: List<ParsedSubtitleCue>, positionMs: Long): String {
    if (cues.isEmpty()) return ""
    var lo = 0
    var hi = cues.lastIndex
    var candidate = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (cues[mid].startMs <= positionMs) {
            candidate = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    if (candidate < 0) return ""
    // Check candidate and immediate neighbors for overlapping cues
    var i = candidate
    while (i >= 0 && positionMs - cues[i].startMs <= 15_000L) {
        val c = cues[i]
        if (positionMs in c.startMs..c.endMs) return c.text
        i--
    }
    return ""
}

private fun buildConfiguredMediaItem(
    activeProfile: PlaybackProfile,
    stream: StreamOption,
    @Suppress("UNUSED_PARAMETER") caption: CaptionTrack?
): MediaItem {
    // Keep ExoPlayer MediaItem purely video/audio so external subtitles NEVER stall startup
    // or force player.prepare() buffer resets when Bangla subtitles finish translating.
    val itemBuilder = MediaItem.Builder().setUri(Uri.parse(activeProfile.url))
    when {
        stream.format.equals("HLS", ignoreCase = true) ||
            stream.format.equals("LIVE", ignoreCase = true) ||
            activeProfile.url.contains(".m3u8", ignoreCase = true) ||
            activeProfile.url.contains("/hls/", ignoreCase = true) -> {
            itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            itemBuilder.setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(4_000L)
                    .setMinPlaybackSpeed(0.97f)
                    .setMaxPlaybackSpeed(1.03f)
                    .build()
            )
        }
        stream.format.equals("DASH", ignoreCase = true) ||
            activeProfile.url.contains(".mpd", ignoreCase = true) -> {
            itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
            itemBuilder.setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(4_000L)
                    .setMinPlaybackSpeed(0.97f)
                    .setMaxPlaybackSpeed(1.03f)
                    .build()
            )
        }
    }
    return itemBuilder.build()
}

@OptIn(UnstableApi::class)
private fun applyCaptionTrackSelection(
    player: ExoPlayer,
    caption: CaptionTrack?,
    streamDialogueTranslateEnabled: Boolean
) {
    val builder = player.trackSelectionParameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
    when {
        caption != null -> {
            builder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguage(caption.language.ifBlank { "bn" })
                .setSelectUndeterminedTextLanguage(true)
        }
        streamDialogueTranslateEnabled -> {
            builder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguage(null)
                .setSelectUndeterminedTextLanguage(true)
        }
        else -> {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        }
    }
    player.trackSelectionParameters = builder.build()
}

@OptIn(UnstableApi::class)
@Composable
fun CinePulseVideoPlayer(
    title: String,
    subtitle: String = "",
    artworkUrl: String = "",
    stream: StreamOption,
    streams: List<StreamOption>,
    caption: CaptionTrack?,
    captions: List<CaptionTrack>,
    initialPositionMs: Long,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSelectStream: (StreamOption) -> Unit,
    onSelectCaption: (CaptionTrack?) -> Unit,
    onOpenAddSubtitle: () -> Unit = {},
    onTranslateCaptionToBangla: (CaptionTrack) -> Unit = {},
    isTranslatingBangla: Boolean = false,
    streamDialogueTranslateEnabled: Boolean = false,
    onToggleStreamDialogueTranslate: () -> Unit = {},
    onTranslateMovieToBangla: () -> Unit = {},
    onProgressUpdate: (positionMs: Long, durationMs: Long, force: Boolean) -> Unit,
    onStreamExhausted: (StreamOption, Int?) -> Boolean = { _, _ -> false },
    onRefreshStream: () -> Unit = {},
    hasNextEpisode: Boolean = false,
    onNextEpisode: () -> Unit = {},
    subtitleScale: Float = 1.0f,
    autoPlayNextEpisode: Boolean = true,
    isInPipMode: Boolean = false,
    onEnterPip: (() -> Unit)? = null,
    isMovieLinkBdSource: Boolean = false,
    allowSkipIntro: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }
    val latestOnStreamExhausted by rememberUpdatedState(onStreamExhausted)
    val latestOnRefreshStream by rememberUpdatedState(onRefreshStream)
    val latestOnProgressUpdate by rememberUpdatedState(onProgressUpdate)
    val latestOnNextEpisode by rememberUpdatedState(onNextEpisode)
    val latestIsInPipMode by rememberUpdatedState(isInPipMode)
    val latestStreamDialogueTranslateEnabled by rememberUpdatedState(streamDialogueTranslateEnabled)

    val profiles = remember(stream.url, stream.headers) { buildPlaybackProfiles(stream) }

    var profileIndex by remember(stream.url) { mutableIntStateOf(0) }
    var captionBypassed by remember(stream.url, caption?.url) { mutableStateOf(false) }
    var retryNonce by remember(stream.url) { mutableIntStateOf(0) }
    var isBuffering by remember(stream.url, profileIndex, retryNonce) { mutableStateOf(true) }
    var isPlaying by remember(stream.url, profileIndex, retryNonce) { mutableStateOf(true) }
    var isEnded by remember(stream.url, profileIndex, retryNonce) { mutableStateOf(false) }
    var nextEpisodeCountdownSec by remember(stream.url) { mutableIntStateOf(0) }
    var currentPositionMs by remember(stream.url) { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var bufferedPositionMs by remember(stream.url) { mutableLongStateOf(0L) }
    var durationMs by remember(stream.url) { mutableLongStateOf(0L) }
    var playbackError by remember(stream.url, profileIndex, retryNonce) {
        mutableStateOf<Triple<String, String, Int?>?>(null)
    }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var activeSubtitleScale by remember(subtitleScale) { mutableFloatStateOf(subtitleScale) }
    var subtitleColorKey by remember { mutableStateOf("WHITE") }
    var subtitlePillBg by remember { mutableStateOf(true) }
    val playerPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("cinepulse_player_prefs", Context.MODE_PRIVATE)
    }
    var backgroundAudioEnabled by remember(isTvDevice) {
        val defaultBg = !isTvDevice
        val saved = if (playerPrefs.contains("background_audio_enabled")) {
            playerPrefs.getBoolean("background_audio_enabled", defaultBg)
        } else {
            defaultBg
        }
        mutableStateOf(saved)
    }
    val latestBackgroundAudio by rememberUpdatedState(backgroundAudioEnabled)
    val latestTitle by rememberUpdatedState(title)
    val latestSubtitle by rememberUpdatedState(subtitle.ifBlank { "MovieBox" })
    val latestArtworkUrl by rememberUpdatedState(artworkUrl)
    val persistBackgroundAudio: (Boolean) -> Unit = { enabled ->
        backgroundAudioEnabled = enabled
        playerPrefs.edit().putBoolean("background_audio_enabled", enabled).apply()
        if (!enabled) {
            BackgroundPlaybackService.stop(context)
        }
    }
    var audioBoostLevel by remember {
        val savedName = playerPrefs.getString("audio_boost_level", AudioBoostLevel.OFF.name)
        mutableStateOf(
            AudioBoostLevel.entries.firstOrNull { it.name == savedName } ?: AudioBoostLevel.OFF
        )
    }
    var dolbyAudioProfile by remember(isTvDevice) {
        val defaultProfile = if (isTvDevice) DolbyAudioProfile.OFF else DolbyAudioProfile.DOLBY_CINEMA
        val savedProf = playerPrefs.getString("dolby_audio_profile", defaultProfile.name)
        mutableStateOf(
            DolbyAudioProfile.entries.firstOrNull { it.name == savedProf } ?: defaultProfile
        )
    }
    var lastActiveDolbyProfile by remember {
        val savedLast = playerPrefs.getString("last_active_dolby_profile", DolbyAudioProfile.DOLBY_ATMOS.name)
        mutableStateOf(
            DolbyAudioProfile.entries.firstOrNull { it.name == savedLast && it != DolbyAudioProfile.OFF }
                ?: DolbyAudioProfile.DOLBY_ATMOS
        )
    }
    val persistAudioBoost: (AudioBoostLevel) -> Unit = { lvl ->
        audioBoostLevel = lvl
        playerPrefs.edit().putString("audio_boost_level", lvl.name).apply()
    }
    val persistDolbyProfile: (DolbyAudioProfile) -> Unit = { prof ->
        val next = if (prof == DolbyAudioProfile.OFF && dolbyAudioProfile == DolbyAudioProfile.OFF) {
            lastActiveDolbyProfile
        } else {
            prof
        }
        dolbyAudioProfile = next
        if (next != DolbyAudioProfile.OFF) {
            lastActiveDolbyProfile = next
            playerPrefs.edit()
                .putString("dolby_audio_profile", next.name)
                .putString("last_active_dolby_profile", next.name)
                .apply()
        } else {
            playerPrefs.edit().putString("dolby_audio_profile", DolbyAudioProfile.OFF.name).apply()
        }
    }
    var isTempBoosted by remember(stream.url) { mutableStateOf(false) }
    var resizeOption by remember { mutableStateOf(VideoResizeOption.FIT) }
    var softwareBrightnessLevel by remember { mutableFloatStateOf(1.0f) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var preservedPositionMs by remember(title) { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var ytWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var ytHasPlayedOnce by remember(stream.url) { mutableStateOf(false) }
    var ytCoverVisible by remember(stream.url) { mutableStateOf(true) }
    var liveStreamCueRaw by remember(stream.url) { mutableStateOf("") }
    var liveStreamCueBangla by remember(stream.url) { mutableStateOf("") }

    val speeds = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    val activeProfile = profiles[profileIndex.coerceIn(0, profiles.lastIndex)]
    val isWebViewMode = activeProfile.engine == TransportEngine.CHROMIUM_WEBVIEW
    val isYouTubeMode = activeProfile.engine == TransportEngine.YOUTUBE_EMBED
    val effectiveCaption = if (captionBypassed) null else caption
    val latestEffectiveCaption by rememberUpdatedState(effectiveCaption)
    val liveCueOverlayActive = streamDialogueTranslateEnabled &&
        (effectiveCaption == null || !BanglaSubtitleEngine.isVerifiedAutoBanglaTrack(effectiveCaption))

    val exoPlayer = remember(stream.url, profileIndex, retryNonce, isWebViewMode, isYouTubeMode) {
        if (isWebViewMode || isYouTubeMode) {
            null
        } else {
            val isHakunaUrl = activeProfile.url.contains(".hakunaymatata.com", ignoreCase = true) ||
                activeProfile.url.contains(".aoneroom.com", ignoreCase = true)
            val requestHeaders = LinkedHashMap<String, String>().apply {
                if (isHakunaUrl) {
                    putAll(MovieBoxDirectClient.CHROME_VIDEO_HEADERS)
                }
                if (!activeProfile.referer.isNullOrBlank()) {
                    put("Referer", activeProfile.referer)
                }
                if (activeProfile.url.startsWith(CinePulseApiClient.BASE_URL, ignoreCase = true)) {
                    val activeKey = CinePulseApiClient.currentActiveApiKey
                    if (activeKey.isNotBlank()) {
                        put("x-api-key", activeKey)
                    }
                }
                stream.headers.forEach { (k, v) ->
                    val skipOrigin = isHakunaUrl && k.equals("Origin", ignoreCase = true)
                    if (!k.equals("User-Agent", ignoreCase = true) &&
                        !k.equals("Referer", ignoreCase = true) &&
                        !skipOrigin &&
                        v.isNotBlank()
                    ) {
                        put(k, v)
                    }
                }
            }

            // Wrap HTTP factories in DefaultDataSource.Factory so local file:// and content:// .vtt subtitles
            // always load alongside https:// video streams!
            val rawDataSourceFactory: DataSource.Factory = when (activeProfile.engine) {
                TransportEngine.LOCAL_FILE -> {
                    DefaultDataSource.Factory(context)
                }
                TransportEngine.NATIVE_HTTP_URL_CONN -> {
                    val httpFactory = DefaultHttpDataSource.Factory()
                        .setUserAgent(activeProfile.userAgent)
                        .setDefaultRequestProperties(requestHeaders)
                        .setAllowCrossProtocolRedirects(true)
                        .setConnectTimeoutMs(8_000)
                        .setReadTimeoutMs(18_000)
                    DefaultDataSource.Factory(context, httpFactory)
                }
                TransportEngine.OKHTTP_EDGE_POP_H1 -> {
                    val httpFactory = OkHttpDataSource.Factory(edgePopMediaOkHttpClient)
                        .setUserAgent(activeProfile.userAgent)
                        .setDefaultRequestProperties(requestHeaders)
                    DefaultDataSource.Factory(context, httpFactory)
                }
                TransportEngine.OKHTTP_H2 -> {
                    val httpFactory = OkHttpDataSource.Factory(h2MediaOkHttpClient)
                        .setUserAgent(activeProfile.userAgent)
                        .setDefaultRequestProperties(requestHeaders)
                    DefaultDataSource.Factory(context, httpFactory)
                }
                else -> {
                    val httpFactory = OkHttpDataSource.Factory(sharedMediaOkHttpClient)
                        .setUserAgent(activeProfile.userAgent)
                        .setDefaultRequestProperties(requestHeaders)
                    DefaultDataSource.Factory(context, httpFactory)
                }
            }
            val isProgressiveRemote = activeProfile.engine != TransportEngine.LOCAL_FILE &&
                !stream.format.equals("HLS", ignoreCase = true) &&
                !stream.format.equals("DASH", ignoreCase = true) &&
                !stream.format.equals("LIVE", ignoreCase = true) &&
                !activeProfile.url.contains(".m3u8", ignoreCase = true) &&
                !activeProfile.url.contains(".mpd", ignoreCase = true)
            val dataSourceFactory: DataSource.Factory = if (isProgressiveRemote) {
                val diskCache = Media3PlaybackCache.get(context)
                if (diskCache != null) {
                    CacheDataSource.Factory()
                        .setCache(diskCache)
                        .setUpstreamDataSourceFactory(rawDataSourceFactory)
                        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                } else {
                    rawDataSourceFactory
                }
            } else {
                rawDataSourceFactory
            }

            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(CinedorLoadErrorHandlingPolicy())

            // Tuned playback buffer: 15-50s steady cushion + 1.5s fast start / 3.0s rebuffer stability
            val fastLoadControl = if (isTvDevice) {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(25_000, 50_000, 1_500, 3_000)
                    .setBackBuffer(15_000, true)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            } else if (!isProgressiveRemote) {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(15_000, 50_000, 1_500, 3_000)
                    .setBackBuffer(12_000, true)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            } else {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(20_000, 50_000, 1_500, 3_000)
                    .setBackBuffer(15_000, true)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            }

            // Hardware-first video/audio codec selector + FFmpeg extension renderer for Dolby AC-3 / E-AC-3 / DTS / TrueHD
            val hwPreferredSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                val codecs = MediaCodecSelector.DEFAULT.getDecoderInfos(
                    mimeType,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder
                )
                codecs.sortedByDescending { codec ->
                    val name = codec.name.lowercase()
                    val isSw = codec.softwareOnly ||
                        name.startsWith("omx.google.") ||
                        name.startsWith("c2.android.")
                    if (codec.hardwareAccelerated && !isSw) 2 else if (!isSw) 1 else 0
                }
            }
            val renderersFactory = DefaultRenderersFactory(context)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)
                .setMediaCodecSelector(hwPreferredSelector)

            // Constrain adaptive HLS/DASH variants to device hardware-supported resolution (MediaCodecList)
            val hwProfile = HardwareCodecCapabilities.profile
            val trackSelector = DefaultTrackSelector(context).apply {
                setParameters(
                    buildUponParameters()
                        .setMaxVideoSize(hwProfile.maxHardwareWidth, hwProfile.maxHardwareHeight)
                        .setAllowVideoMixedMimeTypeAdaptiveness(true)
                        .setAllowAudioMixedMimeTypeAdaptiveness(true)
                        .setExceedRendererCapabilitiesIfNecessary(false)
                )
            }

            val mediaAudioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_AUTO)
                .build()

            ExoPlayer.Builder(context, renderersFactory)
                .setMediaSourceFactory(mediaSourceFactory)
                .setTrackSelector(trackSelector)
                .setLoadControl(fastLoadControl)
                .setAudioAttributes(mediaAudioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
                .apply {
                    applyCaptionTrackSelection(this, effectiveCaption, streamDialogueTranslateEnabled)
                    setMediaItem(buildConfiguredMediaItem(activeProfile, stream, effectiveCaption))
                    val seekTarget = preservedPositionMs
                    if (seekTarget > 0L) {
                        seekTo(seekTarget)
                    }
                    playbackParameters = PlaybackParameters(playbackSpeed)
                    playWhenReady = true
                    prepare()
                }
        }
    }

    // Load external subtitles asynchronously on Dispatchers.IO with ZERO ExoPlayer buffer reset or stall
    var externalSubCues by remember(stream.url) { mutableStateOf<List<ParsedSubtitleCue>>(emptyList()) }
    LaunchedEffect(effectiveCaption?.url, effectiveCaption?.id) {
        val capUrl = effectiveCaption?.url.orEmpty()
        externalSubCues = if (capUrl.isBlank()) {
            emptyList()
        } else {
            loadExternalSubtitleCues(context, capUrl)
        }
    }

    // Zero-frame startup watchdog: if a CDN POP stalls at 00:00 for >3.6s, immediately jump to next mirror/transport
    LaunchedEffect(exoPlayer, profileIndex, retryNonce, isBuffering, playbackError) {
        if (exoPlayer == null || !isBuffering || playbackError != null) return@LaunchedEffect
        if (currentPositionMs > 500L || profileIndex >= profiles.lastIndex) return@LaunchedEffect
        delay(3_600L)
        if (exoPlayer.currentPosition <= 500L && exoPlayer.playbackState == Player.STATE_BUFFERING && playbackError == null) {
            Log.w(PLAYER_TAG, "Startup stall watchdog triggered on ${activeProfile.name}; switching transport (${profileIndex + 1}/${profiles.size})")
            profileIndex += 1
        }
    }

    LaunchedEffect(exoPlayer, streamDialogueTranslateEnabled, effectiveCaption?.id) {
        val player = exoPlayer ?: return@LaunchedEffect
        applyCaptionTrackSelection(player, effectiveCaption, streamDialogueTranslateEnabled)
        if (!liveCueOverlayActive) {
            liveStreamCueRaw = ""
            liveStreamCueBangla = ""
        }
    }

    // Clear temporary 2x hold boost if playback error interrupts gesture
    LaunchedEffect(playbackError) {
        if (playbackError != null && isTempBoosted) {
            isTempBoosted = false
            exoPlayer?.playbackParameters = PlaybackParameters(playbackSpeed)
        }
    }

    // Auto-Play Next Episode countdown when current episode ends
    LaunchedEffect(isEnded, hasNextEpisode, autoPlayNextEpisode) {
        if (isEnded && hasNextEpisode && autoPlayNextEpisode) {
            for (sec in 5 downTo 1) {
                nextEpisodeCountdownSec = sec
                delay(1000L)
            }
            nextEpisodeCountdownSec = 0
            latestOnNextEpisode()
        } else {
            nextEpisodeCountdownSec = 0
        }
    }

    var activeAudioSessionId by remember(exoPlayer) {
        mutableIntStateOf(exoPlayer?.audioSessionId ?: C.AUDIO_SESSION_ID_UNSET)
    }

    // Hardware Dolby Spatial Audio (DynamicsProcessing 10-band EQ + MBC + Limiter + 3D Virtualizer + BassBoost + LoudnessEnhancer)
    DisposableEffect(exoPlayer, activeAudioSessionId, audioBoostLevel, dolbyAudioProfile) {
        if (exoPlayer == null || activeAudioSessionId == 0 || activeAudioSessionId == C.AUDIO_SESSION_ID_UNSET) {
            return@DisposableEffect onDispose { }
        }
        val audioHandle = DolbyAudioEngine.attach(
            audioSessionId = activeAudioSessionId,
            profile = dolbyAudioProfile,
            boostLevel = audioBoostLevel
        )
        onDispose {
            audioHandle.release()
        }
    }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) {
            return@DisposableEffect onDispose { }
        }
        activeAudioSessionId = exoPlayer.audioSessionId
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                activeAudioSessionId = audioSessionId
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                isEnded = state == Player.STATE_ENDED
                if (state == Player.STATE_READY) {
                    playbackError = null
                    ServerHealthScorer.recordSuccess(activeProfile.url, 260L)
                    val isHakuna = activeProfile.url.contains(".hakunaymatata.com", ignoreCase = true) ||
                        activeProfile.url.contains(".aoneroom.com", ignoreCase = true)
                    if (isHakuna && activeProfile.engine != TransportEngine.CHROMIUM_WEBVIEW) {
                        lastWorkingHakunaEngine = activeProfile.engine
                    }
                    val dur = exoPlayer.duration
                    if (dur > 0L) durationMs = dur
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                PipPlaybackBridge.onPlaybackStateChanged?.invoke(playing)
                BackgroundPlaybackService.updateIfRunning(
                    context = context,
                    title = latestTitle,
                    subtitle = latestSubtitle,
                    isPlaying = playing,
                    artworkUrl = latestArtworkUrl,
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
            }

            override fun onTracksChanged(tracks: Tracks) {
                val activeCap = latestEffectiveCaption ?: return
                val expectedId = "cinedor_sub_${activeCap.id}"
                for (group in tracks.groups) {
                    if (group.type != C.TRACK_TYPE_TEXT) continue
                    for (idx in 0 until group.length) {
                        val fmt = group.getTrackFormat(idx)
                        val isTargetExternal = fmt.id?.contains(expectedId) == true ||
                            (fmt.label == activeCap.label && fmt.language == activeCap.language.ifBlank { "bn" })
                        if (isTargetExternal) {
                            if (!group.isTrackSelected(idx)) {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, idx))
                                    .build()
                            }
                            return
                        }
                    }
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                val activeCap = latestEffectiveCaption
                val shouldLiveTranslate = latestStreamDialogueTranslateEnabled &&
                    (activeCap == null || !BanglaSubtitleEngine.isVerifiedAutoBanglaTrack(activeCap))
                if (!shouldLiveTranslate) return

                val joined = cueGroup.cues
                    .mapNotNull { it.text?.toString()?.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                if (joined.isBlank()) {
                    liveStreamCueRaw = ""
                    liveStreamCueBangla = ""
                    return
                }
                if (BanglaSubtitleEngine.hasBengaliScript(joined)) {
                    liveStreamCueRaw = ""
                    liveStreamCueBangla = joined
                    return
                }
                liveStreamCueRaw = joined
                scope.launch {
                    val translated = BanglaSubtitleEngine.translateTextToBengali(joined)
                    if (liveStreamCueRaw == joined && translated.isNotBlank()) {
                        liveStreamCueBangla = translated
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val httpCode = findHttpStatusCode(error)
                val failedUrl = findFailedRequestUrl(error)
                val detailed = describePlaybackError(error)
                ServerHealthScorer.recordFailure(activeProfile.url, httpCode)
                Log.w(PLAYER_TAG, "Playback error on ${activeProfile.name} (${stream.url}): HTTP=$httpCode ${detailed.first}")

                val currentCap = latestEffectiveCaption
                val failedOnCaption = currentCap != null &&
                    !failedUrl.isNullOrBlank() &&
                    failedUrl.equals(currentCap.url, ignoreCase = true)
                if (currentCap != null && !captionBypassed && failedOnCaption) {
                    captionBypassed = true
                    return
                }

                if ((httpCode == null || httpCode in setOf(426, 428, 429, 403, 401, 502, 503)) &&
                    profileIndex < profiles.lastIndex
                ) {
                    profileIndex += 1
                    return
                }

                if (latestOnStreamExhausted(stream, httpCode)) {
                    return
                }

                isBuffering = false
                isPlaying = false
                playbackError = detailed
            }
        }
        exoPlayer.addListener(listener)
        PipPlaybackBridge.onTogglePlayPause = {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekTo(0L)
                }
                exoPlayer.play()
            }
        }
        PipPlaybackBridge.onSeekBy = { deltaMs ->
            val dur = exoPlayer.duration
            val rawTarget = (exoPlayer.currentPosition + deltaMs).coerceAtLeast(0L)
            val clamped = if (dur > 0L) rawTarget.coerceAtMost(dur) else rawTarget
            exoPlayer.seekTo(clamped)
        }
        PipPlaybackBridge.onSeekTo = { targetMs ->
            val dur = exoPlayer.duration
            val clamped = if (dur > 0L) targetMs.coerceIn(0L, dur) else targetMs.coerceAtLeast(0L)
            exoPlayer.seekTo(clamped)
        }
        PipPlaybackBridge.onStopBackgroundPlayback = {
            exoPlayer.pause()
        }
        PipPlaybackBridge.onPlaybackStateChanged?.invoke(exoPlayer.isPlaying || exoPlayer.playWhenReady)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            var ctxRef: Context = context
            while (ctxRef is android.content.ContextWrapper && ctxRef !is android.app.Activity) {
                ctxRef = ctxRef.baseContext
            }
            val hostActivity = ctxRef as? android.app.Activity
            val inAndroidPip = latestIsInPipMode ||
                (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                    hostActivity?.isInPictureInPictureMode == true)
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    // Save playback position on pause, NEVER pause here so PiP plays continuously
                    val pos = exoPlayer.currentPosition
                    val dur = exoPlayer.duration
                    if (dur > 0L && pos > 0L) {
                        latestOnProgressUpdate(pos, dur, true)
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    val pos = exoPlayer.currentPosition
                    val dur = exoPlayer.duration
                    if (dur > 0L && pos > 0L) {
                        latestOnProgressUpdate(pos, dur, true)
                    }
                    // Keep playing with Foreground Media Service when Screen-Off Audio is ON
                    if (!inAndroidPip && !latestBackgroundAudio) {
                        exoPlayer.pause()
                        BackgroundPlaybackService.stop(context)
                    } else if (!inAndroidPip && latestBackgroundAudio && (exoPlayer.isPlaying || exoPlayer.playWhenReady)) {
                        BackgroundPlaybackService.startOrUpdate(
                            context = context,
                            title = latestTitle,
                            subtitle = latestSubtitle,
                            isPlaying = exoPlayer.isPlaying,
                            artworkUrl = latestArtworkUrl,
                            positionMs = pos.coerceAtLeast(0L),
                            durationMs = dur.coerceAtLeast(0L)
                        )
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            PipPlaybackBridge.onTogglePlayPause = null
            PipPlaybackBridge.onSeekBy = null
            PipPlaybackBridge.onSeekTo = null
            PipPlaybackBridge.onStopBackgroundPlayback = null
            PipPlaybackBridge.onPlaybackStateChanged?.invoke(false)
            BackgroundPlaybackService.stop(context)
            val pos = exoPlayer.currentPosition
            val dur = exoPlayer.duration
            if (pos > 0L) {
                preservedPositionMs = pos
            }
            if (dur > 0L && pos > 0L) {
                latestOnProgressUpdate(pos, dur, true)
            }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    var playerControlsShown by remember { mutableStateOf(true) }
    val latestPlayerControlsShown by rememberUpdatedState(playerControlsShown)
    val latestHasExternalSubs by rememberUpdatedState(externalSubCues.isNotEmpty())
    val latestLiveCueActive by rememberUpdatedState(liveCueOverlayActive)

    LaunchedEffect(exoPlayer, stream.url, isMovieLinkBdSource, initialPositionMs) {
        if (exoPlayer == null) return@LaunchedEffect
        var lastSavedAtMs = System.currentTimeMillis()
        var mlbdIntroAudioMuted = false
        var mlbdIntroCleared = initialPositionMs >= 6_500L
        if (isMovieLinkBdSource && !mlbdIntroCleared) {
            exoPlayer.volume = 0f
            mlbdIntroAudioMuted = true
        } else {
            exoPlayer.volume = 1f
        }
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val buf = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            val needsFineTicks = latestPlayerControlsShown || latestHasExternalSubs || latestLiveCueActive
            if (needsFineTicks) {
                currentPositionMs = pos
                bufferedPositionMs = buf
            } else if (kotlin.math.abs(pos - currentPositionMs) >= 1_000L) {
                currentPositionMs = pos
                bufferedPositionMs = buf
            }
            if (dur > 0L && dur != durationMs) durationMs = dur
            if (pos > 0L) preservedPositionMs = pos

            if (isMovieLinkBdSource) {
                if (!mlbdIntroCleared && pos >= 7_000L) {
                    mlbdIntroCleared = true
                    if (mlbdIntroAudioMuted) {
                        mlbdIntroAudioMuted = false
                        exoPlayer.volume = 1f
                    }
                } else if (!mlbdIntroCleared && pos in 0L..6_999L && !mlbdIntroAudioMuted) {
                    mlbdIntroAudioMuted = true
                    exoPlayer.volume = 0f
                }
            }

            val now = System.currentTimeMillis()
            if (exoPlayer.isPlaying && dur > 0L && now - lastSavedAtMs >= 8_000L) {
                lastSavedAtMs = now
                latestOnProgressUpdate(pos, dur, false)
            }
            val pollDelayMs = if (needsFineTicks) 250L else 900L
            delay(pollDelayMs)
        }
    }

    // Independent Sleep Timer (survives caption/quality switches)
    val latestExoPlayer by rememberUpdatedState(exoPlayer)
    val latestWebView by rememberUpdatedState(webViewRef)
    val latestYtWebView by rememberUpdatedState(ytWebViewRef)

    // Wire PiP RemoteAction & Foreground Background Audio controls for YouTube mode as well
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    DisposableEffect(isYouTubeMode, ytWebViewRef) {
        if (!isYouTubeMode || ytWebViewRef == null) {
            return@DisposableEffect onDispose { }
        }
        val ytWv = ytWebViewRef
        PipPlaybackBridge.onTogglePlayPause = {
            ytWv?.evaluateJavascript("if(window.ytTogglePlay){window.ytTogglePlay();}", null)
        }
        PipPlaybackBridge.onSeekBy = { deltaMs ->
            val sec = deltaMs / 1000.0
            ytWv?.evaluateJavascript("if(window.ytSeekBy){window.ytSeekBy($sec);}", null)
        }
        PipPlaybackBridge.onSeekTo = { targetMs ->
            val sec = targetMs / 1000.0
            ytWv?.evaluateJavascript("if(window.ytSeekTo){window.ytSeekTo($sec);}", null)
        }
        PipPlaybackBridge.onStopBackgroundPlayback = {
            ytWv?.evaluateJavascript("if(window.ytPause){window.ytPause();}", null)
        }
        PipPlaybackBridge.onPlaybackStateChanged?.invoke(isPlaying)
        val ytLifecycleObserver = LifecycleEventObserver { _, event ->
            var ctxRef: Context = context
            while (ctxRef is android.content.ContextWrapper && ctxRef !is android.app.Activity) {
                ctxRef = ctxRef.baseContext
            }
            val hostActivity = ctxRef as? android.app.Activity
            val inAndroidPip = latestIsInPipMode ||
                (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                    hostActivity?.isInPictureInPictureMode == true)
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!inAndroidPip && latestBackgroundAudio && latestIsPlaying) {
                        BackgroundPlaybackService.startOrUpdate(
                            context = context,
                            title = latestTitle,
                            subtitle = latestSubtitle,
                            isPlaying = true,
                            artworkUrl = latestArtworkUrl,
                            positionMs = currentPositionMs,
                            durationMs = durationMs
                        )
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(ytLifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(ytLifecycleObserver)
            PipPlaybackBridge.onTogglePlayPause = null
            PipPlaybackBridge.onSeekBy = null
            PipPlaybackBridge.onSeekTo = null
            PipPlaybackBridge.onStopBackgroundPlayback = null
            PipPlaybackBridge.onPlaybackStateChanged?.invoke(false)
            BackgroundPlaybackService.stop(context)
        }
    }

    // Keep System Media Card (Notification Shade & Lock Screen) live with poster, play/pause & seekbar
    LaunchedEffect(
        backgroundAudioEnabled,
        isInPipMode,
        playbackError,
        isPlaying,
        title,
        subtitle,
        artworkUrl,
        durationMs,
        hasNextEpisode
    ) {
        PipPlaybackBridge.onNextEpisode = if (hasNextEpisode) ({ latestOnNextEpisode() }) else null
        if (!backgroundAudioEnabled || isInPipMode || playbackError != null) {
            if (!backgroundAudioEnabled || isInPipMode) {
                BackgroundPlaybackService.stop(context)
            }
            return@LaunchedEffect
        }
        if (isPlaying || BackgroundPlaybackService.isServiceRunning) {
            BackgroundPlaybackService.startOrUpdate(
                context = context,
                title = latestTitle,
                subtitle = latestSubtitle,
                isPlaying = isPlaying,
                artworkUrl = latestArtworkUrl,
                positionMs = currentPositionMs,
                durationMs = durationMs
            )
        }
        if (isPlaying) {
            while (true) {
                delay(2500L)
                BackgroundPlaybackService.updateIfRunning(
                    context = context,
                    title = latestTitle,
                    subtitle = latestSubtitle,
                    isPlaying = true,
                    artworkUrl = latestArtworkUrl,
                    positionMs = currentPositionMs,
                    durationMs = durationMs
                )
            }
        }
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes <= 0) {
            sleepRemainingSec = 0
            return@LaunchedEffect
        }
        sleepRemainingSec = sleepTimerMinutes * 60
        while (sleepRemainingSec > 0) {
            delay(1000L)
            if (isPlaying) {
                sleepRemainingSec = (sleepRemainingSec - 1).coerceAtLeast(0)
            }
        }
        latestExoPlayer?.pause()
        latestWebView?.evaluateJavascript("var v=document.getElementById('v');if(v){v.pause();}", null)
        latestYtWebView?.evaluateJavascript("if(window.ytPause){window.ytPause();}", null)
        sleepTimerMinutes = 0
    }

    // Clean Cinema Pause & Startup Shield for YouTube (hides YouTube's forced pause/load chrome)
    LaunchedEffect(isYouTubeMode, isPlaying, isBuffering, isEnded, ytHasPlayedOnce) {
        if (!isYouTubeMode) {
            ytCoverVisible = false
            return@LaunchedEffect
        }
        if (!isPlaying || isEnded || !ytHasPlayedOnce) {
            ytCoverVisible = true
        } else if (!isBuffering) {
            // Fast settle delay so video appears almost immediately while masking YouTube's fade-out
            delay(if (currentPositionMs < 3_500L) 350L else 220L)
            ytCoverVisible = false
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
    ) {
        if (isYouTubeMode) {
            YouTubeEmbedPlayerView(
                embedUrl = activeProfile.url,
                initialPositionMs = preservedPositionMs,
                playbackSpeed = playbackSpeed,
                backgroundAudioEnabled = backgroundAudioEnabled,
                keepScreenAwake = (isPlaying || isBuffering) && !isEnded && playbackError == null,
                onWebViewReady = { ytWebViewRef = it },
                onReady = { durMs ->
                    isBuffering = false
                    playbackError = null
                    if (durMs > 0L) durationMs = durMs
                },
                onStateChanged = { playing, buffering, ended ->
                    isPlaying = playing
                    isBuffering = buffering
                    isEnded = ended
                    if (playing) ytHasPlayedOnce = true
                    PipPlaybackBridge.onPlaybackStateChanged?.invoke(playing)
                },
                onProgress = { posMs, durMs, bufMs ->
                    currentPositionMs = posMs
                    if (durMs > 0L) durationMs = durMs
                    if (bufMs > 0L) bufferedPositionMs = bufMs
                    if (posMs > 0L) preservedPositionMs = posMs
                    if (posMs > 500L) ytHasPlayedOnce = true
                    if (durMs > 0L && posMs > 0L) latestOnProgressUpdate(posMs, durMs, false)
                },
                modifier = Modifier.fillMaxSize()
            )

            // Cinema OLED Shield masks YouTube's forced pause/load title, logo, share & related cards
            AnimatedVisibility(
                visible = ytCoverVisible && !isInPipMode,
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(240)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xF809090B),
                                    Color(0xEE09090B),
                                    Color(0xFA09090B)
                                )
                            )
                        )
                )
            }
        } else if (isWebViewMode) {
            ChromiumFallbackVideoView(
                streamUrl = activeProfile.url,
                referer = activeProfile.referer ?: MovieBoxDirectClient.DEFAULT_REFERER,
                initialPositionMs = preservedPositionMs,
                playbackSpeed = playbackSpeed,
                onWebViewReady = { webViewRef = it },
                onPlaying = {
                    isPlaying = true
                    isBuffering = false
                    isEnded = false
                    playbackError = null
                    PipPlaybackBridge.onPlaybackStateChanged?.invoke(true)
                },
                onPaused = {
                    isPlaying = false
                    isBuffering = false
                    PipPlaybackBridge.onPlaybackStateChanged?.invoke(false)
                },
                onEnded = {
                    isPlaying = false
                    isBuffering = false
                    isEnded = true
                    PipPlaybackBridge.onPlaybackStateChanged?.invoke(false)
                },
                onBuffering = { buffering ->
                    isBuffering = buffering
                },
                onProgress = { posMs, durMs, bufMs ->
                    currentPositionMs = posMs
                    if (durMs > 0L) durationMs = durMs
                    if (bufMs > 0L) bufferedPositionMs = bufMs
                    if (posMs > 0L) preservedPositionMs = posMs
                    if (durMs > 0L && posMs > 0L) latestOnProgressUpdate(posMs, durMs, false)
                },
                onError = { errDetail ->
                    Log.w(PLAYER_TAG, "Chromium fallback player failed on ${stream.url}: $errDetail | lastDiag=$lastCdnErrorDiagnostic")
                    val isCdn426 = lastCdnErrorDiagnostic.contains("HTTP 426", ignoreCase = true)
                    val code = if (isCdn426) 426 else null
                    if (!latestOnStreamExhausted(stream, code)) {
                        isBuffering = false
                        val diagLine = lastCdnErrorDiagnostic.ifBlank { "Player error: $errDetail" }
                        playbackError = if (isCdn426) {
                            Triple(
                                "CDN Mirror Rejected Link (HTTP 426)",
                                "This video mirror rejected the current link. Tap Refresh Stream or switch quality/server below.\n$diagLine",
                                426
                            )
                        } else {
                            Triple(
                                "Stream Unavailable or Unsupported",
                                "This link could not be played right now. Tap Refresh Stream or pick another channel/quality.\n$diagLine",
                                403
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (exoPlayer != null) {
            val targetResizeMode = when (resizeOption) {
                VideoResizeOption.ZOOM_OUT_85,
                VideoResizeOption.TV_SAFE_94,
                VideoResizeOption.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                VideoResizeOption.ZOOM,
                VideoResizeOption.ZOOM_115,
                VideoResizeOption.ZOOM_130,
                VideoResizeOption.ZOOM_150 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                VideoResizeOption.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            }
            val zoomScale = resizeOption.scaleFactor
            val banglaCaptionStyle = remember(subtitleColorKey, subtitlePillBg) {
                val fgColor = when (subtitleColorKey) {
                    "GOLD" -> 0xFFFFD54F.toInt()
                    "CYAN" -> 0xFF4DD0E1.toInt()
                    else -> android.graphics.Color.WHITE
                }
                val bgColor = if (subtitlePillBg) 0xE0090C12.toInt() else android.graphics.Color.TRANSPARENT
                CaptionStyleCompat(
                    fgColor,
                    bgColor,
                    android.graphics.Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                    android.graphics.Color.BLACK,
                    Typeface.DEFAULT_BOLD
                )
            }
            val baseSubBottomPad = when {
                playerControlsShown && !isInPipMode && isTvDevice && isFullscreen -> 0.28f
                playerControlsShown && !isInPipMode && isFullscreen -> 0.24f
                playerControlsShown && !isInPipMode -> 0.30f
                isTvDevice && isFullscreen -> 0.12f
                else -> 0.08f
            }
            // Keep captions safely inside visible screen bounds when SurfaceView is zoomed > 100%
            val subBottomPad = if (isTvDevice && isFullscreen && zoomScale > 1.01f) {
                (baseSubBottomPad + (zoomScale - 1f) * 0.38f).coerceAtMost(0.45f)
            } else {
                baseSubBottomPad
            }
            val subConfigKey = remember(banglaCaptionStyle, subBottomPad, activeSubtitleScale, liveCueOverlayActive) {
                listOf(banglaCaptionStyle, subBottomPad, activeSubtitleScale, liveCueOverlayActive)
            }
            var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
            LaunchedEffect(playerViewRef, isFullscreen, targetResizeMode, zoomScale, isTvDevice) {
                if (!isTvDevice) return@LaunchedEffect
                val pv = playerViewRef ?: return@LaunchedEffect
                fun forceSyncSurfaceBounds() {
                    pv.resizeMode = targetResizeMode
                    pv.requestLayout()
                    pv.videoSurfaceView?.requestLayout()
                    pv.invalidate()
                }
                pv.post { forceSyncSurfaceBounds() }
                delay(120L)
                pv.post { forceSyncSurfaceBounds() }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                // On Android TV fullscreen (SurfaceView): use clean fillMaxSize() at 1.0x so SurfaceView
                // snaps cleanly to the exact fullscreen viewport without bottom clipping; only apply
                // requiredSize when user explicitly picks TV Safe (94%) or Zoom Out/In (!= 1.0x).
                val isScaledOnTv = kotlin.math.abs(zoomScale - 1.0f) >= 0.005f
                val videoZoomModifier = when {
                    isTvDevice && isFullscreen && isScaledOnTv -> Modifier.requiredSize(
                        width = maxWidth * zoomScale,
                        height = maxHeight * zoomScale
                    )
                    isTvDevice && !isFullscreen && isScaledOnTv -> Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = zoomScale,
                            scaleY = zoomScale
                        )
                    else -> Modifier.fillMaxSize()
                }
                AndroidView(
                    factory = { ctx ->
                        val layoutRes = if (isTvDevice) R.layout.cinedor_player_view_tv else R.layout.cinedor_player_view
                        (LayoutInflater.from(ctx).inflate(layoutRes, null, false) as PlayerView).apply {
                            player = exoPlayer
                            keepScreenOn = true
                            useController = false
                            isClickable = false
                            isFocusable = false
                            isFocusableInTouchMode = false
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            resizeMode = targetResizeMode
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            subtitleView?.apply {
                                setApplyEmbeddedStyles(false)
                                setApplyEmbeddedFontSizes(false)
                                setStyle(banglaCaptionStyle)
                                setBottomPaddingFraction(subBottomPad)
                                setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * activeSubtitleScale)
                                visibility = if (liveCueOverlayActive) View.GONE else View.VISIBLE
                            }
                            tag = subConfigKey
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            playerViewRef = this
                        }
                    },
                    update = { view ->
                        if (playerViewRef !== view) {
                            playerViewRef = view
                        }
                        if (view.player != exoPlayer) {
                            view.player = exoPlayer
                        }
                        val wantScreenOn = isPlaying && playbackError == null
                        if (view.keepScreenOn != wantScreenOn) {
                            view.keepScreenOn = wantScreenOn
                        }
                        if (view.resizeMode != targetResizeMode) {
                            view.resizeMode = targetResizeMode
                            view.requestLayout()
                            view.videoSurfaceView?.requestLayout()
                        }
                        if (view.tag != subConfigKey) {
                            view.tag = subConfigKey
                            view.subtitleView?.apply {
                                setApplyEmbeddedStyles(false)
                                setApplyEmbeddedFontSizes(false)
                                setStyle(banglaCaptionStyle)
                                setBottomPaddingFraction(subBottomPad)
                                setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * activeSubtitleScale)
                                visibility = if (liveCueOverlayActive) View.GONE else View.VISIBLE
                            }
                        }
                    },
                    onRelease = { view ->
                        if (playerViewRef === view) {
                            playerViewRef = null
                        }
                        view.player = null
                    },
                    modifier = videoZoomModifier
                )
            }
        }

        // Software Brightness Dimmer Overlay over video frame (guarantees visible Brightness control on Android TV / HDMI!)
        val softwareDimAlpha = if (isTvDevice) {
            ((1f - softwareBrightnessLevel) * 0.78f).coerceIn(0f, 0.78f)
        } else {
            0f
        }
        if (softwareDimAlpha > 0.01f && !isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = softwareDimAlpha))
            )
        }

        var slowNetworkHint by remember(stream.url, profileIndex, retryNonce) { mutableStateOf(false) }
        LaunchedEffect(isBuffering, playbackError, stream.url, profileIndex) {
            if (!isBuffering || playbackError != null || isYouTubeMode) {
                slowNetworkHint = false
                return@LaunchedEffect
            }
            delay(5_000L)
            if (isBuffering && playbackError == null) {
                slowNetworkHint = true
            }
        }

        if (isBuffering && playbackError == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = PureWhite,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(34.dp)
                )
                val lighterFallback = remember(streams, stream.url) {
                    val curRes = Regex("""\d+""").find(stream.quality)?.value?.toIntOrNull() ?: 9999
                    streams
                        .filter { it.url != stream.url && !it.format.equals("YOUTUBE", true) }
                        .mapNotNull { opt ->
                            val r = Regex("""\d+""").find(opt.quality.ifBlank { opt.label })?.value?.toIntOrNull()
                            if (r != null && r < curRes) r to opt else null
                        }
                        .maxByOrNull { it.first }
                        ?.second
                }
                if (slowNetworkHint && lighterFallback != null && !isInPipMode) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD909090B),
                        modifier = Modifier
                            .border(0.75.dp, GlassHairline, CircleShape)
                            .tvFocusHighlight(CircleShape)
                            .clickable {
                                exoPlayer?.let { p ->
                                    if (p.currentPosition > 0L) preservedPositionMs = p.currentPosition
                                }
                                onSelectStream(lighterFallback)
                            }
                    ) {
                        Text(
                            text = "Slow net? Switch to ${lighterFallback.quality.ifBlank { "480p" }} Fast",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        val err = playbackError
        if (err != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianBackground.copy(alpha = 0.95f),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = err.first,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = err.second,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val needsFreshLink = err.third in setOf(429, 428, 426, 403, 401)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhite,
                            onClick = {
                                if (needsFreshLink) {
                                    latestOnRefreshStream()
                                } else {
                                    profileIndex = 0
                                    captionBypassed = false
                                    retryNonce += 1
                                }
                            },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = if (needsFreshLink) "Refresh stream" else "Retry playback",
                                    tint = OnPureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (needsFreshLink) "Refresh Stream" else "Retry",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnPureWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Cinema Controls Overlay (hidden automatically in Picture-in-Picture mode)
        if (!isWebViewMode && !isYouTubeMode && playbackError == null && exoPlayer != null && !isInPipMode) {
            CinedorPlayerControlsOverlay(
                title = title,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                currentPositionMs = currentPositionMs,
                bufferedPositionMs = bufferedPositionMs,
                durationMs = durationMs,
                isFullscreen = isFullscreen,
                playbackSpeed = playbackSpeed,
                resizeOption = resizeOption,
                sleepTimerMinutes = sleepTimerMinutes,
                sleepRemainingSec = sleepRemainingSec,
                hasNextEpisode = hasNextEpisode,
                streams = streams,
                selectedStream = stream,
                captions = captions,
                selectedCaption = effectiveCaption,
                onBack = onBack,
                onTogglePlayPause = {
                    if (exoPlayer.playbackState == Player.STATE_ENDED) {
                        isEnded = false
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    } else if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                    } else {
                        exoPlayer.play()
                    }
                },
                onSeekTo = { targetMs ->
                    val liveDur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
                    val clamped = if (liveDur > 0L) targetMs.coerceIn(0L, liveDur) else targetMs.coerceAtLeast(0L)
                    exoPlayer.seekTo(clamped)
                    currentPositionMs = clamped
                    preservedPositionMs = clamped
                },
                onSeekBy = { deltaMs ->
                    val liveDur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
                    val target = (exoPlayer.currentPosition + deltaMs).coerceAtLeast(0L)
                    val clamped = if (liveDur > 0L) target.coerceAtMost(liveDur) else target
                    exoPlayer.seekTo(clamped)
                    currentPositionMs = clamped
                    preservedPositionMs = clamped
                },
                onSelectSpeed = { newSpeed ->
                    playbackSpeed = newSpeed
                    if (!isTempBoosted) {
                        exoPlayer.playbackParameters = PlaybackParameters(newSpeed)
                    }
                },
                onTempSpeedBoost = { active ->
                    isTempBoosted = active
                    val targetSpeed = if (active) 2.0f else playbackSpeed
                    exoPlayer.playbackParameters = PlaybackParameters(targetSpeed)
                },
                onSelectResize = { mode ->
                    resizeOption = mode
                },
                onSelectSleepTimer = { mins ->
                    sleepTimerMinutes = mins
                    sleepRemainingSec = mins * 60
                },
                onNextEpisode = onNextEpisode,
                onToggleFullscreen = onToggleFullscreen,
                onSelectStream = onSelectStream,
                onSelectCaption = { track ->
                    captionBypassed = false
                    onSelectCaption(track)
                },
                onOpenAddSubtitle = onOpenAddSubtitle,
                onTranslateCaptionToBangla = onTranslateCaptionToBangla,
                isTranslatingBangla = isTranslatingBangla,
                streamDialogueTranslateEnabled = streamDialogueTranslateEnabled,
                onToggleStreamDialogueTranslate = onToggleStreamDialogueTranslate,
                onTranslateMovieToBangla = onTranslateMovieToBangla,
                onEnterPip = onEnterPip,
                onControlsVisibilityChanged = { playerControlsShown = it },
                subtitleScale = activeSubtitleScale,
                subtitleColorKey = subtitleColorKey,
                subtitlePillBg = subtitlePillBg,
                onSelectSubtitleScale = { activeSubtitleScale = it },
                onSelectSubtitleColor = { subtitleColorKey = it },
                onToggleSubtitleBg = { subtitlePillBg = it },
                backgroundAudioEnabled = backgroundAudioEnabled,
                onToggleBackgroundAudio = persistBackgroundAudio,
                audioBoostLevel = audioBoostLevel,
                onSelectAudioBoost = persistAudioBoost,
                dolbyAudioProfile = dolbyAudioProfile,
                onSelectDolbyProfile = persistDolbyProfile,
                allowSkipIntro = allowSkipIntro,
                initialResumeMs = initialPositionMs,
                onBrightnessLevelChanged = { softwareBrightnessLevel = it },
                modifier = Modifier.fillMaxSize()
            )
        } else if ((isYouTubeMode || (isWebViewMode && playbackError == null)) && !isInPipMode) {
            // Unified modern Apple TV+/Netflix controller for BOTH YouTube & Chromium WebView fallback
            CinedorPlayerControlsOverlay(
                title = title,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                currentPositionMs = currentPositionMs,
                bufferedPositionMs = bufferedPositionMs,
                durationMs = durationMs,
                isFullscreen = isFullscreen,
                playbackSpeed = playbackSpeed,
                resizeOption = resizeOption,
                sleepTimerMinutes = sleepTimerMinutes,
                sleepRemainingSec = sleepRemainingSec,
                hasNextEpisode = if (isWebViewMode) hasNextEpisode else false,
                allowSkipIntro = allowSkipIntro,
                streams = streams,
                selectedStream = stream,
                captions = if (isWebViewMode) captions else emptyList(),
                selectedCaption = if (isWebViewMode) effectiveCaption else null,
                onBack = onBack,
                onTogglePlayPause = {
                    if (isYouTubeMode) {
                        ytWebViewRef?.evaluateJavascript("if(window.ytTogglePlay){window.ytTogglePlay();}", null)
                    } else {
                        webViewRef?.evaluateJavascript("if(window.cwTogglePlay){window.cwTogglePlay();}", null)
                    }
                    isPlaying = !isPlaying
                },
                onSeekTo = { targetMs ->
                    val clamped = if (durationMs > 0L) targetMs.coerceIn(0L, durationMs) else targetMs.coerceAtLeast(0L)
                    currentPositionMs = clamped
                    preservedPositionMs = clamped
                    val sec = clamped / 1000.0
                    if (isYouTubeMode) {
                        ytWebViewRef?.evaluateJavascript("if(window.ytSeekTo){window.ytSeekTo($sec);}", null)
                    } else {
                        webViewRef?.evaluateJavascript("if(window.cwSeekTo){window.cwSeekTo($sec);}", null)
                    }
                },
                onSeekBy = { deltaMs ->
                    val raw = (currentPositionMs + deltaMs).coerceAtLeast(0L)
                    val clamped = if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
                    currentPositionMs = clamped
                    preservedPositionMs = clamped
                    val sec = clamped / 1000.0
                    if (isYouTubeMode) {
                        ytWebViewRef?.evaluateJavascript("if(window.ytSeekTo){window.ytSeekTo($sec);}", null)
                    } else {
                        webViewRef?.evaluateJavascript("if(window.cwSeekTo){window.cwSeekTo($sec);}", null)
                    }
                },
                onSelectSpeed = { newSpeed ->
                    playbackSpeed = newSpeed
                    if (!isTempBoosted) {
                        if (isYouTubeMode) {
                            ytWebViewRef?.evaluateJavascript("if(window.ytSetRate){window.ytSetRate($newSpeed);}", null)
                        } else {
                            webViewRef?.evaluateJavascript("if(window.cwSetRate){window.cwSetRate($newSpeed);}", null)
                        }
                    }
                },
                onTempSpeedBoost = { active ->
                    isTempBoosted = active
                    val targetSpeed = if (active) 2.0f else playbackSpeed
                    if (isYouTubeMode) {
                        ytWebViewRef?.evaluateJavascript("if(window.ytSetRate){window.ytSetRate($targetSpeed);}", null)
                    } else {
                        webViewRef?.evaluateJavascript("if(window.cwSetRate){window.cwSetRate($targetSpeed);}", null)
                    }
                },
                onSelectResize = { mode ->
                    resizeOption = mode
                    if (isYouTubeMode) {
                        val scale = when (mode) {
                            VideoResizeOption.ZOOM_OUT_85 -> 0.85f
                            VideoResizeOption.TV_SAFE_94 -> 0.94f
                            VideoResizeOption.FIT -> 1.0f
                            VideoResizeOption.ZOOM -> 1.18f
                            VideoResizeOption.ZOOM_115 -> 1.15f
                            VideoResizeOption.ZOOM_130 -> 1.30f
                            VideoResizeOption.ZOOM_150 -> 1.50f
                            VideoResizeOption.FILL -> 1.34f
                        }
                        ytWebViewRef?.evaluateJavascript("if(window.ytSetScale){window.ytSetScale($scale);}", null)
                    } else {
                        val fitMode = when (mode) {
                            VideoResizeOption.ZOOM_OUT_85,
                            VideoResizeOption.TV_SAFE_94,
                            VideoResizeOption.FIT -> "contain"
                            VideoResizeOption.FILL -> "fill"
                            VideoResizeOption.ZOOM,
                            VideoResizeOption.ZOOM_115,
                            VideoResizeOption.ZOOM_130,
                            VideoResizeOption.ZOOM_150 -> "cover"
                        }
                        webViewRef?.evaluateJavascript("if(window.cwSetFit){window.cwSetFit('$fitMode');}", null)
                    }
                },
                onSelectSleepTimer = { mins ->
                    sleepTimerMinutes = mins
                    sleepRemainingSec = mins * 60
                },
                onNextEpisode = if (isWebViewMode) onNextEpisode else ({}),
                onToggleFullscreen = onToggleFullscreen,
                onSelectStream = onSelectStream,
                onSelectCaption = { track ->
                    if (isWebViewMode) {
                        captionBypassed = false
                        onSelectCaption(track)
                    }
                },
                onOpenAddSubtitle = onOpenAddSubtitle,
                onTranslateCaptionToBangla = onTranslateCaptionToBangla,
                isTranslatingBangla = isTranslatingBangla,
                streamDialogueTranslateEnabled = streamDialogueTranslateEnabled,
                onToggleStreamDialogueTranslate = onToggleStreamDialogueTranslate,
                onTranslateMovieToBangla = onTranslateMovieToBangla,
                subtitleScale = activeSubtitleScale,
                subtitleColorKey = subtitleColorKey,
                subtitlePillBg = subtitlePillBg,
                onSelectSubtitleScale = { activeSubtitleScale = it },
                onSelectSubtitleColor = { subtitleColorKey = it },
                onToggleSubtitleBg = { subtitlePillBg = it },
                onEnterPip = onEnterPip,
                onControlsVisibilityChanged = { playerControlsShown = it },
                backgroundAudioEnabled = backgroundAudioEnabled,
                onToggleBackgroundAudio = persistBackgroundAudio,
                initialResumeMs = initialPositionMs,
                onBrightnessLevelChanged = { softwareBrightnessLevel = it },
                modifier = Modifier.fillMaxSize()
            )
        } else if (playbackError != null) {
            // Ensure user can always exit cleanly when an error overlay is shown
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(44.dp)
                    .tvFocusHighlight(CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = if (isFullscreen) "Exit fullscreen" else "Back",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (nextEpisodeCountdownSec > 0 && !isInPipMode && playbackError == null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (isFullscreen) 64.dp else 54.dp)
                    .clip(CircleShape)
                    .background(GlassPillSurface)
                    .border(0.75.dp, GlassHairline, CircleShape)
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Next episode in ${nextEpisodeCountdownSec}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PureWhite)
                        .tvFocusHighlight(CircleShape, CinemaRed)
                        .clickable {
                            isEnded = false
                            nextEpisodeCountdownSec = 0
                            latestOnNextEpisode()
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Play Now",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnPureWhite
                    )
                }
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .tvFocusHighlight(CircleShape)
                        .clickable {
                            isEnded = false
                            nextEpisodeCountdownSec = 0
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

            val activeExternalSubText = remember(externalSubCues, currentPositionMs) {
                findActiveCueText(externalSubCues, currentPositionMs)
            }
            if (!isInPipMode && playbackError == null && activeExternalSubText.isNotBlank()) {
                val subTextColor = when (subtitleColorKey) {
                    "GOLD" -> Color(0xFFFFD54F)
                    "CYAN" -> Color(0xFF4DD0E1)
                    else -> PureWhite
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            bottom = when {
                                playerControlsShown && isFullscreen && isTvDevice -> 114.dp
                                playerControlsShown && isFullscreen -> 92.dp
                                playerControlsShown -> 78.dp
                                isFullscreen && isTvDevice -> 44.dp
                                isFullscreen -> 28.dp
                                else -> 16.dp
                            }
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (subtitlePillBg) Color(0xD9090C12) else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = activeExternalSubText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (14.5f * activeSubtitleScale).sp,
                            lineHeight = (19.5f * activeSubtitleScale).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = subTextColor,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (!isInPipMode && playbackError == null && liveCueOverlayActive) {
                MovieDialogueBanglaOverlay(
                    banglaText = liveStreamCueBangla,
                    sourceText = liveStreamCueRaw,
                    isFullscreen = isFullscreen,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = when {
                                playerControlsShown && isFullscreen && isTvDevice -> 114.dp
                                playerControlsShown && isFullscreen -> 92.dp
                                playerControlsShown -> 78.dp
                                isFullscreen && isTvDevice -> 48.dp
                                isFullscreen -> 32.dp
                                else -> 16.dp
                            }
                        )
                )
            }
        }
    }

/**
 * Genuine Chromium Blink HTML5 <video> fallback player.
 * Used automatically when CDN WAFs (such as EdgeNext HTTP 426) reject non-browser TLS/JA3 stacks:
 * loading with baseUrl="https://moviebox01.com/" lets Android System WebView (real Chrome) send
 * authentic Chrome BoringSSL TLS/JA3, HTTP/2 frames, Referer, Sec-Fetch-Dest: video, and Range headers.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ChromiumFallbackVideoView(
    streamUrl: String,
    referer: String,
    initialPositionMs: Long,
    playbackSpeed: Float,
    onWebViewReady: (WebView?) -> Unit,
    onPlaying: () -> Unit,
    onPaused: () -> Unit,
    onEnded: () -> Unit,
    onBuffering: (Boolean) -> Unit,
    onProgress: (Long, Long, Long) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnPlaying by rememberUpdatedState(onPlaying)
    val latestOnPaused by rememberUpdatedState(onPaused)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnBuffering by rememberUpdatedState(onBuffering)
    val latestOnProgress by rememberUpdatedState(onProgress)
    val latestOnError by rememberUpdatedState(onError)

    val holderRef = remember { arrayOfNulls<WebView>(1) }

    val safeBaseUrl = remember(referer) {
        val trimmed = referer.trim()
        if (trimmed.startsWith("https://")) trimmed else MovieBoxDirectClient.DEFAULT_REFERER
    }

    val htmlContent = remember(streamUrl, initialPositionMs, playbackSpeed) {
        val quotedUrl = JSONObject.quote(streamUrl)
        val startSeconds = (initialPositionMs / 1000.0).coerceAtLeast(0.0)
        """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
          <meta name="referrer" content="unsafe-url"/>
          <style>
            html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;display:flex;align-items:center;justify-content:center;}
            video{width:100%;height:100%;object-fit:contain;background:#000;pointer-events:none;}
          </style>
        </head>
        <body>
          <video id="v" autoplay playsinline preload="auto" referrerpolicy="unsafe-url"></video>
          <script>
            (function(){
              var v = document.getElementById('v');
              var started = false;
              var lastSent = 0;
              v.src = $quotedUrl;
              v.playbackRate = $playbackSpeed;
              window.cwTogglePlay = function(){ if(v.paused){ v.play().catch(function(){}); } else { v.pause(); } };
              window.cwSeekTo = function(s){ try { v.currentTime = Math.max(0, s); } catch(e){} };
              window.cwSetRate = function(r){ try { v.playbackRate = r; } catch(e){} };
              window.cwSetFit = function(mode){ try { v.style.objectFit = mode || 'contain'; } catch(e){} };
              v.addEventListener('loadedmetadata', function(){
                if ($startSeconds > 1 && v.duration > $startSeconds) {
                  try { v.currentTime = $startSeconds; } catch(e){}
                }
                v.play().catch(function(){});
              });
              v.addEventListener('playing', function(){
                started = true;
                if (window.CinedorBridge) CinedorBridge.onPlaying();
              });
              v.addEventListener('pause', function(){
                if (!v.ended && window.CinedorBridge) CinedorBridge.onPaused();
              });
              v.addEventListener('ended', function(){
                if (window.CinedorBridge) CinedorBridge.onEnded();
              });
              v.addEventListener('canplay', function(){
                if (window.CinedorBridge) CinedorBridge.onBuffering(false);
              });
              v.addEventListener('waiting', function(){
                if (window.CinedorBridge) CinedorBridge.onBuffering(true);
              });
              v.addEventListener('timeupdate', function(){
                var now = Date.now();
                if (now - lastSent > 450 && v.duration > 0) {
                  lastSent = now;
                  var bufMs = 0;
                  try {
                    if (v.buffered && v.buffered.length > 0) {
                      bufMs = Math.floor(v.buffered.end(v.buffered.length - 1) * 1000);
                    }
                  } catch(e){}
                  if (window.CinedorBridge) CinedorBridge.onProgress(Math.floor(v.currentTime*1000), Math.floor(v.duration*1000), bufMs);
                }
              });
              v.addEventListener('error', function(){
                var code = v.error ? v.error.code : 0;
                if (window.CinedorBridge) CinedorBridge.onError('media_err_' + code);
              });
              v.play().catch(function(){});
              setTimeout(function(){
                if (!started && v.readyState < 2 && window.CinedorBridge) {
                  CinedorBridge.onBuffering(false);
                }
              }, 12000);
            })();
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = holderRef[0] ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wv.evaluateJavascript("var v=document.getElementById('v');if(v){v.pause();}", null)
                    wv.onPause()
                }
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> wv.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AndroidView(
        factory = { ctx ->
            runCatching {
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    keepScreenOn = true
                    isClickable = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = false
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        allowFileAccess = false
                        allowContentAccess = false
                        userAgentString = MovieBoxDirectClient.CHROME_USER_AGENT
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onPlaying() {
                                mainHandler.post { latestOnPlaying() }
                            }

                            @JavascriptInterface
                            fun onPaused() {
                                mainHandler.post { latestOnPaused() }
                            }

                            @JavascriptInterface
                            fun onEnded() {
                                mainHandler.post { latestOnEnded() }
                            }

                            @JavascriptInterface
                            fun onBuffering(buffering: Boolean) {
                                mainHandler.post { latestOnBuffering(buffering) }
                            }

                            @JavascriptInterface
                            fun onProgress(posMs: Long, durMs: Long, bufMs: Long) {
                                mainHandler.post { latestOnProgress(posMs, durMs, bufMs) }
                            }

                            @JavascriptInterface
                            fun onError(detail: String) {
                                mainHandler.post { latestOnError(detail) }
                            }
                        },
                        "CinedorBridge"
                    )
                    tag = streamUrl
                    loadDataWithBaseURL(safeBaseUrl, htmlContent, "text/html", "utf-8", null)
                    holderRef[0] = this
                    onWebViewReady(this)
                }
            }.getOrElse { err ->
                mainHandler.post { latestOnError("WebView unavailable: ${err.message ?: "missing system WebView"}") }
                View(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            }
        },
        update = { view ->
            val wv = view as? WebView ?: return@AndroidView
            holderRef[0] = wv
            if (wv.tag != streamUrl) {
                wv.tag = streamUrl
                wv.loadDataWithBaseURL(safeBaseUrl, htmlContent, "text/html", "utf-8", null)
            }
        },
        onRelease = { view ->
            val wv = view as? WebView ?: return@AndroidView
            onWebViewReady(null)
            holderRef[0] = null
            runCatching {
                wv.stopLoading()
                wv.removeJavascriptInterface("CinedorBridge")
                wv.loadUrl("about:blank")
                wv.destroy()
            }
        },
        modifier = modifier
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbedPlayerView(
    embedUrl: String,
    initialPositionMs: Long = 0L,
    playbackSpeed: Float = 1.0f,
    backgroundAudioEnabled: Boolean = false,
    keepScreenAwake: Boolean = true,
    onWebViewReady: (WebView?) -> Unit = {},
    onReady: (Long) -> Unit,
    onStateChanged: (playing: Boolean, buffering: Boolean, ended: Boolean) -> Unit = { _, _, _ -> },
    onProgress: (posMs: Long, durMs: Long, bufMs: Long) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val holderRef = remember { arrayOfNulls<WebView>(1) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnReady by rememberUpdatedState(onReady)
    val latestOnStateChanged by rememberUpdatedState(onStateChanged)
    val latestOnProgress by rememberUpdatedState(onProgress)
    val latestOnWebViewReady by rememberUpdatedState(onWebViewReady)
    val latestBackgroundAudio by rememberUpdatedState(backgroundAudioEnabled)
    val appOrigin = remember(context) { "https://${context.packageName}" }

    val videoId = remember(embedUrl) {
        Regex("""(?:embed/|v=|youtu\.be/)([A-Za-z0-9_-]{11})""")
            .find(embedUrl)?.groupValues?.getOrNull(1).orEmpty()
    }
    val startSec = remember(embedUrl) { (initialPositionMs / 1000L).coerceAtLeast(0L) }

    val fallbackIframeUrl = remember(embedUrl, appOrigin, startSec) {
        val encodedOrigin = Uri.encode(appOrigin)
        buildString {
            append(embedUrl)
            if (!embedUrl.contains("controls=", ignoreCase = true)) {
                append(if (embedUrl.contains("?")) "&controls=0" else "?controls=0")
            }
            if (!embedUrl.contains("origin=", ignoreCase = true)) {
                append("&origin=$encodedOrigin&enablejsapi=1")
            }
            if (startSec > 2L && !embedUrl.contains("start=", ignoreCase = true)) {
                append("&start=$startSec")
            }
        }
    }

    val htmlPage = remember(videoId, fallbackIframeUrl, appOrigin, startSec, playbackSpeed) {
        val qVideoId = JSONObject.quote(videoId)
        val qOrigin = JSONObject.quote(appOrigin)
        val qFallback = JSONObject.quote(fallbackIframeUrl)
        """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
          <style>
            html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}
            #wrap{position:fixed;inset:0;width:100%;height:100%;overflow:hidden;pointer-events:none;background:#000;}
            #player,iframe{width:100%;height:100%;border:0;display:block;background:#000;pointer-events:none;transform-origin:center center;transition:transform 0.2s ease;}
          </style>
        </head>
        <body>
          <div id="wrap"><div id="player"></div></div>
          <script>
            // Keep YouTube IFrame active in screen-off / background audio mode by spoofing page visibility
            try {
              Object.defineProperty(document, 'hidden', { get: function() { return false; }, configurable: true });
              Object.defineProperty(document, 'webkitHidden', { get: function() { return false; }, configurable: true });
              Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; }, configurable: true });
              ['visibilitychange', 'webkitvisibilitychange', 'pagehide', 'freeze'].forEach(function(evtName) {
                window.addEventListener(evtName, function(e) { e.stopImmediatePropagation(); }, true);
                document.addEventListener(evtName, function(e) { e.stopImmediatePropagation(); }, true);
              });
            } catch (e) {}

            var ytPlayer = null;
            var ytReady = false;
            var fallbackLoaded = false;
            var userPaused = false;
            var hasStarted = false;
            var bufferingSinceMs = 0;
            var pausedSinceMs = 0;
            var lastRecoveryAttemptMs = 0;
            var bufferStallRecoveries = 0;

            function ytSetScale(s) {
              var el = document.querySelector('#wrap iframe') || document.getElementById('player');
              if (el) el.style.transform = 'scale(' + s + ')';
            }
            function ytPlay() {
              userPaused = false;
              try { if (ytPlayer && ytPlayer.playVideo) ytPlayer.playVideo(); } catch (e) {}
            }
            function ytPause() {
              userPaused = true;
              try { if (ytPlayer && ytPlayer.pauseVideo) ytPlayer.pauseVideo(); } catch (e) {}
            }
            function ytTogglePlay() {
              try {
                if (!ytPlayer || !ytPlayer.getPlayerState) return;
                var st = ytPlayer.getPlayerState();
                if (st === 1 || st === 3) {
                  userPaused = true;
                  ytPlayer.pauseVideo();
                } else {
                  userPaused = false;
                  if (st === 0 && ytPlayer.seekTo) ytPlayer.seekTo(0, true);
                  ytPlayer.playVideo();
                }
              } catch (e) {}
            }
            function ytSeekTo(sec) {
              try {
                if (ytPlayer && ytPlayer.seekTo) ytPlayer.seekTo(Math.max(0, sec), true);
                if (!userPaused && ytPlayer && ytPlayer.playVideo) ytPlayer.playVideo();
              } catch (e) {}
            }
            function ytSeekBy(deltaSec) {
              try {
                if (ytPlayer && ytPlayer.getCurrentTime && ytPlayer.seekTo) {
                  var cur = ytPlayer.getCurrentTime() || 0;
                  ytPlayer.seekTo(Math.max(0, cur + deltaSec), true);
                  if (!userPaused && ytPlayer.playVideo) ytPlayer.playVideo();
                }
              } catch (e) {}
            }
            function ytSetRate(rate) {
              try { if (ytPlayer && ytPlayer.setPlaybackRate) ytPlayer.setPlaybackRate(rate); } catch (e) {}
            }

            function loadFallbackIframe() {
              if (ytReady || fallbackLoaded) return;
              fallbackLoaded = true;
              var wrap = document.getElementById('wrap');
              wrap.innerHTML = '<iframe allow="autoplay; encrypted-media; picture-in-picture" referrerpolicy="strict-origin-when-cross-origin" src=' + $qFallback + '></iframe>';
              try { if (window.YtAndroid) YtAndroid.onReady(0); } catch (e) {}
              try { if (window.YtAndroid) YtAndroid.onState(true, false, false); } catch (e) {}
            }

            window.onYouTubeIframeAPIReady = function() {
              if (fallbackLoaded || !$qVideoId) { loadFallbackIframe(); return; }
              ytPlayer = new YT.Player('player', {
                videoId: $qVideoId,
                width: '100%',
                height: '100%',
                playerVars: {
                  autoplay: 1,
                  playsinline: 1,
                  controls: 0,
                  rel: 0,
                  modestbranding: 1,
                  iv_load_policy: 3,
                  fs: 0,
                  disablekb: 1,
                  cc_load_policy: 0,
                  start: $startSec,
                  origin: $qOrigin
                },
                events: {
                  onReady: function(ev) {
                    ytReady = true;
                    try { ev.target.setPlaybackRate($playbackSpeed); } catch (e) {}
                    try { ev.target.playVideo(); } catch (e) {}
                    var dur = 0;
                    try { dur = Math.round((ev.target.getDuration() || 0) * 1000); } catch (e) {}
                    try { if (window.YtAndroid) YtAndroid.onReady(dur); } catch (e) {}
                  },
                  onStateChange: function(ev) {
                    var st = ev.data;
                    var playing = (st === 1);
                    var buffering = (st === 3 || st === -1);
                    var ended = (st === 0);
                    if (playing) {
                      hasStarted = true;
                      bufferingSinceMs = 0;
                      pausedSinceMs = 0;
                      bufferStallRecoveries = 0;
                    } else if (buffering) {
                      if (!bufferingSinceMs) bufferingSinceMs = Date.now();
                      pausedSinceMs = 0;
                    } else {
                      bufferingSinceMs = 0;
                    }
                    if (ended) {
                      userPaused = true;
                      pausedSinceMs = 0;
                    }
                    // Auto-recover if YouTube unexpectedly pauses (background throttle / mid-roll check / focus dip)
                    if (st === 2 && !userPaused && hasStarted) {
                      if (!pausedSinceMs) pausedSinceMs = Date.now();
                      var now = Date.now();
                      if (now - lastRecoveryAttemptMs > 1500) {
                        lastRecoveryAttemptMs = now;
                        setTimeout(function() {
                          try {
                            if (!userPaused && ytPlayer && ytPlayer.playVideo) {
                              ytPlayer.playVideo();
                            }
                          } catch (e) {}
                        }, 300);
                        return;
                      }
                    } else {
                      pausedSinceMs = 0;
                    }
                    try { if (window.YtAndroid) YtAndroid.onState(playing, buffering, ended); } catch (e) {}
                  },
                  onError: function() {
                    loadFallbackIframe();
                  }
                }
              });
            };

            setInterval(function() {
              try {
                if (!ytPlayer || !ytReady || !ytPlayer.getCurrentTime) return;
                // Watchdog: break infinite ~45s buffer stalls by nudging seekTo or reloading fresh stream at curPos
                if (!userPaused && hasStarted) {
                  var nowMs = Date.now();
                  if (bufferingSinceMs > 0 && (nowMs - bufferingSinceMs > 5500)) {
                    bufferingSinceMs = nowMs;
                    bufferStallRecoveries++;
                    try {
                      var curSec = ytPlayer.getCurrentTime ? (ytPlayer.getCurrentTime() || 0) : 0;
                      if (bufferStallRecoveries >= 2 && $qVideoId && ytPlayer.loadVideoById) {
                        bufferStallRecoveries = 0;
                        ytPlayer.loadVideoById({ videoId: $qVideoId, startSeconds: Math.max(0, Math.floor(curSec)) });
                      } else if (ytPlayer.seekTo) {
                        ytPlayer.seekTo(Math.max(0, curSec + 0.15), true);
                        if (ytPlayer.playVideo) ytPlayer.playVideo();
                      } else if (ytPlayer.playVideo) {
                        ytPlayer.playVideo();
                      }
                    } catch (e) {}
                  } else if (ytPlayer.getPlayerState && ytPlayer.getPlayerState() === 2 && (nowMs - lastRecoveryAttemptMs > 2200)) {
                    lastRecoveryAttemptMs = nowMs;
                    try { ytPlayer.playVideo(); } catch (e) {}
                  }
                }
                var pos = Math.round((ytPlayer.getCurrentTime() || 0) * 1000);
                var dur = Math.round((ytPlayer.getDuration() || 0) * 1000);
                var frac = ytPlayer.getVideoLoadedFraction ? (ytPlayer.getVideoLoadedFraction() || 0) : 0;
                var buf = dur > 0 ? Math.round(dur * frac) : 0;
                if (window.YtAndroid) YtAndroid.onProgress(pos, dur, buf);
              } catch (e) {}
            }, 300);

            setTimeout(function() {
              if (!ytReady) loadFallbackIframe();
            }, 4500);

            var tag = document.createElement('script');
            tag.src = 'https://www.youtube.com/iframe_api';
            document.head.appendChild(tag);
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    val jsBridge = remember {
        object {
            @JavascriptInterface
            fun onReady(durMs: Long) {
                mainHandler.post { latestOnReady(durMs) }
            }

            @JavascriptInterface
            fun onState(playing: Boolean, buffering: Boolean, ended: Boolean) {
                mainHandler.post { latestOnStateChanged(playing, buffering, ended) }
            }

            @JavascriptInterface
            fun onProgress(posMs: Long, durMs: Long, bufMs: Long) {
                mainHandler.post { latestOnProgress(posMs, durMs, bufMs) }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = holderRef[0] ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!latestBackgroundAudio) {
                        wv.evaluateJavascript("if(window.ytPause){window.ytPause();}", null)
                        wv.onPause()
                    }
                }
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> wv.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { ctx ->
            runCatching {
                object : WebView(ctx) {
                    override fun onWindowVisibilityChanged(visibility: Int) {
                        val effective = if (latestBackgroundAudio && isAttachedToWindow) View.VISIBLE else visibility
                        super.onWindowVisibilityChanged(effective)
                    }

                    override fun dispatchWindowVisibilityChanged(visibility: Int) {
                        val effective = if (latestBackgroundAudio && isAttachedToWindow) View.VISIBLE else visibility
                        super.dispatchWindowVisibilityChanged(effective)
                    }
                }.apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    keepScreenOn = true
                    isClickable = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        // Match native Android Chromium engine cleanly (avoids Desktop UA vs Sec-CH-UA mismatch)
                        userAgentString = WebSettings.getDefaultUserAgent(ctx)
                            .replace("; wv)", ")")
                            .replace("Version/4.0 ", "")
                    }
                    runCatching {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    }
                    addJavascriptInterface(jsBridge, "YtAndroid")
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val target = request?.url ?: return false
                            val urlStr = target.toString()
                            if (urlStr.contains("youtube.com/embed/") || urlStr.contains("youtube-nocookie.com/embed/")) {
                                return false
                            }
                            return true
                        }
                    }
                    tag = videoId.ifBlank { fallbackIframeUrl }
                    loadDataWithBaseURL("$appOrigin/", htmlPage, "text/html", "utf-8", null)
                    holderRef[0] = this
                    latestOnWebViewReady(this)
                }
            }.getOrElse {
                View(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            }
        },
        update = { view ->
            val wv = view as? WebView ?: return@AndroidView
            holderRef[0] = wv
            wv.keepScreenOn = keepScreenAwake
            val key = videoId.ifBlank { fallbackIframeUrl }
            if (wv.tag != key) {
                wv.tag = key
                wv.loadDataWithBaseURL("$appOrigin/", htmlPage, "text/html", "utf-8", null)
            }
        },
        onRelease = { view ->
            val wv = view as? WebView ?: return@AndroidView
            holderRef[0] = null
            latestOnWebViewReady(null)
            runCatching {
                wv.removeJavascriptInterface("YtAndroid")
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
        },
        modifier = modifier
    )
}
