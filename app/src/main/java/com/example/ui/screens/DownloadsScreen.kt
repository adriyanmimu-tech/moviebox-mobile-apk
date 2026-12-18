package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedMediaItem
import com.example.data.local.formatBytesDisplay
import com.example.data.model.MediaItem
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaTintedSurface
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ScrimDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DownloadsScreen(
    downloads: List<DownloadedMediaItem>,
    availableStorageBytes: Long,
    forYouRecommendations: List<MediaItem> = emptyList(),
    onPlayOffline: (DownloadedMediaItem) -> Unit,
    onPauseDownload: (String) -> Unit,
    onRetryDownload: (DownloadedMediaItem) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onClearAllDownloads: () -> Unit,
    onExploreClick: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Ready, 2=Active, 3=Paused/Failed
    var showClearConfirm by remember { mutableStateOf(false) }

    val completedCount = remember(downloads) { downloads.count { it.status == DownloadStatus.COMPLETED } }
    val activeCount = remember(downloads) { downloads.count { it.isActive } }
    val pausedOrFailedCount = remember(downloads) {
        downloads.count { it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED }
    }
    val usedBytes = remember(downloads) {
        downloads.sumOf {
            if (it.status == DownloadStatus.COMPLETED) it.totalBytes.coerceAtLeast(it.downloadedBytes) else it.downloadedBytes
        }
    }

    val filteredList = remember(downloads, selectedFilter) {
        when (selectedFilter) {
            1 -> downloads.filter { it.status == DownloadStatus.COMPLETED }
            2 -> downloads.filter { it.isActive }
            3 -> downloads.filter { it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED }
            else -> downloads
        }
    }

    val recommendedRows = remember(forYouRecommendations) {
        forYouRecommendations.take(9).chunked(3)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .testTag("downloads_screen"),
        contentPadding = PaddingValues(bottom = 88.dp)
    ) {
        item(key = "downloads_top_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                // Row 1: Bold "Downloads" (no left bar) + right emerald Browse / Clear All pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.vault_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        color = PureWhite
                    )

                    if (downloads.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF1F222A))
                                .clickable { showClearConfirm = true }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("downloads_clear_all_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CinedorIcons.DeleteSweep,
                                contentDescription = stringResource(R.string.vault_clear_all),
                                tint = ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.vault_clear_all),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                ),
                                color = ErrorRed
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF1F222A))
                                .clickable(onClick = onExploreClick)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("downloads_top_explore_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CinedorIcons.FolderCopy,
                                contentDescription = stringResource(R.string.vault_browse),
                                tint = BrandEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.vault_browse),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                ),
                                color = BrandEmerald
                            )
                        }
                    }
                }

                // Row 2: Sub-header "Downloaded" + "150.1GB available"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Downloaded",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        ),
                        color = PureWhite
                    )
                    Text(
                        text = stringResource(R.string.vault_free_storage, formatBytesDisplay(availableStorageBytes)),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = TextSecondary
                    )
                }
            }
        }

        // Smart Storage Analytics Card (when vault has items)
        if (downloads.isNotEmpty()) {
            item(key = "downloads_storage_card") {
                val totalCapacity = (usedBytes + availableStorageBytes).coerceAtLeast(1L)
                val usedRatio = (usedBytes.toFloat() / totalCapacity.toFloat()).coerceIn(0.02f, 1f)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(0.7.dp, GlassSoftRim, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vault Storage Used",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = PureWhite
                            )
                            Text(
                                text = "${formatBytesDisplay(usedBytes)} • ${downloads.size} items",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { usedRatio },
                            color = CinemaRed,
                            trackColor = ObsidianSurfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // MovieBox Filter Pills: Solid Pure White active pill with Black text
        item(key = "downloads_filter_pills") {
            val pills = buildList {
                add(0 to stringResource(R.string.vault_filter_all, downloads.size))
                add(1 to stringResource(R.string.vault_filter_ready, completedCount))
                add(2 to stringResource(R.string.vault_filter_active, activeCount))
                if (pausedOrFailedCount > 0) {
                    add(3 to "Paused ($pausedOrFailedCount)")
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pills, key = { it.first }) { (idx, label) ->
                    val selected = selectedFilter == idx
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) PureWhite else Color(0xFF1E2026))
                            .tvFocusHighlight(CircleShape, BrandEmerald)
                            .clickable { selectedFilter = idx }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                            .testTag("downloads_filter_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = if (selected) OnPureWhite else TextSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (filteredList.isEmpty()) {
            item(key = "downloads_empty") {
                // Borderless directly on dark background, matching MovieBox Downloads empty state
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EmptyVaultBoxIllustration(modifier = Modifier.size(96.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (downloads.isEmpty()) {
                            stringResource(R.string.vault_empty_title)
                        } else {
                            "No downloads in this filter"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        ),
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF22242C))
                            .clickable(onClick = onExploreClick)
                            .padding(horizontal = 22.dp, vertical = 11.dp)
                            .testTag("downloads_explore_cta")
                    ) {
                        Text(
                            text = stringResource(R.string.vault_discover_cta),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = PureWhite
                        )
                    }
                }
            }
        } else {
            items(filteredList, key = { it.id }) { item ->
                DownloadItemCard(
                    item = item,
                    onPlayOffline = { onPlayOffline(item) },
                    onPause = { onPauseDownload(item.id) },
                    onRetry = { onRetryDownload(item) },
                    onDelete = { onDeleteDownload(item.id) }
                )
            }
        }

        if (recommendedRows.isNotEmpty()) {
            item(key = "downloads_for_you_header") {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeaderRow(title = stringResource(R.string.vault_recommended))
                Spacer(modifier = Modifier.height(14.dp))
            }
            itemsIndexed(
                recommendedRows,
                key = { idx, row -> "vault_rec_${idx}_${row.firstOrNull()?.id.orEmpty()}" }
            ) { _, rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { media ->
                        PosterCard(
                            item = media,
                            onClick = { onOpenMedia(media) },
                            cardWidth = null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = ObsidianCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete all downloads?") },
            text = { Text("This will permanently remove all downloaded videos from your device storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllDownloads()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EmptyVaultBoxIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(ObsidianSurfaceVariant.copy(alpha = 0.72f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.80f),
                radius = w * 0.44f
            ),
            topLeft = Offset(w * 0.10f, h * 0.68f),
            size = Size(w * 0.80f, h * 0.24f)
        )

        val backFace = Path().apply {
            moveTo(w * 0.27f, h * 0.34f)
            lineTo(w * 0.72f, h * 0.28f)
            lineTo(w * 0.72f, h * 0.68f)
            lineTo(w * 0.27f, h * 0.74f)
            close()
        }
        drawPath(backFace, color = ObsidianSurface)

        val frontFace = Path().apply {
            moveTo(w * 0.28f, h * 0.44f)
            lineTo(w * 0.64f, h * 0.48f)
            lineTo(w * 0.64f, h * 0.79f)
            lineTo(w * 0.28f, h * 0.74f)
            close()
        }
        drawPath(frontFace, color = ObsidianBorder)

        val rightFace = Path().apply {
            moveTo(w * 0.64f, h * 0.48f)
            lineTo(w * 0.76f, h * 0.38f)
            lineTo(w * 0.76f, h * 0.68f)
            lineTo(w * 0.64f, h * 0.79f)
            close()
        }
        drawPath(rightFace, color = ObsidianSurfaceVariant)

        val leftFlap = Path().apply {
            moveTo(w * 0.28f, h * 0.44f)
            lineTo(w * 0.15f, h * 0.35f)
            lineTo(w * 0.50f, h * 0.38f)
            lineTo(w * 0.64f, h * 0.48f)
            close()
        }
        drawPath(leftFlap, color = Color(0xFF27272A))

        val rightFlap = Path().apply {
            moveTo(w * 0.64f, h * 0.48f)
            lineTo(w * 0.85f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.38f)
            close()
        }
        drawPath(rightFlap, color = Color(0xFF1F1F23))

        drawArc(
            color = CinemaRed.copy(alpha = 0.75f),
            startAngle = -75f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(w * 0.68f, h * 0.16f),
            size = Size(w * 0.16f, w * 0.16f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = PureWhite.copy(alpha = 0.35f),
            startAngle = -75f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(w * 0.65f, h * 0.12f),
            size = Size(w * 0.23f, w * 0.23f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun DownloadItemCard(
    item: DownloadedMediaItem,
    onPlayOffline: () -> Unit,
    onPause: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val isReady = item.status == DownloadStatus.COMPLETED
    val isDownloading = item.isActive
    val isFailed = item.status == DownloadStatus.FAILED

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(
                width = 0.9.dp,
                color = when {
                    isReady -> LiveEmerald.copy(alpha = 0.35f)
                    isFailed -> ErrorRed.copy(alpha = 0.35f)
                    else -> GlassSoftRim
                },
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                when {
                    isReady -> onPlayOffline()
                    isDownloading -> onPause()
                    else -> onRetry()
                }
            }
            .testTag("download_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 108.dp, height = 74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianSurface),
                contentAlignment = Alignment.Center
            ) {
                CinedorPosterImage(
                    primaryUrl = item.posterUrl,
                    title = item.title,
                    targetWidthPx = 220,
                    targetHeightPx = 150,
                    showTitleOnError = false,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (isReady) 0.24f else 0.52f))
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ScrimDeep)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.quality.ifBlank { "HD" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isReady) LiveEmerald else PureWhite
                    )
                }

                when {
                    isReady -> {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(PureWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play offline",
                                tint = OnPureWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    isDownloading -> {
                        CircularProgressIndicator(
                            color = CinemaRed,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    isFailed -> {
                        Icon(
                            imageVector = CinedorIcons.ErrorOutline,
                            contentDescription = "Failed",
                            tint = ErrorRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = CinedorIcons.Pause,
                            contentDescription = "Paused",
                            tint = CinemaGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.episodeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isReady) LiveEmerald else PureWhite
                    )
                    Text("•", color = TextMuted, fontSize = 11.sp)
                    Text(
                        text = item.sizeSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                when {
                    isReady -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LiveEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Offline Ready • Tap to Watch",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = LiveEmerald
                            )
                        }
                    }
                    isDownloading -> {
                        LinearProgressIndicator(
                            progress = { item.progressFraction.coerceAtLeast(0.03f) },
                            color = CinemaRed,
                            trackColor = ObsidianSurfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (item.status == DownloadStatus.QUEUED) "Connecting…" else "Downloading ${item.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    isFailed -> {
                        Text(
                            text = item.errorMessage.ifBlank { "Download failed • Tap to retry" },
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    else -> {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            color = CinemaGold,
                            trackColor = ObsidianSurfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Paused at ${item.progressPercent}% • Tap to resume",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    isDownloading -> {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.tvFocusHighlight(CircleShape)
                        ) {
                            Icon(
                                imageVector = CinedorIcons.Pause,
                                contentDescription = "Pause download",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    !isReady -> {
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.tvFocusHighlight(CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isFailed) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                contentDescription = if (isFailed) "Retry download" else "Resume download",
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.tvFocusHighlight(CircleShape)
                ) {
                    Icon(
                        imageVector = CinedorIcons.DeleteOutline,
                        contentDescription = "Delete download",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
