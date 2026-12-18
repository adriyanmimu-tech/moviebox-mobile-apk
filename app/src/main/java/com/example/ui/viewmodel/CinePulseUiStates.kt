package com.example.ui.viewmodel

import com.example.data.model.CaptionTrack
import com.example.data.model.CategoryChip
import com.example.data.model.ContentSource
import com.example.data.model.FilterOptions
import com.example.data.model.HomeFeed
import com.example.data.model.HomeSection
import com.example.data.model.MediaItem
import com.example.data.model.ReelItem
import com.example.data.model.StreamOption
import com.example.data.remote.RemoteAppConfig
import com.example.data.remote.RemoteConfigRepository

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val isApiKeyMissing: Boolean = false) : UiState<Nothing>
}

data class HomeUiState(
    val selectedTab: String = "All",
    val feedState: UiState<HomeFeed> = UiState.Loading,
    val filteredItems: List<MediaItem> = emptyList(),
    val isCategoryLoading: Boolean = false,
    val homeTabPage: Int = 1,
    val canLoadMoreHomeTab: Boolean = false,
    val isLoadingMoreHomeTab: Boolean = false,
    val updates24h: List<MediaItem> = emptyList(),
    val sportsLeagues: List<String> = emptyList(),
    val selectedSportsLeague: String = "All",
    val selectedMovieSubTab: String = "Cinema",
    val selectedSeriesSubTab: String = "Top Series",
    val subTabMovies: List<MediaItem> = emptyList(),
    val subTabSeries: List<MediaItem> = emptyList(),
    val isSubTabMoviesLoading: Boolean = false,
    val isSubTabSeriesLoading: Boolean = false,
    val curatedShelves: List<HomeSection> = emptyList(),
    val discoverMoreItems: List<MediaItem> = emptyList(),
    val discoverMorePage: Int = 1,
    val canLoadMoreDiscover: Boolean = true,
    val isLoadingDiscoverMore: Boolean = false
)

data class ExploreUiState(
    val query: String = "",
    val hasSubmittedSearch: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val suggestedMovies: List<MediaItem> = emptyList(),
    val isSuggestLoading: Boolean = false,
    val hotSearches: List<String> = emptyList(),
    val categories: List<CategoryChip> = emptyList(),
    val selectedCategoryGroup: String = "All",
    val filterOptions: FilterOptions = FilterOptions(),
    val rankedCharts: Map<String, List<MediaItem>> = emptyMap(),
    val isChartsLoading: Boolean = true,
    val selectedCategory: String = "movies",
    val selectedGenre: String = "All",
    val selectedYear: String = "All",
    val selectedPlatform: String? = null,
    val selectedCategoryChip: CategoryChip? = null,
    val customSectionActive: Boolean = false,
    val resultSourceFilter: ContentSource = ContentSource.ALL,
    val searchScope: String = "ALL",
    val activeCatalogTitle: String = "Discover Catalog",
    val itemsState: UiState<List<MediaItem>> = UiState.Loading,
    val page: Int = 1,
    val canLoadMore: Boolean = true,
    val isLoadingMore: Boolean = false
)

data class ReelsUiState(
    val reelsState: UiState<List<ReelItem>> = UiState.Loading,
    val page: Int = 1,
    val isLoadingMore: Boolean = false
)

data class DetailUiState(
    val selectedItem: MediaItem? = null,
    val detailState: UiState<com.example.data.model.MediaDetail> = UiState.Loading,
    val isMovie: Boolean = true,
    val selectedSeason: Int = 1,
    val selectedEpisode: Int = 1,
    val streams: List<StreamOption> = emptyList(),
    val selectedStream: StreamOption? = null,
    val failedStreamUrls: Set<String> = emptySet(),
    val captions: List<CaptionTrack> = emptyList(),
    val selectedCaption: CaptionTrack? = null,
    val isTranslatingBangla: Boolean = false,
    val subtitleStatusMessage: String? = null,
    val isStreamLoading: Boolean = false,
    val streamError: String? = null,
    val resumePositionMs: Long = 0L
)

data class RemoteConfigUiState(
    val config: RemoteAppConfig = RemoteAppConfig(),
    val isLoading: Boolean = false,
    val isLiveSynced: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val activeUrl: String = RemoteConfigRepository.DEFAULT_CONFIG_URL,
    val lastError: String? = null,
    val noticeDismissed: Boolean = false,
    val updateDismissed: Boolean = false
)
