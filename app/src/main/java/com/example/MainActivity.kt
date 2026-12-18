package com.example

import android.Manifest
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Icon as AndroidIcon
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.CineNovaAnalytics
import com.example.data.local.CinePulseDatabase
import com.example.data.local.ContentAlertScheduler
import com.example.data.local.DownloadStatus
import com.example.data.local.LocalLibraryRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.VideoDownloadManager
import com.example.data.local.sanitizeLocalDocId
import com.example.data.model.MediaItem
import com.example.data.remote.CinePulseApiClient
import com.example.data.remote.MovieBoxDirectClient
import com.example.data.remote.RemoteConfigRepository
import com.example.ui.components.CineNovaLaunchSplash
import com.example.ui.components.CinedorNavDestination
import com.example.ui.components.CinedorPremium3DNavBar
import com.example.ui.components.MaintenanceOverlayScreen
import com.example.ui.components.PipPlaybackBridge
import com.example.ui.components.RemoteUpdateDialog
import com.example.ui.components.SecretControlBottomSheet
import com.example.ui.components.isAndroidTvDevice
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.DetailPlayerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaTintedSurface
import com.example.ui.theme.CinePulseTheme
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.data.tv.TvDeepLinkTarget
import com.example.data.tv.TvHomeChannelManager
import com.example.ui.viewmodel.CinePulseViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private var isInPipModeState by mutableStateOf(false)
    private var pendingTvDeepLink by mutableStateOf<TvDeepLinkTarget?>(null)
    private var canAutoEnterPip: Boolean = false
    private var isPipMediaPlaying: Boolean = false
    private var pipReceiverRegistered: Boolean = false

    @Deprecated("Platform permission callback avoids legacy Fragment dependency lint on ActivityResult")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_NOTIF_PERMISSION &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            ContentAlertScheduler.schedule(applicationContext)
        }
    }

    private val pipControlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_PIP_CONTROL) return
            when (intent.getIntExtra(EXTRA_PIP_CMD, -1)) {
                CMD_PIP_REWIND -> PipPlaybackBridge.onSeekBy?.invoke(-10_000L)
                CMD_PIP_TOGGLE_PLAY -> PipPlaybackBridge.onTogglePlayPause?.invoke()
                CMD_PIP_FORWARD -> PipPlaybackBridge.onSeekBy?.invoke(10_000L)
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_NOTIF_PERMISSION = 4901
        private const val ACTION_PIP_CONTROL = "com.example.ACTION_PIP_CONTROL"
        private const val EXTRA_PIP_CMD = "extra_pip_cmd"
        private const val CMD_PIP_REWIND = 1
        private const val CMD_PIP_TOGGLE_PLAY = 2
        private const val CMD_PIP_FORWARD = 3

        @Volatile
        private var sharedImageLoader: ImageLoader? = null

        private fun getOrCreateImageLoader(context: android.content.Context): ImageLoader {
            sharedImageLoader?.let { return it }
            return synchronized(this) {
                sharedImageLoader?.let { return@synchronized it }
                val appCtx = context.applicationContext
                val isTv = appCtx.isAndroidTvDevice()
                val imageOkHttp = OkHttpClient.Builder()
                    .dispatcher(
                        Dispatcher().apply {
                            maxRequests = if (isTv) 12 else 24
                            maxRequestsPerHost = if (isTv) 6 else 10
                        }
                    )
                    .connectionPool(com.example.data.remote.CineNovaNetworkEngine.sharedConnectionPool)
                    .dns(com.example.data.remote.CineNovaNetworkEngine.dohDns)
                    .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                    .connectTimeout(4, TimeUnit.SECONDS)
                    .readTimeout(8, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true)
                    .addInterceptor { chain ->
                        val orig = chain.request()
                        val host = orig.url.host.lowercase()
                        val req = orig.newBuilder()
                            .header("User-Agent", MovieBoxDirectClient.CHROME_USER_AGENT)
                            .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                        val isMovieBoxImageHost = host.contains("aoneroom") ||
                            host.contains("hakunaymatata") ||
                            host.contains("pbcdn") ||
                            host.contains("pacdn") ||
                            host.contains("moviebox") ||
                            host.contains("movie-box")
                        if (isMovieBoxImageHost) {
                            req.header("Referer", MovieBoxDirectClient.DEFAULT_REFERER)
                        } else if (host.contains("movielinkbd")) {
                            req.header("Referer", "https://${orig.url.host}/")
                        }
                        if (host.contains("inepulse-edge.siamvai9474737.workers.dev")) {
                            val activeKey = CinePulseApiClient.currentActiveApiKey
                            if (activeKey.isNotBlank()) {
                                req.header("x-api-key", activeKey)
                            }
                        }
                        chain.proceed(req.build())
                    }
                    .build()

                ImageLoader.Builder(appCtx)
                    .okHttpClient(imageOkHttp)
                    .allowRgb565(true)
                    .allowHardware(true)
                    .memoryCache {
                        MemoryCache.Builder(appCtx)
                            .maxSizePercent(if (isTv) 0.18 else 0.25)
                            .build()
                    }
                    .diskCache {
                        DiskCache.Builder()
                            .directory(appCtx.cacheDir.resolve("cinedor_image_cache"))
                            .maxSizeBytes(if (isTv) 120L * 1024L * 1024L else 180L * 1024L * 1024L)
                            .build()
                    }
                    .respectCacheHeaders(false)
                    .crossfade(false)
                    .build()
                    .also { sharedImageLoader = it }
            }
        }
    }

    /** Asked only AFTER the launch splash finishes, so the system dialog never covers the intro. */
    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_CODE_NOTIF_PERMISSION
                )
            }
        }
    }

    private fun buildPipActions(): List<RemoteAction> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptyList()
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun makeAction(cmd: Int, iconRes: Int, title: String): RemoteAction {
            val intent = Intent(ACTION_PIP_CONTROL)
                .setPackage(packageName)
                .putExtra(EXTRA_PIP_CMD, cmd)
            val pi = PendingIntent.getBroadcast(this, cmd, intent, piFlags)
            return RemoteAction(
                AndroidIcon.createWithResource(this, iconRes),
                title,
                title,
                pi
            )
        }
        val playPauseAction = if (isPipMediaPlaying) {
            makeAction(CMD_PIP_TOGGLE_PLAY, android.R.drawable.ic_media_pause, "Pause")
        } else {
            makeAction(CMD_PIP_TOGGLE_PLAY, android.R.drawable.ic_media_play, "Play")
        }
        return listOf(
            makeAction(CMD_PIP_REWIND, android.R.drawable.ic_media_rew, "Rewind 10s"),
            playPauseAction,
            makeAction(CMD_PIP_FORWARD, android.R.drawable.ic_media_ff, "Forward 10s")
        )
    }

    private fun supportsPip(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
                !applicationContext.isAndroidTvDevice()
        }.getOrDefault(false)
    }

    private fun buildPipParams(autoEnter: Boolean = canAutoEnterPip): PictureInPictureParams? {
        if (!supportsPip()) return null
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(buildPipActions())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnter)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun refreshPipParams() {
        if (!supportsPip()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || isInPipModeState) {
            runCatching {
                buildPipParams(autoEnter = canAutoEnterPip)?.let { setPictureInPictureParams(it) }
            }
        }
    }

    private fun updateAutoPipConfig(enabled: Boolean) {
        canAutoEnterPip = enabled && supportsPip()
        refreshPipParams()
    }

    fun tryEnterPipMode(): Boolean {
        if (!supportsPip()) return false
        val params = buildPipParams(autoEnter = canAutoEnterPip) ?: return false
        // Mark PiP active BEFORE enterPictureInPictureMode so ON_PAUSE never pauses playback
        isInPipModeState = true
        val entered = runCatching {
            enterPictureInPictureMode(params)
        }.getOrDefault(false)
        if (!entered) {
            isInPipModeState = false
        }
        return entered
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            refreshPipParams()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (canAutoEnterPip && supportsPip() && !isInPipModeState) {
            tryEnterPipMode()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.data.remote.ServerHealthScorer.init(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !pipReceiverRegistered) {
            runCatching {
                ContextCompat.registerReceiver(
                    this,
                    pipControlReceiver,
                    IntentFilter(ACTION_PIP_CONTROL),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                pipReceiverRegistered = true
            }
        }
        PipPlaybackBridge.onPlaybackStateChanged = { playing ->
            runOnUiThread {
                if (isPipMediaPlaying != playing) {
                    isPipMediaPlaying = playing
                    refreshPipParams()
                }
            }
        }

        val loader = getOrCreateImageLoader(applicationContext)
        Coil.setImageLoader(loader)

        // Initialize crash-safe Firebase Analytics (Realtime online & install tracking)
        CineNovaAnalytics.initialize(applicationContext)

        // Schedule periodic New Hit Movie / New Bangla Natok / Broadcast notifications
        ContentAlertScheduler.ensureNotificationChannel(applicationContext)
        ContentAlertScheduler.schedule(applicationContext)

        pendingTvDeepLink = TvHomeChannelManager.parseWatchDeepLink(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CinePulseTheme {
                CinedorMainShell(
                    onSplashFinished = { requestNotificationPermissionIfNeeded() },
                    isInPipMode = isInPipModeState,
                    onCanAutoPipChanged = { updateAutoPipConfig(it) },
                    onEnterPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        { tryEnterPipMode() }
                    } else null,
                    pendingTvDeepLink = pendingTvDeepLink,
                    onConsumeTvDeepLink = { pendingTvDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        TvHomeChannelManager.parseWatchDeepLink(intent)?.let { target ->
            pendingTvDeepLink = target
        }
    }

    override fun onDestroy() {
        PipPlaybackBridge.onPlaybackStateChanged = null
        if (pipReceiverRegistered) {
            runCatching { unregisterReceiver(pipControlReceiver) }
            pipReceiverRegistered = false
        }
        super.onDestroy()
    }
}

private enum class CinedorTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(R.string.nav_home, CinedorIcons.HomeBoxFilled, CinedorIcons.HomeBoxOutlined, "nav_home"),
    EXPLORE(R.string.nav_explore, CinedorIcons.Explore, CinedorIcons.ExploreOutlined, "nav_explore"),
    REELS(R.string.nav_reels, CinedorIcons.CrownFilled, CinedorIcons.CrownOutlined, "nav_reels"),
    DOWNLOADS(R.string.nav_downloads, CinedorIcons.DownloadSquareFilled, CinedorIcons.DownloadSquareOutlined, "nav_downloads"),
    ME(R.string.nav_me, CinedorIcons.PersonFilled, CinedorIcons.PersonOutlined, "nav_me")
}

@Composable
fun CinedorMainShell(
    onSplashFinished: () -> Unit = {},
    isInPipMode: Boolean = false,
    onCanAutoPipChanged: (Boolean) -> Unit = {},
    onEnterPip: (() -> Unit)? = null,
    pendingTvDeepLink: TvDeepLinkTarget? = null,
    onConsumeTvDeepLink: () -> Unit = {}
) {
    val viewModel: CinePulseViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = CinePulseDatabase.getInstance(app)
                val libraryRepo = LocalLibraryRepository(db.libraryDao())
                CinePulseViewModel(
                    apiClient = CinePulseApiClient(cacheDir = app.cacheDir),
                    libraryRepository = libraryRepo,
                    preferencesRepository = UserPreferencesRepository(app),
                    downloadManager = VideoDownloadManager(app, libraryRepo),
                    remoteConfigRepository = RemoteConfigRepository()
                )
            }
        }
    )

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val downloads by viewModel.downloadsState.collectAsStateWithLifecycle()
    val apiStatus by viewModel.apiStatus.collectAsStateWithLifecycle()
    val isDualSiteActive by viewModel.isDualSiteActive.collectAsStateWithLifecycle()
    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val remoteConfigState by viewModel.remoteConfigState.collectAsStateWithLifecycle()

    val watchlist = (watchlistState as? UiState.Success)?.data.orEmpty()
    val watchlistIds = remember(watchlist) {
        watchlist.map { it.contentId }.toSet() + watchlist.map { it.id }.toSet()
    }
    val history = (historyState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val activeDownloadCount = remember(downloads) { downloads.count { it.isActive } }
    val readyOfflineCount = remember(downloads) { downloads.count { it.status == DownloadStatus.COMPLETED } }
    val liveRecommendations = remember(homeState.feedState) {
        val feed = (homeState.feedState as? UiState.Success)?.data
        if (feed == null) {
            emptyList()
        } else {
            (feed.trendingItems + feed.sections.flatMap { it.items })
                .distinctBy { "${it.source.lowercase()}:${it.id}" }
                .take(12)
        }
    }

    val shortsThumbUrl = remember(reelsState.reelsState, homeState.feedState) {
        val reelThumb = (reelsState.reelsState as? UiState.Success)?.data?.firstOrNull()?.posterUrl
        val homeThumb = (homeState.feedState as? UiState.Success)?.data?.banners?.firstOrNull()?.posterUrl
            ?: (homeState.feedState as? UiState.Success)?.data?.trendingItems?.firstOrNull()?.posterUrl
        reelThumb?.ifBlank { null } ?: homeThumb
    }

    var currentTab by rememberSaveable { mutableStateOf(CinedorTab.HOME) }
    LaunchedEffect(currentTab) {
        CineNovaAnalytics.logTabView(currentTab.name)
    }
    val shellContext = LocalContext.current
    val isTvDevice = remember(shellContext) { shellContext.isAndroidTvDevice() }
    var showLaunchSplash by rememberSaveable { mutableStateOf(!isTvDevice) }
    LaunchedEffect(isTvDevice) {
        if (isTvDevice) onSplashFinished()
    }
    var isShortsFullScreen by remember { mutableStateOf(false) }
    var showSecretControl by remember { mutableStateOf(false) }
    var bypassMaintenanceForOffline by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val shellHaptics = LocalHapticFeedback.current
    val initialTvNavFocusRequester = remember { FocusRequester() }
    var hasDoneInitialTvFocus by rememberSaveable { mutableStateOf(false) }

    // Open movie/series directly when launched from Android TV / Google TV Home Screen recommendation channel
    LaunchedEffect(pendingTvDeepLink) {
        val target = pendingTvDeepLink ?: return@LaunchedEffect
        viewModel.openMediaDetail(
            item = target.item,
            initialSeason = target.season,
            initialEpisode = target.episode,
            resumeMs = target.resumeMs,
            explicitEpisodeSelection = target.explicitEpisodeSelection
        )
        onConsumeTvDeepLink()
    }

    // Sync CineNova's Android TV Home Screen Recommendation Channel whenever live feed updates
    val successHomeFeed = (homeState.feedState as? UiState.Success)?.data
    LaunchedEffect(isTvDevice, successHomeFeed) {
        if (isTvDevice && successHomeFeed != null) {
            withContext(Dispatchers.IO) {
                TvHomeChannelManager.syncHomeChannel(shellContext, successHomeFeed)
            }
        }
    }

    // Sync unfinished Continue Watching items to Android TV / Google TV Play Next shelf
    LaunchedEffect(isTvDevice, history) {
        if (isTvDevice) {
            withContext(Dispatchers.IO) {
                TvHomeChannelManager.syncWatchNext(shellContext, history)
            }
        }
    }

    // Live Network Connectivity Observer (shows Offline Vault banner & auto-reloads when online returns)
    var isOnline by remember { mutableStateOf(true) }
    var wasOffline by remember { mutableStateOf(false) }
    DisposableEffect(shellContext) {
        val cm = shellContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        fun checkOnlineNow(): Boolean {
            if (cm == null) return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        isOnline = checkOnlineNow()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline = true
            }
            override fun onLost(network: Network) {
                isOnline = checkOnlineNow()
            }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                isOnline = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        val registered = runCatching {
            cm?.registerDefaultNetworkCallback(cb)
            cm != null
        }.getOrDefault(false)
        onDispose {
            if (registered) {
                runCatching { cm?.unregisterNetworkCallback(cb) }
            }
        }
    }
    LaunchedEffect(isOnline) {
        if (!isOnline) {
            wasOffline = true
        } else if (wasOffline) {
            wasOffline = false
            viewModel.loadHome(forceRefresh = true)
            viewModel.refreshRemoteConfig(showToast = false)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val selectedDetail = detailState.selectedItem
    LaunchedEffect(selectedDetail, detailState.selectedStream) {
        onCanAutoPipChanged(selectedDetail != null && detailState.selectedStream != null)
    }

    if (selectedDetail != null) {
        val detailDocId = sanitizeLocalDocId(selectedDetail.id, selectedDetail.title)
        val inWatchlist = watchlist.any { it.id == detailDocId || it.contentId == selectedDetail.id }

        Scaffold(
            containerColor = ObsidianBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            val subtitleContext = androidx.compose.ui.platform.LocalContext.current
            Box(modifier = Modifier.padding(innerPadding)) {
                DetailPlayerScreen(
                    state = detailState,
                    isInWatchlist = inWatchlist,
                    downloads = downloads,
                    staffState = staffState,
                    subtitleScale = preferences.subtitleScale,
                    autoPlayNextEpisode = preferences.autoPlayNextEpisode,
                    isInPipMode = isInPipMode,
                    onEnterPip = onEnterPip,
                    onBack = { viewModel.closeDetail() },
                    onToggleWatchlist = { viewModel.toggleWatchlist(it) },
                    onSelectEpisode = { se, ep -> viewModel.selectEpisode(se, ep) },
                    onSelectStream = { viewModel.selectStreamOption(it) },
                    onSelectCaption = { viewModel.selectCaptionTrack(it) },
                    onAddSubtitleFile = { uri, name, tr ->
                        viewModel.addCustomSubtitleFile(subtitleContext, uri, name, tr)
                    },
                    onAddSubtitleUrl = { url, label, tr ->
                        viewModel.addCustomSubtitleUrl(subtitleContext, url, label, tr)
                    },
                    onAddSubtitleText = { rawText, label, tr ->
                        viewModel.addCustomSubtitleText(subtitleContext, rawText, label, tr)
                    },
                    onTranslateCaptionToBangla = { track ->
                        viewModel.translateCaptionToBangla(subtitleContext, track)
                    },
                    onTranslateMovieToBangla = {
                        viewModel.translateBestAvailableToBangla(subtitleContext)
                    },
                    onSelectDub = { viewModel.switchDubLanguage(it) },
                    onDownloadStream = { viewModel.startOfflineDownload(it) },
                    onPlayOffline = { viewModel.openOfflineDownload(it) },
                    onViewDownloads = {
                        viewModel.closeDetail()
                        currentTab = CinedorTab.DOWNLOADS
                    },
                    onRetryStream = { viewModel.refreshCurrentStream() },
                    onRetryDetail = { viewModel.openMediaDetail(selectedDetail) },
                    onOpenRelated = { viewModel.openMediaDetail(it) },
                    onOpenStaff = { viewModel.openStaff(it) },
                    onCloseStaff = { viewModel.closeStaff() },
                    onProgressUpdate = { pos, dur, force -> viewModel.onPlaybackProgress(pos, dur, force) },
                    onStreamExhausted = { failed, httpCode -> viewModel.fallbackToNextStream(failed, httpCode) }
                )
            }
        }
        return
    }

    // Return cleanly to Home tab on system Back when on Explore/Shorts/Vault/Me
    BackHandler(enabled = currentTab != CinedorTab.HOME && !(currentTab == CinedorTab.REELS && isShortsFullScreen)) {
        currentTab = CinedorTab.HOME
    }

    val remoteConfig = remoteConfigState.config
    if (remoteConfig.maintenanceMode && !bypassMaintenanceForOffline) {
        MaintenanceOverlayScreen(
            config = remoteConfig,
            isRefreshing = remoteConfigState.isLoading,
            readyOfflineCount = readyOfflineCount,
            onRetry = { viewModel.refreshRemoteConfig(showToast = true) },
            onOpenOfflineDownloads = {
                bypassMaintenanceForOffline = true
                currentTab = CinedorTab.DOWNLOADS
            },
            onOpenSecretControl = { showSecretControl = true }
        )
        if (showSecretControl) {
            SecretControlBottomSheet(
                preferences = preferences,
                remoteState = remoteConfigState,
                apiStatus = apiStatus,
                isDualSiteActive = isDualSiteActive,
                onDismiss = { showSecretControl = false },
                onSyncRemoteConfig = { viewModel.refreshRemoteConfig(showToast = true) },
                onUpdateRemoteConfigUrl = { viewModel.updateRemoteConfigUrl(it) },
                onUpdateSource = { viewModel.updateSource(it) },
                onFollowRemoteSource = { viewModel.followRemoteSource() },
                onUpdateApiKey = { viewModel.updateCustomApiKey(it) },
                onPingEngine = { viewModel.checkApiStatus() }
            )
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val useNavRail = maxWidth >= 600.dp || isTvDevice

        LaunchedEffect(isTvDevice, useNavRail, showLaunchSplash, hasDoneInitialTvFocus) {
            if (isTvDevice && useNavRail && !showLaunchSplash && !hasDoneInitialTvFocus) {
                hasDoneInitialTvFocus = true
                delay(120L)
                runCatching { initialTvNavFocusRequester.requestFocus() }
            }
        }

        Scaffold(
            containerColor = ObsidianBackground,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useNavRail) 12.dp else 72.dp)
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = ObsidianBackground,
                            contentColor = TextPrimary
                        ) {
                            CinedorTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val tabLabel = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = { Text(tabLabel) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CinemaRed,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = CinemaTintedSurface,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier
                                        .then(
                                            if (tab == CinedorTab.HOME) {
                                                Modifier.focusRequester(initialTvNavFocusRequester)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .tvFocusHighlight(RoundedCornerShape(14.dp), CinemaRed)
                                        .testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180))
                                    .togetherWith(fadeOut(animationSpec = tween(120)))
                            },
                            label = "MainTabTransition"
                        ) { activeTab ->
                            when (activeTab) {
                                CinedorTab.HOME -> HomeScreen(
                                homeState = homeState,
                                preferences = preferences,
                                watchlist = watchlist,
                                history = history,
                                reminders = reminders,
                                onSelectTab = { viewModel.selectHomeTab(it) },
                                onCycleSource = { viewModel.updateSource(it) },
                                onOpenSearch = { currentTab = CinedorTab.EXPLORE },
                                onOpenMedia = { viewModel.openMediaDetail(it) },
                                onResumeHistory = { entry ->
                                    viewModel.openMediaDetail(
                                        item = entry.toMediaItem(),
                                        initialSeason = entry.season.coerceAtLeast(1),
                                        initialEpisode = entry.episode.coerceAtLeast(1),
                                        resumeMs = entry.positionMs,
                                        explicitEpisodeSelection = true
                                    )
                                },
                                onToggleWatchlist = { viewModel.toggleWatchlist(it) },
                                onToggleReminder = { viewModel.toggleReminder(it) },
                                onSportsClick = { match -> viewModel.openSportsMatch(match) },
                                onRetry = { viewModel.loadHome(forceRefresh = true) },
                                onSelectSportsLeague = { viewModel.selectSportsLeague(it) },
                                onSelectMovieSubTab = { viewModel.selectMovieSubTab(it) },
                                onSelectSeriesSubTab = { viewModel.selectSeriesSubTab(it) },
                                onOpenSection = { title, path, items ->
                                    viewModel.openExploreSection(title, path, items)
                                    currentTab = CinedorTab.EXPLORE
                                },
                                onLoadMoreHomeTab = { viewModel.loadMoreHomeTab() },
                                onLoadMoreHomeDiscover = { viewModel.loadMoreHomeDiscover() },
                                onPrewarmMedia = { viewModel.schedulePrewarmMediaItem(it) },
                                activeNoticeConfig = remoteConfig.takeIf {
                                    it.hasActiveNotice && !remoteConfigState.noticeDismissed
                                },
                                onDismissNotice = { viewModel.dismissRemoteNotice() },
                                activeSponsorConfig = remoteConfig.takeIf { it.hasActiveSponsor },
                                remoteConfig = remoteConfig
                            )

                            CinedorTab.EXPLORE -> ExploreScreen(
                                state = exploreState,
                                recentSearches = preferences.recentSearches,
                                onQueryChanged = { viewModel.onSearchQueryChanged(it) },
                                onExecuteSearch = { viewModel.executeSearch(it) },
                                onClearRecentSearches = { viewModel.clearRecentSearches() },
                                onResetSearchHub = { viewModel.resetExploreToHub() },
                                onBackToHome = { currentTab = CinedorTab.HOME },
                                onSelectPlatform = { key, label -> viewModel.selectPlatform(key, label) },
                                onSelectCategoryChip = { viewModel.selectExploreCategoryChip(it) },
                                onSelectCategoryGroup = { viewModel.selectExploreCategoryGroup(it) },
                                onSelectResultSourceFilter = { viewModel.setExploreResultSourceFilter(it) },
                                onSelectSearchScope = { viewModel.setExploreSearchScope(it) },
                                onUpdateFilter = { cat, genre, yr -> viewModel.updateFilter(cat, genre, yr) },
                                onLoadMore = { viewModel.loadFilteredCatalog(reset = false) },
                                onOpenMedia = { viewModel.openMediaDetail(it) },
                                onRetry = { viewModel.loadFilteredCatalog(reset = true) }
                            )

                            CinedorTab.REELS -> ReelsScreen(
                                state = reelsState,
                                trendingFallback = liveRecommendations,
                                watchlistIds = watchlistIds,
                                onEnsureLoaded = { viewModel.ensureReelsLoaded() },
                                onLoadMore = { viewModel.loadReels(reset = false) },
                                onOpenFullMedia = { viewModel.openMediaDetail(it) },
                                onToggleWatchlist = { viewModel.toggleWatchlist(it) },
                                onRetry = { viewModel.loadReels(reset = true) },
                                onFullScreenPlayerChanged = { isShortsFullScreen = it }
                            )

                            CinedorTab.DOWNLOADS -> DownloadsScreen(
                                downloads = downloads,
                                availableStorageBytes = remember(downloads.size) {
                                    viewModel.getAvailableStorageBytes()
                                },
                                forYouRecommendations = liveRecommendations,
                                onPlayOffline = { viewModel.openOfflineDownload(it) },
                                onPauseDownload = { viewModel.pauseOfflineDownload(it) },
                                onRetryDownload = { viewModel.retryOfflineDownload(it) },
                                onDeleteDownload = { viewModel.deleteOfflineDownload(it) },
                                onClearAllDownloads = { viewModel.clearAllDownloads() },
                                onExploreClick = { currentTab = CinedorTab.EXPLORE },
                                onOpenMedia = { viewModel.openMediaDetail(it) }
                            )

                            CinedorTab.ME -> LibraryProfileScreen(
                                preferences = preferences,
                                watchlist = watchlist,
                                history = history,
                                reminders = reminders,
                                downloads = downloads,
                                onOpenMedia = { viewModel.openMediaDetail(it) },
                                onOpenDownloadsTab = { currentTab = CinedorTab.DOWNLOADS },
                                onResumeHistory = { entry ->
                                    viewModel.openMediaDetail(
                                        item = entry.toMediaItem(),
                                        initialSeason = entry.season.coerceAtLeast(1),
                                        initialEpisode = entry.episode.coerceAtLeast(1),
                                        resumeMs = entry.positionMs,
                                        explicitEpisodeSelection = true
                                    )
                                },
                                onRemoveHistory = { viewModel.removeHistoryItem(it) },
                                onClearHistory = { viewModel.clearAllHistory() },
                                onRemoveReminder = { rem ->
                                    viewModel.toggleReminder(
                                        MediaItem(
                                            id = rem.contentId,
                                            title = rem.title,
                                            posterUrl = rem.posterUrl,
                                            releaseDate = rem.releaseDate
                                        )
                                    )
                                },
                                onUpdateLanguage = { viewModel.updateLanguage(it) },
                                onUpdateSafeMode = { viewModel.updateSafeMode(it) },
                                onUpdatePreferredQuality = { viewModel.updatePreferredQuality(it) },
                                onUpdateWifiOnlyDownloads = { viewModel.updateWifiOnlyDownloads(it) },
                                onUpdateAutoPlayNext = { viewModel.updateAutoPlayNextEpisode(it) },
                                onUpdateSubtitleScale = { viewModel.updateSubtitleScale(it) },
                                supportLabel = remoteConfig.supportLabel,
                                supportUrl = remoteConfig.supportUrl,
                                isCheckingUpdate = remoteConfigState.isLoading,
                                hasUpdateAvailable = remoteConfig.hasUpdateAvailable,
                                onCheckForUpdates = { viewModel.checkForAppUpdates() },
                                onOpenSecretControl = { showSecretControl = true }
                            )
                            }
                        }
                    }
                }

                // Smart Offline Connectivity Banner (1-tap jump to Offline Vault, auto-hides & reloads when back online)
                AnimatedVisibility(
                    visible = !isOnline && currentTab != CinedorTab.DOWNLOADS && !showLaunchSplash,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (useNavRail) 18.dp else 80.dp
                        )
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard.copy(alpha = 0.96f),
                        border = BorderStroke(0.8.dp, GlassHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CinemaRed)
                                )
                                Text(
                                    text = "No Internet Connection",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PureWhite)
                                    .tvFocusHighlight(CircleShape, CinemaRed)
                                    .clickable {
                                        shellHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentTab = CinedorTab.DOWNLOADS
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Open Vault",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = OnPureWhite
                                )
                            }
                        }
                    }
                }

                if (!useNavRail && !(currentTab == CinedorTab.REELS && isShortsFullScreen)) {
                    val activeDestination = when (currentTab) {
                        CinedorTab.HOME -> CinedorNavDestination.HOME
                        CinedorTab.EXPLORE -> CinedorNavDestination.EXPLORE
                        CinedorTab.REELS -> CinedorNavDestination.REELS
                        CinedorTab.DOWNLOADS -> CinedorNavDestination.DOWNLOADS
                        CinedorTab.ME -> CinedorNavDestination.ME
                    }
                    CinedorPremium3DNavBar(
                        currentDestination = activeDestination,
                        shortsThumbUrl = shortsThumbUrl,
                        activeDownloadCount = activeDownloadCount,
                        showMeBadge = remoteConfig.hasUpdateAvailable || reminders.isNotEmpty(),
                        onSelectDestination = { dest ->
                            shellHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentTab = when (dest) {
                                CinedorNavDestination.HOME -> CinedorTab.HOME
                                CinedorNavDestination.EXPLORE -> CinedorTab.EXPLORE
                                CinedorNavDestination.REELS -> CinedorTab.REELS
                                CinedorNavDestination.DOWNLOADS -> CinedorTab.DOWNLOADS
                                CinedorNavDestination.ME -> CinedorTab.ME
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        if (showLaunchSplash && !isInPipMode) {
            CineNovaLaunchSplash(
                onFinished = {
                    showLaunchSplash = false
                    onSplashFinished()
                }
            )
        }
    }

    if (remoteConfig.hasUpdateAvailable && (remoteConfig.forceUpdate || !remoteConfigState.updateDismissed)) {
        RemoteUpdateDialog(
            config = remoteConfig,
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }

    if (showSecretControl) {
        SecretControlBottomSheet(
            preferences = preferences,
            remoteState = remoteConfigState,
            apiStatus = apiStatus,
            isDualSiteActive = isDualSiteActive,
            onDismiss = { showSecretControl = false },
            onSyncRemoteConfig = { viewModel.refreshRemoteConfig(showToast = true) },
            onUpdateRemoteConfigUrl = { viewModel.updateRemoteConfigUrl(it) },
            onUpdateSource = { viewModel.updateSource(it) },
            onFollowRemoteSource = { viewModel.followRemoteSource() },
            onUpdateApiKey = { viewModel.updateCustomApiKey(it) },
            onPingEngine = { viewModel.checkApiStatus() }
        )
    }
}
