package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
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
import com.example.data.local.UpcomingReminder
import com.example.data.local.UserPreferences
import com.example.data.local.WatchHistoryItem
import com.example.data.local.WatchlistItem
import com.example.data.local.sanitizeLocalDocId
import com.example.data.model.ContentSource
import com.example.data.model.HomeFeed
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaItem
import com.example.data.model.SportsMatch
import com.example.data.model.isUnreleasedOrUpcoming
import com.example.data.remote.RemoteAppConfig
import com.example.ui.components.ApiErrorOrKeyCard
import com.example.ui.components.CategoryBannerChip
import com.example.ui.components.CineNovaBrandMark
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.EditorialSpotlightCard
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.HeroBannerCarousel
import com.example.ui.components.HeroLoadingSkeleton
import com.example.ui.components.PosterCard
import com.example.ui.components.ProvideCinemaShimmer
import com.example.ui.components.RemoteNoticeBanner
import com.example.ui.components.RemoteSponsorPromoCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.ShimmerPosterRow
import com.example.ui.components.SportsMatchCard
import com.example.ui.components.UpcomingReleaseCard
import com.example.ui.components.formatPlayerTime
import com.example.ui.components.isAndroidTvDevice
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldTinted
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaTintedSurface
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassPillSurface
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

private val BaseHomeTopTabs = listOf(
    "Live Sports" to R.string.home_tab_sports,
    "All" to R.string.home_tab_all,
    "Movies" to R.string.home_tab_movies,
    "Series" to R.string.home_tab_series,
    "Anime" to R.string.home_tab_anime,
    "Dramas" to R.string.home_tab_dramas,
    "Natok" to R.string.home_tab_natok,
    "Music" to R.string.home_tab_music,
    "Upcoming" to R.string.home_tab_upcoming
)

private fun buildVisibleHomeTopTabs(safeMode: Boolean): List<Pair<String, Int>> {
    if (safeMode) return BaseHomeTopTabs
    return listOf(
        "Live Sports" to R.string.home_tab_sports,
        "All" to R.string.home_tab_all,
        "Movies" to R.string.home_tab_movies,
        "Series" to R.string.home_tab_series,
        "Anime" to R.string.home_tab_anime,
        "Dramas" to R.string.home_tab_dramas,
        "18+" to R.string.home_tab_adult,
        "Natok" to R.string.home_tab_natok,
        "Music" to R.string.home_tab_music,
        "Upcoming" to R.string.home_tab_upcoming
    )
}

