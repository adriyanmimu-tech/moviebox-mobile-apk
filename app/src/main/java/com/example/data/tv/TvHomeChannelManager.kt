package com.example.data.tv

import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.tvprovider.media.tv.Channel
import androidx.tvprovider.media.tv.ChannelLogoUtils
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import com.example.R
import com.example.data.local.WatchHistoryItem
import com.example.data.model.HomeFeed
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaItem
import com.example.data.remote.CinePulseJsonParser
import com.example.ui.components.isAndroidTvDevice
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class TvDeepLinkTarget(
    val item: MediaItem,
    val season: Int = 1,
    val episode: Int = 1,
    val resumeMs: Long = 0L,
    val explicitEpisodeSelection: Boolean = false
)

/**
 * Publishes CineNova's official Android TV / Google TV Home Screen Recommendation Channel
 * ("CineNova • Trending & New Hits") and syncs unfinished titles to the system Play Next
 * (Watch Next) shelf. Strictly no-op on non-TV devices and pre-Android O devices.
 */
object TvHomeChannelManager {
    private const val TAG = "TvHomeChannelManager"
    private const val PREFS_NAME = "cinenova_tv_home_channel"
    private const val KEY_CHANNEL_ID = "channel_id"
    private const val KEY_LAST_SIGNATURE = "last_channel_signature"
    private const val KEY_LAST_WATCH_NEXT_SIG = "last_watch_next_sig"
    private const val KEY_CACHED_ITEMS_JSON = "cached_channel_items_json"
    private const val KEY_DISMISSED_PREVIEW_IDS = "dismissed_preview_ids"
    private const val KEY_DISMISSED_WATCH_NEXT_IDS = "dismissed_watch_next_ids"

    private const val CHANNEL_INTERNAL_ID = "cinenova_home_trending_v1"
    private const val CHANNEL_DISPLAY_NAME = "CineNova • Trending & New Hits"
    private const val CHANNEL_DESCRIPTION = "Trending cinema movies, 2026 releases, web series & anime on CineNova"
    private const val MAX_CHANNEL_PROGRAMS = 16
    private const val MAX_WATCH_NEXT_PROGRAMS = 6

    private val CHANNEL_PROJECTION = arrayOf(
        TvContractCompat.Channels._ID,
        TvContractCompat.Channels.COLUMN_INTERNAL_PROVIDER_ID,
        TvContractCompat.Channels.COLUMN_BROWSABLE
    )

    private val PREVIEW_PROGRAM_PROJECTION = arrayOf(
        TvContractCompat.PreviewPrograms._ID,
        TvContractCompat.PreviewPrograms.COLUMN_CHANNEL_ID,
        TvContractCompat.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID
    )

    private val WATCH_NEXT_PROJECTION = arrayOf(
        TvContractCompat.WatchNextPrograms._ID,
        TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID
    )

    fun isSupportedOnDevice(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.applicationContext.isAndroidTvDevice()
    }

    /**
     * Parses a `cinenova://watch?...` intent launched from the Android TV / Google TV Home Screen.
     */
    fun parseWatchDeepLink(intent: Intent?): TvDeepLinkTarget? {
        val data = intent?.data ?: return null
        if (!data.scheme.equals("cinenova", ignoreCase = true)) return null
        if (!data.host.equals("watch", ignoreCase = true)) return null

        val id = data.getQueryParameter("id")?.trim().orEmpty()
        val title = data.getQueryParameter("title")?.trim().orEmpty()
        if (id.isBlank() || title.isBlank()) return null

        val source = data.getQueryParameter("source")?.trim().orEmpty().ifBlank { "moviebox" }
        val poster = data.getQueryParameter("poster")?.trim().orEmpty()
        val backdrop = data.getQueryParameter("backdrop")?.trim().orEmpty()
        val typeRaw = data.getQueryParameter("type")?.trim().orEmpty()
        val year = data.getQueryParameter("year")?.trim().orEmpty()
        val rating = data.getQueryParameter("rating")?.trim().orEmpty()
        val detailPath = data.getQueryParameter("detailPath")?.trim().orEmpty()
        val season = data.getQueryParameter("season")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val episode = data.getQueryParameter("episode")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val resumeMs = data.getQueryParameter("resumeMs")?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val hasExplicitEpisode = data.getQueryParameter("season") != null ||
            data.getQueryParameter("episode") != null ||
            resumeMs > 0L

        val mediaItem = MediaItem(
            id = id,
            title = title,
            posterUrl = poster,
            backdropUrl = backdrop.ifBlank { poster },
            mediaType = MediaCategoryType.fromRaw(typeRaw),
            source = source,
            year = year,
            rating = rating,
            detailPath = detailPath
        )
        return TvDeepLinkTarget(
            item = mediaItem,
            season = season,
            episode = episode,
            resumeMs = resumeMs,
            explicitEpisodeSelection = hasExplicitEpisode
        )
    }

