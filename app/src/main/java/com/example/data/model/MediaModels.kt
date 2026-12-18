package com.example.data.model

import androidx.compose.runtime.Immutable

enum class ContentSource(val apiValue: String, val label: String) {
    ALL("all", "All Servers"),
    MOVIEBOX("moviebox", "Server 1"),
    MOVIELINKBD("movielinkbd", "Server 2");

    companion object {
        fun fromApi(value: String?): ContentSource =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: ALL
    }
}

object BrandSanitizer {
    private val thirdPartyBrandRegex = Regex(
        """(?i)(?:\s*[•|·\-–—]\s*)?(?:movielink\s*bd|movielinkbd|movie\s*box|moviebox|mlbd|mbox)(?:\s*[•|·\-–—]\s*)?"""
    )
    private val extraSeparatorsRegex = Regex("""(?:\s*[•|·]\s*){2,}""")

    fun cleanText(raw: String, fallback: String = ""): String {
        val cleaned = raw
            .replace(thirdPartyBrandRegex, " ")
            .replace(extraSeparatorsRegex, " • ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '•', '|', '-', '–', '—', '·')
        return cleaned.ifBlank { fallback }
    }

    fun cleanStreamLabel(raw: String, quality: String = "HD", format: String = ""): String {
        val base = cleanText(raw)
        if (base.isNotBlank()) return base
        val q = quality.ifBlank { "HD" }
        return if (format.isNotBlank()) "$q • $format" else "$q • Original"
    }
}

enum class ContentLanguage(val code: String, val label: String) {
    EN("en", "English"),
    HI("hi", "Hindi"),
    BN("bn", "Bengali"),
    AR("ar", "Arabic"),
    FR("fr", "French"),
    ID("id", "Indonesian"),
    UR("ur", "Urdu");