private val MovieSubTabs = listOf("Cinema", "TOP Movies", "New Bengali", "Bollywood")
private val SeriesSubTabs = listOf("Top Series", "Anime", "Asian Drama", "Indian Drama")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeState: HomeUiState,
    preferences: UserPreferences,
    watchlist: List<WatchlistItem>,
    history: List<WatchHistoryItem>,
    reminders: List<UpcomingReminder>,
    onSelectTab: (String) -> Unit,
    onCycleSource: (ContentSource) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onToggleReminder: (MediaItem) -> Unit,
    onSportsClick: (SportsMatch) -> Unit,
    onRetry: () -> Unit,
    onSelectSportsLeague: (String) -> Unit = {},
    onSelectMovieSubTab: (String) -> Unit = {},
    onSelectSeriesSubTab: (String) -> Unit = {},
    onOpenSection: (title: String, categoryPath: String, items: List<MediaItem>) -> Unit = { _, _, _ -> },
    onLoadMoreHomeTab: () -> Unit = {},
    onLoadMoreHomeDiscover: () -> Unit = {},
    onPrewarmMedia: (MediaItem) -> Unit = {},
    activeNoticeConfig: RemoteAppConfig? = null,
    onDismissNotice: () -> Unit = {},
    activeSponsorConfig: RemoteAppConfig? = null,
    remoteConfig: RemoteAppConfig? = null,
    modifier: Modifier = Modifier
) {
    val watchlistIds = remember(watchlist) {
        watchlist.map { it.contentId }.toSet() + watchlist.map { it.id }.toSet()
    }
    val reminderIds = remember(reminders) {
        reminders.map { it.contentId }.toSet() + reminders.map { it.id }.toSet()
    }

    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }

    val listState = rememberLazyListState()
    val categoryBarFocusRequester = remember { FocusRequester() }
    val firstContentFocusRequester = remember { FocusRequester() }
    val selectedMovieSubTab = homeState.selectedMovieSubTab
    val selectedSeriesSubTab = homeState.selectedSeriesSubTab

    val successFeed = (homeState.feedState as? UiState.Success)?.data
    val heroPool = remember(successFeed) {
        if (successFeed == null) {
            emptyList()
        } else {
            val trending = successFeed.trendingItems
            val sections = successFeed.sections
                .filterNot { it.isUpcoming }
                .flatMap { it.items }
            (trending + sections)
                .filter { it.hasResource }
                .distinctBy { "${it.source.lowercase()}:${it.id}" }
        }
    }

    // Curated New Releases 2026: strictly genuine playable 2026 titles first (blocks unreleased hasResource=false & old pre-2025 re-uploads)
    val newReleases2026 = remember(heroPool, successFeed?.upcomingItems, homeState.curatedShelves, homeState.updates24h, isTvDevice) {
        val todayIso = com.example.data.model.currentDeviceDateIso()
        val upcomingKeys = successFeed?.upcomingItems.orEmpty()
            .flatMap { listOf(it.id, it.title.lowercase().trim()) }
            .toSet()

        fun MediaItem.isPlayableRelease(): Boolean = !isUnreleasedOrUpcoming(upcomingKeys, todayIso)

        val shelfAll = homeState.curatedShelves
            .firstOrNull { it.id == "curated_new_2026" }
            ?.items.orEmpty()
            .filter { it.isPlayableRelease() }
        val updatesPlayable = homeState.updates24h.filter { it.isPlayableRelease() }
        val poolPlayable = heroPool.filter { it.isPlayableRelease() }

        val fresh24h2026 = updatesPlayable.filter { it.releaseYearRank() >= 2026 }
        val shelf2026 = shelfAll.filter { it.releaseYearRank() >= 2026 }
        val feed2026 = poolPlayable.filter { it.releaseYearRank() >= 2026 }
        val fresh24hIds = fresh24h2026.map { it.id }.toSet()

        val combined2026 = (fresh24h2026 + shelf2026 + feed2026)
            .distinctBy { it.title.lowercase().trim() }

        // Only backfill with playable 2025 titles if fewer than 10 genuine playable 2026 titles exist
        val poolWithBackfill = if (combined2026.size >= 10) {
            combined2026
        } else {
            val backfill2025 = (
                updatesPlayable.filter { it.releaseYearRank() == 2025 } +
                    shelfAll.filter { it.releaseYearRank() == 2025 } +
                    poolPlayable.filter { it.releaseYearRank() == 2025 }
                ).distinctBy { it.title.lowercase().trim() }
            (combined2026 + backfill2025).distinctBy { it.title.lowercase().trim() }
        }

        if (isTvDevice) {
            poolWithBackfill
                .sortedWith(
                    compareByDescending<MediaItem> { it.releaseYearRank() }
                        .thenByDescending { !it.title.contains("[CAM]", ignoreCase = true) }
                        .thenByDescending { it.id in fresh24hIds }
                )
                .take(15)
        } else {
            val (hdFirst, camLast) = poolWithBackfill.partition { !it.title.contains("[CAM]", ignoreCase = true) }
            val (hd2026, hd2025) = hdFirst.partition { it.releaseYearRank() >= 2026 }
            (hd2026 + hd2025 + camLast).take(15)
        }
    }

    // Hero Carousel: TV leads strictly with latest 2026 HD releases; Mobile preserves original banner feed
    val heroBanners = remember(successFeed?.banners, remoteConfig?.pinnedHeroItems, newReleases2026, homeState.updates24h, isTvDevice) {
        val pinned = remoteConfig?.pinnedHeroItems.orEmpty()
        if (isTvDevice) {
            val pinnedKeys = pinned.map { it.title.lowercase().trim() }.toSet()
            val baseCandidates = (successFeed?.banners.orEmpty() + homeState.updates24h + newReleases2026)
                .filter { it.posterUrl.isNotBlank() || it.backdropUrl.isNotBlank() }
                .filterNot { it.title.lowercase().trim() in pinnedKeys }
                .distinctBy { it.title.lowercase().trim() }
                .sortedWith(
                    compareByDescending<MediaItem> { it.releaseYearRank() }
                        .thenByDescending { !it.title.contains("[CAM]", ignoreCase = true) }
                        .thenByDescending { it.backdropUrl.isNotBlank() }
                )
            (pinned + baseCandidates).distinctBy { it.title.lowercase().trim() }.take(10)
        } else {
            val base = successFeed?.banners.orEmpty()
            (pinned + base).distinctBy { it.title.lowercase().trim() }.take(10)
        }
    }
    val effectiveSectionOrder = remember(remoteConfig?.homeLayoutOrder, remoteConfig?.hiddenHomeSections, isTvDevice) {
        val configured = remoteConfig?.homeLayoutOrder.orEmpty()
        val hidden = remoteConfig?.hiddenHomeSections.orEmpty()
        val baseOrder = if (isTvDevice) {
            listOf("featured", "new2026") + configured + RemoteAppConfig.DEFAULT_HOME_LAYOUT_ORDER
        } else {
            configured + RemoteAppConfig.DEFAULT_HOME_LAYOUT_ORDER
        }
        baseOrder
            .distinct()
            .filterNot { it in hidden || it == "sports" }
    }
    val isFullHomeWithHero = homeState.selectedTab == "All" &&
        (homeState.feedState is UiState.Loading || heroBanners.isNotEmpty())
    LaunchedEffect(successFeed, heroBanners, isTvDevice) {
        if (isTvDevice) return@LaunchedEffect
        val feed = successFeed ?: return@LaunchedEffect
        kotlinx.coroutines.delay(250L)
        val loader = Coil.imageLoader(context)
        heroBanners.take(1).forEach { banner ->
            val heroUrl = banner.backdropUrl.ifBlank { banner.posterUrl }.trim()
            if (heroUrl.isNotBlank()) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(heroUrl)
                        .memoryCacheKey(heroUrl)
                        .diskCacheKey(heroUrl)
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
        val firstVisiblePosters = (feed.trendingItems + feed.sections.flatMap { it.items })
            .distinctBy { it.posterUrl }
            .take(6)
        firstVisiblePosters.forEach { posterItem ->
            val url = posterItem.posterUrl.ifBlank { posterItem.backdropUrl }.trim()
            if (url.isNotBlank()) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(url)
                        .memoryCacheKey(url)
                        .diskCacheKey(url)
                        .size(320, 480)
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

    val genrePreviews = remember(heroPool) {
        heroPool.mapNotNull { it.posterUrl.ifBlank { null } }
    }

    val trendingMovies = remember(successFeed, heroPool, selectedMovieSubTab, homeState.subTabMovies) {
        if (selectedMovieSubTab != "Cinema" && homeState.subTabMovies.isNotEmpty()) {
            homeState.subTabMovies.take(15)
        } else {
            // Preserve true trending order first before topping up from sections
            val orderedTrending = successFeed?.trendingItems.orEmpty()
            val prioritizedPool = (orderedTrending + heroPool)
                .distinctBy { it.title.lowercase().trim() }
            val moviesOnly = prioritizedPool.filter {
                it.mediaType == MediaCategoryType.MOVIE ||
                    (it.mediaType != MediaCategoryType.SERIES &&
                        it.mediaType != MediaCategoryType.ANIME &&
                        it.mediaType != MediaCategoryType.DRAMA)
            }.ifEmpty { prioritizedPool }
            when (selectedMovieSubTab) {
                "New Bengali" -> moviesOnly.filter {
                    it.title.contains("bengali", true) ||
                        it.title.contains("bangla", true) ||
                        it.languageBadge.contains("ben", true) ||
                        it.country.contains("bangladesh", true) ||
                        it.source.equals("movielinkbd", true)
                }
                "Bollywood" -> moviesOnly.filter {
                    it.title.contains("hindi", true) ||
                        it.languageBadge.contains("hindi", true) ||
                        it.country.contains("india", true)
                }
                "TOP Movies" -> moviesOnly.sortedByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
                else -> moviesOnly
            }.take(12)
        }
    }

    val trendingSeries = remember(successFeed, heroPool, selectedSeriesSubTab, homeState.subTabSeries) {
        if (selectedSeriesSubTab != "Top Series" && homeState.subTabSeries.isNotEmpty()) {
            homeState.subTabSeries.take(15)
        } else {
            val orderedTrending = successFeed?.trendingItems.orEmpty()
            val prioritizedPool = (orderedTrending + heroPool)
                .distinctBy { it.title.lowercase().trim() }
            val seriesOnly = prioritizedPool.filter {
                it.mediaType == MediaCategoryType.SERIES ||
                    it.mediaType == MediaCategoryType.ANIME ||
                    it.mediaType == MediaCategoryType.DRAMA
            }
            when (selectedSeriesSubTab) {
                "Anime" -> seriesOnly.filter {
                    it.mediaType == MediaCategoryType.ANIME ||
                        it.genres.any { g -> g.contains("anim", true) }
                }
                "Asian Drama" -> seriesOnly.filter {
                    it.mediaType == MediaCategoryType.DRAMA ||
                        it.country.contains("korea", true) ||
                        it.country.contains("china", true) ||
                        it.genres.any { g -> g.contains("drama", true) }
                }
                "Indian Drama" -> seriesOnly.filter {
                    it.country.contains("india", true) ||
                        it.languageBadge.contains("hindi", true)
                }
                else -> seriesOnly.ifEmpty { prioritizedPool.reversed() }
            }.take(12)
        }
    }

    // Dedicated Top Anime Showcase (promoted high on Home)
    val animeShowcaseItems = remember(heroPool, homeState.curatedShelves) {
        val curated = homeState.curatedShelves.firstOrNull { it.id == "curated_anime" }?.items.orEmpty()
        val fromPool = heroPool.filter {
            it.mediaType == MediaCategoryType.ANIME ||
                it.genres.any { g -> g.equals("anime", ignoreCase = true) }
        }
        (curated + fromPool)
            .distinctBy { it.title.lowercase().trim() }
            .take(15)
    }

    // Top Rated Masterpieces (IMDb 7.2+ across Movies, Series & Anime, sorted highest first)
    val topRatedMasterpieces = remember(heroPool, homeState.curatedShelves, successFeed?.banners) {
        val allCandidates = (heroPool + homeState.curatedShelves
            .filterNot { it.id == "curated_music" }
            .flatMap { it.items })
            .distinctBy { it.title.lowercase().trim() }
        val topBannerTitle = successFeed?.banners?.firstOrNull()?.title?.lowercase()?.trim()
        allCandidates
            .filter { item ->
                val score = item.rating.toDoubleOrNull() ?: 0.0
                score >= 7.2 &&
                    !item.title.contains("[CAM]", ignoreCase = true) &&
                    item.title.lowercase().trim() != topBannerTitle
            }
            .sortedByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
            .take(15)
    }

    // Apple TV+ Mid-Page Editorial Spotlight (highest-rated visual cinema feature with backdrop)
    val editorialSpotlightItem = remember(topRatedMasterpieces, trendingMovies, animeShowcaseItems, successFeed?.banners) {
        val bannerTitles = successFeed?.banners.orEmpty().take(2).map { it.title.lowercase().trim() }.toSet()
        val pool = (topRatedMasterpieces + animeShowcaseItems + trendingMovies)
            .distinctBy { it.title.lowercase().trim() }
        pool.firstOrNull {
            it.backdropUrl.isNotBlank() &&
                it.title.lowercase().trim() !in bannerTitles &&
                (it.rating.toDoubleOrNull() ?: 0.0) >= 7.0
        } ?: pool.firstOrNull { it.backdropUrl.isNotBlank() && it.title.lowercase().trim() !in bannerTitles }
            ?: pool.firstOrNull()
    }

    // Smart Recommended Movies & Hot Picks (excludes watched items, balances MovieBox + MovieLinkBD)
    val recommendedForYou = remember(
        heroPool,
        homeState.curatedShelves,
        homeState.updates24h,
        history,
        watchlist,
        newReleases2026,
        trendingMovies,
        successFeed?.banners
    ) {
        buildRecommendedHomeMovies(
            candidates = heroPool +
                homeState.curatedShelves
                    .filterNot { it.id == "curated_music" || it.id == "yt_music_songs" || it.id == "yt_bangla_natok" }
                    .flatMap { it.items } +
                homeState.updates24h,
            history = history,
            watchlist = watchlist,
            alreadyShownLeadTitles = (
                successFeed?.banners.orEmpty().take(2).map { it.title } +
                    newReleases2026.take(5).map { it.title } +
                    trendingMovies.take(5).map { it.title }
                ).map { it.lowercase().trim() }.toSet()
        )
    }
    val hasTasteHistory = remember(history, watchlist) {
        history.isNotEmpty() || watchlist.isNotEmpty()
    }

    // Items not yet shown in top flagship shelves so bottom Most Popular stays 100% fresh & non-repetitive
    val unseenPopularPool = remember(heroPool, newReleases2026, trendingMovies, recommendedForYou, topRatedMasterpieces, trendingSeries, animeShowcaseItems) {
        val shownKeys = (newReleases2026 + trendingMovies + recommendedForYou + topRatedMasterpieces + trendingSeries + animeShowcaseItems)
            .map { it.title.lowercase().trim() }
            .toSet()
        heroPool.filterNot { it.title.lowercase().trim() in shownKeys }
            .ifEmpty { heroPool }
            .distinctBy { it.title.lowercase().trim() }
    }

    val leagueTabs = remember(successFeed?.sportsMatches, homeState.sportsLeagues) {
        val matches = successFeed?.sportsMatches.orEmpty()
        val categories = buildList {
            if (matches.any { it.isLive }) add("Live Now")
            listOf("Cricket", "Football", "WWE", "Boxing", "Basketball", "Sports TV").forEach { cat ->
                if (matches.any { it.league.contains(cat, ignoreCase = true) }) add(cat)
            }
            homeState.sportsLeagues.forEach { if (it !in this) add(it) }
        }
        (listOf("All") + categories).distinct().take(12)
    }

    val filteredMatches = remember(successFeed?.sportsMatches, homeState.selectedSportsLeague) {
        val matches = successFeed?.sportsMatches.orEmpty()
        when (homeState.selectedSportsLeague) {
            "All" -> matches
            "Live Now" -> matches.filter { it.isLive }
            else -> matches.filter { it.league.contains(homeState.selectedSportsLeague, ignoreCase = true) }
        }
    }

    val sortedFilteredTabItems = remember(homeState.filteredItems, isTvDevice) {
        if (isTvDevice) {
            homeState.filteredItems.sortedByDescending { it.releaseYearRank() }
        } else {
            homeState.filteredItems
        }
    }
    val isAtTopOfList by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }
    val visibleTopTabs = remember(preferences.safeMode) {
        buildVisibleHomeTopTabs(preferences.safeMode)
    }
    LaunchedEffect(preferences.safeMode, homeState.selectedTab) {
        if (preferences.safeMode && homeState.selectedTab == "18+") {
            onSelectTab("All")
        }
    }
    val canJumpDownToContent = isTvDevice && successFeed != null && isAtTopOfList && when (homeState.selectedTab) {
        "Live Sports" -> leagueTabs.size > 1 || filteredMatches.isNotEmpty()
        "Upcoming" -> successFeed.upcomingItems.isNotEmpty()
        "Movies", "Series", "Anime", "Dramas", "18+", "Natok", "Music" ->
            !homeState.isCategoryLoading && sortedFilteredTabItems.isNotEmpty()
        else -> heroBanners.isNotEmpty()
    }

    val seeAllText = stringResource(R.string.see_all)
    var isPullRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(homeState.feedState) {
        if (isPullRefreshing && homeState.feedState !is UiState.Loading) {
            isPullRefreshing = false
        }
    }

    // Automatic Infinite Scroll: smoothly loads next page when user nears the bottom
    LaunchedEffect(
        listState,
        homeState.selectedTab,
        homeState.canLoadMoreHomeTab,
        homeState.isLoadingMoreHomeTab,
        homeState.canLoadMoreDiscover,
        homeState.isLoadingDiscoverMore
    ) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to info.totalItemsCount
        }.collect { (lastVisible, total) ->
            if (total >= 6 && lastVisible >= total - 3) {
                when (homeState.selectedTab) {
                    "All" -> if (homeState.canLoadMoreDiscover && !homeState.isLoadingDiscoverMore) {
                        onLoadMoreHomeDiscover()
                    }
                    "Movies", "Series", "Anime", "Dramas", "18+", "Natok", "Music" ->
                        if (homeState.canLoadMoreHomeTab && !homeState.isLoadingMoreHomeTab) {
                            onLoadMoreHomeTab()
                        }
                }
            }
        }
    }

    val overlayHeroTopBar = !isTvDevice && isFullHomeWithHero && homeState.feedState is UiState.Success

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!overlayHeroTopBar) {
                FloatingHomeTopBar(
                    listState = listState,
                    isFullHomeWithHero = false,
                    successFeed = successFeed,
                    tabs = visibleTopTabs,
                    selectedTab = homeState.selectedTab,
                    source = preferences.source,
                    isTvDevice = isTvDevice,
                    categoryBarFocusRequester = categoryBarFocusRequester,
                    firstContentFocusRequester = firstContentFocusRequester,
                    canJumpDownToContent = canJumpDownToContent,
                    onCycleSource = onCycleSource,
                    onOpenSearch = onOpenSearch,
                    onSelectTab = onSelectTab
                )
            }

            PullToRefreshBox(
                isRefreshing = isPullRefreshing,
                onRefresh = {
                    isPullRefreshing = true
                    onRetry()
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = if (overlayHeroTopBar) 0.dp else 6.dp,
                    bottom = 88.dp
                )
            ) {
                when (val feedState = homeState.feedState) {
                    is UiState.Loading -> {
                        item(key = "loading_hero") {
                            HeroLoadingSkeleton()
                        }
                    }

                is UiState.Error -> {
                    item(key = "home_error") {
                        Spacer(modifier = Modifier.height(24.dp))
                        ApiErrorOrKeyCard(
                            message = feedState.message,
                            isApiKeyMissing = feedState.isApiKeyMissing,
                            onRetry = onRetry
                        )
                    }
                }

                is UiState.Success -> {
                    val feed: HomeFeed = feedState.data

                    when (homeState.selectedTab) {
                        "Live Sports" -> {
                            item(key = "sports_only_header") {
                                // MovieBox Football circular league strip with emerald stadium top glow
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    BrandEmerald.copy(alpha = 0.14f),
                                                    ObsidianBackground
                                                )
                                            )
                                        )
                                        .padding(top = 8.dp, bottom = 12.dp)
                                ) {
                                    if (leagueTabs.size > 1) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            itemsIndexed(leagueTabs) { idx, league ->
                                                val isSel = homeState.selectedSportsLeague == league
                                                val ringColor = when {
                                                    isSel -> BrandEmerald
                                                    idx % 2 == 1 -> BrandCyan
                                                    else -> ObsidianBorder
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(66.dp)
                                                        .then(
                                                            if (idx == 0) {
                                                                Modifier
                                                                    .focusRequester(firstContentFocusRequester)
                                                                    .focusProperties { up = categoryBarFocusRequester }
                                                            } else Modifier
                                                        )
                                                        .clickable { onSelectSportsLeague(league) }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSel) BrandEmeraldTinted else ObsidianCard)
                                                            .border(
                                                                width = if (isSel) 1.8.dp else 1.dp,
                                                                color = ringColor,
                                                                shape = CircleShape
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = league.take(3).uppercase(),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 11.sp
                                                            ),
                                                            color = if (isSel) BrandEmerald else PureWhite
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(5.dp))
                                                    Text(
                                                        text = league,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 11.sp,
                                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                                                        ),
                                                        color = if (isSel) PureWhite else TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                    }
                                    SectionHeaderRow(title = stringResource(R.string.live_sports))
                                }
                            }
                            if (filteredMatches.isEmpty()) {
                                item(key = "sports_empty") {
                                    EmptyLibraryCard(
                                        icon = CinedorIcons.LiveTv,
                                        title = if (homeState.selectedSportsLeague == "All") {
                                            "No live matches right now"
                                        } else {
                                            "No active matches in ${homeState.selectedSportsLeague}"
                                        },
                                        subtitle = "Check back closer to kickoff for live streams and scores."
                                    )
                                }
                            } else {
                                val distinctMatches = filteredMatches.distinctBy { it.id }
                                itemsIndexed(distinctMatches, key = { _, m -> m.id }) { idx, match ->
                                    SportsMatchCard(
                                        match = match,
                                        cardWidth = null,
                                        onClick = { onSportsClick(match) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .then(
                                                if (idx == 0 && leagueTabs.size <= 1) {
                                                    Modifier
                                                        .focusRequester(firstContentFocusRequester)
                                                        .focusProperties { up = categoryBarFocusRequester }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        "Upcoming" -> {
                            item(key = "upcoming_only_header") {
                                SectionHeaderRow(title = stringResource(R.string.coming_soon))
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            if (feed.upcomingItems.isEmpty()) {
                                item(key = "upcoming_empty") {
                                    EmptyLibraryCard(
                                        icon = CinedorIcons.NotificationsNone,
                                        title = "No upcoming premieres listed yet",
                                        subtitle = "Pull down or tap another category to explore trending releases."
                                    )
                                }
                            } else {
                                val rows = feed.upcomingItems.sortedByDescending { it.releaseYearRank() }.chunked(3)
                                itemsIndexed(
                                    rows,
                                    key = { idx, row -> "up_row_${idx}_${row.firstOrNull()?.id.orEmpty()}" }
                                ) { rowIdx, rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEachIndexed { colIdx, item ->
                                            val docId = sanitizeLocalDocId(item.id, item.title)
                                            UpcomingReleaseCard(
                                                item = item,
                                                isReminded = reminderIds.contains(item.id) || reminderIds.contains(docId),
                                                onToggleReminder = { onToggleReminder(item) },
                                                onClick = { onOpenMedia(item) },
                                                cardWidth = null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(
                                                        if (rowIdx == 0 && colIdx == 0) {
                                                            Modifier.focusRequester(firstContentFocusRequester)
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .then(
                                                        if (rowIdx == 0) {
                                                            Modifier.focusProperties { up = categoryBarFocusRequester }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                            )
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        "Movies", "Series", "Anime", "Dramas", "18+", "Natok", "Music" -> {
                            item(key = "filtered_header") {
                                SectionHeaderRow(
                                    title = when (homeState.selectedTab) {
                                        "18+" -> "18+ Mature & Uncut"
                                        "Natok" -> "Bangla Natok & Drama"
                                        "Music" -> "Bangla & Hindi Songs"
                                        else -> "Top ${homeState.selectedTab}"
                                    },
                                    subtitle = if (homeState.selectedTab == "18+") {
                                        "Adults only • Hide anytime from Me → Settings"
                                    } else {
                                        null
                                    }
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            if (homeState.isCategoryLoading) {
                                item(key = "cat_shimmer") {
                                    ProvideCinemaShimmer {
                                        ShimmerPosterRow()
                                        Spacer(modifier = Modifier.height(14.dp))
                                        ShimmerPosterRow()
                                    }
                                }
                            } else if (sortedFilteredTabItems.isEmpty()) {
                                item(key = "cat_empty") {
                                    EmptyLibraryCard(
                                        icon = CinedorIcons.Movie,
                                        title = "No ${homeState.selectedTab} found on this server",
                                        subtitle = "Try switching to All Servers at the top or open Explore to search."
                                    )
                                }
                            } else if (homeState.selectedTab == "Music") {
                                // MovieBox Music Tab: "Explore by Genre" strip + 16:9 Music Cards with Cyan-Emerald Play CTA
                                item(key = "music_genre_strip") {
                                    val musicGenres = listOf("All Songs", "Bangla Hits", "Hindi Songs", "Lo-Fi", "Pop", "Classical")
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(musicGenres) { gIdx, gLabel ->
                                            CategoryBannerChip(
                                                label = gLabel,
                                                previewImageUrl = sortedFilteredTabItems.getOrNull(gIdx)?.posterUrl,
                                                accentColors = listOf(ObsidianCard, ObsidianCard),
                                                onClick = { onOpenSearch() }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                                itemsIndexed(
                                    sortedFilteredTabItems,
                                    key = { idx, media -> "music_card_${media.id}_$idx" }
                                ) { idx, media ->
                                    MovieBoxMusicVideoCard(
                                        item = media,
                                        onClick = { onOpenMedia(media) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 7.dp)
                                            .then(
                                                if (idx == 0) {
                                                    Modifier
                                                        .focusRequester(firstContentFocusRequester)
                                                        .focusProperties { up = categoryBarFocusRequester }
                                                } else Modifier
                                            )
                                    )
                                }
                            } else {
                                val rows = sortedFilteredTabItems.chunked(3)
                                itemsIndexed(
                                    rows,
                                    key = { idx, row -> "cat_${homeState.selectedTab}_${idx}_${row.firstOrNull()?.id.orEmpty()}" }
                                ) { rowIdx, rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEachIndexed { colIdx, media ->
                                            PosterCard(
                                                item = media,
                                                showNewBadge = media.releaseYearRank() >= 2026,
                                                onClick = { onOpenMedia(media) },
                                                cardWidth = null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(
                                                        if (rowIdx == 0 && colIdx == 0) {
                                                            Modifier.focusRequester(firstContentFocusRequester)
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .then(
                                                        if (rowIdx == 0) {
                                                            Modifier.focusProperties { up = categoryBarFocusRequester }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                            )
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                                if (homeState.canLoadMoreHomeTab) {
                                    item(key = "home_tab_load_more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = ObsidianCard,
                                                border = BorderStroke(0.9.dp, GlassHairline),
                                                onClick = {
                                                    if (!homeState.isLoadingMoreHomeTab) onLoadMoreHomeTab()
                                                },
                                                modifier = Modifier.tvFocusHighlight(CircleShape)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (homeState.isLoadingMoreHomeTab) {
                                                        CircularProgressIndicator(
                                                            color = PureWhite,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = "Loading more…",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = TextPrimary
                                                        )
                                                    } else {
                                                        Text(
                                                            text = stringResource(R.string.explore_load_more),
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                            color = PureWhite
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                }
                            }
                        }

                        else -> {
                            if (heroBanners.isNotEmpty()) {
                                item(key = "hero_banner") {
                                    HeroBannerCarousel(
                                        banners = heroBanners,
                                        watchlistIds = watchlistIds,
                                        onPlayClick = onOpenMedia,
                                        onToggleWatchlist = onToggleWatchlist,
                                        onActiveBannerSettled = onPrewarmMedia,
                                        playButtonFocusRequester = if (isTvDevice) firstContentFocusRequester else null,
                                        upFocusRequester = if (isTvDevice) categoryBarFocusRequester else null
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            } else {
                                item(key = "top_spacer") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }

                            if (activeNoticeConfig != null) {
                                item(key = "remote_notice_banner") {
                                    RemoteNoticeBanner(
                                        config = activeNoticeConfig,
                                        onDismiss = onDismissNotice
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }

                            // Continue Watching Shelf (Android TV Home only)
                            if (isTvDevice && history.isNotEmpty()) {
                                item(key = "home_continue_watching_shelf") {
                                    SectionHeaderRow(
                                        title = "Continue Watching",
                                        subtitle = "Resume right where you left off"
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(
                                            history.take(15),
                                            key = { idx, entry -> "cw_${entry.id}_$idx" }
                                        ) { _, entry ->
                                            ContinueWatchingHomeCard(
                                                entry = entry,
                                                onClick = { onResumeHistory(entry) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(22.dp))
                                }
                            }

                            // My Watchlist Shelf (Android TV Home only)
                            if (isTvDevice && watchlist.isNotEmpty()) {
                                item(key = "home_watchlist_shelf") {
                                    SectionHeaderRow(
                                        title = "My Watchlist",
                                        subtitle = "${watchlist.size} saved ${if (watchlist.size == 1) "title" else "titles"}"
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(
                                            watchlist.take(20),
                                            key = { idx, wl -> "wl_${wl.id}_$idx" }
                                        ) { _, wl ->
                                            PosterCard(
                                                item = wl.toMediaItem(),
                                                highlightRating = wl.rating.isNotBlank(),
                                                onClick = { onOpenMedia(wl.toMediaItem()) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(22.dp))
                                }
                            }

                            effectiveSectionOrder.forEach { sectionKey ->
                                when (sectionKey) {
                                    "featured" -> {
                                        val pinnedShelf = remoteConfig?.pinnedShelfItems.orEmpty()
                                        if (pinnedShelf.isNotEmpty()) {
                                            item(key = "admin_featured_shelf") {
                                                val shelfTitle = remoteConfig?.featuredShelfTitle
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: "Featured Picks"
                                                SectionHeaderRow(
                                                    title = shelfTitle,
                                                    subtitle = "Handpicked for you",
                                                    actionLabel = seeAllText,
                                                    onActionClick = {
                                                        onOpenSection(shelfTitle, "", pinnedShelf)
                                                    }
                                                )
                                                Spacer(modifier = Modifier.height(12.dp))
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    itemsIndexed(
                                                        pinnedShelf,
                                                        key = { idx, item -> "pin_${item.source}_${item.id}_$idx" }
                                                    ) { _, item ->
                                                        PosterCard(
                                                            item = item,
                                                            highlightRating = item.rating.isNotBlank(),
                                                            onClick = { onOpenMedia(item) }
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(24.dp))
                                            }
                                        }
                                    }

                                    "sports" -> if (feed.sportsMatches.isNotEmpty()) {
                                        item(key = "live_sports_shelf") {
                                            SectionHeaderRow(
                                                title = stringResource(R.string.live_sports),
                                                subtitle = "Cricket, Football, WWE & Sports TV",
                                                actionLabel = seeAllText,
                                                onActionClick = { onSelectTab("Live Sports") }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                items(feed.sportsMatches.distinctBy { it.id }.take(10), key = { it.id }) { match ->
                                                    SportsMatchCard(match = match, onClick = { onSportsClick(match) })
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "new2026" -> if (newReleases2026.isNotEmpty()) {
                                        item(key = "new_releases_2026_shelf") {
                                            SectionHeaderRow(
                                                title = "New Releases 2026",
                                                subtitle = "Fresh cinema movies & series",
                                                actionLabel = seeAllText,
                                                onActionClick = {
                                                    onOpenSection("New Releases 2026", "genre:new2026", newReleases2026)
                                                }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                itemsIndexed(
                                                    newReleases2026,
                                                    key = { idx, item -> "nr26_${item.source}_${item.id}_$idx" }
                                                ) { _, item ->
                                                    PosterCard(
                                                        item = item,
                                                        showNewBadge = item.year == "2026" || homeState.updates24h.any { it.id == item.id },
                                                        onClick = { onOpenMedia(item) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "trending_movies" -> if (trendingMovies.isNotEmpty() || homeState.isSubTabMoviesLoading) {
                                        item(key = "trending_movies_ranked") {
                                            SectionHeaderRow(
                                                title = stringResource(R.string.trending_movies),
                                                subtitle = "Most watched right now",
                                                actionLabel = seeAllText,
                                                onActionClick = { onSelectTab("Movies") }
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            ModernSubFilterRow(
                                                tabs = MovieSubTabs,
                                                selected = selectedMovieSubTab,
                                                onSelect = onSelectMovieSubTab
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            if (homeState.isSubTabMoviesLoading) {
                                                ProvideCinemaShimmer { ShimmerPosterRow() }
                                            } else if (trendingMovies.isEmpty()) {
                                                Text(
                                                    text = "No titles available for $selectedMovieSubTab right now.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                                )
                                            } else {
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    itemsIndexed(
                                                        trendingMovies,
                                                        key = { idx, item -> "tm_${selectedMovieSubTab}_${item.id}_$idx" }
                                                    ) { idx, item ->
                                                        PosterCard(
                                                            item = item,
                                                            rankNumber = idx + 1,
                                                            onClick = { onOpenMedia(item) }
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "recommended" -> if (recommendedForYou.size >= 3) {
                                        item(key = "recommended_for_you") {
                                            SectionHeaderRow(
                                                title = "Recommended For You",
                                                subtitle = if (hasTasteHistory) {
                                                    "Movies & hot hits tailored to your taste"
                                                } else {
                                                    "Hot trending movies & dual-server picks"
                                                },
                                                actionLabel = seeAllText,
                                                onActionClick = {
                                                    onOpenSection("Recommended For You", "", recommendedForYou)
                                                }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                itemsIndexed(
                                                    recommendedForYou,
                                                    key = { idx, item -> "rec_${item.source}_${item.id}_$idx" }
                                                ) { _, item ->
                                                    PosterCard(
                                                        item = item,
                                                        showNewBadge = item.year == "2026",
                                                        highlightRating = (item.rating.toDoubleOrNull() ?: 0.0) >= 7.0,
                                                        onClick = { onOpenMedia(item) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "top_rated" -> if (topRatedMasterpieces.size >= 3) {
                                        item(key = "top_rated_masterpieces") {
                                            SectionHeaderRow(
                                                title = "Top Rated Masterpieces",
                                                subtitle = "Critically acclaimed • IMDb 7.2+",
                                                actionLabel = seeAllText,
                                                onActionClick = {
                                                    onOpenSection("Top Rated Masterpieces", "", topRatedMasterpieces)
                                                }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                itemsIndexed(
                                                    topRatedMasterpieces,
                                                    key = { idx, item -> "trm_${item.source}_${item.id}_$idx" }
                                                ) { _, item ->
                                                    PosterCard(
                                                        item = item,
                                                        highlightRating = true,
                                                        onClick = { onOpenMedia(item) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "trending_series" -> if (trendingSeries.isNotEmpty() || homeState.isSubTabSeriesLoading) {
                                        item(key = "trending_series_ranked") {
                                            SectionHeaderRow(
                                                title = stringResource(R.string.trending_series),
                                                subtitle = "Binge-worthy shows, dramas & anime",
                                                actionLabel = seeAllText,
                                                onActionClick = { onSelectTab("Series") }
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            ModernSubFilterRow(
                                                tabs = SeriesSubTabs,
                                                selected = selectedSeriesSubTab,
                                                onSelect = onSelectSeriesSubTab
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            if (homeState.isSubTabSeriesLoading) {
                                                ProvideCinemaShimmer { ShimmerPosterRow() }
                                            } else if (trendingSeries.isEmpty()) {
                                                Text(
                                                    text = "No titles available for $selectedSeriesSubTab right now.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                                )
                                            } else {
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    itemsIndexed(
                                                        trendingSeries,
                                                        key = { idx, item -> "ts_${selectedSeriesSubTab}_${item.id}_$idx" }
                                                    ) { idx, item ->
                                                        PosterCard(
                                                            item = item,
                                                            rankNumber = idx + 1,
                                                            onClick = { onOpenMedia(item) }
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "spotlight" -> if (editorialSpotlightItem != null) {
                                        item(key = "editorial_mid_spotlight") {
                                            val spotDocId = sanitizeLocalDocId(editorialSpotlightItem.id, editorialSpotlightItem.title)
                                            val spotSaved = watchlistIds.contains(editorialSpotlightItem.id) || watchlistIds.contains(spotDocId)
                                            EditorialSpotlightCard(
                                                item = editorialSpotlightItem,
                                                inWatchlist = spotSaved,
                                                onPlayClick = { onOpenMedia(editorialSpotlightItem) },
                                                onToggleWatchlist = { onToggleWatchlist(editorialSpotlightItem) }
                                            )
                                            Spacer(modifier = Modifier.height(26.dp))
                                        }
                                    }

                                    "anime" -> if (animeShowcaseItems.size >= 3) {
                                        item(key = "top_anime_showcase") {
                                            SectionHeaderRow(
                                                title = "Top Anime Hits",
                                                subtitle = "Popular Japanese & dubbed anime",
                                                actionLabel = seeAllText,
                                                onActionClick = { onSelectTab("Anime") }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                itemsIndexed(
                                                    animeShowcaseItems,
                                                    key = { idx, item -> "anm_${item.source}_${item.id}_$idx" }
                                                ) { _, item ->
                                                    PosterCard(
                                                        item = item,
                                                        highlightRating = item.rating.isNotBlank(),
                                                        onClick = { onOpenMedia(item) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "genres" -> item(key = "moviebox_categories_strip") {
                                        SectionHeaderRow(
                                            title = stringResource(R.string.browse_genres),
                                            actionLabel = seeAllText,
                                            onActionClick = onOpenSearch
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            item {
                                                CategoryBannerChip(
                                                    label = "Bangla Natok",
                                                    previewImageUrl = genrePreviews.getOrNull(0),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onSelectTab("Natok") }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Songs & Music",
                                                    previewImageUrl = genrePreviews.getOrNull(1),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onSelectTab("Music") }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Bengali Cinema",
                                                    previewImageUrl = genrePreviews.getOrNull(2),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onOpenSection("Bengali & Kolkata Cinema", "genre:bengali", emptyList()) }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Bollywood",
                                                    previewImageUrl = genrePreviews.getOrNull(3),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onOpenSection("Bollywood Blockbusters", "genre:bollywood", emptyList()) }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Action & Sci-Fi",
                                                    previewImageUrl = genrePreviews.getOrNull(4),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onOpenSection("Action & Sci-Fi", "genre:action", emptyList()) }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Horror",
                                                    previewImageUrl = genrePreviews.getOrNull(5),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onOpenSection("Horror & Supernatural", "genre:horror", emptyList()) }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Thriller",
                                                    previewImageUrl = genrePreviews.getOrNull(6),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onOpenSection("Thriller & Crime", "genre:thriller", emptyList()) }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Romance",
                                                    previewImageUrl = genrePreviews.getOrNull(7),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onOpenSection("Romance & Comedy", "genre:romance", emptyList()) }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "K-Drama",
                                                    previewImageUrl = genrePreviews.getOrNull(8),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onSelectTab("Dramas") }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Top Anime",
                                                    previewImageUrl = genrePreviews.getOrNull(9),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onSelectTab("Anime") }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Binge Series",
                                                    previewImageUrl = genrePreviews.getOrNull(10),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = { onSelectTab("Series") }
                                                )
                                            }
                                            item {
                                                CategoryBannerChip(
                                                    label = "Explore All",
                                                    previewImageUrl = genrePreviews.getOrNull(11),
                                                    accentColors = listOf(ObsidianCard, ObsidianCard),
                                                    onClick = onOpenSearch
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(24.dp))
                                    }

                                    "sponsor" -> if (activeSponsorConfig != null) {
                                        item(key = "remote_sponsor_promo") {
                                            RemoteSponsorPromoCard(config = activeSponsorConfig)
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "curated" -> {
                                        val combinedHomeSections = (homeState.curatedShelves + feed.sections)
                                            .filterNot { it.id == "curated_new_2026" || it.id == "curated_anime" }
                                            .distinctBy { it.title.lowercase().trim() }
                                            .distinctBy { it.id }

                                        itemsIndexed(
                                            combinedHomeSections,
                                            key = { idx, section -> "sec_${section.id}_$idx" }
                                        ) { _, section ->
                                            val sectionSubtitle = when (section.id) {
                                                "curated_kdrama" -> "Acclaimed Korean & Asian series"
                                                "curated_bengali" -> "Bangla & Kolkata cinema hits"
                                                "curated_bollywood" -> "Popular Hindi blockbusters"
                                                "curated_music" -> "Direct HD songs • Screen-off audio ready"
                                                "curated_action" -> "High-octane action & sci-fi"
                                                "curated_thriller" -> "Edge-of-your-seat suspense & crime"
                                                "curated_horror" -> "Dark supernatural & horror picks"
                                                "curated_romance" -> "Feel-good romance & comedy"
                                                else -> null
                                            }
                                            SectionHeaderRow(
                                                title = section.title,
                                                subtitle = sectionSubtitle,
                                                actionLabel = seeAllText,
                                                onActionClick = {
                                                    if (section.id == "curated_music") {
                                                        onSelectTab("Music")
                                                    } else {
                                                        onOpenSection(section.title, section.categoryPath, section.items)
                                                    }
                                                }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                itemsIndexed(
                                                    section.items.take(18),
                                                    key = { idx, item -> "${section.id}_${item.id}_$idx" }
                                                ) { idx, item ->
                                                    PosterCard(
                                                        item = item,
                                                        rankNumber = if (section.isRanked && idx < 10) idx + 1 else null,
                                                        onClick = { onOpenMedia(item) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "upcoming" -> if (feed.upcomingItems.isNotEmpty()) {
                                        item(key = "coming_soon_shelf") {
                                            SectionHeaderRow(
                                                title = stringResource(R.string.coming_soon),
                                                actionLabel = seeAllText,
                                                onActionClick = { onSelectTab("Upcoming") }
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                itemsIndexed(
                                                    feed.upcomingItems.take(12),
                                                    key = { idx, item -> "up_${item.id}_$idx" }
                                                ) { _, item ->
                                                    val docId = sanitizeLocalDocId(item.id, item.title)
                                                    UpcomingReleaseCard(
                                                        item = item,
                                                        isReminded = reminderIds.contains(item.id) || reminderIds.contains(docId),
                                                        onToggleReminder = { onToggleReminder(item) },
                                                        onClick = { onOpenMedia(item) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }

                                    "popular" -> {
                                        val combinedDiscoverGrid = (unseenPopularPool.take(24) + homeState.discoverMoreItems)
                                            .distinctBy { it.title.lowercase().trim() }

                                        if (combinedDiscoverGrid.size >= 3) {
                                            item(key = "most_trending_header") {
                                                SectionHeaderRow(title = stringResource(R.string.most_popular))
                                                Spacer(modifier = Modifier.height(12.dp))
                                            }
                                            val popularRows = combinedDiscoverGrid.chunked(3)
                                            itemsIndexed(
                                                popularRows,
                                                key = { idx, row -> "pop_${idx}_${row.firstOrNull()?.id.orEmpty()}" }
                                            ) { _, rowItems ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 6.dp),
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
                                }
                            }

                            if (homeState.canLoadMoreDiscover) {
                                item(key = "home_discover_load_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = ObsidianCard,
                                            border = BorderStroke(0.9.dp, GlassHairline),
                                            onClick = {
                                                if (!homeState.isLoadingDiscoverMore) onLoadMoreHomeDiscover()
                                            },
                                            modifier = Modifier.tvFocusHighlight(CircleShape)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (homeState.isLoadingDiscoverMore) {
                                                    CircularProgressIndicator(
                                                        color = PureWhite,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Loading more…",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = TextPrimary
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Load More Movies & Shows",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                        color = PureWhite
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        }

        if (overlayHeroTopBar) {
            FloatingHomeTopBar(
                listState = listState,
                isFullHomeWithHero = true,
                successFeed = successFeed,
                tabs = visibleTopTabs,
                selectedTab = homeState.selectedTab,
                source = preferences.source,
                isTvDevice = isTvDevice,
                categoryBarFocusRequester = categoryBarFocusRequester,
                firstContentFocusRequester = firstContentFocusRequester,
                canJumpDownToContent = canJumpDownToContent,
                onCycleSource = onCycleSource,
                onOpenSearch = onOpenSearch,
                onSelectTab = onSelectTab,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * MovieBox-Exact Music Tab 16:9 Video Card with Cyan-Emerald Play CTA button.
 */
@Composable
private fun MovieBoxMusicVideoCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(12.dp)
    Surface(
        shape = cardShape,
        color = ObsidianCard,
        modifier = modifier
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ObsidianSurfaceVariant)
            ) {
                CinedorPosterImage(
                    primaryUrl = item.backdropUrl.ifBlank { item.posterUrl },
                    fallbackUrl = item.posterUrl,
                    title = item.title,
                    targetWidthPx = 720,
                    targetHeightPx = 405,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.qualityBadge.ifBlank { item.languageBadge.ifBlank { "HD" } },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = PureWhite
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                    Spacer(modifier = Modifier.height(2.dp))
                    val sub = listOfNotNull(
                        item.year.takeIf { it.isNotBlank() },
                        item.languageBadge.takeIf { it.isNotBlank() },
                        item.viewCountText.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").ifBlank { "HD Audio & Video" }
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.horizontalGradient(BrandGradientColors))
                        .clickable(onClick = onClick)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = OnPureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Play",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = OnPureWhite
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun FloatingHomeTopBar(
    listState: LazyListState,
    isFullHomeWithHero: Boolean,
    successFeed: HomeFeed?,
    tabs: List<Pair<String, Int>>,
    selectedTab: String,
    source: ContentSource,
    isTvDevice: Boolean,
    categoryBarFocusRequester: FocusRequester,
    firstContentFocusRequester: FocusRequester,
    canJumpDownToContent: Boolean,
    onCycleSource: (ContentSource) -> Unit,
    onOpenSearch: () -> Unit,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 80 }
    }
    val topBarBg = when {
        !isFullHomeWithHero -> ObsidianBackground
        isScrolled -> ObsidianBackground.copy(alpha = 0.96f)
        else -> Color.Transparent
    }

    val tickerTitles = remember(successFeed) {
        val titles = (successFeed?.trendingItems.orEmpty() + successFeed?.banners.orEmpty())
            .map { it.title }
            .distinct()
            .take(10)
        titles.ifEmpty { listOf("Prison Break", "Wind Breaker", "Solo Leveling", "Squid Game") }
    }
    var tickerIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(tickerTitles, isTvDevice) {
        if (isTvDevice) return@LaunchedEffect
        while (true) {
            delay(3400)
            tickerIndex = (tickerIndex + 1) % tickerTitles.size
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(topBarBg)
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Bare MovieBox-style Play-Download Brand Mark (zero container box)
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .testTag("source_switcher_chip"),
                contentAlignment = Alignment.Center
            ) {
                CineNovaBrandMark(
                    size = 34.dp,
                    showContainer = false
                )
            }

            // MovieBox-Exact Rounded Search Bar with rolling title & right Mint-Emerald "Search"
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isFullHomeWithHero && !isScrolled) {
                    Color(0x99353842)
                } else {
                    ObsidianSurfaceVariant
                },
                border = BorderStroke(
                    width = 0.5.dp,
                    color = Color.White.copy(alpha = if (isFullHomeWithHero && !isScrolled) 0.14f else 0.06f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .focusProperties {
                        down = categoryBarFocusRequester
                        if (isTvDevice) {
                            up = FocusRequester.Cancel
                        }
                    }
                    .tvFocusHighlight(RoundedCornerShape(10.dp), BrandEmerald)
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search_action),
                        tint = Color(0xFFB4B7C2),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (isTvDevice) {
                            Text(
                                text = "Search movies, series, anime…",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = Color(0xFFD0D3DC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            AnimatedContent(
                                targetState = tickerTitles[tickerIndex % tickerTitles.size],
                                transitionSpec = {
                                    (slideInVertically { it } + fadeIn()) togetherWith
                                        (slideOutVertically { -it } + fadeOut())
                                },
                                label = "search_ticker"
                            ) { currentTitle ->
                                Text(
                                    text = currentTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                    color = Color(0xFFE0E2EA),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.search_action),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = BrandEmerald
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // MovieBox-Exact Clean Borderless Editorial Category Text Tabs (Mobile) + Focus Pills (TV)
        val tabRowState = rememberLazyListState(initialFirstVisibleItemIndex = 1)
        LazyRow(
            state = tabRowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isTvDevice) 8.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(tabs, key = { _, pair -> pair.first }) { idx, (tabKey, labelRes) ->
                val selected = selectedTab == tabKey
                val label = stringResource(labelRes)
                val isAnchorTab = selected || (tabs.none { it.first == selectedTab } && idx == 0)
                if (isTvDevice) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) BrandEmeraldTinted else ObsidianCard.copy(alpha = 0.8f))
                            .border(
                                width = if (selected) 1.3.dp else 0.8.dp,
                                color = if (selected) BrandEmerald else ObsidianBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .then(if (isAnchorTab) Modifier.focusRequester(categoryBarFocusRequester) else Modifier)
                            .focusProperties {
                                if (canJumpDownToContent) {
                                    down = firstContentFocusRequester
                                }
                            }
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(12.dp),
                                focusBorderColor = if (selected) PureWhite else BrandEmerald
                            )
                            .clickable { onSelectTab(tabKey) }
                            .padding(horizontal = 15.dp, vertical = 8.dp)
                            .testTag("home_tab_${tabKey.lowercase().replace(" ", "_")}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = if (selected) PureWhite else TextSecondary
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSelectTab(tabKey) }
                            .padding(top = 4.dp, bottom = 2.dp)
                            .testTag("home_tab_${tabKey.lowercase().replace(" ", "_")}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = if (selected) 18.sp else 15.5.sp,
                                letterSpacing = (-0.2).sp
                            ),
                            color = if (selected) PureWhite else Color(0xFFA0A3AE)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(26.dp)
                                .clip(CircleShape)
                                .background(if (selected) PureWhite else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

private val TASTE_KEYWORDS = listOf(
    "bengali", "bangla", "hindi", "bollywood", "south", "tamil", "telugu",
    "action", "thriller", "horror", "romance", "comedy", "crime", "anime", "drama", "sci-fi"
)

/**
 * Scores unwatched movie-first recommendations from MovieBox & MovieLinkBD using the user's
 * watch history and watchlist types/keywords, while ensuring dual-server variety and avoiding
 * repeating the top posters immediately above.
 */
private fun buildRecommendedHomeMovies(
    candidates: List<MediaItem>,
    history: List<WatchHistoryItem>,
    watchlist: List<WatchlistItem>,
    alreadyShownLeadTitles: Set<String>
): List<MediaItem> {
    val watchedIds = (history.map { it.contentId } + history.map { it.id }).toSet()
    val watchedTitles = history.map { it.title.lowercase().trim() }.toSet()
    val preferredMediaTypes = (history.take(12).map { it.mediaType } + watchlist.take(12).map { it.mediaType }).toSet()
    val tasteBlob = buildString {
        history.take(12).forEach { append(' ').append(it.title.lowercase()) }
        watchlist.take(12).forEach {
            append(' ').append(it.title.lowercase()).append(' ').append(it.languageBadge.lowercase())
        }
    }
    val preferredKeywords = TASTE_KEYWORDS.filter { tasteBlob.contains(it) }

    val scored = candidates
        .asSequence()
        .filter {
            it.posterUrl.isNotBlank() &&
                !it.source.equals("youtube", ignoreCase = true) &&
                it.genres.none { g -> g.equals("music", ignoreCase = true) }
        }
        .filterNot { it.id in watchedIds || it.title.lowercase().trim() in watchedTitles }
        .filterNot { it.title.lowercase().trim() in alreadyShownLeadTitles }
        .distinctBy { it.title.lowercase().trim() }
        .map { item ->
            val text = "${item.title} ${item.languageBadge} ${item.country} ${item.genres.joinToString(" ")}".lowercase()
            var score = 0
            if (item.mediaType == MediaCategoryType.MOVIE) score += 16
            if (item.mediaType.wireValue in preferredMediaTypes) score += 14
            if (preferredKeywords.any { text.contains(it) }) score += 26
            when (item.year) {
                "2026" -> score += 22
                "2025" -> score += 14
                "2024" -> score += 6
            }
            val rating = item.rating.toDoubleOrNull() ?: 0.0
            if (rating >= 7.5) score += 18 else if (rating >= 6.8) score += 10
            if (item.source.equals("movielinkbd", ignoreCase = true)) score += 12
            if (!item.title.contains("[CAM]", ignoreCase = true)) score += 10
            item to score
        }
        .sortedByDescending { it.second }
        .map { it.first }
        .toList()

    val mbRecs = scored.filterNot { it.source.equals("movielinkbd", ignoreCase = true) }
    val mlbdRecs = scored.filter { it.source.equals("movielinkbd", ignoreCase = true) }
    return buildList {
        val maxLen = maxOf(mbRecs.size, mlbdRecs.size)
        for (i in 0 until maxLen) {
            if (i < mbRecs.size) add(mbRecs[i])
            if (i < mlbdRecs.size) add(mlbdRecs[i])
        }
    }.take(16)
}

private val YEAR_EXTRACT_REGEX = Regex("""(20\d{2})""")

private fun MediaItem.releaseYearRank(): Int {
    val fromField = YEAR_EXTRACT_REGEX.find(year)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (fromField != null) return fromField
    return YEAR_EXTRACT_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
}

@Composable
private fun ContinueWatchingHomeCard(
    entry: WatchHistoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = entry.progressFraction.coerceIn(0f, 1f)
    val isSeries = entry.mediaType != MediaCategoryType.MOVIE.wireValue ||
        entry.season > 1 || entry.episode > 1
    val resumeLabel = buildString {
        if (isSeries) {
            append("S${entry.season.coerceAtLeast(1)} E${entry.episode.coerceAtLeast(1)} • ")
        }
        append(formatPlayerTime(entry.positionMs))
        if (entry.durationMs > 0L) {
            append(" / ${formatPlayerTime(entry.durationMs)}")
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
            .width(214.dp)
            .clip(RoundedCornerShape(14.dp))
            .tvFocusHighlight(RoundedCornerShape(14.dp), CinemaRed)
            .clickable(onClick = onClick)
            .testTag("continue_watching_card_${entry.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ObsidianSurfaceVariant)
            ) {
                CinedorPosterImage(
                    primaryUrl = entry.posterUrl,
                    fallbackUrl = entry.posterUrl,
                    title = entry.title,
                    targetWidthPx = 480,
                    targetHeightPx = 270,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                // Centered Crimson Play Orb
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CinemaRed.copy(alpha = 0.92f))
                        .border(1.dp, PureWhite.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume ${entry.title}",
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                // Saved Resume Time Pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = resumeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = PureWhite,
                        maxLines = 1
                    )
                }
                // Bottom Crimson Progress Bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.06f))
                            .height(3.5.dp)
                            .background(CinemaRed)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (entry.positionMs > 5_000L) "Resume from ${formatPlayerTime(entry.positionMs)}" else "Watch again",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModernSubFilterRow(
    tabs: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    firstItemFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(tabs) { idx, tab ->
            val isSelected = selected == tab
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) ObsidianSurfaceVariant else Color.Transparent)
                    .then(
                        if (idx == 0 && firstItemFocusRequester != null) {
                            Modifier.focusRequester(firstItemFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (upFocusRequester != null) {
                            Modifier.focusProperties { up = upFocusRequester }
                        } else {
                            Modifier
                        }
                    )
                    .tvFocusHighlight(CircleShape, BrandEmerald)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = if (isSelected) 14.dp else 10.dp, vertical = 6.5.dp)
            ) {
                Text(
                    text = tab,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 13.5.sp
                    ),
                    color = if (isSelected) PureWhite else TextSecondary
                )
            }
        }
    }
}
