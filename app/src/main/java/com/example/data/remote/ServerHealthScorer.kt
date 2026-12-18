package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Log
import com.example.data.model.StreamOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Persistent Server/CDN Health-Scoring + Parallel Stream Probing Engine:
 * - Tracks per-host success ratio, EMA latency, and HTTP 429/403 cooldowns in SharedPreferences.
 * - Probes multiple candidate streams concurrently using coroutine async + select so the first
 *   healthy, fast-responding high-quality stream wins immediately while slower probes are cancelled.
 */
object ServerHealthScorer {
    private const val TAG = "ServerHealthScorer"
    private const val PREFS_NAME = "cinedor_server_health_v1"
    private const val KEY_METRICS_JSON = "host_metrics_json"
    private const val MAX_TRACKED_HOSTS = 80
    private const val BASE_SCORE = 72.0

    data class HostHealthMetric(
        val host: String,
        val successCount: Int = 0,
        val failCount: Int = 0,
        val emaLatencyMs: Long = 380L,
        val lastSuccessMs: Long = 0L,
        val lastFailMs: Long = 0L,
        val rateLimitUntilMs: Long = 0L
    )

    data class ProbeOutcome(
        val stream: StreamOption,
        val ok: Boolean,
        val httpCode: Int,
        val latencyMs: Long
    )

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var lastPersistMs: Long = 0L