    companion object {
        fun fromCode(code: String?): ContentLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

enum class MediaCategoryType(val wireValue: String, val label: String) {
    MOVIE("MOVIE", "Movie"),
    SERIES("SERIES", "Series"),
    ANIME("ANIME", "Anime"),
    DRAMA("DRAMA", "Drama"),
    SHORT("SHORT", "Short");

    companion object {
        fun fromRaw(raw: String?): MediaCategoryType {
            val lower = raw?.lowercase().orEmpty()
            return when {
                "anime" in lower -> ANIME
                "drama" in lower || "kdrama" in lower || "cdrama" in lower -> DRAMA
                "short" in lower || "reel" in lower -> SHORT
                "tv" in lower || "series" in lower || "season" in lower || "show" in lower -> SERIES
                else -> MOVIE
            }
        }
    }
}

@Immutable
data class MediaItem(
    val id: String,
    val title: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val mediaType: MediaCategoryType = MediaCategoryType.MOVIE,
    val source: String = "moviebox",
    val year: String = "",
    val rating: String = "",
    val languageBadge: String = "",
    val qualityBadge: String = "",
    val genres: List<String> = emptyList(),
    val country: String = "",
    val releaseDate: String = "",
    val bookedCount: String = "",
    val viewCountText: String = "",
    val rank: Int? = null,
    val detailPath: String = "",
    val description: String = "",
    val maxSeasonHint: Int = 0,
    val maxEpisodeHint: Int = 0,
    val hasResource: Boolean = true
)

private val mediaYearExtractRegex = Regex("""(19\d{2}|20\d{2})""")

/**
 * Extracts a 4-digit release year from [MediaItem.year], [MediaItem.releaseDate], or [MediaItem.title].
 */
fun MediaItem.extractReleaseYear(): Int {
    val fromYear = mediaYearExtractRegex.find(year)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (fromYear != null) return fromYear
    val fromDate = mediaYearExtractRegex.find(releaseDate)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (fromDate != null) return fromDate
    return mediaYearExtractRegex.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
}

/**
 * Returns today's local date as YYYY-MM-DD for filtering out future/unreleased catalog titles.
 */
fun currentDeviceDateIso(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

private val isoDateRegex = Regex("""(\d{4})-(\d{2})-(\d{2})""")
private val dmyMonthRegex = Regex("""(\d{1,2})\s+([A-Za-z]{3,9})\s+(\d{2,4})""")
private val mdyMonthRegex = Regex("""([A-Za-z]{3,9})\s+(\d{1,2}),?\s+(\d{2,4})""")

private fun monthNameToNumber(name: String): Int = when (name.take(3).lowercase(java.util.Locale.US)) {
    "jan" -> 1
    "feb" -> 2
    "mar" -> 3
    "apr" -> 4
    "may" -> 5
    "jun" -> 6
    "jul" -> 7
    "aug" -> 8
    "sep" -> 9
    "oct" -> 10
    "nov" -> 11
    "dec" -> 12
    else -> 0
}

private fun parseReleaseDateToIso(raw: String): String? {
    val cleaned = raw.trim()
    if (cleaned.isBlank()) return null
    isoDateRegex.find(cleaned)?.let { m ->
        return "${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]}"
    }
    dmyMonthRegex.find(cleaned)?.let { m ->
        val day = m.groupValues[1].toIntOrNull() ?: return null
        val month = monthNameToNumber(m.groupValues[2])
        val rawYear = m.groupValues[3].toIntOrNull() ?: return null
        val year = if (rawYear < 100) 2000 + rawYear else rawYear
        if (month in 1..12 && day in 1..31) {
            return String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
        }
    }
    mdyMonthRegex.find(cleaned)?.let { m ->
        val month = monthNameToNumber(m.groupValues[1])
        val day = m.groupValues[2].toIntOrNull() ?: return null
        val rawYear = m.groupValues[3].toIntOrNull() ?: return null
        val year = if (rawYear < 100) 2000 + rawYear else rawYear
        if (month in 1..12 && day in 1..31) {
            return String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
        }
    }
    return null
}

/**
 * Detects future/unreleased "Coming Soon" catalog entries (e.g. MovieBox items with
 * hasResource == false, scheduled theatrical releases with future dates, or pre-book
 * counters without streams) so "New Releases" only shows genuinely watchable recent titles.
 */
fun MediaItem.isUnreleasedOrUpcoming(
    upcomingKeys: Set<String> = emptySet(),
    todayIso: String = currentDeviceDateIso()
): Boolean {
    if (!hasResource) {
        return true
    }
    val normTitle = title.lowercase(java.util.Locale.US).trim()
    if (upcomingKeys.isNotEmpty() && (normTitle in upcomingKeys || id in upcomingKeys)) {
        return true
    }
    // MovieBox marks unreleased coming-soon items with pre-booking counts and no watch rating
    if (bookedCount.isNotBlank() && rating.isBlank()) {
        return true
    }
    val parsedReleaseIso = parseReleaseDateToIso(releaseDate)
    if (parsedReleaseIso != null && parsedReleaseIso > todayIso) {
        return true
    }
    val yearInt = year.trim().take(4).toIntOrNull()
    val todayYear = todayIso.take(4).toIntOrNull()
    if (yearInt != null && todayYear != null && yearInt > todayYear) {
        return true
    }
    return false
}

@Immutable
data class HomeSection(
    val id: String,
    val title: String,
    val items: List<MediaItem>,
    val categoryPath: String = "",
    val isRanked: Boolean = false,
    val isUpcoming: Boolean = false
)

@Immutable
data class SportsMatch(
    val id: String,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogo: String = "",
    val awayLogo: String = "",
    val scoreText: String = "",
    val statusText: String = "",
    val startTime: String = "",
    val isLive: Boolean = false,
    val streamUrl: String = "",
    val streamOptions: List<StreamOption> = emptyList(),
    val detailUrl: String = ""
)

@Immutable
data class HomeFeed(
    val banners: List<MediaItem> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
    val sportsMatches: List<SportsMatch> = emptyList(),
    val upcomingItems: List<MediaItem> = emptyList(),
    val trendingItems: List<MediaItem> = emptyList()
)

@Immutable
data class SeasonInfo(
    val seasonNumber: Int,
    val title: String,
    val episodes: List<EpisodeInfo>
)

@Immutable
data class EpisodeInfo(
    val season: Int,
    val episode: Int,
    val title: String,
    val thumbnailUrl: String = "",
    val durationText: String = ""
)

@Immutable
data class StreamOption(
    val id: String,
    val label: String,
    val quality: String,
    val url: String,
    val format: String = "",
    val audioLanguage: String = "",
    val sizeText: String = "",
    val headers: Map<String, String> = emptyMap()
)

@Immutable
data class CaptionTrack(
    val id: String,
    val language: String,
    val label: String,
    val url: String
)

@Immutable
data class CommentItem(
    val id: String,
    val author: String,
    val avatarUrl: String = "",
    val text: String,
    val timeText: String = "",
    val likes: Int = 0,
    val likesText: String = ""
)

@Immutable
data class CastMember(
    val id: String,
    val name: String,
    val role: String = "",
    val avatarUrl: String = ""
)

@Immutable
data class StaffDetail(
    val member: CastMember,
    val bio: String = "",
    val works: List<MediaItem> = emptyList()
)

@Immutable
data class DubOption(
    val subjectId: String,
    val label: String,
    val languageCode: String = "",
    val detailPath: String = "",
    val isCurrent: Boolean = false
)

@Immutable
data class MediaDetail(
    val item: MediaItem,
    val synopsis: String = "",
    val durationText: String = "",
    val uploadedBy: String = "",
    val resourceTitle: String = "",
    val seasonCount: Int = 0,
    val seasons: List<SeasonInfo> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val audioLanguages: List<String> = emptyList(),
    val dubs: List<DubOption> = emptyList(),
    val streams: List<StreamOption> = emptyList(),
    val captions: List<CaptionTrack> = emptyList(),
    val related: List<MediaItem> = emptyList(),
    val comments: List<CommentItem> = emptyList(),
    val totalCommentsCount: Int = 0
)

@Immutable
data class ReelItem(
    val id: String,
    val title: String,
    val description: String = "",
    val videoUrl: String,
    val posterUrl: String = "",
    val subjectId: String = "",
    val source: String = "moviebox",
    val category: String = "Reel",
    val durationText: String = "",
    val likesText: String = ""
)

@Immutable
data class CategoryChip(
    val id: String,
    val name: String,
    val path: String,
    val group: String = "Collections",
    val imageUrl: String = ""
)

data class FilterOptions(
    val genres: List<String> = listOf("Action", "Drama", "Anime", "Sci-Fi", "Thriller", "Comedy", "Romance", "Horror", "Adventure"),
    val years: List<String> = listOf("2026", "2025", "2024", "2023", "2022", "2021", "2020"),
    val categories: List<Pair<String, String>> = listOf(
        "movies" to "Movies",
        "tv" to "TV Series",
        "anime" to "Anime",
        "drama" to "Dramas"
    ),
    val platforms: List<Pair<String, String>> = listOf(
        "chorki" to "Chorki",
        "hoichoi" to "Hoichoi",
        "bongo" to "Bongo",
        "netflix" to "Netflix",
        "prime" to "Prime Video",
        "disney" to "Disney+",
        "zee5" to "ZEE5",
        "sonyliv" to "SonyLIV",
        "jiocinema" to "JioCinema",
        "hotstar" to "Hotstar",
        "appletv" to "Apple TV+",
        "max" to "Max",
        "hulu" to "Hulu",
        "viu" to "Viu",
        "crunchyroll" to "Crunchyroll",
        "paramount" to "Paramount+",
        "showmax" to "Showmax"
    )
)

data class ApiStatusInfo(
    val isOnline: Boolean,
    val statusText: String,
    val version: String = "",
    val latencyMs: Long = 0L
)