    /**
     * Publishes curated recommendations from the live [HomeFeed] to CineNova's Android TV Home Channel.
     * Safe to invoke from a background dispatcher (Dispatchers.IO).
     */
    @SuppressLint("RestrictedApi")
    fun syncHomeChannel(context: Context, feed: HomeFeed) {
        val appCtx = context.applicationContext
        if (!isSupportedOnDevice(appCtx)) return

        val curated = buildCuratedChannelItems(feed)
        if (curated.isEmpty()) return

        saveCachedItems(appCtx, curated)
        publishItemsToChannel(appCtx, curated, forceRefresh = false)
    }

    /**
     * Called by [TvHomeChannelReceiver] when the TV launcher broadcasts `INITIALIZE_PROGRAMS`.
     * Ensures the default CineNova channel exists and restores any cached recommendations.
     */
    @SuppressLint("RestrictedApi")
    fun initializeDefaultChannelFromCache(context: Context) {
        val appCtx = context.applicationContext
        if (!isSupportedOnDevice(appCtx)) return

        runCatching {
            val channelId = ensureDefaultChannel(appCtx)
            if (channelId <= 0L) return
            val cached = loadCachedItems(appCtx)
            if (cached.isNotEmpty()) {
                publishItemsToChannel(appCtx, cached, forceRefresh = true)
            }
        }.onFailure { err ->
            Log.w(TAG, "initializeDefaultChannelFromCache skipped: ${err.message}")
        }
    }

