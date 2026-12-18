package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.local.sanitizeLocalDocId
import com.example.data.model.MediaItem
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldTinted
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * MovieBox-Exact Full-Bleed Hero Banner + Overlapping Peekable Mini-Card Strip (Mobile)
 * and Focus-Safe Crossfade Hero Carousel (Android TV).
 */
@Composable
fun HeroBannerCarousel(
    banners: List<MediaItem>,
    watchlistIds: Set<String>,
    onPlayClick: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onActiveBannerSettled: (MediaItem) -> Unit = {},
    playButtonFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    if (banners.isEmpty()) return

    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }

    if (isTvDevice) {
        TvHeroBannerCarousel(
            banners = banners,
            watchlistIds = watchlistIds,
            onPlayClick = onPlayClick,
            onToggleWatchlist = onToggleWatchlist,
            onActiveBannerSettled = onActiveBannerSettled,
            playButtonFocusRequester = playButtonFocusRequester,
            upFocusRequester = upFocusRequester,
            modifier = modifier
        )
        return
    }

    val pagerState = rememberPagerState(pageCount = { banners.size })
    val miniStripState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(banners.size, pagerState.isScrollInProgress) {
        if (banners.size > 1 && !pagerState.isScrollInProgress) {
            while (true) {
                delay(5800)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % banners.size
                    pagerState.animateScrollToPage(next)
                }
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, banners, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            miniStripState.animateScrollToItem(pagerState.currentPage.coerceIn(0, banners.lastIndex))
            delay(700L)
            banners.getOrNull(pagerState.currentPage)?.let(onActiveBannerSettled)
        }
    }

    LaunchedEffect(pagerState.currentPage, banners) {
        if (banners.size > 1) {
            val loader = Coil.imageLoader(context)
            val nextBanner = banners[(pagerState.currentPage + 1) % banners.size]
            val nextUrl = nextBanner.backdropUrl.ifBlank { nextBanner.posterUrl }.trim()
            if (nextUrl.isNotBlank()) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(nextUrl)
                        .memoryCacheKey(nextUrl)
                        .diskCacheKey(nextUrl)
                        .size(1080, 640)
                        .precision(Precision.AUTOMATIC)
                        .allowRgb565(true)
                        .allowHardware(true)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                )
            }
        }
    }

    // Compact full-bleed edge-to-edge backdrop (236.dp) + overlapping horizontal preview strip at the bottom
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .background(ObsidianBackground)
    ) {
        // Full-bleed backdrop HorizontalPager extending up behind top search & category tabs
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
                .align(Alignment.TopCenter)
        ) { page ->
            val item = banners.getOrNull(page) ?: return@HorizontalPager
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onPlayClick(item) }
            ) {
                CinedorPosterImage(
                    primaryUrl = item.backdropUrl.ifBlank { item.posterUrl },
                    fallbackUrl = item.posterUrl,
                    title = item.title,
                    targetWidthPx = 1080,
                    targetHeightPx = 680,
                    modifier = Modifier.fillMaxSize()
                )

                // Top dark gradient so overlaid logo, search bar & tabs stay crisp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to ObsidianBackground.copy(alpha = 0.84f),
                                    0.58f to ObsidianBackground.copy(alpha = 0.44f),
                                    1.0f to Color.Transparent
                                )
                            )
                        )
                )

                // Bottom smooth dark melt into #111216 canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.55f to ObsidianBackground.copy(alpha = 0.72f),
                                    0.86f to ObsidianBackground.copy(alpha = 0.96f),
                                    1.0f to ObsidianBackground
                                )
                            )
                        )
                )
            }
        }

        // Overlapping MovieBox Preview Mini-Card Strip at the bottom edge of the hero
        LazyRow(
            state = miniStripState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(bottom = 4.dp)
        ) {
            itemsIndexed(banners, key = { idx, item -> "hero_mini_${item.id}_$idx" }) { idx, item ->
                val isSelected = idx == pagerState.currentPage
                MovieBoxHeroPreviewCard(
                    item = item,
                    isSelected = isSelected,
                    onClick = {
                        if (isSelected) {
                            onPlayClick(item)
                        } else {
                            coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                        }
                    },
                    onPlayClick = { onPlayClick(item) }
                )
            }
        }
    }
}

