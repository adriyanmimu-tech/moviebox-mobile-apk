package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import coil.Coil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.tvFocusHighlight
import com.example.R
import com.example.data.local.ContentAlertScheduler
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedMediaItem
import com.example.data.local.UpcomingReminder
import com.example.data.local.UserPreferences
import com.example.data.local.WatchHistoryItem
import com.example.data.local.WatchlistItem
import com.example.data.model.ContentLanguage
import com.example.data.model.MediaCategoryType
import com.example.data.model.MediaItem
import com.example.ui.components.CineNovaBrandMark
import com.example.ui.components.CinedorPosterImage
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.PosterCard
import com.example.ui.components.openExternalHttpsUrl
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldTinted
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.HotBadgeRed
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LiveEmeraldContainer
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
import com.example.ui.theme.VipGoldDark
import com.example.ui.theme.VipGoldLight
import com.example.ui.theme.VipGoldOnPill
import com.example.ui.theme.VipGoldRich
import kotlin.math.roundToInt

private enum class MeSheetType { NONE, MY_LIST, HISTORY, REMINDERS, SETTINGS }

private val QualityOptions = listOf("Auto", "4K", "1080p", "720p", "480p")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryProfileScreen(
    preferences: UserPreferences,
    watchlist: List<WatchlistItem>,
    history: List<WatchHistoryItem>,
    reminders: List<UpcomingReminder>,
    downloads: List<DownloadedMediaItem>,
    onOpenMedia: (MediaItem) -> Unit,
    onOpenDownloadsTab: () -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveReminder: (UpcomingReminder) -> Unit,
    onUpdateLanguage: (ContentLanguage) -> Unit,
    onUpdateSafeMode: (Boolean) -> Unit,
    onUpdatePreferredQuality: (String) -> Unit = {},
    onUpdateWifiOnlyDownloads: (Boolean) -> Unit = {},
    onUpdateAutoPlayNext: (Boolean) -> Unit = {},
    onUpdateSubtitleScale: (Float) -> Unit = {},
    supportLabel: String = "",
    supportUrl: String = "",
    isCheckingUpdate: Boolean = false,
    hasUpdateAvailable: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    onOpenSecretControl: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val appName = stringResource(R.string.app_name)
    var activeSheet by remember { mutableStateOf(MeSheetType.NONE) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastSecretTapMs by remember { mutableLongStateOf(0L) }

    val readyDownloadsCount = remember(downloads) { downloads.count { it.status == DownloadStatus.COMPLETED } }
    val activeDownloadsCount = remember(downloads) { downloads.count { it.isActive } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .testTag("me_profile_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Bar (QR / Quick Settings icon on right) + MovieBox Account Header + Emerald Strip + Gold Pro Banner
        item(key = "me_top_brand") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { activeSheet = MeSheetType.SETTINGS },
                        modifier = Modifier
                            .size(36.dp)
                            .tvFocusHighlight(CircleShape)
                            .testTag("me_top_settings_icon")
                    ) {
                        Icon(
                            imageVector = CinedorIcons.QrCodeScanner,
                            contentDescription = stringResource(R.string.me_settings),
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Account / Brand Header with Cyan-to-Emerald action button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CineNovaBrandMark(
                            size = 46.dp,
                            showContainer = false,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    val now = System.currentTimeMillis()
                                    secretTapCount = if (now - lastSecretTapMs <= 2500L) secretTapCount + 1 else 1
                                    lastSecretTapMs = now
                                    if (secretTapCount >= 7) {
                                        secretTapCount = 0
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenSecretControl()
                                    }
                                }
                                .testTag("me_brand_logo")
                        )
                        Column {
                            Text(
                                text = appName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF1F222A))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Free HD Vault • v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(BrandGradientColors))
                            .clickable { activeSheet = MeSheetType.SETTINGS }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.me_settings),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = OnPureWhite
                        )
                    }
                }

                // Subtle Dark-Emerald Status Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F2B22))
                        .clickable(onClick = onOpenDownloadsTab)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CinedorIcons.DownloadForOffline,
                            contentDescription = null,
                            tint = BrandEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Offline Vault • $readyDownloadsCount Ready • ${watchlist.size} Saved",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp
                            ),
                            color = BrandEmerald
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BrandEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Warm Cream-Gold Premium TV Pro Showcase Banner (exact video 00:29–00:31 match — 100% Free)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFF9E3AE), Color(0xFFECC87C), Color(0xFFC89C52))
                            )
                        )
                        .clickable(onClick = onCheckForUpdates)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x263B2608)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.CrownFilled,
                                    contentDescription = null,
                                    tint = Color(0xFF3B2608),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Premium TV Pro",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp
                                    ),
                                    color = Color(0xFF3B2608)
                                )
                                Text(
                                    text = "Unlimited Free HD • No Ads • Offline Vault",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = Color(0xFF5A3E15),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF3B2608))
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = when {
                                    isCheckingUpdate -> "Checking…"
                                    hasUpdateAvailable -> "Update"
                                    else -> "Active"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = Color(0xFFFDE6B0)
                            )
                        }
                    }
                }

                // MovieBox Rewards Center Dark-Amber Banner (video 00:29–00:30)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2A2217), Color(0xFF1E1C1A), Color(0xFF1A1C22))
                            )
                        )
                        .border(0.7.dp, Color(0x33C89C52), RoundedCornerShape(12.dp))
                        .clickable { activeSheet = MeSheetType.SETTINGS }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x2EC89C52)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CinedorIcons.CrownFilled,
                                contentDescription = null,
                                tint = Color(0xFFF5C563),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Rewards Center",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                color = Color(0xFFF5D080)
                            )
                            Text(
                                text = "Win big Prizes & Personalize Feed!",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = Color(0xFFB8A582),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFFB8A582),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // GROUP CARD 1: Watch History + My List + Reminders + Offline Downloads (MovieBox #1A1C22 borderless card)
        item(key = "me_group_library") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1A1C22),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeSheet = MeSheetType.HISTORY }
                            .padding(horizontal = 16.dp, vertical = 15.dp)
                            .testTag("me_watch_history_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = CinedorIcons.History,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.me_watch_history),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.5.sp
                                ),
                                color = PureWhite
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Watch History",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (history.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(history.take(12), key = { it.id }) { entry ->
                                WatchHistoryLandscapeCard(
                                    entry = entry,
                                    onClick = { onResumeHistory(entry) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Movies & shows you watch will appear here",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        )
                    }

                    HorizontalDivider(
                        color = ObsidianSurfaceVariant,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    CleanMeRow(
                        icon = CinedorIcons.BookmarkBorder,
                        title = stringResource(R.string.my_list),
                        trailingText = watchlist.size.toString(),
                        onClick = { activeSheet = MeSheetType.MY_LIST },
                        testTag = "me_my_list_row"
                    )

                    HorizontalDivider(
                        color = ObsidianSurfaceVariant,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    CleanMeRow(
                        icon = CinedorIcons.NotificationsNone,
                        title = stringResource(R.string.me_reminders),
                        trailingText = if (reminders.isEmpty()) "0" else null,
                        badgeCount = reminders.size.takeIf { it > 0 },
                        badgeColor = HotBadgeRed,
                        onClick = { activeSheet = MeSheetType.REMINDERS },
                        testTag = "me_reminders_row"
                    )

                    HorizontalDivider(
                        color = ObsidianSurfaceVariant,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    CleanMeRow(
                        icon = CinedorIcons.DownloadSquareOutlined,
                        title = stringResource(R.string.me_offline_downloads),
                        trailingText = if (activeDownloadsCount == 0 && readyDownloadsCount == 0) "0" else if (activeDownloadsCount == 0) "$readyDownloadsCount" else null,
                        statusPill = if (activeDownloadsCount > 0) "$activeDownloadsCount ACTIVE" else null,
                        statusPillBg = HotBadgeRed,
                        statusPillFg = PureWhite,
                        onClick = onOpenDownloadsTab,
                        testTag = "me_downloads_row"
                    )
                }
            }
        }

        // GROUP CARD 2: Community / Support (only when configured)
        if (supportUrl.isNotBlank()) {
            item(key = "me_group_community") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1A1C22),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    CleanMeRow(
                        icon = CinedorIcons.Public,
                        title = supportLabel.ifBlank { "Community" },
                        trailingText = null,
                        onClick = { openExternalHttpsUrl(context, supportUrl) },
                        testTag = "me_support_row"
                    )
                }
            }
        }

        // GROUP CARD 3: Settings + Preferences + Updates + Share App
        item(key = "me_group_settings") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1A1C22),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    CleanMeRow(
                        icon = CinedorIcons.SettingsHex,
                        title = stringResource(R.string.me_settings),
                        trailingText = "${preferences.language.label} • ${preferences.preferredQuality}",
                        onClick = { activeSheet = MeSheetType.SETTINGS },
                        testTag = "me_settings_row"
                    )

                    HorizontalDivider(
                        color = GlassSoftRim,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    val adultCategoryEnabled = !preferences.safeMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .tvFocusHighlight(RoundedCornerShape(14.dp))
                            .clickable { onUpdateSafeMode(adultCategoryEnabled) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("me_safe_mode_row"),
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
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (adultCategoryEnabled) CinemaRed.copy(alpha = 0.22f)
                                        else ObsidianSurfaceVariant.copy(alpha = 0.72f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.Shield,
                                    contentDescription = null,
                                    tint = if (adultCategoryEnabled) CinemaRed else TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.me_adult_category),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.5.sp
                                    ),
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(
                                        if (adultCategoryEnabled) R.string.me_adult_category_on
                                        else R.string.me_adult_category_off
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = adultCategoryEnabled,
                            onCheckedChange = { allowAdult -> onUpdateSafeMode(!allowAdult) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = CinemaRed,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianSurfaceVariant
                            ),
                            modifier = Modifier.testTag("safe_mode_switch")
                        )
                    }

                    HorizontalDivider(
                        color = GlassSoftRim,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    var alertsEnabled by remember { mutableStateOf(ContentAlertScheduler.isAlertsEnabled(context)) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianSurfaceVariant.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.NotificationsActive,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "New Movie & Natok Alerts",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.5.sp
                                ),
                                color = TextPrimary
                            )
                        }
                        Switch(
                            checked = alertsEnabled,
                            onCheckedChange = { next ->
                                alertsEnabled = next
                                ContentAlertScheduler.setAlertsEnabled(context, next)
                                Toast.makeText(
                                    context,
                                    if (next) "New release alerts enabled" else "New release alerts muted",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = CinemaRed,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianSurfaceVariant
                            ),
                            modifier = Modifier.testTag("alerts_enabled_switch")
                        )
                    }

                    HorizontalDivider(
                        color = GlassSoftRim,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    CleanMeRow(
                        icon = CinedorIcons.SystemUpdate,
                        title = stringResource(R.string.check_for_updates),
                        trailingText = when {
                            isCheckingUpdate -> stringResource(R.string.checking_updates)
                            hasUpdateAvailable -> null
                            else -> "v${BuildConfig.VERSION_NAME}"
                        },
                        statusPill = if (hasUpdateAvailable && !isCheckingUpdate) {
                            stringResource(R.string.update_badge_new)
                        } else {
                            null
                        },
                        statusPillBg = HotBadgeRed,
                        statusPillFg = Color.White,
                        onClick = onCheckForUpdates,
                        testTag = "me_check_updates_row"
                    )

                    HorizontalDivider(
                        color = GlassSoftRim,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    val cacheScope = rememberCoroutineScope()
                    var cacheSizeBytes by remember { mutableLongStateOf(0L) }
                    var isClearingCache by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        cacheSizeBytes = withContext(Dispatchers.IO) {
                            fun dirBytes(f: File?): Long {
                                if (f == null || !f.exists()) return 0L
                                if (f.isFile) return f.length()
                                return f.listFiles()?.sumOf { dirBytes(it) } ?: 0L
                            }
                            dirBytes(File(context.cacheDir, "cinedor_image_cache")) +
                                dirBytes(File(context.cacheDir, "updates"))
                        }
                    }
                    val cacheLabel = remember(cacheSizeBytes, isClearingCache) {
                        when {
                            isClearingCache -> "Clearing…"
                            cacheSizeBytes < 1024L * 1024L -> "${(cacheSizeBytes / 1024L).coerceAtLeast(0L)} KB"
                            else -> String.format(java.util.Locale.US, "%.1f MB", cacheSizeBytes / (1024.0 * 1024.0))
                        }
                    }
                    CleanMeRow(
                        icon = CinedorIcons.DeleteOutline,
                        title = "Clear Image Cache",
                        trailingText = cacheLabel,
                        onClick = {
                            if (isClearingCache) return@CleanMeRow
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            isClearingCache = true
                            cacheScope.launch {
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        val loader = Coil.imageLoader(context)
                                        loader.memoryCache?.clear()
                                        loader.diskCache?.clear()
                                    }
                                    runCatching { File(context.cacheDir, "cinedor_image_cache").deleteRecursively() }
                                    runCatching { File(context.cacheDir, "updates").deleteRecursively() }
                                }
                                cacheSizeBytes = 0L
                                isClearingCache = false
                                Toast.makeText(context, "Cache cleared successfully", Toast.LENGTH_SHORT).show()
                            }
                        },
                        testTag = "me_clear_cache_row"
                    )

                    HorizontalDivider(
                        color = GlassSoftRim,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    CleanMeRow(
                        icon = CinedorIcons.ShareForward,
                        title = stringResource(R.string.me_share_app, appName),
                        trailingText = null,
                        onClick = {
                            val shareLink = supportUrl.ifBlank {
                                "https://adriyanmimu-tech.github.io/CineNova-Releases/"
                            }
                            val shareText = "Watch HD movies, series, Bangla natok & anime on $appName:\n$shareLink"
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share $appName"))
                            }.onFailure {
                                Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
                            }
                        },
                        testTag = "me_share_row"
                    )
                }
            }
        }

        // Bottom Footer with MovieBox Emerald action link
        item(key = "me_footer_link") {
            val footerLink = supportUrl.ifBlank { "$appName v${BuildConfig.VERSION_NAME}" }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (supportUrl.isNotBlank()) "Official website: $footerLink" else "Official app: $appName v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (supportUrl.isNotBlank()) "Copy link" else "Share link",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = BrandEmerald,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (supportUrl.isNotBlank()) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText(appName, supportUrl))
                                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Watch HD movies, series & shorts on $appName!")
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share $appName"))
                                }
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("me_footer_action")
                )
            }
        }
    }

    if (activeSheet != MeSheetType.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = MeSheetType.NONE },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = TextPrimary
        ) {
            when (activeSheet) {
                MeSheetType.MY_LIST -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.my_list)} (${watchlist.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (watchlist.isEmpty()) {
                            EmptyLibraryCard(
                                icon = CinedorIcons.Bookmark,
                                title = "Your Watchlist is Empty",
                                subtitle = "Tap + My List on any movie, series, or anime to save it here."
                            )
                        } else {
                            val rows = remember(watchlist) { watchlist.chunked(3) }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(440.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                itemsIndexed(
                                    rows,
                                    key = { idx, r -> "wl_${idx}_${r.firstOrNull()?.id.orEmpty()}" }
                                ) { _, rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { w ->
                                            PosterCard(
                                                item = w.toMediaItem(),
                                                cardWidth = null,
                                                onClick = {
                                                    activeSheet = MeSheetType.NONE
                                                    onOpenMedia(w.toMediaItem())
                                                },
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

                MeSheetType.HISTORY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${stringResource(R.string.me_watch_history)} (${history.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            if (history.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearHistory,
                                    modifier = Modifier.testTag("clear_history_button")
                                ) {
                                    Icon(
                                        imageVector = CinedorIcons.DeleteSweep,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear All", color = PureWhite)
                                }
                            }
                        }
                        if (history.isEmpty()) {
                            EmptyLibraryCard(
                                icon = CinedorIcons.History,
                                title = "No Watch History Yet",
                                subtitle = "Start watching any title and your progress saves automatically."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(440.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(history, key = { it.id }) { h ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ObsidianCard,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 5.dp)
                                            .border(0.85.dp, GlassSoftRim, RoundedCornerShape(14.dp))
                                            .clickable {
                                                activeSheet = MeSheetType.NONE
                                                onResumeHistory(h)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CinedorPosterImage(
                                                primaryUrl = h.posterUrl,
                                                title = h.title,
                                                targetWidthPx = 150,
                                                targetHeightPx = 200,
                                                showTitleOnError = false,
                                                modifier = Modifier
                                                    .size(width = 60.dp, height = 78.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = h.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                val epLabel = if (h.mediaType.equals(MediaCategoryType.MOVIE.wireValue, true)) {
                                                    "Movie • ${(h.progressFraction * 100).toInt()}%"
                                                } else {
                                                    "S${h.season} E${h.episode} • ${(h.progressFraction * 100).toInt()}%"
                                                }
                                                Text(
                                                    text = epLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                LinearProgressIndicator(
                                                    progress = { h.progressFraction.coerceAtLeast(0.04f) },
                                                    color = CinemaRed,
                                                    trackColor = ObsidianSurfaceVariant,
                                                    strokeCap = StrokeCap.Round,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                )
                                            }
                                            IconButton(onClick = {
                                                activeSheet = MeSheetType.NONE
                                                onResumeHistory(h)
                                            }) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = PureWhite)
                                            }
                                            IconButton(onClick = { onRemoveHistory(h.id) }) {
                                                Icon(CinedorIcons.DeleteOutline, contentDescription = "Remove", tint = TextMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MeSheetType.REMINDERS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.me_reminders)} (${reminders.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        if (reminders.isEmpty()) {
                            EmptyLibraryCard(
                                icon = CinedorIcons.NotificationsNone,
                                title = "No Release Reminders",
                                subtitle = "Tap the bell icon on Coming Soon titles to track upcoming premieres."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(400.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(reminders, key = { it.id }) { rem ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ObsidianCard,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 5.dp)
                                            .border(0.85.dp, GlassSoftRim, RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CinedorPosterImage(
                                                primaryUrl = rem.posterUrl,
                                                title = rem.title,
                                                targetWidthPx = 140,
                                                targetHeightPx = 190,
                                                showTitleOnError = false,
                                                modifier = Modifier
                                                    .size(width = 52.dp, height = 70.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(rem.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = rem.releaseDate.ifBlank { "Upcoming Release" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            IconButton(onClick = { onRemoveReminder(rem) }) {
                                                Icon(CinedorIcons.DeleteOutline, contentDescription = "Remove reminder", tint = TextMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MeSheetType.SETTINGS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                            .padding(bottom = 26.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.me_settings),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )

                        // Language Preference
                        Column {
                            Text(
                                text = "Preferred Content Language",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ContentLanguage.entries) { lang ->
                                    val selected = preferences.language == lang
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdateLanguage(lang) },
                                        label = { Text(lang.label) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PureWhite,
                                            selectedLabelColor = OnPureWhite,
                                            containerColor = ObsidianCard,
                                            labelColor = TextSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = ObsidianBorder,
                                            selectedBorderColor = PureWhite
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = GlassSoftRim)

                        // Default Streaming Quality
                        Column {
                            Text(
                                text = "Default Stream Quality",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QualityOptions) { q ->
                                    val selected = preferences.preferredQuality.equals(q, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdatePreferredQuality(q) },
                                        label = { Text(q) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PureWhite,
                                            selectedLabelColor = OnPureWhite,
                                            containerColor = ObsidianCard,
                                            labelColor = TextSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = ObsidianBorder,
                                            selectedBorderColor = PureWhite
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = GlassSoftRim)

                        // Subtitle Scale
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Subtitle Size",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${(preferences.subtitleScale * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                            }
                            Slider(
                                value = preferences.subtitleScale,
                                onValueChange = onUpdateSubtitleScale,
                                valueRange = 0.75f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PureWhite,
                                    activeTrackColor = CinemaRed,
                                    inactiveTrackColor = ObsidianSurfaceVariant
                                )
                            )
                        }

                        HorizontalDivider(color = GlassSoftRim)

                        SettingsToggleRow(
                            title = "Auto-Play Next Episode",
                            subtitle = "Automatically play the next episode when current finishes",
                            checked = preferences.autoPlayNextEpisode,
                            onCheckedChange = onUpdateAutoPlayNext
                        )

                        HorizontalDivider(color = GlassSoftRim)

                        SettingsToggleRow(
                            title = "Wi-Fi Only Downloads",
                            subtitle = "Prevent offline video downloads over mobile data",
                            checked = preferences.wifiOnlyDownloads,
                            onCheckedChange = onUpdateWifiOnlyDownloads
                        )

                        HorizontalDivider(color = GlassSoftRim)

                        SettingsToggleRow(
                            title = stringResource(R.string.me_adult_category),
                            subtitle = if (!preferences.safeMode) {
                                "18+ tab is visible next to Dramas. Turn OFF to hide from kids."
                            } else {
                                "18+ tab & mature titles are completely hidden (Kids-Safe Mode)."
                            },
                            checked = !preferences.safeMode,
                            onCheckedChange = { allowAdult -> onUpdateSafeMode(!allowAdult) }
                        )
                    }
                }

                MeSheetType.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tvFocusHighlight(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = CinemaRed,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = ObsidianSurfaceVariant
            )
        )
    }
}

@Composable
private fun WatchHistoryLandscapeCard(
    entry: WatchHistoryItem,
    onClick: () -> Unit
) {
    val isMovie = entry.mediaType.equals(MediaCategoryType.MOVIE.wireValue, ignoreCase = true)
    Column(
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurface)
        ) {
            CinedorPosterImage(
                primaryUrl = entry.posterUrl,
                title = entry.title,
                targetWidthPx = 240,
                targetHeightPx = 140,
                showTitleOnError = false,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ScrimDeep)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = if (isMovie) CinedorIcons.Movie else CinedorIcons.LiveTv,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
            LinearProgressIndicator(
                progress = { entry.progressFraction.coerceAtLeast(0.06f) },
                color = CinemaRed,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomCenter)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = TextPrimary.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileStatTile(
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurface.copy(alpha = 0.85f))
            .border(0.75.dp, GlassSoftRim, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp
            ),
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CleanMeRow(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    badgeCount: Int? = null,
    badgeColor: Color = HotBadgeRed,
    statusPill: String? = null,
    statusPillBg: Color = HotBadgeRed,
    statusPillFg: Color = PureWhite,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Exact MovieBox bare crisp outline white icon (no heavy box background)
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.5.sp
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (badgeCount != null) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = PureWhite
                    )
                }
            }
            if (!statusPill.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusPillBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusPill,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp
                        ),
                        color = statusPillFg
                    )
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = TextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = title,
                tint = TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