    /**
     * Syncs unfinished watch history items to the Android TV / Google TV system "Play Next" row.
     */
    @SuppressLint("RestrictedApi")
    fun syncWatchNext(context: Context, history: List<WatchHistoryItem>) {
        val appCtx = context.applicationContext
        if (!isSupportedOnDevice(appCtx)) return

        runCatching {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dismissed = prefs.getStringSet(KEY_DISMISSED_WATCH_NEXT_IDS, emptySet()).orEmpty()

            val activeEntries = history
                .asSequence()
                .filter { entry ->
                    entry.title.isNotBlank() &&
                        CinePulseJsonParser.isSafeText(entry.title) &&
                        entry.posterUrl.isNotBlank() &&
                        entry.progressFraction < 0.94f &&
                        buildProviderId(entry.source, entry.contentId.ifBlank { entry.id }) !in dismissed
                }
                .distinctBy { "${it.source.lowercase()}:${it.contentId.ifBlank { it.id }}" }
                .take(MAX_WATCH_NEXT_PROGRAMS)
                .toList()

            val signature = activeEntries.joinToString("|") {
                "${it.id}:${it.season}:${it.episode}:${it.positionMs / 15_000L}"
            }
            if (prefs.getString(KEY_LAST_WATCH_NEXT_SIG, null) == signature) return

            val resolver = appCtx.contentResolver
            val existingByProviderId = mutableMapOf<String, Long>()
            resolver.query(
                TvContractCompat.WatchNextPrograms.CONTENT_URI,
                WATCH_NEXT_PROJECTION,
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val rowId = cursor.getLong(0)
                    val providerId = cursor.getString(1).orEmpty()
                    if (providerId.startsWith("cinenova:")) {
                        existingByProviderId[providerId] = rowId
                    }
                }
            }

            val desiredProviderIds = mutableSetOf<String>()
            val nowMs = System.currentTimeMillis()
            activeEntries.forEachIndexed { idx, entry ->
                val mediaItem = entry.toMediaItem()
                val providerId = buildProviderId(entry.source, entry.contentId.ifBlank { entry.id })
                desiredProviderIds += providerId

                val isSeries = entry.mediaType != MediaCategoryType.MOVIE.wireValue ||
                    entry.season > 1 || entry.episode > 1
                val description = buildString {
                    if (isSeries) {
                        append("Season ${entry.season.coerceAtLeast(1)} • Episode ${entry.episode.coerceAtLeast(1)}")
                    } else {
                        append("Continue watching on CineNova")
                    }
                }

                val builder = WatchNextProgram.Builder()
                    .setType(
                        if (isSeries) {
                            TvContractCompat.WatchNextPrograms.TYPE_TV_SERIES
                        } else {
                            TvContractCompat.WatchNextPrograms.TYPE_MOVIE
                        }
                    )
                    .setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
                    .setLastEngagementTimeUtcMillis(nowMs - (idx * 2_000L))
                    .setTitle(entry.title)
                    .setDescription(description)
                    .setPosterArtUri(Uri.parse(entry.posterUrl.trim()))
                    .setPosterArtAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_2_3)
                    .setIntentUri(
                        buildWatchDeepLink(
                            item = mediaItem,
                            season = entry.season.coerceAtLeast(1),
                            episode = entry.episode.coerceAtLeast(1),
                            resumeMs = entry.positionMs.coerceAtLeast(0L)
                        )
                    )
                    .setInternalProviderId(providerId)

                if (entry.durationMs > 0L) {
                    builder.setDurationMillis(entry.durationMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                }
                if (entry.positionMs > 0L) {
                    builder.setLastPlaybackPositionMillis(entry.positionMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                }

                val values = builder.build().toContentValues()
                val existingRowId = existingByProviderId[providerId]
                if (existingRowId != null) {
                    resolver.update(
                        TvContractCompat.buildWatchNextProgramUri(existingRowId),
                        values,
                        null,
                        null
                    )
                } else {
                    resolver.insert(TvContractCompat.WatchNextPrograms.CONTENT_URI, values)
                }
            }

            existingByProviderId.forEach { (providerId, rowId) ->
                if (providerId !in desiredProviderIds) {
                    resolver.delete(TvContractCompat.buildWatchNextProgramUri(rowId), null, null)
                }
            }

            prefs.edit().putString(KEY_LAST_WATCH_NEXT_SIG, signature).apply()
        }.onFailure { err ->
            Log.w(TAG, "syncWatchNext skipped: ${err.message}")
        }
    }