/**
 * MovieBox Signature Hero Mini-Card:
 * - Dark rounded surface (#1D1F27) with vertical mini poster protruding slightly above top edge
 * - Crisp title + media icon | year | genre metadata
 * - Circular Mint-Cyan Gradient Play button on the right
 */
@Composable
private fun MovieBoxHeroPreviewCard(
    item: MediaItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(10.dp)
    val metaLine = remember(item.year, item.genres, item.country) {
        buildList {
            if (item.year.isNotBlank()) add(item.year)
            item.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                ?: item.country.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString(" | ")
    }

    Box(
        modifier = Modifier
            .width(276.dp)
            .padding(top = 12.dp) // room for the protruding top of the mini vertical poster
            .clickable(onClick = onClick)
            .testTag(if (isSelected) "hero_play_button" else "hero_mini_card_${item.id}")
    ) {
        // Dark surface pill card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(cardShape)
                .background(if (isSelected) Color(0xFF1F222A) else Color(0xFF1A1C23))
                .border(
                    width = if (isSelected) 0.8.dp else 0.5.dp,
                    color = if (isSelected) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f),
                    shape = cardShape
                )
                .padding(start = 66.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    ),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = CinedorIcons.Movie,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (metaLine.isNotBlank()) "| $metaLine" else "| ${item.mediaType.label}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Solid bright emerald #1EE67B circular Play button with white play triangle (exact video match)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(BrandEmerald)
                    .clickable(onClick = onPlayClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.play_now),
                    tint = PureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Protruding mini vertical poster anchored on the left
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 10.dp, y = (-8).dp)
                .size(width = 46.dp, height = 68.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ObsidianCard)
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
        ) {
            CinedorPosterImage(
                primaryUrl = item.posterUrl.ifBlank { item.backdropUrl },
                fallbackUrl = item.backdropUrl,
                title = item.title,
                targetWidthPx = 180,
                targetHeightPx = 260,
                showTitleOnError = false,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun TvHeroBannerCarousel(
    banners: List<MediaItem>,
    watchlistIds: Set<String>,
    onPlayClick: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onActiveBannerSettled: (MediaItem) -> Unit,
    playButtonFocusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    modifier: Modifier = Modifier
) {
    var activeIndex by rememberSaveable(banners.size) { mutableIntStateOf(0) }
    val safeIndex = activeIndex.coerceIn(0, banners.lastIndex)
    val activeItem = banners[safeIndex]

    LaunchedEffect(safeIndex, banners) {
        delay(700L)
        banners.getOrNull(safeIndex)?.let(onActiveBannerSettled)
    }

    val cardShape = RoundedCornerShape(18.dp)
    val docId = remember(activeItem.id, activeItem.title) {
        sanitizeLocalDocId(activeItem.id, activeItem.title)
    }
    val inWatchlist = watchlistIds.contains(activeItem.id) || watchlistIds.contains(docId)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(304.dp)
            .clip(cardShape)
            .background(ObsidianCard)
            .border(1.dp, Color.White.copy(alpha = 0.12f), cardShape)
    ) {
        Crossfade(
            targetState = activeItem,
            animationSpec = tween(durationMillis = 220),
            label = "tv_hero_artwork",
            modifier = Modifier.fillMaxSize()
        ) { item ->
            CinedorPosterImage(
                primaryUrl = item.backdropUrl.ifBlank { item.posterUrl },
                fallbackUrl = item.posterUrl,
                title = item.title,
                targetWidthPx = 960,
                targetHeightPx = 540,
                modifier = Modifier.fillMaxSize()
            )
        }

        TvHeroBannerSlideContent(
            item = activeItem,
            inWatchlist = inWatchlist,
            hasMultipleBanners = banners.size > 1,
            onPlayClick = { onPlayClick(activeItem) },
            onToggleWatchlist = { onToggleWatchlist(activeItem) },
            playButtonFocusRequester = playButtonFocusRequester,
            upFocusRequester = upFocusRequester,
            onPrevBanner = if (banners.size > 1) {
                { activeIndex = if (safeIndex == 0) banners.lastIndex else safeIndex - 1 }
            } else null,
            onNextBanner = if (banners.size > 1) {
                { activeIndex = (safeIndex + 1) % banners.size }
            } else null
        )

        HeroBannerIndicators(
            count = banners.size,
            activeIndex = safeIndex,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 9.dp)
        )
    }
}

