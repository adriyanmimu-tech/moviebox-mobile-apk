package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaItem
import com.google.android.gms.tasks.Task
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class RemoteAppConfig(
    val appName: String = "CineNova",
    val latestVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val forceUpdate: Boolean = false,
    val updateTitle: String = "New Update Available",
    val updateMessage: String = "A newer version of CineNova is ready with improvements.",
    val updateUrl: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Server Maintenance",
    val maintenanceMessage: String = "CineNova is temporarily under maintenance. Please check back shortly.",
    val noticeEnabled: Boolean = false,
    val noticeTitle: String = "Announcement",
    val noticeMessage: String = "",
    val noticeActionLabel: String = "",
    val noticeActionUrl: String = "",
    val defaultSource: String = "",
    val supportUrl: String = "",
    val supportLabel: String = "Join Community",
    val sponsorEnabled: Boolean = false,
    val sponsorBadge: String = "SPONSORED",
    val sponsorTitle: String = "",
    val sponsorSubtitle: String = "",
    val sponsorActionLabel: String = "Open",
    val sponsorUrl: String = "",
    val pinnedHeroItems: List<MediaItem> = emptyList(),
    val featuredShelfTitle: String = "Featured Picks",
    val pinnedShelfItems: List<MediaItem> = emptyList(),
    val homeLayoutOrder: List<String> = DEFAULT_HOME_LAYOUT_ORDER,
    val hiddenHomeSections: Set<String> = emptySet()
) {
    val hasUpdateAvailable: Boolean
        get() = latestVersionCode > BuildConfig.VERSION_CODE && updateUrl.startsWith("https://")

    val hasActiveNotice: Boolean
        get() = noticeEnabled && noticeMessage.isNotBlank()

    val hasActiveSponsor: Boolean
        get() = sponsorEnabled && sponsorTitle.isNotBlank() && sponsorUrl.startsWith("https://")

    companion object {
        val DEFAULT_HOME_LAYOUT_ORDER = listOf(
            "featured",
            "sports",
            "new2026",
            "trending_movies",
            "recommended",
            "top_rated",
            "trending_series",
            "spotlight",
            "anime",
            "genres",
            "sponsor",
            "curated",
            "upcoming",
            "popular"
        )
    }
}

data class RemoteConfigFetchResult(
    val config: RemoteAppConfig,
    val resolvedUrl: String,
    val fetchedAtMs: Long,
    val isLiveSuccess: Boolean,
    val errorMessage: String? = null
)

class RemoteConfigRepository {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private data class GitHubReleaseUpdate(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val releaseNotes: String
    )

    suspend fun fetchConfig(customUrl: String): RemoteConfigFetchResult = withContext(Dispatchers.IO) {
        val baseUrl = sanitizeHttpsUrl(customUrl).ifBlank { DEFAULT_CONFIG_URL }
        val candidates = buildCandidateUrls(baseUrl)

        coroutineScope {
            val releaseDeferred = async { fetchLatestGitHubRelease() }
            val firebaseRcDeferred = async {
                withTimeoutOrNull(3_500L) { fetchFirebaseRemoteConfig() }
            }

            var parsedConfig: RemoteAppConfig? = null
            var resolvedUrl = baseUrl
            var lastError = "Could not reach remote config"

            for (candidate in candidates) {
                val cacheBustedUrl = appendCacheBuster(candidate)
                try {
                    val request = Request.Builder()
                        .url(cacheBustedUrl)
                        .header("Accept", "application/json")
                        .header("User-Agent", "CineNova-Android/${BuildConfig.VERSION_NAME}")
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .get()
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            lastError = "HTTP ${response.code}"
                            return@use
                        }
                        val body = response.body?.string()?.trim().orEmpty()
                        if (body.isBlank() || !body.startsWith("{")) {
                            lastError = "Invalid JSON response"
                            return@use
                        }
                        parsedConfig = parseConfig(body)
                        resolvedUrl = candidate
                    }
                    if (parsedConfig != null) break
                } catch (e: Exception) {
                    Log.w(TAG, "Remote config fetch failed for $candidate: ${e.message}")
                    lastError = e.localizedMessage ?: "Network unavailable"
                }
            }

