package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.MediaCategoryType
import com.example.data.model.ReelItem
import com.example.data.remote.CinePulseApiClient
import com.example.data.remote.MovieBoxDirectClient
import com.example.ui.components.ApiErrorOrKeyCard
import com.example.ui.components.CinedorLoadErrorHandlingPolicy
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.PosterCard
import com.example.ui.components.ReelsHubSkeleton
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.edgePopMediaOkHttpClient
import com.example.ui.components.findHttpStatusCode
import com.example.ui.components.isAndroidTvDevice
import com.example.ui.components.sharedMediaOkHttpClient
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldTinted
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassPillSurface
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ScrimDeep
import com.example.ui.theme.TagAmberBg
import com.example.ui.theme.TagAmberText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ReelsUiState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import com.example.data.model.MediaItem as CineMediaItem

private enum class ShortsFilterTab(val labelRes: Int) {
    LATEST(R.string.shorts_latest),
    HOTTEST(R.string.shorts_hottest),
    ALL(R.string.shorts_all)
}

private val PlaybackSpeedSteps = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun ReelsScreen(
    state: ReelsUiState,
    trendingFallback: List<CineMediaItem> = emptyList(),
    watchlistIds: Set<String> = emptySet(),
    onEnsureLoaded: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenFullMedia: (CineMediaItem) -> Unit,
    onToggleWatchlist: (CineMediaItem) -> Unit,
    onRetry: () -> Unit,
    onFullScreenPlayerChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activePlayerStartIndex by remember { mutableStateOf<Int?>(null) }
    var selectedFilter by remember { mutableStateOf(ShortsFilterTab.ALL) }

    LaunchedEffect(Unit) {
        onEnsureLoaded()
    }

    DisposableEffect(activePlayerStartIndex) {
        onFullScreenPlayerChanged(activePlayerStartIndex != null)
        onDispose {
            onFullScreenPlayerChanged(false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .testTag("shorts_screen")
    ) {
        when (val reelsState = state.reelsState) {
            is UiState.Loading -> {
                ReelsHubSkeleton()
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBackground)
                        .statusBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    ApiErrorOrKeyCard(
                        message = reelsState.message,
                        isApiKeyMissing = reelsState.isApiKeyMissing,
                        onRetry = onRetry
                    )
                }
            }

            is UiState.Success -> {
                val allReels = reelsState.data
                val filteredReels = remember(allReels, selectedFilter) {
                    when (selectedFilter) {
                        ShortsFilterTab.LATEST -> allReels.reversed()
                        ShortsFilterTab.HOTTEST -> allReels.sortedByDescending {
                            (it.likesText.filter(Char::isDigit).toIntOrNull() ?: 0) +
                                if (it.videoUrl.isNotBlank()) 10 else 0
                        }
                        ShortsFilterTab.ALL -> allReels
                    }
                }

                val playerStart = activePlayerStartIndex
                if (playerStart != null && filteredReels.isNotEmpty()) {
                    BackHandler {
                        activePlayerStartIndex = null
                    }
                    FullScreenShortsPlayer(
                        reels = filteredReels,
                        initialIndex = playerStart.coerceIn(0, filteredReels.lastIndex),
                        watchlistIds = watchlistIds,
                        onBack = { activePlayerStartIndex = null },
                        onLoadMore = onLoadMore,
                        onOpenFullMedia = onOpenFullMedia,
                        onToggleWatchlist = onToggleWatchlist
                    )
                } else {
                    ShortsDiscoveryHub(
                        reels = filteredReels,
                        trendingFallback = trendingFallback,
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        onPlayReelAt = { idx -> activePlayerStartIndex = idx },
                        onOpenMedia = onOpenFullMedia
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortsDiscoveryHub(
    reels: List<ReelItem>,
    trendingFallback: List<CineMediaItem>,
    selectedFilter: ShortsFilterTab,
    onSelectFilter: (ShortsFilterTab) -> Unit,
    onPlayReelAt: (Int) -> Unit,
    onOpenMedia: (CineMediaItem) -> Unit
) {
    val heroItems = remember(reels) { reels.take(10) }

    if (reels.isEmpty() && trendingFallback.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            EmptyLibraryCard(
                icon = CinedorIcons.Movie,
                title = stringResource(R.string.shorts_empty_title),
                subtitle = stringResource(R.string.shorts_empty_sub)
            )
        }
        return
    }

    val trendingPosters = remember(reels, trendingFallback, selectedFilter) {
        val fromReels = reels.mapIndexed { idx, r ->
            idx to CineMediaItem(
                id = r.subjectId.ifBlank { r.id },
                title = r.title,
                posterUrl = r.posterUrl,
                backdropUrl = r.posterUrl,
                mediaType = MediaCategoryType.SHORT,
                source = r.source,
                description = r.description
            )
        }
        val fromHome = trendingFallback.map { -1 to it }
        (fromReels.drop(3) + fromReels.take(3) + fromHome)
            .distinctBy { "${it.second.source}:${it.second.id}" }
            .take(18)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(bottom = 88.dp)
    ) {
        item(key = "shorts_hero_carousel") {
            Spacer(modifier = Modifier.statusBarsPadding())
            Spacer(modifier = Modifier.height(14.dp))

            if (heroItems.isNotEmpty()) {
                key(selectedFilter, heroItems.size) {
                    val pagerState = rememberPagerState(
                        initialPage = if (heroItems.size > 1) 1 else 0,
                        pageCount = { heroItems.size }
                    )

                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 56.dp),
                        pageSpacing = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(386.dp)
                            .testTag("shorts_hero_pager")
                    ) { page ->
                        val reel = heroItems[page]
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val scale = lerp(0.90f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = lerp(0.68f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                                }
                                .shadow(
                                    elevation = if (pageOffset < 0.35f) 18.dp else 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = Color.Black,
                                    spotColor = Color.Black
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianCard)
                                .border(
                                    width = 0.75.dp,
                                    color = if (pageOffset < 0.35f) GlassHairline else GlassSoftRim,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onPlayReelAt(page) }
                                .testTag("shorts_hero_card_$page")
                        ) {
                            CinedorPosterImage(
                                primaryUrl = reel.posterUrl,
                                title = reel.title,
                                targetWidthPx = 720,
                                targetHeightPx = 1080,
                                modifier = Modifier.fillMaxSize()
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, ObsidianBackground.copy(alpha = 0.90f))
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 14.dp, end = 72.dp, bottom = 16.dp)
                            ) {
                                if (reel.category.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ScrimDeep)
                                            .border(0.6.dp, GlassHairline, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.5.dp)
                                    ) {
                                        Text(
                                            text = reel.category,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = PureWhite
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                Text(
                                    text = reel.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    ),
                                    color = PureWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // MovieBox Cyan-to-Emerald circular Play Button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(BrandGradientColors))
                                    .clickable { onPlayReelAt(page) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play ${reel.title}",
                                    tint = PureWhite,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick-Filter Card Row: [Latest] [Hottest] [All] — MovieBox ShortTV styling
        item(key = "shorts_quick_filters") {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShortsFilterCard(
                    label = stringResource(ShortsFilterTab.LATEST.labelRes),
                    selected = selectedFilter == ShortsFilterTab.LATEST,
                    icon = CinedorIcons.NewReleases,
                    iconTint = BrandCyan,
                    onClick = { onSelectFilter(ShortsFilterTab.LATEST) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shorts_filter_latest")
                )
                ShortsFilterCard(
                    label = stringResource(ShortsFilterTab.HOTTEST.labelRes),
                    selected = selectedFilter == ShortsFilterTab.HOTTEST,
                    icon = CinedorIcons.LocalFireDepartment,
                    iconTint = BrandEmerald,
                    onClick = { onSelectFilter(ShortsFilterTab.HOTTEST) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shorts_filter_hottest")
                )
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .width(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selectedFilter == ShortsFilterTab.ALL) BrandEmeraldTinted else Color(0xFF1E2026))
                        .border(
                            width = if (selectedFilter == ShortsFilterTab.ALL) 1.dp else 0.dp,
                            color = if (selectedFilter == ShortsFilterTab.ALL) BrandEmerald else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectFilter(ShortsFilterTab.ALL) }
                        .testTag("shorts_filter_all"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(ShortsFilterTab.ALL.labelRes),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = if (selectedFilter == ShortsFilterTab.ALL) BrandEmerald else TextPrimary
                    )
                }
            }
        }

        // Most Trending ShortTV List Cards (left vertical poster, amber genre tags, Cyan-Emerald Watch button)
        if (reels.isNotEmpty()) {
            item(key = "shorts_most_trending_header") {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeaderRow(
                    title = "Most Trending",
                    actionLabel = "Play All",
                    onActionClick = { onPlayReelAt(0) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            itemsIndexed(
                items = reels.take(8),
                key = { idx, reel -> "shorttv_list_${reel.id}_$idx" }
            ) { idx, reel ->
                ShortTvTrendingListCard(
                    reel = reel,
                    onWatchClick = { onPlayReelAt(idx) }
                )
            }
        }

        // More Trending Posters Shelf
        if (trendingPosters.isNotEmpty()) {
            item(key = "shorts_trending_now") {
                Spacer(modifier = Modifier.height(20.dp))
                SectionHeaderRow(title = stringResource(R.string.shorts_popular))
                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = trendingPosters,
                        key = { index, pair -> "trending_${pair.second.source}_${pair.second.id}_$index" }
                    ) { _, (reelIdx, mediaItem) ->
                        PosterCard(
                            item = mediaItem,
                            cardWidth = 114.dp,
                            onClick = {
                                if (reelIdx >= 0 && reelIdx < reels.size) {
                                    onPlayReelAt(reelIdx)
                                } else {
                                    onOpenMedia(mediaItem)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortTvTrendingListCard(
    reel: ReelItem,
    onWatchClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onWatchClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(132.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianCard)
        ) {
            CinedorPosterImage(
                primaryUrl = reel.posterUrl,
                title = reel.title,
                targetWidthPx = 240,
                targetHeightPx = 330,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .height(132.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = reel.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp
                    ),
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primaryTag = reel.category.ifBlank { "ShortTV" }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(TagAmberBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = primaryTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TagAmberText,
                            maxLines = 1
                        )
                    }
                    if (reel.likesText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(TagAmberBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = reel.likesText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TagAmberText,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (reel.description.isNotBlank()) {
                    Text(
                        text = reel.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(BrandGradientColors))
                    .clickable(onClick = onWatchClick)
                    .padding(horizontal = 18.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Watch",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortsFilterCard(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    iconTint: Color = BrandEmerald,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BrandEmeraldTinted else Color(0xFF1E2026))
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) BrandEmerald else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            ),
            color = if (selected) BrandEmerald else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FullScreenShortsPlayer(
    reels: List<ReelItem>,
    initialIndex: Int,
    watchlistIds: Set<String>,
    onBack: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenFullMedia: (CineMediaItem) -> Unit,
    onToggleWatchlist: (CineMediaItem) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { reels.size })

    LaunchedEffect(pagerState.currentPage, reels.size) {
        if (pagerState.currentPage >= reels.size - 2) {
            onLoadMore()
        }
    }

    VerticalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) { page ->
        val reel = reels.getOrNull(page) ?: return@VerticalPager
        val isActive = pagerState.currentPage == page
        val mediaId = reel.subjectId.ifBlank { reel.id }
        val isSaved = watchlistIds.contains(mediaId) || watchlistIds.contains(reel.id)
        val mediaObj = remember(reel) {
            CineMediaItem(
                id = mediaId,
                title = reel.title,
                posterUrl = reel.posterUrl,
                backdropUrl = reel.posterUrl,
                mediaType = MediaCategoryType.SHORT,
                source = reel.source,
                description = reel.description
            )
        }

        ReelVideoPage(
            reel = reel,
            indexNumber = page + 1,
            isActive = isActive,
            isSaved = isSaved,
            onBack = onBack,
            onWatchFull = { onOpenFullMedia(mediaObj) },
            onSaveToList = { onToggleWatchlist(mediaObj) }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ReelVideoPage(
    reel: ReelItem,
    indexNumber: Int,
    isActive: Boolean,
    isSaved: Boolean,
    onBack: () -> Unit,
    onWatchFull: () -> Unit,
    onSaveToList: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val stateKey = remember(reel.id, reel.videoUrl) { reel.id.ifBlank { reel.videoUrl } }
    val refererCandidates = remember { MovieBoxDirectClient.WHITELISTED_STREAM_REFERERS + listOf("") }
    var isMuted by remember { mutableStateOf(false) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var speedIndex by remember { mutableIntStateOf(1) }
    var descriptionExpanded by remember { mutableStateOf(false) }
    var refererIndex by remember(stateKey) { mutableIntStateOf(0) }
    var retryNonce by remember(stateKey) { mutableIntStateOf(0) }
    var isBuffering by remember(stateKey, refererIndex, retryNonce) { mutableStateOf(reel.videoUrl.startsWith("http")) }
    var reelError by remember(stateKey, refererIndex, retryNonce) {
        mutableStateOf(
            if (reel.videoUrl.startsWith("http")) null else "Preview stream unavailable • Tap Watch Full"
        )
    }

    val activeSpeed = PlaybackSpeedSteps[speedIndex]
    val hasValidStream = reel.videoUrl.startsWith("http")
    var activePlayerRef by remember(stateKey) { mutableStateOf<ExoPlayer?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (reel.posterUrl.isNotBlank()) {
                CinedorPosterImage(
                    primaryUrl = reel.posterUrl,
                    title = reel.title,
                    targetWidthPx = 540,
                    targetHeightPx = 960,
                    showTitleOnError = false,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isActive && hasValidStream && reelError == null) {
                val activeReferer = refererCandidates[refererIndex.coerceIn(0, refererCandidates.lastIndex)]
                val player = remember(stateKey, refererIndex, retryNonce) {
                    val headers = buildMap {
                        putAll(MovieBoxDirectClient.CHROME_VIDEO_HEADERS)
                        if (activeReferer.isNotBlank()) put("Referer", activeReferer)
                        val activeApiKey = CinePulseApiClient.currentActiveApiKey
                        if (reel.videoUrl.startsWith(CinePulseApiClient.BASE_URL, ignoreCase = true) &&
                            activeApiKey.isNotBlank()
                        ) {
                            put("x-api-key", activeApiKey)
                        }
                    }
                    val dataSourceFactory: DataSource.Factory = when (refererIndex) {
                        1 -> DefaultHttpDataSource.Factory()
                            .setUserAgent(MovieBoxDirectClient.CHROME_USER_AGENT)
                            .setDefaultRequestProperties(headers)
                            .setAllowCrossProtocolRedirects(true)
                        2 -> OkHttpDataSource.Factory(edgePopMediaOkHttpClient)
                            .setUserAgent(MovieBoxDirectClient.CHROME_USER_AGENT)
                            .setDefaultRequestProperties(headers)
                        else -> OkHttpDataSource.Factory(sharedMediaOkHttpClient)
                            .setUserAgent(MovieBoxDirectClient.CHROME_USER_AGENT)
                            .setDefaultRequestProperties(headers)
                    }
                    val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(CinedorLoadErrorHandlingPolicy())
                    val fastLoadControl = DefaultLoadControl.Builder()
                        .setBufferDurationsMs(10_000, 30_000, 300, 1_000)
                        .setBackBuffer(8_000, true)
                        .setPrioritizeTimeOverSizeThresholds(true)
                        .build()
                    ExoPlayer.Builder(context)
                        .setMediaSourceFactory(mediaSourceFactory)
                        .setLoadControl(fastLoadControl)
                        .setHandleAudioBecomingNoisy(true)
                        .build()
                        .apply {
                            setMediaItem(MediaItem.fromUri(Uri.parse(reel.videoUrl)))
                            repeatMode = Player.REPEAT_MODE_ONE
                            playWhenReady = true
                            prepare()
                        }
                }

                LaunchedEffect(player) { activePlayerRef = player }

                LaunchedEffect(isMuted, player) {
                    player.volume = if (isMuted) 0f else 1f
                }

                LaunchedEffect(activeSpeed, player) {
                    player.playbackParameters = PlaybackParameters(activeSpeed)
                }

                LaunchedEffect(isPausedByUser, player) {
                    if (isPausedByUser) {
                        player.pause()
                    } else if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        player.play()
                    }
                }

                DisposableEffect(player) {
                    val playerListener = object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            isBuffering = playbackState == Player.STATE_BUFFERING
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            val httpCode = findHttpStatusCode(error)
                            if ((httpCode == null || httpCode in setOf(429, 428, 426, 403, 401)) &&
                                refererIndex < refererCandidates.lastIndex
                            ) {
                                refererIndex += 1
                                return
                            }
                            isBuffering = false
                            reelError = if (httpCode != null) {
                                "Preview unavailable (HTTP $httpCode) • Tap to retry"
                            } else {
                                "Preview unavailable • Tap to retry"
                            }
                        }
                    }
                    player.addListener(playerListener)
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE -> player.pause()
                            Lifecycle.Event.ON_RESUME -> if (!isPausedByUser) player.play()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        activePlayerRef = null
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        player.removeListener(playerListener)
                        player.release()
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val layoutRes = if (ctx.isAndroidTvDevice()) {
                            R.layout.cinedor_player_view_tv
                        } else {
                            R.layout.cinedor_player_view
                        }
                        (LayoutInflater.from(ctx).inflate(layoutRes, null, false) as PlayerView).apply {
                            this.player = player
                            keepScreenOn = true
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        if (view.player != player) view.player = player
                        view.keepScreenOn = isActive && !isPausedByUser
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { isPausedByUser = !isPausedByUser }
                )

                if (isBuffering && !isPausedByUser) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                    )
                }
            }

            // Top & Bottom gradient scrims
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f)))
                    )
            )

            // Top Header: < Short #1
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("shorts_player_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back to Shorts",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "${reel.category.ifBlank { "Shorts" }} • #$indexNumber",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    color = Color.White
                )
            }

            val errMsg = reelError
            if (errMsg != null && isActive) {
                Surface(
                    shape = CircleShape,
                    color = ScrimDeep,
                    onClick = {
                        if (hasValidStream) {
                            reelError = null
                            retryNonce += 1
                        } else {
                            onWatchFull()
                        }
                    },
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasValidStream) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                            contentDescription = "Retry preview",
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            } else if (isPausedByUser && isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(GlassPillSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume reel",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            // Right-Side Honest Action Stack (Watch Full / Save / Share)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSaveToList)
                        .padding(4.dp)
                        .testTag("reel_save_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) CinedorIcons.Bookmark else CinedorIcons.BookmarkAdd,
                        contentDescription = if (isSaved) "Saved" else "Save to Watchlist",
                        tint = if (isSaved) CinemaRed else PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isSaved) "Saved" else "Save",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = PureWhite
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Watch \"${reel.title}\" on MovieBox!")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                            }.onFailure {
                                Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(4.dp)
                        .testTag("reel_share_button")
                ) {
                    Icon(
                        imageVector = CinedorIcons.ShareForward,
                        contentDescription = "Share",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.share),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onWatchFull)
                        .padding(4.dp)
                        .testTag("reel_download_button")
                ) {
                    Icon(
                        imageVector = CinedorIcons.PlayCircle,
                        contentDescription = stringResource(R.string.shorts_watch_full),
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Full",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = PureWhite
                    )
                }
            }

            // Bottom-Left Title + Description + Watch Full CTA (padded away from right stack)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 78.dp, bottom = 16.dp)
                    .animateContentSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onWatchFull)
                ) {
                    if (reel.posterUrl.isNotBlank()) {
                        CinedorPosterImage(
                            primaryUrl = reel.posterUrl,
                            title = reel.title,
                            targetWidthPx = 100,
                            targetHeightPx = 140,
                            showTitleOnError = false,
                            modifier = Modifier
                                .size(width = 40.dp, height = 52.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = reel.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (reel.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.clickable { descriptionExpanded = !descriptionExpanded }
                    ) {
                        Text(
                            text = reel.description,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = if (descriptionExpanded) 5 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = if (descriptionExpanded) "Less" else "More",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(GlassPillSurface)
                        .border(0.85.dp, GlassHairline, CircleShape)
                        .clickable(onClick = onWatchFull)
                        .padding(horizontal = 14.dp)
                        .testTag("reel_watch_full_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CinedorIcons.Layers,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.shorts_watch_full),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Isolated Progress Line (250ms ticks do not recompose ReelVideoPage)
            ReelProgressLine(
                playerProvider = { activePlayerRef },
                isActive = isActive && reelError == null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }

        // Dedicated Bottom Control Strip: Mute | Speed | Watch Full
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .navigationBarsPadding()
                .height(48.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) CinedorIcons.VolumeOff else CinedorIcons.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { speedIndex = (speedIndex + 1) % PlaybackSpeedSteps.size }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("reel_speed_button")
            ) {
                Icon(
                    imageVector = CinedorIcons.Speed,
                    contentDescription = "Playback speed",
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp)
                )
                val speedLabel = if (activeSpeed == 1.0f) "1x" else if (activeSpeed == 2.0f) "2x" else "${activeSpeed}x"
                Text(
                    text = "Speed $speedLabel",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ReelProgressLine(
    playerProvider: () -> ExoPlayer?,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    var progressFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive) {
        if (!isActive) {
            progressFraction = 0f
            return@LaunchedEffect
        }
        while (true) {
            val p = playerProvider()
            if (p != null) {
                val pos = p.currentPosition.coerceAtLeast(0L)
                val dur = p.duration
                progressFraction = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
            }
            delay(250)
        }
    }

    LinearProgressIndicator(
        progress = { progressFraction },
        color = CinemaRed,
        trackColor = Color.White.copy(alpha = 0.22f),
        modifier = modifier.height(2.5.dp)
    )
}