    private val metrics = ConcurrentHashMap<String, HostHealthMetric>()

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(CineNovaNetworkEngine.sharedConnectionPool)
            .dns(CineNovaNetworkEngine.dohDns)
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(2000, TimeUnit.MILLISECONDS)
            .readTimeout(2400, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(false)
            .build()
    }

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        loadFromPrefs(sp)
    }

    private fun loadFromPrefs(sp: SharedPreferences) {
        val raw = sp.getString(KEY_METRICS_JSON, null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val host = keys.next()
                val obj = root.optJSONObject(host) ?: continue
                metrics[host] = HostHealthMetric(
                    host = host,
                    successCount = obj.optInt("s", 0),
                    failCount = obj.optInt("f", 0),
                    emaLatencyMs = obj.optLong("l", 380L).coerceIn(40L, 12_000L),
                    lastSuccessMs = obj.optLong("ls", 0L),
                    lastFailMs = obj.optLong("lf", 0L),
                    rateLimitUntilMs = obj.optLong("rl", 0L)
                )
            }
        }
    }

    private fun persistIfDue(force: Boolean = false) {
        val sp = prefs ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistMs < 2_500L) return
        lastPersistMs = now
        runCatching {
            val root = JSONObject()
            val trimmed = metrics.values
                .sortedByDescending { maxOf(it.lastSuccessMs, it.lastFailMs) }
                .take(MAX_TRACKED_HOSTS)
            trimmed.forEach { m ->
                root.put(
                    m.host,
                    JSONObject().apply {
                        put("s", m.successCount)
                        put("f", m.failCount)
                        put("l", m.emaLatencyMs)
                        put("ls", m.lastSuccessMs)
                        put("lf", m.lastFailMs)
                        put("rl", m.rateLimitUntilMs)
                    }
                )
            }
            sp.edit().putString(KEY_METRICS_JSON, root.toString()).apply()
        }
    }

    fun recordSuccess(urlOrHost: String, latencyMs: Long = 280L) {
        val host = CineNovaNetworkEngine.extractHost(urlOrHost)
        if (host.isBlank()) return
        val now = System.currentTimeMillis()
        val safeLatency = latencyMs.coerceIn(30L, 8_000L)
        metrics.compute(host) { _, old ->
            if (old == null) {
                HostHealthMetric(
                    host = host,
                    successCount = 1,
                    failCount = 0,
                    emaLatencyMs = safeLatency,
                    lastSuccessMs = now
                )
            } else {
                val nextEma = ((old.emaLatencyMs * 0.65) + (safeLatency * 0.35)).toLong()
                old.copy(
                    successCount = (old.successCount + 1).coerceAtMost(500),
                    failCount = (old.failCount - 1).coerceAtLeast(0),
                    emaLatencyMs = nextEma,
                    lastSuccessMs = now,
                    rateLimitUntilMs = 0L
                )
            }
        }
        persistIfDue()
    }

    fun recordFailure(urlOrHost: String, httpCode: Int? = null) {
        val host = CineNovaNetworkEngine.extractHost(urlOrHost)
        if (host.isBlank()) return
        val now = System.currentTimeMillis()
        val cooldownMs = when (httpCode) {
            429 -> 180_000L
            403, 426, 451 -> 90_000L
            502, 503, 504 -> 45_000L
            else -> 25_000L
        }
        metrics.compute(host) { _, old ->
            if (old == null) {
                HostHealthMetric(
                    host = host,
                    successCount = 0,
                    failCount = 1,
                    emaLatencyMs = 2_400L,
                    lastFailMs = now,
                    rateLimitUntilMs = now + cooldownMs
                )
            } else {
                old.copy(
                    failCount = (old.failCount + 1).coerceAtMost(200),
                    emaLatencyMs = (old.emaLatencyMs + 500L).coerceAtMost(10_000L),
                    lastFailMs = now,
                    rateLimitUntilMs = maxOf(old.rateLimitUntilMs, now + cooldownMs)
                )
            }
        }
        persistIfDue(force = httpCode == 429 || httpCode == 403)
    }

    /** Returns a normalized 0..100 health score for any URL or host. */
    fun getScore(urlOrHost: String): Int {
        val host = CineNovaNetworkEngine.extractHost(urlOrHost)
        if (host.isBlank()) return BASE_SCORE.roundToInt()
        val m = metrics[host] ?: return BASE_SCORE.roundToInt()
        val now = System.currentTimeMillis()
        var score = BASE_SCORE

        val total = (m.successCount + m.failCount).coerceAtLeast(1)
        val successRatio = m.successCount.toDouble() / total.toDouble()
        score += (successRatio - 0.5) * 36.0

        // Reward low latency (<250ms), gently penalize slow hosts (>1200ms)
        score += when {
            m.emaLatencyMs <= 220L -> 14.0
            m.emaLatencyMs <= 450L -> 8.0
            m.emaLatencyMs <= 900L -> 2.0
            m.emaLatencyMs <= 1_800L -> -8.0
            else -> -18.0
        }

        // Active cooldown penalty for recent 429/403/5xx failures
        if (now < m.rateLimitUntilMs) {
            score -= 42.0
        } else if (m.lastFailMs > m.lastSuccessMs && (now - m.lastFailMs) < 300_000L) {
            score -= 16.0
        }

        return score.roundToInt().coerceIn(5, 100)
    }

    fun rankHostsByHealth(hosts: List<String>): List<String> {
        if (hosts.size <= 1) return hosts
        return hosts.sortedByDescending { getScore(it) }
    }

    /**
     * Probes top candidate streams in parallel with coroutine `async` + `select`, returning
     * the FIRST verified healthy stream (`HTTP 200/206`) while immediately cancelling slower probes.
     */
    suspend fun probeFirstHealthyStream(
        candidates: List<StreamOption>,
        maxProbes: Int = 3,
        timeoutMs: Long = 2_100L
    ): StreamOption? = withContext(Dispatchers.IO) {
        val probeable = candidates
            .filter { opt ->
                val u = opt.url.trim()
                u.startsWith("http", ignoreCase = true) &&
                    !opt.format.equals("YOUTUBE", ignoreCase = true) &&
                    !u.contains("youtube.com", ignoreCase = true)
            }
            .take(maxProbes)

        if (probeable.size <= 1) return@withContext probeable.firstOrNull()

        withTimeoutOrNull(timeoutMs) {
            supervisorScope {
                val pending = probeable.map { candidate ->
                    async(Dispatchers.IO) {
                        probeSingleStream(candidate)
                    }
                }.toMutableList<Deferred<ProbeOutcome>>()

                var winner: StreamOption? = null
                try {
                    while (pending.isNotEmpty() && winner == null) {
                        val outcome = select<ProbeOutcome> {
                            pending.forEach { deferred ->
                                deferred.onAwait { it }
                            }
                        }
                        pending.removeAll { it.isCompleted }
                        if (outcome.ok) {
                            winner = outcome.stream
                            Log.d(
                                TAG,
                                "Parallel probe winner: ${outcome.stream.label} (${outcome.latencyMs}ms, HTTP ${outcome.httpCode})"
                            )
                        }
                    }
                } finally {
                    pending.forEach { it.cancel() }
                }
                winner
            }
        }
    }

    private fun probeSingleStream(stream: StreamOption): ProbeOutcome {
        val start = SystemClock.elapsedRealtime()
        val url = stream.url.trim()
        val isAdaptive = stream.format.equals("HLS", ignoreCase = true) ||
            stream.format.equals("DASH", ignoreCase = true) ||
            url.contains(".m3u8", ignoreCase = true) ||
            url.contains(".mpd", ignoreCase = true)
        val isHakuna = url.contains(".hakunaymatata.com", ignoreCase = true) ||
            url.contains(".aoneroom.com", ignoreCase = true)

        return try {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", stream.headers["User-Agent"] ?: MovieBoxDirectClient.CHROME_USER_AGENT)
                .header("Accept-Encoding", "identity;q=1, *;q=0")

            if (!isAdaptive) {
                // Tiny 1-byte Range probe confirms CDN accepts our headers/TLS without wasting data
                reqBuilder.header("Range", "bytes=0-1")
            }
            val ref = stream.headers["Referer"]
                ?.takeIf { it.isNotBlank() }
                ?: if (isHakuna) MovieBoxDirectClient.DEFAULT_REFERER else null
            if (!ref.isNullOrBlank()) {
                reqBuilder.header("Referer", ref)
            }
            if (url.startsWith(CinePulseApiClient.BASE_URL, ignoreCase = true)) {
                val key = CinePulseApiClient.currentActiveApiKey
                if (key.isNotBlank()) reqBuilder.header("x-api-key", key)
            }
            stream.headers.forEach { (k, v) ->
                if (!k.equals("User-Agent", ignoreCase = true) &&
                    !k.equals("Referer", ignoreCase = true) &&
                    !k.equals("Origin", ignoreCase = true) &&
                    v.isNotBlank()
                ) {
                    reqBuilder.header(k, v)
                }
            }

            probeClient.newCall(reqBuilder.get().build()).execute().use { res ->
                val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
                val code = res.code
                val ok = code in 200..299
                if (ok) {
                    recordSuccess(url, elapsed)
                } else {
                    recordFailure(url, code)
                }
                ProbeOutcome(stream, ok, code, elapsed)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            recordFailure(url, null)
            ProbeOutcome(stream, ok = false, httpCode = 0, latencyMs = elapsed)
        }
    }
}