            val ghRelease = releaseDeferred.await()
            val firebaseRc = firebaseRcDeferred.await()
            val baseConfig = parsedConfig ?: RemoteAppConfig()
            val mergedRelease = if (ghRelease != null && ghRelease.versionCode > baseConfig.latestVersionCode) {
                baseConfig.copy(
                    latestVersionCode = ghRelease.versionCode,
                    latestVersionName = ghRelease.versionName,
                    updateTitle = "New CineNova Update (v${ghRelease.versionName})",
                    updateMessage = ghRelease.releaseNotes.ifBlank { baseConfig.updateMessage },
                    updateUrl = ghRelease.apkUrl
                )
            } else if (ghRelease != null &&
                ghRelease.versionCode == baseConfig.latestVersionCode &&
                !baseConfig.updateUrl.lowercase().endsWith(".apk")
            ) {
                baseConfig.copy(updateUrl = ghRelease.apkUrl)
            } else {
                baseConfig
            }
            val mergedConfig = if (firebaseRc != null) {
                overlayFirebaseRemoteConfig(mergedRelease, firebaseRc)
            } else {
                mergedRelease
            }

            val isLive = parsedConfig != null || ghRelease != null || firebaseRc != null
            RemoteConfigFetchResult(
                config = mergedConfig,
                resolvedUrl = resolvedUrl,
                fetchedAtMs = System.currentTimeMillis(),
                isLiveSuccess = isLive,
                errorMessage = if (isLive) null else lastError
            )
        }
    }

    private fun fetchLatestGitHubRelease(): GitHubReleaseUpdate? {
        val fromApi = runCatching {
            val request = Request.Builder()
                .url(DEFAULT_GITHUB_RELEASES_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CineNova-Android/${BuildConfig.VERSION_NAME}")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val raw = response.body?.string().orEmpty()
                if (raw.isBlank() || !raw.startsWith("{")) return@use null
                val obj = JSONObject(raw)
                val tag = obj.optString("tag_name").trim()
                val body = obj.optString("body").trim()
                val assets = obj.optJSONArray("assets")

                val isTvBuild = BuildConfig.APP_PLATFORM.equals("TV", ignoreCase = true)
                var apkUrl = ""
                var fallbackApkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name").trim()
                        val dl = sanitizeHttpsUrl(asset.optString("browser_download_url"))
                        if (dl.isBlank() || !name.endsWith(".apk", ignoreCase = true)) continue
                        val isTvAsset = name.contains("-TV", ignoreCase = true) || name.contains("_tv", ignoreCase = true)
                        val isMobileAsset = name.contains("-Mobile", ignoreCase = true) || name.contains("_mobile", ignoreCase = true)
                        if (isTvBuild) {
                            if (isTvAsset) {
                                apkUrl = dl
                                break
                            }
                            if (fallbackApkUrl.isBlank() && name.contains("CineNova", ignoreCase = true)) {
                                fallbackApkUrl = dl
                            }
                        } else {
                            if (isTvAsset) continue
                            if (isMobileAsset) {
                                apkUrl = dl
                                break
                            }
                            if (apkUrl.isBlank() && name.contains("CineNova", ignoreCase = true)) {
                                apkUrl = dl
                            }
                            if (fallbackApkUrl.isBlank()) {
                                fallbackApkUrl = dl
                            }
                        }
                    }
                }
                if (apkUrl.isBlank()) apkUrl = fallbackApkUrl
                if (apkUrl.isBlank()) return@use null

                val tvMetaCode = Regex("""tvVersionCode\s*=\s*(\d+)""", RegexOption.IGNORE_CASE)
                    .find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val mobileMetaCode = Regex("""mobileVersionCode\s*=\s*(\d+)""", RegexOption.IGNORE_CASE)
                    .find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (isTvBuild && tvMetaCode == null && mobileMetaCode != null) {
                    // Mobile-only release — do not prompt Android TV users to reinstall an older TV APK.
                    return@use null
                }
                if (!isTvBuild && mobileMetaCode == null && tvMetaCode != null) {
                    // TV-only release — do not prompt Mobile users to reinstall an older Mobile APK.
                    return@use null
                }
                val platformMetaCode = if (isTvBuild) tvMetaCode else mobileMetaCode
                val explicitCode = Regex("""versionCode\s*=\s*(\d+)""", RegexOption.IGNORE_CASE)
                    .find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val derivedFromTag = Regex("""v?\d+\.(\d+)""")
                    .find(tag)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { it + 10 }
                val versionCode = platformMetaCode ?: explicitCode ?: derivedFromTag ?: return@use null
                val versionName = Regex("""versionName\s*=\s*([0-9A-Za-z._-]+)""", RegexOption.IGNORE_CASE)
                    .find(body)?.groupValues?.getOrNull(1)
                    ?: tag.removePrefix("v").removePrefix("V").ifBlank { versionCode.toString() }

                val cleanNotes = body.lineSequence()
                    .map { it.trim() }
                    .filter {
                        it.isNotBlank() &&
                            !it.startsWith("versionCode=", ignoreCase = true) &&
                            !it.startsWith("versionName=", ignoreCase = true) &&
                            !it.startsWith("mobileVersionCode=", ignoreCase = true) &&
                            !it.startsWith("tvVersionCode=", ignoreCase = true)
                    }
                    .take(3)
                    .joinToString("\n")

                GitHubReleaseUpdate(
                    versionCode = versionCode,
                    versionName = versionName,
                    apkUrl = apkUrl,
                    releaseNotes = cleanNotes
                )
            }
        }.onFailure {
            Log.w(TAG, "GitHub API latest release check failed: ${it.message}")
        }.getOrNull()

        if (fromApi != null) return fromApi

        // Rate-limit-free fallback: HEAD redirect from /releases/latest -> /releases/tag/v1.XX
        return runCatching {
            val request = Request.Builder()
                .url(DEFAULT_GITHUB_RELEASES_WEB)
                .header("User-Agent", "CineNova-Android/${BuildConfig.VERSION_NAME}")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .head()
                .build()
            httpClient.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                val tag = Regex("""/releases/tag/([^/?#]+)""")
                    .find(finalUrl)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (tag.isBlank()) return@use null
                val derivedCode = Regex("""v?\d+\.(\d+)""")
                    .find(tag)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { it + 10 }
                    ?: return@use null
                val versionName = tag.removePrefix("v").removePrefix("V").ifBlank { derivedCode.toString() }
                val apkFileName = if (BuildConfig.APP_PLATFORM.equals("TV", ignoreCase = true)) {
                    "CineNova-TV-release.apk"
                } else {
                    "CineNova-release.apk"
                }
                val directApkUrl = "https://github.com/adriyanmimu-tech/CineNova-Releases/releases/download/$tag/$apkFileName"
                GitHubReleaseUpdate(
                    versionCode = derivedCode,
                    versionName = versionName,
                    apkUrl = directApkUrl,
                    releaseNotes = "New CineNova update (v$versionName) is ready with improvements and fixes."
                )
            }
        }.onFailure {
            Log.w(TAG, "GitHub web redirect release check failed: ${it.message}")
        }.getOrNull()
    }

    private fun buildCandidateUrls(primaryUrl: String): List<String> {
        val urls = mutableListOf(primaryUrl)
        if (primaryUrl.contains("/main/")) {
            urls.add(primaryUrl.replace("/main/", "/master/"))
        } else if (primaryUrl.contains("/master/")) {
            urls.add(primaryUrl.replace("/master/", "/main/"))
        }
        return urls.distinct()
    }

    private fun appendCacheBuster(url: String): String {
        val separator = if (url.contains("?")) "&" else "?"
        return "${url}${separator}ts=${System.currentTimeMillis() / 1000L}"
    }

    private fun parseConfig(rawJson: String): RemoteAppConfig {
        val obj = JSONObject(rawJson)
        val rawSource = obj.optString("defaultSource", "").trim().lowercase()
        val validSource = when (rawSource) {
            "all", "moviebox", "movielinkbd" -> rawSource
            else -> ""
        }
        val isTvBuild = BuildConfig.APP_PLATFORM.equals("TV", ignoreCase = true)
        val platformCodeKey = if (isTvBuild) "tvLatestVersionCode" else "mobileLatestVersionCode"
        val platformNameKey = if (isTvBuild) "tvLatestVersionName" else "mobileLatestVersionName"
        val platformUrlKey = if (isTvBuild) "tvUpdateUrl" else "mobileUpdateUrl"
        val resolvedVersionCode = if (obj.has(platformCodeKey)) {
            obj.optInt(platformCodeKey, BuildConfig.VERSION_CODE)
        } else {
            obj.optInt("latestVersionCode", BuildConfig.VERSION_CODE)
        }
        val resolvedVersionName = obj.optString(platformNameKey, "").trim()
            .ifBlank { obj.optString("latestVersionName", BuildConfig.VERSION_NAME).trim() }
            .ifBlank { BuildConfig.VERSION_NAME }
        val resolvedUpdateUrl = sanitizeHttpsUrl(obj.optString(platformUrlKey, ""))
            .ifBlank { sanitizeHttpsUrl(obj.optString("updateUrl", "")) }
        return RemoteAppConfig(
            appName = obj.optString("appName", "CineNova").trim().ifBlank { "CineNova" },
            latestVersionCode = resolvedVersionCode,
            latestVersionName = resolvedVersionName,
            forceUpdate = obj.optBoolean("forceUpdate", false),
            updateTitle = obj.optString("updateTitle", "New Update Available").trim()
                .ifBlank { "New Update Available" },
            updateMessage = obj.optString(
                "updateMessage",
                "A newer version of CineNova is available."
            ).trim(),
            updateUrl = resolvedUpdateUrl,
            maintenanceMode = obj.optBoolean("maintenanceMode", false),
            maintenanceTitle = obj.optString("maintenanceTitle", "Server Maintenance").trim()
                .ifBlank { "Server Maintenance" },
            maintenanceMessage = obj.optString(
                "maintenanceMessage",
                "CineNova is temporarily under maintenance. Please check back shortly."
            ).trim(),
            noticeEnabled = obj.optBoolean("noticeEnabled", false),
            noticeTitle = obj.optString("noticeTitle", "Announcement").trim()
                .ifBlank { "Announcement" },
            noticeMessage = obj.optString("noticeMessage", "").trim(),
            noticeActionLabel = obj.optString("noticeActionLabel", "").trim(),
            noticeActionUrl = sanitizeHttpsUrl(obj.optString("noticeActionUrl", "")),
            defaultSource = validSource,
            supportUrl = sanitizeHttpsUrl(obj.optString("supportUrl", "")),
            supportLabel = obj.optString("supportLabel", "Join Community").trim()
                .ifBlank { "Join Community" },
            sponsorEnabled = obj.optBoolean("sponsorEnabled", false),
            sponsorBadge = obj.optString("sponsorBadge", "SPONSORED").trim().ifBlank { "SPONSORED" },
            sponsorTitle = obj.optString("sponsorTitle", "").trim(),
            sponsorSubtitle = obj.optString("sponsorSubtitle", "").trim(),
            sponsorActionLabel = obj.optString("sponsorActionLabel", "Open").trim().ifBlank { "Open" },
            sponsorUrl = sanitizeHttpsUrl(obj.optString("sponsorUrl", "")),
            pinnedHeroItems = parsePinnedItems(obj.optJSONArray("pinnedHero")),
            featuredShelfTitle = obj.optString("featuredShelfTitle", "Featured Picks").trim()
                .ifBlank { "Featured Picks" },
            pinnedShelfItems = parsePinnedItems(obj.optJSONArray("pinnedShelf")),
            homeLayoutOrder = parseStringList(obj.optJSONArray("homeLayoutOrder"))
                .ifEmpty { RemoteAppConfig.DEFAULT_HOME_LAYOUT_ORDER },
            hiddenHomeSections = parseStringList(obj.optJSONArray("hiddenHomeSections"))
                .map { it.lowercase() }
                .toSet()
        )
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }

    private fun parsePinnedItems(arr: JSONArray?): List<MediaItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim()
                if (title.isBlank()) continue
                val id = o.optString("id", "").trim()
                    .ifBlank { "pin_${title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(24)}_$i" }
                val rawType = o.optString("mediaType", "MOVIE").trim()
                val source = o.optString("source", "moviebox").trim().ifBlank { "moviebox" }
                val genres = parseStringList(o.optJSONArray("genres"))
                add(
                    MediaItem(
                        id = id,
                        title = title,
                        posterUrl = sanitizeHttpsUrl(o.optString("posterUrl", "")),
                        backdropUrl = sanitizeHttpsUrl(o.optString("backdropUrl", "")),
                        mediaType = MediaCategoryType.fromRaw(rawType),
                        source = source,
                        year = o.optString("year", "").trim(),
                        rating = o.optString("rating", "").trim(),
                        languageBadge = o.optString("languageBadge", "").trim(),
                        qualityBadge = o.optString("qualityBadge", "").trim(),
                        genres = genres,
                        country = o.optString("country", "").trim(),
                        detailPath = o.optString("detailPath", "").trim(),
                        description = o.optString("description", "").trim()
                    )
                )
            }
        }
    }

    private suspend fun <T> awaitPlayTask(task: Task<T>): T? =
        suspendCancellableCoroutine { cont ->
            task.addOnCompleteListener { done ->
                if (cont.isActive) {
                    cont.resume(if (done.isSuccessful) done.result else null)
                }
            }
        }

    private suspend fun fetchFirebaseRemoteConfig(): FirebaseRemoteConfig? {
        return runCatching {
            val rc = FirebaseRemoteConfig.getInstance()
            val settings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(120L)
                .build()
            rc.setConfigSettingsAsync(settings)
            awaitPlayTask(rc.fetchAndActivate())
            rc
        }.onFailure {
            Log.w(TAG, "Firebase Remote Config fetch skipped: ${it.message}")
        }.getOrNull()
    }

    private fun overlayFirebaseRemoteConfig(base: RemoteAppConfig, rc: FirebaseRemoteConfig): RemoteAppConfig {
        fun remoteString(key: String): String? {
            val v = rc.getValue(key)
            return if (v.source == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                v.asString().trim().takeIf { it.isNotBlank() }
            } else {
                null
            }
        }

        fun remoteBool(key: String): Boolean? {
            val v = rc.getValue(key)
            return if (v.source == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) v.asBoolean() else null
        }

        fun remoteInt(key: String): Int? {
            val v = rc.getValue(key)
            return if (v.source == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                v.asLong().toInt().takeIf { it > 0 }
            } else {
                null
            }
        }

        val remoteSource = remoteString("default_source")?.lowercase()?.takeIf {
            it in setOf("all", "moviebox", "movielinkbd")
        }
        val remoteLatestCode = remoteInt("latest_version_code") ?: base.latestVersionCode

        return base.copy(
            appName = remoteString("app_name") ?: base.appName,
            latestVersionCode = maxOf(base.latestVersionCode, remoteLatestCode),
            latestVersionName = if (remoteLatestCode > base.latestVersionCode) {
                remoteString("latest_version_name") ?: base.latestVersionName
            } else {
                base.latestVersionName
            },
            forceUpdate = remoteBool("force_update") ?: base.forceUpdate,
            updateTitle = remoteString("update_title") ?: base.updateTitle,
            updateMessage = remoteString("update_message") ?: base.updateMessage,
            updateUrl = remoteString("update_url")?.let(::sanitizeHttpsUrl)?.ifBlank { null } ?: base.updateUrl,
            maintenanceMode = remoteBool("maintenance_mode") ?: base.maintenanceMode,
            maintenanceTitle = remoteString("maintenance_title") ?: base.maintenanceTitle,
            maintenanceMessage = remoteString("maintenance_message") ?: base.maintenanceMessage,
            noticeEnabled = remoteBool("notice_enabled") ?: base.noticeEnabled,
            noticeTitle = remoteString("notice_title") ?: base.noticeTitle,
            noticeMessage = remoteString("notice_message") ?: base.noticeMessage,
            noticeActionLabel = remoteString("notice_action_label") ?: base.noticeActionLabel,
            noticeActionUrl = remoteString("notice_action_url")?.let(::sanitizeHttpsUrl) ?: base.noticeActionUrl,
            defaultSource = remoteSource ?: base.defaultSource,
            supportUrl = remoteString("support_url")?.let(::sanitizeHttpsUrl) ?: base.supportUrl,
            supportLabel = remoteString("support_label") ?: base.supportLabel,
            sponsorEnabled = remoteBool("sponsor_enabled") ?: base.sponsorEnabled,
            sponsorBadge = remoteString("sponsor_badge") ?: base.sponsorBadge,
            sponsorTitle = remoteString("sponsor_title") ?: base.sponsorTitle,
            sponsorSubtitle = remoteString("sponsor_subtitle") ?: base.sponsorSubtitle,
            sponsorActionLabel = remoteString("sponsor_action_label") ?: base.sponsorActionLabel,
            sponsorUrl = remoteString("sponsor_url")?.let(::sanitizeHttpsUrl) ?: base.sponsorUrl,
            pinnedHeroItems = remoteString("pinned_hero_json")
                ?.let { raw -> runCatching { parsePinnedItems(JSONArray(raw)) }.getOrNull() }
                ?: base.pinnedHeroItems,
            featuredShelfTitle = remoteString("featured_shelf_title") ?: base.featuredShelfTitle,
            pinnedShelfItems = remoteString("pinned_shelf_json")
                ?.let { raw -> runCatching { parsePinnedItems(JSONArray(raw)) }.getOrNull() }
                ?: base.pinnedShelfItems,
            homeLayoutOrder = remoteString("home_layout_order")
                ?.split(",")?.map { it.trim().lowercase() }?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() }
                ?: base.homeLayoutOrder,
            hiddenHomeSections = remoteString("hidden_home_sections")
                ?.split(",")?.map { it.trim().lowercase() }?.filter { it.isNotBlank() }
                ?.toSet()
                ?: base.hiddenHomeSections
        )
    }

    companion object {
        private const val TAG = "RemoteConfigRepo"
        const val DEFAULT_CONFIG_URL =
            "https://raw.githubusercontent.com/adriyanmimu-tech/CineNova-Releases/main/config.json"
        const val DEFAULT_GITHUB_RELEASES_API =
            "https://api.github.com/repos/adriyanmimu-tech/CineNova-Releases/releases/latest"
        const val DEFAULT_GITHUB_RELEASES_WEB =
            "https://github.com/adriyanmimu-tech/CineNova-Releases/releases/latest"

        fun sanitizeHttpsUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            return if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else ""
        }
    }
}
