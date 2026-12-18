package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.example.ui.components.isAndroidTvDevice
import com.example.ui.components.tvFocusHighlight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CategoryChip
import com.example.data.model.ContentSource
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaItem
import com.example.ui.components.ApiErrorOrKeyCard
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.PosterCard
import com.example.ui.components.ProvideCinemaShimmer
import com.example.ui.components.RankedChartSkeletonRows
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.ShimmerPosterRow
import com.example.ui.components.formatShortPosterBadge
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RankBronze
import com.example.ui.theme.RankGold
import com.example.ui.theme.RankSilver
import com.example.ui.theme.ScrimDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ExploreUiState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ChartTabSpec(
    val key: String,
    val label: String
)

private val RankedChartTabs = listOf(
    ChartTabSpec("movies", "🔥 Hot Movies"),
    ChartTabSpec("tv", "Hot Series"),
    ChartTabSpec("anime", "Hot Anime"),
    ChartTabSpec("drama", "Hot Drama")
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    recentSearches: List<String>,
    onQueryChanged: (String) -> Unit,
    onExecuteSearch: (String?) -> Unit,
    onClearRecentSearches: () -> Unit,
    onResetSearchHub: () -> Unit,
    onBackToHome: () -> Unit,
    onSelectPlatform: (String?, String) -> Unit,
    onSelectCategoryChip: (CategoryChip) -> Unit,
    onSelectCategoryGroup: (String) -> Unit = {},
    onSelectResultSourceFilter: (ContentSource) -> Unit = {},
    onSelectSearchScope: (String) -> Unit = {},
    onUpdateFilter: (category: String?, genre: String?, year: String?) -> Unit,
    onLoadMore: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    val resultsAnchorFocusRequester = remember { FocusRequester() }
    val firstResultFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }
    val scope = rememberCoroutineScope()

    val isShowingResults = state.hasSubmittedSearch ||
        state.selectedPlatform != null ||
        state.selectedCategoryChip != null ||
        state.customSectionActive ||
        state.selectedGenre != "All" ||
        state.selectedYear != "All"

    val activeFilterCount = remember(state.selectedCategory, state.selectedGenre, state.selectedYear) {
        var count = 0
        if (state.selectedCategory != "movies") count++
        if (state.selectedGenre != "All") count++
        if (state.selectedYear != "All") count++
        count
    }

    var showFilterSheet by remember { mutableStateOf(false) }

    val hintPool = remember(state.hotSearches, state.rankedCharts) {
        val hot = state.hotSearches.filter { it.isNotBlank() }.take(8)
        val chartTitles = state.rankedCharts["movies"].orEmpty().map { it.title }.take(6)
        (hot + chartTitles).distinct().ifEmpty {
            listOf("Solo Leveling", "Squid Game", "Demon Slayer", "Avengers")
        }
    }
    var hintIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(hintPool) {
        while (true) {
            delay(3600)
            hintIndex = (hintIndex + 1) % hintPool.size
        }
    }
    val activeHint = hintPool.getOrElse(hintIndex) { stringResource(R.string.search_placeholder) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                if (!isTvDevice) focusManager.clearFocus()
                onExecuteSearch(spoken)
            }
        }
    }

    var selectedChartIndex by remember { mutableIntStateOf(0) }
    var programmaticChartScroll by remember { mutableStateOf(false) }
    val chartRowState = rememberLazyListState()
    val chartSnapBehavior = rememberSnapFlingBehavior(lazyListState = chartRowState)

    val trendingChips = remember(state.hotSearches, state.rankedCharts) {
        state.hotSearches.ifEmpty {
            state.rankedCharts["movies"].orEmpty().map { it.title }.take(6)
        }
    }

    LaunchedEffect(chartRowState.isScrollInProgress, chartRowState.firstVisibleItemIndex) {
        if (!chartRowState.isScrollInProgress) {
            programmaticChartScroll = false
            val visibleIdx = chartRowState.firstVisibleItemIndex
            if (visibleIdx in RankedChartTabs.indices && selectedChartIndex != visibleIdx) {
                selectedChartIndex = visibleIdx
            }
        }
    }

    val categoryGroups = remember(state.categories) {
        val groups = state.categories.map { it.group.ifBlank { "Explore" } }.distinct()
        listOf("All") + groups
    }
    val visibleChips = remember(state.categories, state.selectedCategoryGroup) {
        if (state.selectedCategoryGroup == "All") {
            state.categories
        } else {
            state.categories.filter {
                it.group.ifBlank { "Explore" }.equals(state.selectedCategoryGroup, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .testTag("explore_screen")
    ) {
        // 1. Wide, Clean Obsidian Top Search Bar (maximum width for typed titles)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (!isTvDevice) focusManager.clearFocus()
                    if (isShowingResults || state.query.isNotBlank()) {
                        onResetSearchHub()
                    } else {
                        onBackToHome()
                    }
                },
                modifier = Modifier
                    .then(if (isTvDevice) Modifier.focusProperties { up = FocusRequester.Cancel } else Modifier)
                    .tvFocusHighlight(CircleShape)
                    .testTag("search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianCard)
                    .border(
                        width = if (state.query.isNotEmpty()) 1.dp else 0.7.dp,
                        color = if (state.query.isNotEmpty()) BrandEmerald.copy(alpha = 0.65f) else ObsidianBorder,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (state.query.isEmpty()) {
                        Text(
                            text = activeHint,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = state.query,
                        onValueChange = onQueryChanged,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = PureWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(BrandEmerald),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (state.query.isNotBlank()) {
                                    if (!isTvDevice) focusManager.clearFocus()
                                    onExecuteSearch(state.query)
                                } else {
                                    searchFocusRequester.requestFocus()
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isTvDevice) Modifier.focusProperties { up = FocusRequester.Cancel } else Modifier)
                            .focusRequester(searchFocusRequester)
                            .testTag("explore_search_input")
                    )
                }

                if (state.query.isEmpty()) {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a movie or series name")
                            }
                            runCatching { voiceSearchLauncher.launch(intent) }.onFailure {
                                Toast.makeText(context, "Voice search not available on this device", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .then(if (isTvDevice) Modifier.focusProperties { up = FocusRequester.Cancel } else Modifier)
                            .tvFocusHighlight(CircleShape)
                            .testTag("search_voice_button")
                    ) {
                        Icon(
                            imageVector = CinedorIcons.Mic,
                            contentDescription = "Voice search",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onQueryChanged("") },
                        modifier = Modifier
                            .size(28.dp)
                            .then(if (isTvDevice) Modifier.focusProperties { up = FocusRequester.Cancel } else Modifier)
                            .tvFocusHighlight(CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .then(if (isTvDevice) Modifier.focusProperties { up = FocusRequester.Cancel } else Modifier)
                            .tvFocusHighlight(RoundedCornerShape(8.dp), BrandEmerald)
                            .clickable {
                                if (!isTvDevice) focusManager.clearFocus()
                                onExecuteSearch(state.query)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("explore_search_action"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_action),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = BrandEmerald
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (activeFilterCount > 0) PureWhite else ObsidianCard)
                    .border(
                        0.7.dp,
                        if (activeFilterCount > 0) PureWhite else ObsidianBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .then(if (isTvDevice) Modifier.focusProperties { up = FocusRequester.Cancel } else Modifier)
                    .tvFocusHighlight(RoundedCornerShape(10.dp), BrandEmerald)
                    .clickable { showFilterSheet = true }
                    .testTag("explore_filter_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CinedorIcons.Tune,
                    contentDescription = stringResource(R.string.explore_filters),
                    tint = if (activeFilterCount > 0) OnPureWhite else PureWhite,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // 2. Scrollable Body
        val bodyListState = rememberLazyListState()
        val triggerSearchAction: (String?) -> Unit = { term ->
            if (isTvDevice) {
                scope.launch { bodyListState.scrollToItem(0) }
                if (isShowingResults) {
                    runCatching { resultsAnchorFocusRequester.requestFocus() }
                } else {
                    runCatching { searchFocusRequester.requestFocus() }
                }
            } else {
                focusManager.clearFocus()
            }
            onExecuteSearch(term)
        }
        var lastAutoFocusedCatalogKey by remember { mutableStateOf("") }
        val currentCatalogKey = "${state.activeCatalogTitle}|${state.searchScope}|${state.selectedCategory}|${state.selectedGenre}|${state.selectedYear}"
        LaunchedEffect(isTvDevice, isShowingResults, currentCatalogKey, state.itemsState) {
            if (!isTvDevice) return@LaunchedEffect
            if (!isShowingResults) {
                lastAutoFocusedCatalogKey = ""
                return@LaunchedEffect
            }
            when (val itemsState = state.itemsState) {
                is UiState.Loading -> {
                    // Keep focus anchored inside Explore results header while loading so it never escapes to NavigationRail
                    lastAutoFocusedCatalogKey = ""
                    delay(40L)
                    runCatching { resultsAnchorFocusRequester.requestFocus() }
                }
                is UiState.Success -> {
                    if (lastAutoFocusedCatalogKey != currentCatalogKey) {
                        lastAutoFocusedCatalogKey = currentCatalogKey
                        delay(110L)
                        if (itemsState.data.isNotEmpty()) {
                            runCatching { firstResultFocusRequester.requestFocus() }
                        } else {
                            runCatching { resultsAnchorFocusRequester.requestFocus() }
                        }
                    }
                }
                else -> Unit
            }
        }
        LaunchedEffect(state.query, state.hasSubmittedSearch) {
            if (state.query.isNotBlank() && !state.hasSubmittedSearch) {
                bodyListState.scrollToItem(0)
            }
        }
        // Auto Infinite Scroll for Search, YouTube, Platform, and Category results
        LaunchedEffect(bodyListState, isShowingResults, state.canLoadMore, state.isLoadingMore) {
            if (!isShowingResults) return@LaunchedEffect
            snapshotFlow {
                val info = bodyListState.layoutInfo
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible to info.totalItemsCount
            }.collect { (lastVisible, total) ->
                if (total >= 4 && lastVisible >= total - 3 && state.canLoadMore && !state.isLoadingMore) {
                    onLoadMore()
                }
            }
        }
        LazyColumn(
            state = bodyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            val showLiveSuggestions = state.query.isNotBlank() && !state.hasSubmittedSearch &&
                (state.suggestedMovies.isNotEmpty() || state.suggestions.isNotEmpty() || state.isSuggestLoading)
            if (showLiveSuggestions) {
                item(key = "search_suggestions") {
                    val trimmedQ = state.query.trim()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .border(1.dp, GlassHairline, RoundedCornerShape(16.dp))
                            .testTag("explore_live_suggestions")
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            if (state.suggestedMovies.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Movies & Series",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = TextSecondary
                                    )
                                    if (state.isSuggestLoading) {
                                        CircularProgressIndicator(
                                            color = PureWhite,
                                            strokeWidth = 1.6.dp,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                state.suggestedMovies.take(5).forEachIndexed { idx, movie ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                            .clickable {
                                                if (!isTvDevice) focusManager.clearFocus()
                                                onOpenMedia(movie)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CinedorPosterImage(
                                            primaryUrl = movie.posterUrl,
                                            fallbackUrl = movie.backdropUrl,
                                            title = movie.title,
                                            targetWidthPx = 120,
                                            targetHeightPx = 170,
                                            showTitleOnError = false,
                                            modifier = Modifier
                                                .size(width = 40.dp, height = 56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = highlightSearchMatch(movie.title, trimmedQ),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp
                                                ),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            val metaText = buildList {
                                                add(movie.mediaType.label)
                                                if (movie.year.isNotBlank()) add(movie.year)
                                                if (movie.rating.isNotBlank()) add("★ ${movie.rating}")
                                                val lang = formatShortPosterBadge(movie.languageBadge)
                                                if (lang.isNotBlank()) add(lang)
                                            }.joinToString(" • ")
                                            Text(
                                                text = metaText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Open ${movie.title}",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (idx < state.suggestedMovies.take(5).lastIndex) {
                                        HorizontalDivider(
                                            color = ObsidianBorder.copy(alpha = 0.35f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    }
                                }
                            }

                            val movieTitleSet = remember(state.suggestedMovies) {
                                state.suggestedMovies.take(5).map { it.title.lowercase().trim() }.toSet()
                            }
                            val nameSuggestions = remember(state.suggestions, movieTitleSet) {
                                val distinctNames = state.suggestions.filterNot { it.lowercase().trim() in movieTitleSet }
                                if (distinctNames.isNotEmpty()) distinctNames.take(6) else state.suggestions.take(5)
                            }
                            if (nameSuggestions.isNotEmpty()) {
                                if (state.suggestedMovies.isNotEmpty()) {
                                    HorizontalDivider(
                                        color = ObsidianBorder.copy(alpha = 0.65f),
                                        thickness = 0.7.dp,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                nameSuggestions.forEach { suggestion ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                            .clickable { triggerSearchAction(suggestion) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = highlightSearchMatch(suggestion, trimmedQ),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else if (state.isSuggestLoading && state.suggestedMovies.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = PureWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Searching \"$trimmedQ\"…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isShowingResults) {
                val cleanRecents = recentSearches
                    .map { cleanSearchDisplayLabel(it) }
                    .filter { it.isNotBlank() && !it.startsWith("#") }
                    .distinctBy { it.lowercase() }

                if (cleanRecents.isNotEmpty()) {
                    item(key = "recent_searches_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.explore_recent_searches),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    ),
                                    color = TextPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .tvFocusHighlight(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onClearRecentSearches)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("clear_recent_searches_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = CinedorIcons.DeleteOutline,
                                        contentDescription = "Clear recent searches",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(cleanRecents.take(10), key = { "rec_${it.lowercase()}" }) { term ->
                                    SearchTagChip(
                                        text = term,
                                        onClick = { triggerSearchAction(term) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Instant visual Recommended Movies / Series right inside the search hub (visible above keyboard)
                val instantRecommendations = (state.rankedCharts["movies"].orEmpty() +
                    state.rankedCharts["tv"].orEmpty())
                    .distinctBy { it.title.lowercase().trim() }
                    .take(12)
                if (instantRecommendations.isNotEmpty()) {
                    item(key = "hub_recommended_posters") {
                        Spacer(modifier = Modifier.height(10.dp))
                        SectionHeaderRow(title = "Recommended For You")
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                instantRecommendations,
                                key = { idx, movie -> "hrec_${movie.source}_${movie.id}_$idx" }
                            ) { _, movie ->
                                PosterCard(
                                    item = movie,
                                    onClick = {
                                        if (!isTvDevice) focusManager.clearFocus()
                                        onOpenMedia(movie)
                                    },
                                    cardWidth = 108.dp
                                )
                            }
                        }
                    }
                }

                if (trendingChips.isNotEmpty()) {
                    item(key = "everyone_searching_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = CinemaRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.explore_hot_searches),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    ),
                                    color = TextPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val cleanTrending = trendingChips
                                .map { cleanSearchDisplayLabel(it) }
                                .filter { it.isNotBlank() }
                                .distinctBy { it.lowercase() }
                                .take(8)
                            val pairs = cleanTrending.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                pairs.forEachIndexed { rowIdx, pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEachIndexed { colIdx, hot ->
                                            val rank = rowIdx * 2 + colIdx + 1
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = ObsidianCard,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(0.75.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .tvFocusHighlight(RoundedCornerShape(12.dp), CinemaRed)
                                                    .clickable { triggerSearchAction(hot) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Text(
                                                        text = "$rank",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 11.5.sp
                                                        ),
                                                        color = if (rank <= 3) CinemaRed else TextMuted
                                                    )
                                                    Text(
                                                        text = hot,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.Medium,
                                                            fontSize = 13.sp
                                                        ),
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Ranked Charts Tabs + Snapping Carousel
                item(key = "ranked_charts_tabs") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Icon(
                            imageVector = CinedorIcons.Leaderboard,
                            contentDescription = stringResource(R.string.explore_top_charts),
                            tint = RankGold,
                            modifier = Modifier.size(20.dp)
                        )
                        RankedChartTabs.forEachIndexed { idx, tab ->
                            val selected = selectedChartIndex == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .tvFocusHighlight(RoundedCornerShape(8.dp), CinemaRed)
                                    .clickable {
                                        selectedChartIndex = idx
                                        programmaticChartScroll = true
                                        scope.launch {
                                            chartRowState.animateScrollToItem(idx)
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("chart_tab_${tab.key}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontSize = if (selected) 16.sp else 15.sp
                                    ),
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(if (selected) 28.dp else 0.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) PureWhite else Color.Transparent)
                                )
                            }
                        }
                    }
                }

                item(key = "ranked_charts_carousel") {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cardWidth: Dp = (maxWidth - 44.dp).coerceIn(280.dp, 400.dp)
                        val fallbackItems = (state.itemsState as? UiState.Success)?.data.orEmpty()

                        LazyRow(
                            state = chartRowState,
                            flingBehavior = chartSnapBehavior,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(RankedChartTabs, key = { _, t -> t.key }) { _, tab ->
                                val chartList = state.rankedCharts[tab.key].orEmpty()
                                    .ifEmpty { if (tab.key == "movies") fallbackItems.take(10) else emptyList() }
                                RankedChartCard(
                                    items = chartList,
                                    isLoading = chartList.isEmpty() && state.isChartsLoading,
                                    onOpenMedia = onOpenMedia,
                                    modifier = Modifier.width(cardWidth)
                                )
                            }
                        }
                    }
                }

                // OTT Platforms
                item(key = "ott_platforms") {
                    Spacer(modifier = Modifier.height(18.dp))
                    SectionHeaderRow(title = "Streaming Platforms")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.filterOptions.platforms) { (key, label) ->
                            val selected = state.selectedPlatform == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) PureWhite else ObsidianCard)
                                    .border(
                                        0.7.dp,
                                        if (selected) PureWhite else GlassSoftRim,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                    .clickable {
                                        if (selected) onSelectPlatform(null, "All") else onSelectPlatform(key, label)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("platform_chip_$key")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) OnPureWhite else TextPrimary
                                )
                            }
                        }
                    }
                }

                if (state.categories.isNotEmpty()) {
                    item(key = "api_categories") {
                        Spacer(modifier = Modifier.height(18.dp))
                        SectionHeaderRow(title = "Collections & Moods")
                        Spacer(modifier = Modifier.height(10.dp))
                        if (categoryGroups.size > 2) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(categoryGroups) { group ->
                                    val isGroupSelected = state.selectedCategoryGroup.equals(group, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (isGroupSelected) PureWhite else ObsidianCard)
                                            .border(
                                                0.65.dp,
                                                if (isGroupSelected) PureWhite else GlassSoftRim,
                                                CircleShape
                                            )
                                            .tvFocusHighlight(CircleShape, CinemaRed)
                                            .clickable { onSelectCategoryGroup(group) }
                                            .padding(horizontal = 13.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = group,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isGroupSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isGroupSelected) OnPureWhite else TextSecondary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                visibleChips,
                                key = { idx, chip -> "chip_${chip.id}_$idx" }
                            ) { _, chip ->
                                val selected = state.selectedCategoryChip?.id == chip.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) PureWhite else ObsidianCard)
                                        .border(
                                            0.65.dp,
                                            if (selected) PureWhite else GlassSoftRim,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                        .clickable { onSelectCategoryChip(chip) }
                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = chip.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) OnPureWhite else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "browse_by_genre_year") {
                    Spacer(modifier = Modifier.height(18.dp))
                    SectionHeaderRow(
                        title = "Browse by Genre & Year",
                        actionLabel = stringResource(R.string.explore_filters),
                        onActionClick = { showFilterSheet = true }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val genres = remember(state.filterOptions.genres) { listOf("All") + state.filterOptions.genres }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(genres) { genre ->
                            val selected = state.selectedGenre.equals(genre, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) PureWhite else ObsidianCard)
                                    .border(
                                        0.65.dp,
                                        if (selected) PureWhite else GlassSoftRim,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                    .clickable { onUpdateFilter(null, genre, null) }
                                    .padding(horizontal = 13.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) OnPureWhite else TextSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val years = remember(state.filterOptions.years) { listOf("All") + state.filterOptions.years }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(years) { year ->
                            val selected = state.selectedYear == year
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) PureWhite else ObsidianCard)
                                    .border(
                                        0.65.dp,
                                        if (selected) PureWhite else GlassSoftRim,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
                                    .clickable { onUpdateFilter(null, null, year) }
                                    .padding(horizontal = 13.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = year,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) OnPureWhite else TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                // Active Search / Filter Results View
                item(key = "active_results_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.activeCatalogTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = ObsidianCard,
                            modifier = Modifier
                                .border(0.9.dp, GlassHairline, CircleShape)
                                .focusRequester(resultsAnchorFocusRequester)
                                .tvFocusHighlight(CircleShape, CinemaRed)
                                .clickable(onClick = onResetSearchHub)
                                .testTag("reset_search_results_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Back to Charts",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureWhite
                                )
                            }
                        }
                    }
                }

                if (state.hasSubmittedSearch) {
                    item(key = "search_scope_filter_chips") {
                        val scopeOptions = remember {
                            listOf(
                                "ALL" to "All",
                                "YOUTUBE" to "YouTube",
                                "YOUTUBE_NEW" to "New on YouTube",
                                "MOVIES" to "Movies & Series"
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            items(scopeOptions, key = { it.first }) { (scopeKey, label) ->
                                val selected = state.searchScope == scopeKey
                                val isYtChip = scopeKey == "YOUTUBE" || scopeKey == "YOUTUBE_NEW"
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                selected && isYtChip -> CinemaRed
                                                selected -> PureWhite
                                                else -> ObsidianCard
                                            }
                                        )
                                        .border(
                                            width = 0.75.dp,
                                            color = when {
                                                selected && isYtChip -> CinemaRed
                                                selected -> PureWhite
                                                else -> GlassSoftRim
                                            },
                                            shape = CircleShape
                                        )
                                        .tvFocusHighlight(CircleShape, CinemaRed)
                                        .clickable { onSelectSearchScope(scopeKey) }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                        .testTag("search_scope_$scopeKey")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.5.sp
                                        ),
                                        color = when {
                                            selected && isYtChip -> PureWhite
                                            selected -> OnPureWhite
                                            else -> TextPrimary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                when (val itemsState = state.itemsState) {
                    is UiState.Loading -> {
                        item(key = "explore_shimmer") {
                            ProvideCinemaShimmer {
                                ShimmerPosterRow()
                                Spacer(modifier = Modifier.height(14.dp))
                                ShimmerPosterRow()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "explore_error") {
                            ApiErrorOrKeyCard(
                                message = itemsState.message,
                                isApiKeyMissing = itemsState.isApiKeyMissing,
                                onRetry = onRetry
                            )
                        }
                    }

                    is UiState.Success -> {
                        val filteredList = itemsState.data
                            .distinctBy { it.title.lowercase().trim() }

                        val shownTitles = filteredList.map { it.title.lowercase().trim() }.toSet()
                        val recommendedFallback = state.rankedCharts.values.flatten()
                            .filterNot { it.title.lowercase().trim() in shownTitles }
                            .distinctBy { it.title.lowercase().trim() }
                            .take(10)
                        val showRecommendedStrip = recommendedFallback.isNotEmpty() &&
                            (filteredList.size < 6 || state.hasSubmittedSearch)
                        val showPopularSearchesStrip = trendingChips.isNotEmpty() && state.hasSubmittedSearch

                        if (filteredList.isEmpty()) {
                            item(key = "explore_empty") {
                                EmptyLibraryCard(
                                    icon = Icons.Rounded.Search,
                                    title = stringResource(R.string.explore_no_results),
                                    subtitle = stringResource(R.string.explore_no_results_sub)
                                )
                            }
                        } else {
                            val rows = filteredList.chunked(3)
                            itemsIndexed(
                                rows,
                                key = { idx, row -> "res_${idx}_${row.firstOrNull()?.id.orEmpty()}" }
                            ) { rowIdx, rowItems ->
                                val isLastResultRow = rowIdx == rows.lastIndex
                                val isAbsoluteBottom = isLastResultRow &&
                                    !state.canLoadMore &&
                                    !showRecommendedStrip &&
                                    !showPopularSearchesStrip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEachIndexed { colIdx, item ->
                                        PosterCard(
                                            item = item,
                                            onClick = { onOpenMedia(item) },
                                            cardWidth = null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(
                                                    if (rowIdx == 0 && colIdx == 0) {
                                                        Modifier.focusRequester(firstResultFocusRequester)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .then(
                                                    if (isTvDevice && isAbsoluteBottom) {
                                                        Modifier.focusProperties { down = FocusRequester.Cancel }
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

                            if (state.canLoadMore) {
                                item(key = "load_more") {
                                    val isLoadMoreBottom = !showRecommendedStrip && !showPopularSearchesStrip
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Keep Load More focusable even while loading so Android TV focus never jumps to NavigationRail
                                        Surface(
                                            shape = CircleShape,
                                            color = ObsidianCard,
                                            onClick = { if (!state.isLoadingMore) onLoadMore() },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .border(0.9.dp, GlassHairline, CircleShape)
                                                .then(
                                                    if (isTvDevice && isLoadMoreBottom) {
                                                        Modifier.focusProperties { down = FocusRequester.Cancel }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .tvFocusHighlight(CircleShape, CinemaRed)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (state.isLoadingMore) {
                                                    CircularProgressIndicator(
                                                        color = PureWhite,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Loading…", color = TextPrimary)
                                                } else {
                                                    Text(stringResource(R.string.explore_load_more), color = TextPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showRecommendedStrip) {
                            item(key = "search_recommended_strip") {
                                Spacer(modifier = Modifier.height(10.dp))
                                SectionHeaderRow(title = "Recommended For You")
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                                ) {
                                    itemsIndexed(
                                        recommendedFallback,
                                        key = { idx, recItem -> "srec_${recItem.source}_${recItem.id}_$idx" }
                                    ) { _, recItem ->
                                        PosterCard(
                                            item = recItem,
                                            onClick = { onOpenMedia(recItem) },
                                            modifier = Modifier.then(
                                                if (isTvDevice && !showPopularSearchesStrip) {
                                                    Modifier.focusProperties { down = FocusRequester.Cancel }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (showPopularSearchesStrip) {
                            item(key = "search_related_names") {
                                Spacer(modifier = Modifier.height(14.dp))
                                SectionHeaderRow(title = "Popular Searches")
                                FlowRow(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    trendingChips.take(8).forEach { tagName ->
                                        SearchTagChip(
                                            text = tagName,
                                            onClick = { triggerSearchAction(tagName) },
                                            modifier = Modifier.then(
                                                if (isTvDevice) {
                                                    Modifier.focusProperties { down = FocusRequester.Cancel }
                                                } else {
                                                    Modifier
                                                }
                                            )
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

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.explore_filters),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onUpdateFilter("movies", "All", "All")
                                showFilterSheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.filterOptions.categories.forEach { (catKey, catLabel) ->
                        val selected = state.selectedCategory == catKey
                        FilterSheetPill(
                            label = catLabel,
                            selected = selected,
                            onClick = { onUpdateFilter(catKey, null, null) }
                        )
                    }
                }

                Text(
                    text = "Genre",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + state.filterOptions.genres).forEach { genre ->
                        val selected = state.selectedGenre.equals(genre, ignoreCase = true)
                        FilterSheetPill(
                            label = genre,
                            selected = selected,
                            onClick = { onUpdateFilter(null, genre, null) }
                        )
                    }
                }

                Text(
                    text = "Release Year",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + state.filterOptions.years).forEach { yr ->
                        val selected = state.selectedYear == yr
                        FilterSheetPill(
                            label = yr,
                            selected = selected,
                            onClick = { onUpdateFilter(null, null, yr) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PureWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showFilterSheet = false }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Apply Filters",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = OnPureWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSheetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) PureWhite else ObsidianCard)
            .border(
                0.7.dp,
                if (selected) PureWhite else GlassSoftRim,
                CircleShape
            )
            .tvFocusHighlight(CircleShape, CinemaRed)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) OnPureWhite else TextSecondary
        )
    }
}

@Composable
private fun SearchTagChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = ObsidianCard,
        modifier = modifier
            .border(0.8.dp, GlassSoftRim, CircleShape)
            .clip(CircleShape)
            .tvFocusHighlight(CircleShape, CinemaRed)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = TextPrimary.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun RankedChartCard(
    items: List<MediaItem>,
    isLoading: Boolean,
    onOpenMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        modifier = modifier.border(
            width = 0.7.dp,
            color = GlassSoftRim,
            shape = RoundedCornerShape(14.dp)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                RankedChartSkeletonRows()
            } else if (items.isEmpty()) {
                Text(
                    text = "No ranked entries available right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                items.take(10).forEachIndexed { index, item ->
                    RankedChartItemRow(
                        rank = index + 1,
                        item = item,
                        onClick = { onOpenMedia(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedChartItemRow(
    rank: Int,
    item: MediaItem,
    onClick: () -> Unit
) {
    val rankBg = when (rank) {
        1 -> RankGold
        2 -> RankSilver
        3 -> RankBronze
        else -> ObsidianSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .tvFocusHighlight(RoundedCornerShape(10.dp), CinemaRed)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 58.dp, height = 82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurfaceVariant)
        ) {
            CinedorPosterImage(
                primaryUrl = item.posterUrl,
                fallbackUrl = item.backdropUrl,
                title = item.title,
                targetWidthPx = 180,
                targetHeightPx = 250,
                showTitleOnError = false,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, ScrimDeep))
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(topStart = 10.dp, bottomEnd = 8.dp))
                    .background(rankBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    ),
                    color = if (rank <= 3) ObsidianBackground else TextPrimary
                )
            }

            val bottomTag = formatShortPosterBadge(item.languageBadge.ifBlank { item.qualityBadge })
            if (bottomTag.isNotBlank()) {
                Text(
                    text = bottomTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (item.mediaType == MediaCategoryType.MOVIE) {
                        CinedorIcons.Movie
                    } else {
                        CinedorIcons.LiveTv
                    },
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(13.dp)
                )

                val ratingVal = item.rating.trim()
                if (ratingVal.isNotBlank() && ratingVal != "0" && ratingVal != "0.0") {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = ratingVal,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CinemaGold
                    )
                }

                val metaParts = buildList {
                    if (item.year.isNotBlank()) add(item.year)
                    if (item.viewCountText.isNotBlank()) add(item.viewCountText)
                    if (item.country.isNotBlank()) add(item.country.substringBefore(","))
                    item.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
                if (metaParts.isNotEmpty()) {
                    val prefix = if (ratingVal.isNotBlank() && ratingVal != "0" && ratingVal != "0.0") "• " else ""
                    Text(
                        text = prefix + metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun cleanSearchDisplayLabel(raw: String): String {
    return raw
        .replace(Regex("^[#*\\s\\d.]+"), "")
        .replace("*", "")
        .replace(Regex("\\[[^\\]]*]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun highlightSearchMatch(text: String, query: String) = buildAnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) {
        append(text)
        return@buildAnnotatedString
    }
    val idx = text.indexOf(cleanQuery, ignoreCase = true)
    if (idx < 0) {
        append(text)
        return@buildAnnotatedString
    }
    append(text.substring(0, idx))
    withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.ExtraBold)) {
        append(text.substring(idx, idx + cleanQuery.length))
    }
    append(text.substring(idx + cleanQuery.length))
}