@Composable
private fun TvHeroBannerSlideContent(
    item: MediaItem,
    inWatchlist: Boolean,
    hasMultipleBanners: Boolean,
    onPlayClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    playButtonFocusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    onPrevBanner: (() -> Unit)?,
    onNextBanner: (() -> Unit)?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.38f to Color.Transparent,
                            0.64f to ObsidianBackground.copy(alpha = 0.56f),
                            0.86f to ObsidianBackground.copy(alpha = 0.88f),
                            1.0f to ObsidianBackground.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (hasMultipleBanners) 24.dp else 14.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(BrandEmerald)
                    )
                    Text(
                        text = item.mediaType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = PureWhite
                    )
                }

                if (item.rating.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = item.rating,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            ),
                            color = PureWhite
                        )
                    }
                }

                val metaTail = listOfNotNull(
                    item.year.takeIf { it.isNotBlank() },
                    item.genres.firstOrNull()?.takeIf { it.isNotBlank() }
                ).joinToString(" | ")

                if (metaTail.isNotBlank()) {
                    Text(
                        text = if (item.rating.isNotBlank()) "| $metaTail" else metaTail,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    letterSpacing = (-0.4).sp
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            val buttonHeight = 46.dp
            val buttonRadius = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .minimumInteractiveComponentSize()
                        .height(buttonHeight)
                        .clip(buttonRadius)
                        .background(Brush.horizontalGradient(BrandGradientColors))
                        .then(if (playButtonFocusRequester != null) Modifier.focusRequester(playButtonFocusRequester) else Modifier)
                        .then(if (upFocusRequester != null) Modifier.focusProperties { up = upFocusRequester } else Modifier)
                        .tvFocusHighlight(buttonRadius, PureWhite)
                        .clickable(onClick = onPlayClick)
                        .testTag("hero_play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = OnPureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.play_now),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = OnPureWhite
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(buttonHeight)
                        .clip(buttonRadius)
                        .background(if (inWatchlist) BrandEmeraldTinted else Color.Black.copy(alpha = 0.46f))
                        .border(
                            width = if (inWatchlist) 1.2.dp else 0.9.dp,
                            color = if (inWatchlist) BrandEmerald else Color.White.copy(alpha = 0.24f),
                            shape = buttonRadius
                        )
                        .then(if (upFocusRequester != null) Modifier.focusProperties { up = upFocusRequester } else Modifier)
                        .tvFocusHighlight(buttonRadius, BrandEmerald)
                        .clickable(onClick = onToggleWatchlist)
                        .testTag("hero_watchlist_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (inWatchlist) CinedorIcons.Bookmark else CinedorIcons.BookmarkBorder,
                            contentDescription = null,
                            tint = if (inWatchlist) BrandEmerald else PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (inWatchlist) "Saved" else "Add to list",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onPrevBanner != null && onNextBanner != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(buttonHeight)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(0.9.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .then(if (upFocusRequester != null) Modifier.focusProperties { up = upFocusRequester } else Modifier)
                            .tvFocusHighlight(CircleShape, PureWhite)
                            .clickable(onClick = onPrevBanner)
                            .testTag("hero_tv_prev_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous featured title",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(buttonHeight)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(0.9.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .then(if (upFocusRequester != null) Modifier.focusProperties { up = upFocusRequester } else Modifier)
                            .tvFocusHighlight(CircleShape, PureWhite)
                            .clickable(onClick = onNextBanner)
                            .testTag("hero_tv_next_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next featured title",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerIndicators(
    count: Int,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 1) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val active = activeIndex == index
            val dotWidth by animateDpAsState(
                targetValue = if (active) 20.dp else 5.dp,
                label = "hero_dot_width_$index"
            )
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width(dotWidth)
                    .clip(CircleShape)
                    .background(
                        if (active) BrandEmerald else Color.White.copy(alpha = 0.34f)
                    )
            )
        }
    }
}
