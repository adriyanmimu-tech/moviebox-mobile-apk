package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaItem
import java.io.File
import java.security.MessageDigest
import java.util.Locale

@Entity(tableName = "watchlist")
data class WatchlistItem(
    @PrimaryKey val id: String,
    val contentId: String,
    val title: String,
    val posterUrl: String = "",
    val mediaType: String = MediaCategoryType.MOVIE.wireValue,
    val source: String = "moviebox",
    val year: String = "",
    val rating: String = "",
    val languageBadge: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = contentId.ifBlank { id },
        title = title,
        posterUrl = posterUrl,
        mediaType = MediaCategoryType.entries.firstOrNull { it.wireValue == mediaType }
            ?: MediaCategoryType.MOVIE,
        source = source,
        year = year,
        rating = rating,
        languageBadge = languageBadge
    )
}

@Entity(tableName = "watch_history")
data class WatchHistoryItem(
    @PrimaryKey val id: String,
    val contentId: String,
    val title: String,
    val posterUrl: String = "",
    val mediaType: String = MediaCategoryType.MOVIE.wireValue,
    val source: String = "moviebox",
    val season: Int = 1,
    val episode: Int = 1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun toMediaItem(): MediaItem = MediaItem(
        id = contentId.ifBlank { id },
        title = title,
        posterUrl = posterUrl,
        mediaType = MediaCategoryType.entries.firstOrNull { it.wireValue == mediaType }
            ?: MediaCategoryType.MOVIE,
        source = source
    )
}

@Entity(tableName = "upcoming_reminders")
data class UpcomingReminder(
    @PrimaryKey val id: String,
    val contentId: String,
    val title: String,
    val posterUrl: String = "",
    val releaseDate: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object DownloadStatus {
    const val QUEUED = "QUEUED"
    const val DOWNLOADING = "DOWNLOADING"
    const val PAUSED = "PAUSED"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
}

@Entity(tableName = "downloads")
data class DownloadedMediaItem(
    @PrimaryKey val id: String,
    val contentId: String,
    val title: String,
    val posterUrl: String = "",
    val mediaType: String = MediaCategoryType.MOVIE.wireValue,
    val source: String = "moviebox",
    val season: Int = 0,
    val episode: Int = 0,
    val quality: String = "720p",
    val format: String = "MP4",
    val streamUrl: String = "",
    val refererHeader: String = "",
    val localFilePath: String = "",
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String = DownloadStatus.QUEUED,
    val errorMessage: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isCompleted: Boolean
        get() = status == DownloadStatus.COMPLETED && localFilePath.isNotBlank() && File(localFilePath).exists()

    val isActive: Boolean
        get() = status == DownloadStatus.QUEUED || status == DownloadStatus.DOWNLOADING

    val progressFraction: Float
        get() = when {
            status == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    val episodeLabel: String
        get() = if (season > 0 && episode > 0) {
            "S${season.toString().padStart(2, '0')} E${episode.toString().padStart(2, '0')}"
        } else {
            "Full Movie"
        }

    val sizeSummary: String
        get() = when {
            status == DownloadStatus.COMPLETED -> {
                val actualBytes = localFilePath.takeIf { it.isNotBlank() }?.let { File(it).length() } ?: 0L
                val bytes = if (actualBytes > 0L) actualBytes else totalBytes.coerceAtLeast(downloadedBytes)
                formatBytesDisplay(bytes)
            }
            totalBytes > 0L -> "${formatBytesDisplay(downloadedBytes)} / ${formatBytesDisplay(totalBytes)}"
            downloadedBytes > 0L -> formatBytesDisplay(downloadedBytes)
            else -> "Preparing…"
        }

    fun toMediaItem(): MediaItem = MediaItem(
        id = contentId.ifBlank { id },
        title = title,
        posterUrl = posterUrl,
        backdropUrl = posterUrl,
        mediaType = MediaCategoryType.entries.firstOrNull { it.wireValue == mediaType }
            ?: MediaCategoryType.MOVIE,
        source = source,
        qualityBadge = quality
    )
}

/**
 * Produces a deterministic, safe local Room primary key for a media item.
 */
fun sanitizeLocalDocId(rawId: String, fallbackTitle: String = ""): String {
    val base = rawId.ifBlank { fallbackTitle }.trim()
    val cleaned = base.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
        .take(96)
    if (cleaned.isNotBlank()) return cleaned
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(base.ifBlank { "item" }.toByteArray())
        .joinToString("") { "%02x".format(it) }
    return "cp_${digest.take(24)}"
}

/**
 * Deterministic download ID for a movie or a specific series episode.
 */
fun buildDownloadId(contentId: String, title: String, isMovie: Boolean, season: Int, episode: Int): String {
    val base = sanitizeLocalDocId(contentId, title).take(64)
    return if (isMovie) {
        "${base}_movie"
    } else {
        "${base}_s${season.coerceAtLeast(1)}_e${episode.coerceAtLeast(1)}"
    }
}

fun formatBytesDisplay(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
