package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedMediaItem
import com.example.data.local.buildDownloadId
import com.example.data.model.CaptionTrack
import com.example.data.model.CastMember
import com.example.data.model.CommentItem
import com.example.data.model.DubOption
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.SeasonInfo
import com.example.data.model.StreamOption
import com.example.data.remote.BanglaSubtitleEngine
import com.example.data.remote.YouTubeFeedClient
import com.example.data.remote.CinePulseJsonParser
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.isAndroidTvDevice
import com.example.ui.components.tvFocusHighlight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldTinted
import com.example.ui.theme.BrandEmeraldTintedEnd
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaTintedSurface
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.HotBadgeRed
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.components.formatPlayerTime
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGold
import com.example.ui.theme.VipGoldLight
import com.example.ui.theme.VipGoldOnPill
import com.example.ui.theme.VipGoldSurface
import com.example.ui.viewmodel.DetailUiState

@Composable
internal fun DetailHeaderMetaSection(
    displayItem: MediaItem,
    detail: MediaDetail?,
    infoExpanded: Boolean,
    onToggleInfo: () -> Unit,
    isInWatchlist: Boolean,
    isSportsLiveItem: Boolean,
    isYouTubeItem: Boolean = false,
    isTvDevice: Boolean = false,
    isPlayingOfflineNow: Boolean,
    currentDownloadRecord: DownloadedMediaItem?,
    captions: List<CaptionTrack>,
    selectedCaption: CaptionTrack?,
    isTranslatingBangla: Boolean = false,
    resumePositionMs: Long = 0L,
    onResumeFromPrevious: () -> Unit = {},
    onStartOver: () -> Unit = {},
    onToggleWatchlist: () -> Unit,
    onToggleFullscreen: () -> Unit = {},
    onShare: () -> Unit,
    onDownloadClick: () -> Unit,
    onViewDownloads: () -> Unit,
    onRetryStream: () -> Unit,
    onToggleSubtitlesPanel: () -> Unit,
    onOpenAddSubtitle: () -> Unit = {},
    onOpenStaff: (CastMember) -> Unit
) {
    val isDownloadDone = currentDownloadRecord?.status == DownloadStatus.COMPLETED &&
        currentDownloadRecord.localFilePath.isNotBlank()
    val isDownloadActive = currentDownloadRecord?.isActive == true
    val haptics = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        // Clean MovieBox title header (no vertical bar) + muted gray Info >
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayItem.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.5.sp,
                    lineHeight = 24.sp,
                    letterSpacing = (-0.3).sp
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .tvFocusHighlight(RoundedCornerShape(10.dp), BrandEmerald)
                    .clickable(onClick = onToggleInfo)
                    .padding(start = 8.dp, end = 2.dp)
            ) {
                Text(
                    text = "Info",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp
                    ),
                    color = TextSecondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Toggle info",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Movie/TV icon + Gold Star Rating + Pipe-Separated Metadata
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (displayItem.mediaType == MediaCategoryType.SERIES || displayItem.mediaType == MediaCategoryType.ANIME) {
                    CinedorIcons.LiveTv
                } else {
                    CinedorIcons.Movie
                },
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            if (displayItem.rating.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = displayItem.rating,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = CinemaGold
                    )
                }
            }
            val metaTail = buildList {
                if (displayItem.year.isNotBlank()) add(displayItem.year)
                if (displayItem.country.isNotBlank()) add(displayItem.country)
                if (displayItem.genres.isNotEmpty()) {
                    add(displayItem.genres.filter { it.isNotBlank() }.take(3).joinToString(", "))
                }
                val seasonCount = maxOf(detail?.seasons?.size ?: 0, detail?.seasonCount ?: 0)
                if (seasonCount > 0) {
                    add("$seasonCount ${if (seasonCount > 1) "seasons" else "season"}")
                } else if (detail?.durationText?.isNotBlank() == true) {
                    add(detail.durationText)
                }
                if (displayItem.viewCountText.isNotBlank()) add(displayItem.viewCountText)
            }
            if (metaTail.isNotEmpty()) {
                Text(
                    text = "| " + metaTail.joinToString(" | "),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        @Suppress("UNUSED_VARIABLE")
        val unusedInfoState = infoExpanded to onOpenStaff

        if (isTvDevice && resumePositionMs >= 10_000L && !isSportsLiveItem) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CinemaRed,
                    onClick = onResumeFromPrevious,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(14.dp), PureWhite)
                        .testTag("detail_resume_previous_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume playback",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Resume ${formatPlayerTime(resumePositionMs)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    onClick = onStartOver,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(14.dp), CinemaRed)
                        .testTag("detail_start_over_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Start over from beginning",
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Start Over",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = PureWhite,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isTvDevice) {
            // Android TV: Preserve classic 2-row D-pad action layout (Wishlist/Share/Download + Subtitles/Server/Fullscreen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiumActionPill(
                    icon = if (isInWatchlist) CinedorIcons.Bookmark else CinedorIcons.BookmarkBorder,
                    label = if (isInWatchlist) "Saved" else "Wishlist",
                    active = isInWatchlist,
                    compact = false,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleWatchlist()
                    },
                    testTag = "detail_watchlist_button",
                    modifier = Modifier.weight(1f)
                )
                PremiumActionPill(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.share),
                    active = false,
                    compact = false,
                    onClick = onShare,
                    testTag = "detail_share_button",
                    modifier = Modifier.weight(1f)
                )
                if (!isSportsLiveItem && !isYouTubeItem) {
                    val dlLabel = when {
                        isDownloadDone -> "Vault"
                        isDownloadActive -> "${currentDownloadRecord?.progressPercent ?: 0}%"
                        else -> stringResource(R.string.detail_download)
                    }
                    PremiumActionPill(
                        icon = if (isDownloadDone) CinedorIcons.DownloadDone else CinedorIcons.Download,
                        label = dlLabel,
                        active = isDownloadDone || isDownloadActive,
                        compact = false,
                        onClick = if (isDownloadDone) onViewDownloads else onDownloadClick,
                        testTag = "detail_download_pill",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isYouTubeItem) {
                    val ccPillLabel = when {
                        isTranslatingBangla -> "বাংলা…"
                        selectedCaption != null -> "CC On"
                        else -> "Subtitles"
                    }
                    CompactUtilityPill(
                        icon = CinedorIcons.ClosedCaption,
                        label = ccPillLabel,
                        active = selectedCaption != null || isTranslatingBangla,
                        onClick = onToggleSubtitlesPanel,
                        testTag = "detail_subtitles_toggle",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!isPlayingOfflineNow && !isYouTubeItem) {
                    CompactUtilityPill(
                        icon = Icons.Rounded.Refresh,
                        label = if (isSportsLiveItem) "Refresh" else "Server",
                        active = false,
                        onClick = onRetryStream,
                        testTag = "detail_refresh_stream",
                        modifier = Modifier.weight(1f)
                    )
                }
                CompactUtilityPill(
                    icon = CinedorIcons.Fullscreen,
                    label = "Fullscreen",
                    active = false,
                    onClick = onToggleFullscreen,
                    testTag = "detail_fullscreen_action",
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            // Mobile ONLY: MovieBox full-capsule horizontal action pills (+ Add to list, Share, Warm Gold Download, Video)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiumActionPill(
                    icon = if (isInWatchlist) Icons.Rounded.Check else CinedorIcons.BookmarkBorder,
                    label = if (isInWatchlist) "In list" else "Add to list",
                    active = isInWatchlist,
                    compact = true,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleWatchlist()
                    },
                    testTag = "detail_watchlist_button"
                )
                PremiumActionPill(
                    icon = CinedorIcons.ShareForward,
                    label = stringResource(R.string.share),
                    active = false,
                    compact = true,
                    onClick = onShare,
                    testTag = "detail_share_button"
                )
                if (!isSportsLiveItem && !isYouTubeItem) {
                    val dlLabel = when {
                        isDownloadDone -> "Saved"
                        isDownloadActive -> "${currentDownloadRecord?.progressPercent ?: 0}%"
                        else -> stringResource(R.string.detail_download)
                    }
                    PremiumActionPill(
                        icon = if (isDownloadDone) CinedorIcons.DownloadDone else CinedorIcons.CrownFilled,
                        label = dlLabel,
                        active = isDownloadDone || isDownloadActive,
                        compact = true,
                        goldAccent = true,
                        onClick = if (isDownloadDone) onViewDownloads else onDownloadClick,
                        testTag = "detail_download_pill"
                    )
                }
                if (!isYouTubeItem) {
                    val ccLabel = when {
                        isTranslatingBangla -> "বাংলা…"
                        selectedCaption != null -> "CC On"
                        else -> "Video"
                    }
                    PremiumActionPill(
                        icon = CinedorIcons.ClosedCaption,
                        label = ccLabel,
                        active = selectedCaption != null || isTranslatingBangla,
                        compact = true,
                        onClick = onToggleSubtitlesPanel,
                        testTag = "detail_subtitles_toggle"
                    )
                }
                if (!isPlayingOfflineNow && !isYouTubeItem) {
                    PremiumActionPill(
                        icon = Icons.Rounded.Refresh,
                        label = if (isSportsLiveItem) "Refresh" else "Server",
                        active = false,
                        compact = true,
                        onClick = onRetryStream,
                        testTag = "detail_refresh_stream"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailResourcesSection(
    item: MediaItem,
    state: DetailUiState,
    detail: MediaDetail?,
    downloads: List<DownloadedMediaItem>,
    isSportsLiveItem: Boolean,
    isPlayingOfflineNow: Boolean,
    subtitlesExpanded: Boolean,
    allEpisodesExpanded: Boolean,
    sportsChannelDropdownExpanded: Boolean,
    streamDialogueTranslateEnabled: Boolean = false,
    onToggleSportsDropdown: (Boolean) -> Unit,
    onOpenResourceInfo: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onOpenQualitySheet: () -> Unit,
    onOpenSeasonSheet: () -> Unit,
    onToggleAllEpisodes: () -> Unit,
    onToggleSubtitlesPanel: () -> Unit = {},
    onSelectEpisode: (Int, Int) -> Unit,
    onSelectStream: (StreamOption) -> Unit,
    onSelectCaption: (CaptionTrack?) -> Unit,
    onTranslateCaptionToBangla: (CaptionTrack) -> Unit = {},
    onToggleStreamDialogueTranslate: () -> Unit = {},
    onTranslateMovieToBangla: () -> Unit = {},
    onOpenAddSubtitle: () -> Unit = {}
) {
    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }
    val seasons = detail?.seasons.orEmpty()
    val currentSeason = seasons.firstOrNull { it.seasonNumber == state.selectedSeason }
        ?: seasons.firstOrNull()

    val availableDubs = remember(detail, item) {
        val parsed = detail?.dubs.orEmpty()
        if (parsed.isNotEmpty()) {
            parsed.map { it.copy(label = CinePulseJsonParser.sanitizeDubLabel(it.label)) }
        } else {
            listOf(
                DubOption(
                    subjectId = item.id,
                    label = CinePulseJsonParser.inferDubLabel(item.title, item.languageBadge),
                    detailPath = item.detailPath,
                    isCurrent = true
                )
            )
        }
    }
    val activeDub = availableDubs.firstOrNull { it.isCurrent } ?: availableDubs.first()

    // Open OLED Resources layout (no heavy outer box, matching reference screenshot)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isSportsLiveItem) "Live Channels" else "Resources",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = PureWhite
            )
            Spacer(modifier = Modifier.width(8.dp))
            val resourceSubtitle = when {
                isSportsLiveItem -> "Live Feed"
                isPlayingOfflineNow -> "Saved Offline"
                !detail?.uploadedBy.isNullOrBlank() -> {
                    val uploader = detail?.uploadedBy.orEmpty().trim()
                    "Uploaded by $uploader etc."
                }
                else -> "Uploaded by MovieBox HD etc."
            }
            if (resourceSubtitle.isNotBlank()) {
                Text(
                    text = resourceSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            if (!isSportsLiveItem) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Transparent)
                        .border(1.dp, TextMuted.copy(alpha = 0.7f), CircleShape)
                        .tvFocusHighlight(CircleShape)
                        .clickable(onClick = onOpenResourceInfo)
                        .testTag("detail_resources_info_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isSportsLiveItem) {
            if (state.streams.size > 1) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    PremiumResourceDropdownPill(
                        icon = CinedorIcons.GraphicEq,
                        label = state.selectedStream?.label ?: "Select Channel",
                        highlighted = true,
                        onClick = { onToggleSportsDropdown(true) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = sportsChannelDropdownExpanded,
                        onDismissRequest = { onToggleSportsDropdown(false) }
                    ) {
                        state.streams.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = opt.label,
                                        color = if (state.selectedStream?.url == opt.url) PureWhite else TextSecondary
                                    )
                                },
                                onClick = {
                                    onToggleSportsDropdown(false)
                                    onSelectStream(opt)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // Signature Dual Dropdown Pills Row (Audio Dub + Season / Unified Quality)
            val hasSeasonSelector = currentSeason != null && (seasons.size > 1 || currentSeason.episodes.isNotEmpty())
            val hasStreams = state.streams.isNotEmpty()
            val qLabel = state.selectedStream?.quality?.ifBlank { "HD" } ?: "Auto"
            val mobileQualityLabel = state.selectedStream?.let { stream ->
                val q = stream.quality.ifBlank { "HD" }
                val fmt = stream.format.trim().takeIf {
                    it.isNotBlank() && it.length <= 4 && !q.contains(it, ignoreCase = true)
                }
                if (fmt != null && q.length <= 6) "$q • $fmt" else q
            } ?: "Auto"
            val qualityPillText = if (isTvDevice) "${stringResource(R.string.detail_quality)}: $qLabel" else mobileQualityLabel
            val isYouTube = item.source.equals("youtube", ignoreCase = true) || item.id.startsWith("yt_")

            val formattedSeasonLabel = currentSeason?.let { se ->
                "Season ${se.seasonNumber.toString().padStart(2, '0')}"
            } ?: "Season 01"

            if (!isTvDevice) {
                // Exact MovieBox Mobile: clean left-aligned auto-width outlined dropdowns (English dub v | Season 01 v)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PremiumResourceDropdownPill(
                        icon = null,
                        label = activeDub.label,
                        highlighted = false,
                        compact = true,
                        onClick = onOpenLanguageSheet,
                        testTag = "detail_language_dub_button"
                    )

                    if (hasSeasonSelector && currentSeason != null) {
                        PremiumResourceDropdownPill(
                            icon = null,
                            label = formattedSeasonLabel,
                            highlighted = false,
                            compact = true,
                            onClick = onOpenSeasonSheet,
                            testTag = "detail_season_selector_button"
                        )
                    } else if (hasStreams) {
                        PremiumResourceDropdownPill(
                            icon = null,
                            label = qualityPillText,
                            highlighted = false,
                            compact = true,
                            onClick = onOpenQualitySheet,
                            testTag = "detail_quality_selector_button"
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PremiumResourceDropdownPill(
                        icon = CinedorIcons.GraphicEq,
                        label = activeDub.label,
                        highlighted = false,
                        compact = false,
                        onClick = onOpenLanguageSheet,
                        testTag = "detail_language_dub_button",
                        modifier = Modifier.weight(1f)
                    )

                    if (hasSeasonSelector && currentSeason != null) {
                        PremiumResourceDropdownPill(
                            icon = CinedorIcons.Layers,
                            label = formatSeasonTitle(currentSeason),
                            highlighted = false,
                            compact = false,
                            onClick = onOpenSeasonSheet,
                            testTag = "detail_season_selector_button",
                            modifier = Modifier.weight(1f)
                        )
                    } else if (hasStreams) {
                        PremiumResourceDropdownPill(
                            icon = CinedorIcons.HighQuality,
                            label = qualityPillText,
                            highlighted = false,
                            compact = false,
                            onClick = onOpenQualitySheet,
                            testTag = "detail_quality_selector_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val showSecondaryQuality = hasSeasonSelector && hasStreams
                if (showSecondaryQuality || !isYouTube) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showSecondaryQuality) {
                            ResourceSelectorChip(
                                icon = CinedorIcons.HighQuality,
                                label = qualityPillText,
                                highlighted = false,
                                compact = false,
                                onClick = onOpenQualitySheet,
                                testTag = "detail_quality_selector_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (!isYouTube) {
                            val ccChipLabel = when {
                                state.isTranslatingBangla -> "CC: বাংলা হচ্ছে…"
                                state.selectedCaption != null -> "CC: ${state.selectedCaption.label}"
                                else -> "CC: বাংলা / Add"
                            }
                            ResourceSelectorChip(
                                icon = CinedorIcons.ClosedCaption,
                                label = ccChipLabel,
                                highlighted = state.selectedCaption != null || state.isTranslatingBangla,
                                compact = false,
                                onClick = onToggleSubtitlesPanel,
                                testTag = "detail_resources_subtitle_chip",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        val isYouTubeItem = item.source.equals("youtube", ignoreCase = true) || item.id.startsWith("yt_")
        AnimatedVisibility(visible = subtitlesExpanded && !isYouTubeItem) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.isTranslatingBangla) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianCard)
                            .border(0.75.dp, GlassHairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = state.subtitleStatusMessage ?: "বাংলা সাবটাইটেল অনুবাদ হচ্ছে…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PureWhite
                        )
                    }
                } else if (!state.subtitleStatusMessage.isNullOrBlank()) {
                    Text(
                        text = state.subtitleStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = onOpenAddSubtitle,
                        label = { Text("+ Add Subtitle", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = PureWhite
                        ),
                        modifier = Modifier.testTag("detail_add_subtitle_chip")
                    )

                    val activeTrack = state.selectedCaption
                    if (activeTrack != null &&
                        !BanglaSubtitleEngine.isVerifiedAutoBanglaTrack(activeTrack) &&
                        !state.isTranslatingBangla
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { onTranslateCaptionToBangla(activeTrack) },
                            leadingIcon = {
                                Icon(
                                    imageVector = CinedorIcons.Translate,
                                    contentDescription = null,
                                    tint = OnPureWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "বাংলা অনুবাদ করুন",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PureWhite,
                                labelColor = OnPureWhite
                            ),
                            modifier = Modifier.testTag("detail_translate_bangla_chip")
                        )
                    }

                    FilterChip(
                        selected = streamDialogueTranslateEnabled,
                        onClick = onTranslateMovieToBangla,
                        leadingIcon = {
                            Icon(
                                imageVector = CinedorIcons.Translate,
                                contentDescription = null,
                                tint = if (streamDialogueTranslateEnabled) LiveEmerald else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "সংলাপ অনুবাদ → বাংলা",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LiveEmerald.copy(alpha = 0.18f),
                            selectedLabelColor = LiveEmerald,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("detail_movie_translate_bangla_chip")
                    )

                    FilterChip(
                        selected = streamDialogueTranslateEnabled,
                        onClick = onToggleStreamDialogueTranslate,
                        label = {
                            Text(
                                text = if (streamDialogueTranslateEnabled) "অটো লাইভ বাংলা ON" else "অটো লাইভ বাংলা OFF",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PureWhite,
                            selectedLabelColor = OnPureWhite,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("detail_stream_live_bangla_chip")
                    )

                    FilterChip(
                        selected = state.selectedCaption == null,
                        onClick = { onSelectCaption(null) },
                        label = { Text("Off", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PureWhite,
                            selectedLabelColor = OnPureWhite,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("detail_subtitle_off_chip")
                    )

                    state.captions.forEach { track ->
                        FilterChip(
                            selected = state.selectedCaption?.url == track.url,
                            onClick = { onSelectCaption(track) },
                            label = { Text(track.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureWhite,
                                selectedLabelColor = OnPureWhite,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                if (state.captions.isEmpty() && !state.isTranslatingBangla) {
                    Text(
                        text = "যেকোনো বিদেশি ভাষা বা এমবেডেড সাবটাইটেল স্বয়ংক্রিয়ভাবে বাংলায় রূপান্তর হয় • চাইলে + Add Subtitle দিন।",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        // Full-width dark bordered Movie Resource Bar (shown for single movies matching MovieBox video 00:52)
        if (!isSportsLiveItem && (currentSeason == null || currentSeason.episodes.isEmpty())) {
            Spacer(modifier = Modifier.height(10.dp))
            val displayItemForResource = detail?.item ?: item
            val baseResTitle = detail?.resourceTitle?.takeIf { it.isNotBlank() }
                ?: displayItemForResource.title
            val qualTag = state.selectedStream?.quality?.takeIf { it.isNotBlank() }
                ?: displayItemForResource.qualityBadge.takeIf { it.isNotBlank() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(0.85.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("detail_original_resource_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = baseResTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(activeDub.label, qualTag, state.selectedStream?.format).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.streams.size > 1) {
                    Text(
                        text = "Switch",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianSurfaceVariant)
                            .border(0.6.dp, GlassSoftRim, RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenQualitySheet)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Episodes Strip (All + 01, 02, 03, 04...) — exact MovieBox emerald-teal selected square tile
        if (currentSeason != null && currentSeason.episodes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "ep_all_tile") {
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (allEpisodesExpanded) BrandEmeraldTinted else Color(0xFF212328))
                            .tvFocusHighlight(RoundedCornerShape(8.dp), BrandEmerald)
                            .clickable(onClick = onToggleAllEpisodes)
                            .testTag("episodes_all_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.5.sp
                            ),
                            color = if (allEpisodesExpanded) BrandEmerald else PureWhite
                        )
                    }
                }
                itemsIndexed(
                    currentSeason.episodes,
                    key = { idx, ep -> "ep_${ep.season}_${ep.episode}_$idx" }
                ) { _, ep ->
                    val selected = state.selectedSeason == ep.season && state.selectedEpisode == ep.episode
                    val epDownloadId = buildDownloadId(item.id, item.title, false, ep.season, ep.episode)
                    val epDownloaded = downloads.any { it.id == epDownloadId && it.status == DownloadStatus.COMPLETED }
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected) {
                                    Brush.linearGradient(listOf(Color(0xFF0F4938), Color(0xFF112420)))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF212328), Color(0xFF212328)))
                                }
                            )
                            .tvFocusHighlight(RoundedCornerShape(8.dp), if (selected) PureWhite else BrandEmerald)
                            .clickable { onSelectEpisode(ep.season, ep.episode) }
                            .testTag("episode_chip_${ep.season}_${ep.episode}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ep.episode.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp
                            ),
                            color = if (selected) BrandEmerald else TextSecondary
                        )
                        if (epDownloaded) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(BrandEmerald)
                            )
                        } else if (!selected && ep.episode >= 3) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomStart = 6.dp))
                                    .background(Color(0xFFF5DE96))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.CrownFilled,
                                    contentDescription = null,
                                    tint = Color(0xFF1A1508),
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = allEpisodesExpanded) {
                val allEps = currentSeason.episodes
                val chunkSize = 50
                val needsRanges = allEps.size > 60
                val initialRangeIdx = remember(currentSeason.seasonNumber, state.selectedEpisode, allEps.size) {
                    if (!needsRanges) 0
                    else {
                        val pos = allEps.indexOfFirst { it.episode == state.selectedEpisode }.coerceAtLeast(0)
                        pos / chunkSize
                    }
                }
                var selectedRangeIdx by remember(currentSeason.seasonNumber, allEps.size) {
                    mutableIntStateOf(initialRangeIdx)
                }
                val rangeChunks = remember(allEps) {
                    if (needsRanges) allEps.chunked(chunkSize) else listOf(allEps)
                }
                val safeRangeIdx = selectedRangeIdx.coerceIn(0, (rangeChunks.size - 1).coerceAtLeast(0))
                val visibleEps = rangeChunks.getOrNull(safeRangeIdx).orEmpty()
                val hasRichMetadata = remember(visibleEps) {
                    visibleEps.any {
                        it.title.isNotBlank() || it.thumbnailUrl.isNotBlank() || it.durationText.isNotBlank()
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatSeasonTitle(currentSeason)} • ${allEps.size} Episodes",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextSecondary
                    )
                    if (needsRanges) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rangeChunks.forEachIndexed { rIdx, chunk ->
                                val firstNo = chunk.firstOrNull()?.episode ?: (rIdx * chunkSize + 1)
                                val lastNo = chunk.lastOrNull()?.episode ?: ((rIdx + 1) * chunkSize)
                                val activeRange = rIdx == safeRangeIdx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (activeRange) CinemaTintedSurface else ObsidianCard,
                                    onClick = { selectedRangeIdx = rIdx },
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (activeRange) 1.3.dp else 1.dp,
                                            color = if (activeRange) CinemaRed else ObsidianBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                ) {
                                    Text(
                                        text = "$firstNo–$lastNo",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (activeRange) PureWhite else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (hasRichMetadata) {
                        visibleEps.forEach { ep ->
                            val selected = state.selectedSeason == ep.season && state.selectedEpisode == ep.episode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) CinemaTintedSurface else ObsidianCard)
                                    .border(
                                        width = if (selected) 1.3.dp else 1.dp,
                                        color = if (selected) CinemaRed else ObsidianBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectEpisode(ep.season, ep.episode)
                                        onToggleAllEpisodes()
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ep.thumbnailUrl.isNotBlank()) {
                                    CinedorPosterImage(
                                        primaryUrl = ep.thumbnailUrl,
                                        title = ep.title,
                                        targetWidthPx = 180,
                                        targetHeightPx = 110,
                                        showTitleOnError = false,
                                        modifier = Modifier
                                            .size(width = 88.dp, height = 52.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ep.title.ifBlank { "Episode ${ep.episode}" },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) PureWhite else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = listOfNotNull(
                                        "EP ${ep.episode.toString().padStart(2, '0')}",
                                        ep.durationText.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Playing",
                                        tint = CinemaRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        visibleEps.chunked(5).forEach { rowEps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowEps.forEach { ep ->
                                    val selected = state.selectedSeason == ep.season && state.selectedEpisode == ep.episode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) CinemaTintedSurface else ObsidianCard)
                                            .border(
                                                width = if (selected) 1.4.dp else 1.dp,
                                                color = if (selected) CinemaRed else ObsidianBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onSelectEpisode(ep.season, ep.episode)
                                                onToggleAllEpisodes()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ep.episode.toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                            ),
                                            color = if (selected) PureWhite else TextSecondary
                                        )
                                    }
                                }
                                repeat(5 - rowEps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailBottomTabsHeader(
    selectedBottomTab: Int,
    totalCommentCount: Int,
    onSelectTab: (Int) -> Unit
) {
    Spacer(modifier = Modifier.height(14.dp))
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .tvFocusHighlight(RoundedCornerShape(8.dp))
                    .clickable { onSelectTab(0) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.detail_related),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (selectedBottomTab == 0) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 16.5.sp
                    ),
                    color = if (selectedBottomTab == 0) PureWhite else TextSecondary
                )
                Spacer(modifier = Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (selectedBottomTab == 0) PureWhite else Color.Transparent)
                )
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .tvFocusHighlight(RoundedCornerShape(8.dp))
                    .clickable { onSelectTab(1) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    val countLabel = when {
                        totalCommentCount >= 1000 -> YouTubeFeedClient.formatCompactCount(totalCommentCount.toLong())
                        totalCommentCount >= 100 -> "99+"
                        else -> totalCommentCount.toString()
                    }
                    Text(
                        text = "${stringResource(R.string.detail_comments)}($countLabel)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (selectedBottomTab == 1) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 16.5.sp
                        ),
                        color = if (selectedBottomTab == 1) PureWhite else TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (selectedBottomTab == 1) PureWhite else Color.Transparent)
                )
            }
        }
        HorizontalDivider(color = GlassSoftRim.copy(alpha = 0.6f))
    }
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
internal fun FloatingDownloadCta(
    isPlayingOfflineNow: Boolean,
    currentDownloadRecord: DownloadedMediaItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val floatingIsDownloading = currentDownloadRecord?.isActive == true
    val floatingIsCompleted = currentDownloadRecord?.status == DownloadStatus.COMPLETED &&
        currentDownloadRecord.localFilePath.isNotBlank()

    // Exact MovieBox Warm Cream-Gold floating bottom pill with dark charcoal icon & text
    Box(
        modifier = modifier
            .padding(bottom = 16.dp)
            .shadow(elevation = 14.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(VipGoldLight, VipGold)))
            .tvFocusHighlight(CircleShape, PureWhite)
            .clickable(onClick = onClick)
            .testTag("detail_floating_download_button")
            .padding(horizontal = 32.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                isPlayingOfflineNow -> {
                    Icon(
                        imageVector = CinedorIcons.OfflinePin,
                        contentDescription = "Offline saved",
                        tint = VipGoldOnPill,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Offline Mode",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        ),
                        color = VipGoldOnPill
                    )
                }
                floatingIsDownloading -> {
                    CircularProgressIndicator(
                        color = VipGoldOnPill,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Downloading ${currentDownloadRecord?.progressPercent ?: 0}%",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        ),
                        color = VipGoldOnPill
                    )
                }
                floatingIsCompleted -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Play offline",
                        tint = VipGoldOnPill,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Play Offline",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        ),
                        color = VipGoldOnPill
                    )
                }
                else -> {
                    Icon(
                        imageVector = CinedorIcons.CrownFilled,
                        contentDescription = "Download video",
                        tint = VipGoldOnPill,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.detail_download),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = VipGoldOnPill
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumResourceDropdownPill(
    icon: ImageVector?,
    label: String,
    highlighted: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val pillRadius = if (compact) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp)
    val pillHeight = if (compact) 36.dp else 52.dp
    val bgColor = if (highlighted) BrandEmeraldTinted else Color(0xFF16171B)
    val borderColor = if (highlighted) BrandEmerald.copy(alpha = 0.72f) else Color(0xFF3A3D46)

    Box(
        modifier = modifier
            .height(pillHeight)
            .clip(pillRadius)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = pillRadius
            )
            .tvFocusHighlight(pillRadius, BrandEmerald)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = if (compact) 13.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) BrandEmerald else TextSecondary,
                    modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (compact) 13.5.sp else 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (highlighted) BrandEmerald else PureWhite,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = PureWhite.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ResourceSelectorChip(
    icon: ImageVector? = null,
    label: String,
    highlighted: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val chipRadius = if (compact) RoundedCornerShape(8.dp) else RoundedCornerShape(12.dp)
    val bgColor = if (highlighted) BrandEmeraldTinted else ObsidianCard

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (compact) Modifier.height(38.dp) else Modifier.heightIn(min = 48.dp))
            .clip(chipRadius)
            .background(bgColor)
            .border(
                width = if (highlighted) 1.dp else 0.85.dp,
                color = if (highlighted) BrandEmerald.copy(alpha = 0.72f) else ObsidianBorder,
                shape = chipRadius
            )
            .tvFocusHighlight(chipRadius, BrandEmerald)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) BrandEmerald else TextSecondary,
                    modifier = Modifier.size(if (compact) 15.dp else 16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (compact) 12.5.sp else 13.sp,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (highlighted) BrandEmerald else PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.weight(1f, fill = true))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PremiumActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    compact: Boolean = false,
    goldAccent: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val pillShape = if (compact) CircleShape else RoundedCornerShape(14.dp)
    val pillHeight = if (compact) 38.dp else 48.dp
    val bgColor = when {
        goldAccent -> Color(0xFF362F22)
        active -> Color(0xFF10382B)
        else -> Color(0xFF24262B)
    }
    val contentTint = when {
        goldAccent -> Color(0xFFF4DCA2)
        active -> BrandEmerald
        else -> PureWhite
    }

    Box(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.minimumInteractiveComponentSize())
            .height(pillHeight)
            .clip(pillShape)
            .background(bgColor)
            .tvFocusHighlight(pillShape, if (goldAccent) VipGold else BrandEmerald)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 16.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp
                ),
                color = contentTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactUtilityPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) CinemaTintedSurface else ObsidianCard,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (active) 1.1.dp else 0.9.dp,
                color = if (active) CinemaRed else ObsidianBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .tvFocusHighlight(RoundedCornerShape(12.dp), CinemaRed)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) CinemaRed else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp
                ),
                color = if (active) PureWhite else TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CommentCard(comment: CommentItem) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .border(0.65.dp, GlassSoftRim, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (comment.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = comment.avatarUrl,
                        contentDescription = comment.author,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = comment.author.take(1).uppercase().ifBlank { "C" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = comment.author,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (comment.timeText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = comment.timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = comment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                val likesLabel = comment.likesText.ifBlank {
                    if (comment.likes > 0) YouTubeFeedClient.formatCompactCount(comment.likes.toLong()) else ""
                }
                if (likesLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "♥ $likesLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
