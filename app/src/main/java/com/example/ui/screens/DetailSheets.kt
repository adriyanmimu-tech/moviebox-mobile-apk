package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.BrandSanitizer
import com.example.data.model.CastMember
import com.example.data.model.DubOption
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.SeasonInfo
import com.example.data.model.StaffDetail
import com.example.data.model.StreamOption
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.PosterCard
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.UiState

@Composable
internal fun ResourceInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "About Resources",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "Resources show the media stream, audio dub, and resolution currently loaded for playback. Use the Quality or Audio selector to switch anytime.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp))
            ) {
                Text("Got it", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreamQualitySheet(
    streams: List<StreamOption>,
    selectedStream: StreamOption?,
    onSelectStream: (StreamOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("select_quality_sheet")
        ) {
            SheetHeaderRow(title = "Select Stream Quality", onClose = onDismiss)
            HorizontalDivider(color = GlassSoftRim, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                streams.forEach { opt ->
                    val isSelected = selectedStream?.url == opt.url
                    val cleanLabel = BrandSanitizer.cleanStreamLabel(
                        raw = opt.label,
                        quality = opt.quality,
                        format = opt.format
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ObsidianSurfaceVariant else ObsidianCard)
                            .border(
                                width = 0.85.dp,
                                color = if (isSelected) PureWhite.copy(alpha = 0.55f) else GlassSoftRim,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectStream(opt)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isSelected) PureWhite else ObsidianSurface)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = opt.quality.ifBlank { "HD" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isSelected) OnPureWhite else PureWhite
                                )
                            }
                            Column {
                                Text(
                                    text = cleanLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) PureWhite else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOf(opt.format, opt.audioLanguage, opt.sizeText)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected quality",
                                tint = PureWhite,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguageDubSheet(
    dubs: List<DubOption>,
    onSelectDub: (DubOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
                .testTag("select_language_sheet")
        ) {
            SheetHeaderRow(
                title = "Select language",
                closeTestTag = "close_select_language_sheet",
                onClose = onDismiss
            )
            HorizontalDivider(color = GlassSoftRim, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                dubs.forEach { dub ->
                    val isSelected = dub.isCurrent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ObsidianSurfaceVariant else ObsidianCard)
                            .border(
                                width = 0.85.dp,
                                color = if (isSelected) PureWhite.copy(alpha = 0.55f) else GlassSoftRim,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                if (!isSelected) onSelectDub(dub)
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("dub_option_${dub.label.lowercase().replace(" ", "_")}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dub.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp
                            ),
                            color = if (isSelected) PureWhite else TextPrimary
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected language",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeasonPickerSheet(
    seasons: List<SeasonInfo>,
    selectedSeason: Int,
    onSelectSeason: (SeasonInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
                .testTag("select_season_sheet")
        ) {
            SheetHeaderRow(
                title = "Select season (${seasons.size})",
                closeTestTag = "close_select_season_sheet",
                onClose = onDismiss
            )
            HorizontalDivider(color = GlassSoftRim, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                seasons.forEach { se ->
                    val isSelected = se.seasonNumber == selectedSeason
                    val paddedTitle = formatSeasonTitle(se)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ObsidianSurfaceVariant else ObsidianCard)
                            .border(
                                width = 0.85.dp,
                                color = if (isSelected) PureWhite.copy(alpha = 0.55f) else GlassSoftRim,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                if (!isSelected) onSelectSeason(se)
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("season_option_${se.seasonNumber}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = paddedTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp
                                ),
                                color = if (isSelected) PureWhite else TextPrimary
                            )
                            Text(
                                text = "• ${se.episodes.size} Ep${if (se.episodes.size != 1) "s" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) PureWhite.copy(alpha = 0.82f) else TextSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected season",
                                tint = PureWhite,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadQualitySheet(
    title: String,
    isMovie: Boolean,
    season: Int,
    episode: Int,
    isStreamLoading: Boolean,
    downloadableStreams: List<StreamOption>,
    onDownloadStream: (StreamOption) -> Unit,
    onRetryStream: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Download for Offline",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            val epLabel = if (isMovie) "Full Movie" else "Season $season • Episode $episode"
            Text(
                text = "$title ($epLabel)",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            when {
                isStreamLoading && downloadableStreams.isEmpty() -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Loading available video qualities…", color = TextSecondary)
                    }
                }

                downloadableStreams.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No direct MP4 stream loaded yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Refresh Stream to fetch downloadable MP4 resolutions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PureWhite)
                                    .clickable {
                                        onDismiss()
                                        onRetryStream()
                                    }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Refresh Stream",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnPureWhite
                                )
                            }
                        }
                    }
                }

                else -> {
                    downloadableStreams.forEach { opt ->
                        val qualityTag = when {
                            opt.quality.contains("2160", ignoreCase = true) || opt.quality.contains("4k", ignoreCase = true) -> "4K Ultra HD • Sharpest"
                            opt.quality.contains("1080", ignoreCase = true) -> "Full HD • Sharp"
                            opt.quality.contains("720", ignoreCase = true) -> "HD • Recommended"
                            opt.quality.contains("480", ignoreCase = true) -> "Balanced • Fast"
                            opt.quality.contains("360", ignoreCase = true) -> "Data Saver"
                            else -> "Direct MP4"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .border(0.9.dp, GlassSoftRim, RoundedCornerShape(14.dp))
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismiss()
                                    onDownloadStream(opt)
                                }
                                .testTag("download_quality_${opt.quality}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(ObsidianSurfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = opt.quality.ifBlank { "HD" },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                    }
                                    Column {
                                        val cleanDownloadLabel = BrandSanitizer.cleanStreamLabel(
                                            raw = opt.label,
                                            quality = opt.quality,
                                            format = opt.format
                                        )
                                        Text(
                                            text = cleanDownloadLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(qualityTag)
                                                if (opt.sizeText.isNotBlank()) append(" • ${opt.sizeText}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = CinedorIcons.Download,
                                    contentDescription = "Download ${opt.quality}",
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StaffProfileSheet(
    staffState: UiState<StaffDetail>,
    onOpenRelated: (MediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            when (staffState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PureWhite)
                    }
                }

                is UiState.Error -> {
                    Text(
                        text = staffState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }

                is UiState.Success -> {
                    val staff = staffState.data
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(ObsidianCard),
                            contentAlignment = Alignment.Center
                        ) {
                            if (staff.member.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = staff.member.avatarUrl,
                                    contentDescription = staff.member.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = staff.member.name.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = staff.member.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            if (staff.member.role.isNotBlank()) {
                                Text(
                                    text = staff.member.role,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (staff.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = staff.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Known For",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (staff.works.isEmpty()) {
                        Text(
                            text = "No filmography titles found yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            itemsIndexed(
                                staff.works.take(12),
                                key = { idx, work -> "work_${work.source}_${work.id}_$idx" }
                            ) { _, work ->
                                PosterCard(
                                    item = work,
                                    cardWidth = 114.dp,
                                    onClick = {
                                        onDismiss()
                                        onOpenRelated(work)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetHeaderRow(
    title: String,
    closeTestTag: String? = null,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = TextPrimary
        )
        IconButton(
            onClick = onClose,
            modifier = if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MediaInfoSheet(
    displayItem: MediaItem,
    detail: MediaDetail?,
    isLoadingDetail: Boolean,
    onOpenStaff: (CastMember) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPosterZoom by remember { mutableStateOf(false) }

    val resolvedItem = detail?.item ?: displayItem
    val posterUrl = resolvedItem.posterUrl.ifBlank { displayItem.posterUrl }.ifBlank { resolvedItem.backdropUrl }
    val synopsis = detail?.synopsis?.ifBlank { resolvedItem.description }?.ifBlank { displayItem.description }.orEmpty()
    val cast = detail?.cast.orEmpty()
    val metaParts = remember(resolvedItem, displayItem) {
        buildList {
            resolvedItem.year.ifBlank { displayItem.year }.takeIf { it.isNotBlank() }?.let { add(it) }
            resolvedItem.country.ifBlank { displayItem.country }.takeIf { it.isNotBlank() }?.let { add(it) }
            val genres = resolvedItem.genres.ifEmpty { displayItem.genres }.filter { it.isNotBlank() }
            if (genres.isNotEmpty()) add(genres.take(3).joinToString(", "))
        }
    }
    val ratingText = resolvedItem.rating.ifBlank { displayItem.rating }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBackground,
        contentColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp)
                .testTag("media_info_sheet")
        ) {
            // Top Poster + Title + Gold Rating + Close Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 78.dp, height = 108.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                        .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                        .clickable(enabled = posterUrl.isNotBlank()) { showPosterZoom = true }
                        .testTag("media_info_poster_zoom")
                ) {
                    CinedorPosterImage(
                        primaryUrl = posterUrl,
                        fallbackUrl = resolvedItem.backdropUrl,
                        title = resolvedItem.title,
                        targetWidthPx = 280,
                        targetHeightPx = 400,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (posterUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Zoom poster",
                                tint = PureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = resolvedItem.title.ifBlank { displayItem.title },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                lineHeight = 24.sp
                            ),
                            color = PureWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("media_info_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close info",
                                tint = TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = CinedorIcons.Movie,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        if (ratingText.isNotBlank()) {
                            Text(
                                text = "|",
                                style = MaterialTheme.typography.labelMedium,
                                color = ObsidianBorder
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = CinemaGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = ratingText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                color = CinemaGold
                            )
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = "|",
                                style = MaterialTheme.typography.labelMedium,
                                color = ObsidianBorder
                            )
                            Text(
                                text = metaParts.joinToString(" | "),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                ),
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Info Synopsis Section
            Text(
                text = "Info",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = PureWhite
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoadingDetail && synopsis.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        color = CinemaRed,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Loading story & cast info…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                Text(
                    text = synopsis.ifBlank {
                        metaParts.joinToString(" • ").ifBlank { "No synopsis available yet for this title." }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp
                    ),
                    color = TextSecondary
                )
            }

            // Starring (N) 4-Column Portrait Cast Grid (matching reference screenshot)
            if (cast.isNotEmpty()) {
                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = "Starring (${cast.size})",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    ),
                    color = PureWhite
                )

                Spacer(modifier = Modifier.height(14.dp))

                val castRows = remember(cast) { cast.chunked(4) }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    castRows.forEach { rowMembers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowMembers.forEach { member ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                        .clickable { onOpenStaff(member) }
                                        .testTag("info_cast_${member.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.74f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ObsidianCard)
                                            .border(0.8.dp, ObsidianBorder, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (member.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = member.avatarUrl,
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = TextMuted.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(30.dp)
                                                )
                                                Text(
                                                    text = member.name.take(2).uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TextMuted
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            lineHeight = 15.5.sp
                                        ),
                                        color = PureWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val roleLabel = member.role.trim().ifBlank { "Cast" }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = roleLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp
                                        ),
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(4 - rowMembers.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPosterZoom && posterUrl.isNotBlank()) {
        Dialog(
            onDismissRequest = { showPosterZoom = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showPosterZoom = false }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CinedorPosterImage(
                    primaryUrl = posterUrl,
                    fallbackUrl = resolvedItem.backdropUrl,
                    title = resolvedItem.title,
                    targetWidthPx = 900,
                    targetHeightPx = 1350,
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(0.67f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                )
            }
        }
    }
}

internal fun formatSeasonTitle(season: SeasonInfo): String {
    val raw = season.title.trim()
    val num = Regex("^Season\\s+(\\d+)$", RegexOption.IGNORE_CASE)
        .find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
    return if (num != null) {
        "Season ${num.toString().padStart(2, '0')}"
    } else {
        raw.ifBlank { "Season ${season.seasonNumber.toString().padStart(2, '0')}" }
    }
}