    /**
     * Records a user-dismissed preview program so CineNova respects launcher removals.
     */
    fun recordDismissedPreviewProgram(context: Context, programId: Long) {
        val appCtx = context.applicationContext
        if (!isSupportedOnDevice(appCtx) || programId <= 0L) return
        runCatching {
            val uri = TvContractCompat.buildPreviewProgramUri(programId)
            val providerId = appCtx.contentResolver.query(
                uri,
                arrayOf(TvContractCompat.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }.orEmpty()
            if (providerId.isNotBlank()) {
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val updated = prefs.getStringSet(KEY_DISMISSED_PREVIEW_IDS, emptySet()).orEmpty().toMutableSet()
                updated.add(providerId)
                prefs.edit().putStringSet(KEY_DISMISSED_PREVIEW_IDS, updated).apply()
            }
            appCtx.contentResolver.delete(uri, null, null)
        }
    }

    /**
     * Records a user-dismissed Watch Next program so CineNova does not immediately re-add it.
     */
    fun recordDismissedWatchNextProgram(context: Context, programId: Long) {
        val appCtx = context.applicationContext
        if (!isSupportedOnDevice(appCtx) || programId <= 0L) return
        runCatching {
            val uri = TvContractCompat.buildWatchNextProgramUri(programId)
            val providerId = appCtx.contentResolver.query(
                uri,
                arrayOf(TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }.orEmpty()
            if (providerId.isNotBlank()) {
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val updated = prefs.getStringSet(KEY_DISMISSED_WATCH_NEXT_IDS, emptySet()).orEmpty().toMutableSet()
                updated.add(providerId)
                prefs.edit().putStringSet(KEY_DISMISSED_WATCH_NEXT_IDS, updated).apply()
            }
            appCtx.contentResolver.delete(uri, null, null)
        }
    }

    @SuppressLint("RestrictedApi")
    private fun publishItemsToChannel(
        context: Context,
        items: List<MediaItem>,
        forceRefresh: Boolean
    ) {
        runCatching {
            val channelId = ensureDefaultChannel(context)
            if (channelId <= 0L) return

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dismissed = prefs.getStringSet(KEY_DISMISSED_PREVIEW_IDS, emptySet()).orEmpty()

            val eligible = items
                .filter { item ->
                    item.title.isNotBlank() &&
                        item.posterUrl.trim().startsWith("http", ignoreCase = true) &&
                        buildProviderId(item.source, item.id) !in dismissed
                }
                .take(MAX_CHANNEL_PROGRAMS)

            if (eligible.isEmpty()) return

            val signature = eligible.joinToString("|") {
                "${it.source}:${it.id}:${it.posterUrl.hashCode()}"
            }
            if (!forceRefresh && prefs.getString(KEY_LAST_SIGNATURE, null) == signature) {
                return
            }

            val resolver = context.contentResolver
            // Remove previous preview programs for our channel so order & posters stay fresh
            val existingIds = mutableListOf<Long>()
            resolver.query(
                TvContractCompat.PreviewPrograms.CONTENT_URI,
                PREVIEW_PROGRAM_PROJECTION,
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val progId = cursor.getLong(0)
                    val progChannelId = cursor.getLong(1)
                    if (progChannelId == channelId) {
                        existingIds += progId
                    }
                }
            }
            existingIds.forEach { progId ->
                resolver.delete(TvContractCompat.buildPreviewProgramUri(progId), null, null)
            }

            eligible.forEachIndexed { index, item ->
                val providerId = buildProviderId(item.source, item.id)
                val type = when (item.mediaType) {
                    MediaCategoryType.MOVIE -> TvContractCompat.PreviewPrograms.TYPE_MOVIE
                    else -> TvContractCompat.PreviewPrograms.TYPE_TV_SERIES
                }
                val description = buildString {
                    val parts = buildList {
                        if (item.year.isNotBlank()) add(item.year)
                        if (item.rating.isNotBlank()) add("IMDb ${item.rating}")
                        add(item.mediaType.label)
                        item.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    append(parts.joinToString(" • "))
                    if (item.description.isNotBlank()) {
                        append(" — ")
                        append(item.description.take(160))
                    }
                }

                val builder = PreviewProgram.Builder()
                    .setChannelId(channelId)
                    .setType(type)
                    .setTitle(item.title)
                    .setDescription(description.ifBlank { "Stream on CineNova" })
                    .setPosterArtUri(Uri.parse(item.posterUrl.trim()))
                    .setPosterArtAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_2_3)
                    .setIntentUri(buildWatchDeepLink(item))
                    .setInternalProviderId(providerId)
                    .setWeight(eligible.size - index)

                val yearClean = item.year.trim()
                if (yearClean.length == 4 && yearClean.all { it.isDigit() }) {
                    builder.setReleaseDate(yearClean)
                }

                val ratingVal = item.rating.trim().toDoubleOrNull()
                if (ratingVal != null && ratingVal > 0.0) {
                    val fiveStar = (ratingVal / 2.0).coerceIn(0.5, 5.0)
                    builder
                        .setReviewRatingStyle(TvContractCompat.PreviewPrograms.REVIEW_RATING_STYLE_STARS)
                        .setReviewRating(String.format(Locale.US, "%.1f", fiveStar))
                }

                resolver.insert(
                    TvContractCompat.PreviewPrograms.CONTENT_URI,
                    builder.build().toContentValues()
                )
            }

            prefs.edit().putString(KEY_LAST_SIGNATURE, signature).apply()
        }.onFailure { err ->
            Log.w(TAG, "publishItemsToChannel skipped: ${err.message}")
        }
    }

    @SuppressLint("RestrictedApi")
    private fun ensureDefaultChannel(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val resolver = context.contentResolver

        // 1. Check if our channel already exists in TvProvider
        resolver.query(
            TvContractCompat.Channels.CONTENT_URI,
            CHANNEL_PROJECTION,
            null,
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val internalId = cursor.getString(1).orEmpty()
                if (internalId == CHANNEL_INTERNAL_ID) {
                    prefs.edit().putLong(KEY_CHANNEL_ID, id).apply()
                    return id
                }
            }
        }

        // 2. Create CineNova's default preview channel
        val channel = Channel.Builder()
            .setType(TvContractCompat.Channels.TYPE_PREVIEW)
            .setDisplayName(CHANNEL_DISPLAY_NAME)
            .setDescription(CHANNEL_DESCRIPTION)
            .setAppLinkIntentUri(Uri.parse("cinenova://home"))
            .setInternalProviderId(CHANNEL_INTERNAL_ID)
            .build()

        val channelUri = resolver.insert(
            TvContractCompat.Channels.CONTENT_URI,
            channel.toContentValues()
        ) ?: return -1L

        val channelId = ContentUris.parseId(channelUri)
        if (channelId <= 0L) return -1L

        prefs.edit().putLong(KEY_CHANNEL_ID, channelId).apply()

        // 3. Attach CineNova brand icon logo to the channel
        runCatching {
            createChannelLogoBitmap(context)?.let { bmp ->
                ChannelLogoUtils.storeChannelLogo(context, channelId, bmp)
                bmp.recycle()
            }
        }

        // 4. Make CineNova's default channel immediately visible on Android TV Home Screen
        runCatching {
            TvContractCompat.requestChannelBrowsable(context, channelId)
        }

        return channelId
    }

    private fun createChannelLogoBitmap(context: Context): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return null
        val sizePx = 160
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    private fun buildCuratedChannelItems(feed: HomeFeed): List<MediaItem> {
        val pool = buildList {
            addAll(feed.banners)
            addAll(feed.trendingItems)
            feed.sections.forEach { addAll(it.items.take(6)) }
        }
        return pool
            .asSequence()
            .filter { item ->
                item.id.isNotBlank() &&
                    item.title.isNotBlank() &&
                    CinePulseJsonParser.isSafeText(item.title) &&
                    item.posterUrl.trim().startsWith("http", ignoreCase = true) &&
                    !item.source.equals("youtube", ignoreCase = true)
            }
            .distinctBy { it.title.lowercase(Locale.US).trim() }
            .take(MAX_CHANNEL_PROGRAMS)
            .toList()
    }

    private fun buildProviderId(source: String, id: String): String {
        return "cinenova:${source.lowercase(Locale.US)}:$id"
    }

    private fun buildWatchDeepLink(
        item: MediaItem,
        season: Int = 0,
        episode: Int = 0,
        resumeMs: Long = 0L
    ): Uri {
        val builder = Uri.Builder()
            .scheme("cinenova")
            .authority("watch")
            .appendQueryParameter("id", item.id)
            .appendQueryParameter("source", item.source)
            .appendQueryParameter("title", item.title)
            .appendQueryParameter("poster", item.posterUrl)
            .appendQueryParameter("backdrop", item.backdropUrl.ifBlank { item.posterUrl })
            .appendQueryParameter("type", item.mediaType.wireValue)
            .appendQueryParameter("year", item.year)
            .appendQueryParameter("rating", item.rating)
            .appendQueryParameter("detailPath", item.detailPath)
        if (season > 0) builder.appendQueryParameter("season", season.toString())
        if (episode > 0) builder.appendQueryParameter("episode", episode.toString())
        if (resumeMs > 0L) builder.appendQueryParameter("resumeMs", resumeMs.toString())
        return builder.build()
    }

    private fun saveCachedItems(context: Context, items: List<MediaItem>) {
        runCatching {
            val arr = JSONArray()
            items.take(MAX_CHANNEL_PROGRAMS).forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("posterUrl", item.posterUrl)
                        put("backdropUrl", item.backdropUrl)
                        put("mediaType", item.mediaType.wireValue)
                        put("source", item.source)
                        put("year", item.year)
                        put("rating", item.rating)
                        put("detailPath", item.detailPath)
                        put("description", item.description.take(180))
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHED_ITEMS_JSON, arr.toString())
                .apply()
        }
    }

    private fun loadCachedItems(context: Context): List<MediaItem> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CACHED_ITEMS_JSON, null)
                .orEmpty()
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val title = o.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    add(
                        MediaItem(
                            id = id,
                            title = title,
                            posterUrl = o.optString("posterUrl"),
                            backdropUrl = o.optString("backdropUrl"),
                            mediaType = MediaCategoryType.fromRaw(o.optString("mediaType")),
                            source = o.optString("source", "moviebox"),
                            year = o.optString("year"),
                            rating = o.optString("rating"),
                            detailPath = o.optString("detailPath"),
                            description = o.optString("description")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
