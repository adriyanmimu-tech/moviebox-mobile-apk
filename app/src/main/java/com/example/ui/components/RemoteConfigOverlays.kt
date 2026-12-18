package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.local.InAppApkUpdater
import com.example.data.local.InstallLaunchResult
import com.example.data.local.UserPreferences
import com.example.data.model.ApiStatusInfo
import kotlinx.coroutines.launch
import java.io.File
import com.example.data.model.ContentSource
import com.example.data.remote.RemoteAppConfig
import com.example.data.remote.RemoteConfigRepository
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassSoftRim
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
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.RemoteConfigUiState

internal fun openExternalHttpsUrl(context: Context, url: String) {
    val safe = RemoteConfigRepository.sanitizeHttpsUrl(url)
    if (safe.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safe)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun RemoteNoticeBanner(
    config: RemoteAppConfig,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(0.75.dp, GlassHairline, RoundedCornerShape(14.dp))
            .testTag("remote_notice_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(CinemaRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CinedorIcons.Campaign,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.noticeTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = config.noticeMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (config.noticeActionUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(PureWhite)
                            .clickable { openExternalHttpsUrl(context, config.noticeActionUrl) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = config.noticeActionLabel.ifBlank { "Open Link" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnPureWhite
                        )
                        Icon(
                            imageVector = CinedorIcons.OpenInNew,
                            contentDescription = null,
                            tint = OnPureWhite,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_notice_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss announcement",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun RemoteSponsorPromoCard(
    config: RemoteAppConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(0.75.dp, GlassHairline, RoundedCornerShape(14.dp))
            .clickable { openExternalHttpsUrl(context, config.sponsorUrl) }
            .testTag("remote_sponsor_promo_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(CinemaGold.copy(alpha = 0.16f))
                        .border(0.5.dp, CinemaGold.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = config.sponsorBadge.ifBlank { "SPONSORED" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = CinemaGold
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = config.sponsorTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (config.sponsorSubtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = config.sponsorSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(PureWhite)
                    .clickable { openExternalHttpsUrl(context, config.sponsorUrl) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = config.sponsorActionLabel.ifBlank { "Open" },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnPureWhite
                )
                Icon(
                    imageVector = CinedorIcons.OpenInNew,
                    contentDescription = null,
                    tint = OnPureWhite,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun RemoteUpdateDialog(
    config: RemoteAppConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }
    var progressFraction by remember { mutableFloatStateOf(0f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(-1L) }
    var downloadedFile by remember { mutableStateOf<File?>(null) }
    var needsInstallPermission by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerInstall(file: File) {
        when (InAppApkUpdater.launchApkInstall(context, file)) {
            InstallLaunchResult.LAUNCHED -> {
                needsInstallPermission = false
                errorMessage = null
            }
            InstallLaunchResult.NEEDS_PERMISSION -> {
                needsInstallPermission = true
                errorMessage = null
                Toast.makeText(
                    context,
                    "Allow 'Install unknown apps' for MovieBox, then tap Install Now",
                    Toast.LENGTH_LONG
                ).show()
                InAppApkUpdater.openUnknownSourcesSettings(context)
            }
            InstallLaunchResult.FAILED -> {
                errorMessage = "Could not launch installer. Tap Open in Browser below."
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (!config.forceUpdate && !isDownloading) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !config.forceUpdate && !isDownloading,
            dismissOnClickOutside = !config.forceUpdate && !isDownloading
        )
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, GlassHairline, RoundedCornerShape(18.dp))
                .testTag("remote_update_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianCard)
                        .border(0.75.dp, GlassHairline, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CinedorIcons.SystemUpdate,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ObsidianCard)
                        .border(0.75.dp, GlassSoftRim, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${config.latestVersionName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = config.updateTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = config.updateMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    if (totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { progressFraction.coerceIn(0f, 1f) },
                            color = CinemaRed,
                            trackColor = ObsidianCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        LinearProgressIndicator(
                            color = CinemaRed,
                            trackColor = ObsidianCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val pctText = if (totalBytes > 0L) "${(progressFraction * 100f).toInt()}%" else ""
                    val dlMb = downloadedBytes / (1024.0 * 1024.0)
                    val totMb = if (totalBytes > 0L) totalBytes / (1024.0 * 1024.0) else 0.0
                    val statusLine = if (totalBytes > 0L) {
                        String.format("Downloading %s • %.1f / %.1f MB", pctText, dlMb, totMb)
                    } else {
                        String.format("Downloading update… %.1f MB", dlMb)
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                if (needsInstallPermission && downloadedFile != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Download complete! Allow 'Install unknown apps' for MovieBox, then tap Install Now.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaGold,
                        textAlign = TextAlign.Center
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorRed,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                val readyApk = downloadedFile?.takeIf { it.exists() && it.length() > 500_000L }
                Button(
                    onClick = {
                        if (isDownloading) return@Button
                        if (readyApk != null) {
                            triggerInstall(readyApk)
                            return@Button
                        }
                        if (!InAppApkUpdater.isDirectApkUrl(config.updateUrl)) {
                            openExternalHttpsUrl(context, config.updateUrl)
                            return@Button
                        }
                        isDownloading = true
                        errorMessage = null
                        needsInstallPermission = false
                        progressFraction = 0f
                        downloadedBytes = 0L
                        totalBytes = -1L
                        scope.launch {
                            val result = InAppApkUpdater.downloadApk(
                                context = context,
                                apkUrl = config.updateUrl,
                                onProgress = { dl, tot ->
                                    downloadedBytes = dl
                                    totalBytes = tot
                                    if (tot > 0L) {
                                        progressFraction = (dl.toFloat() / tot.toFloat()).coerceIn(0f, 1f)
                                    }
                                }
                            )
                            isDownloading = false
                            result.onSuccess { file ->
                                downloadedFile = file
                                triggerInstall(file)
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Download failed. Please retry."
                            }
                        }
                    },
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = OnPureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("update_now_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            color = OnPureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Downloading…",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Icon(
                            imageVector = CinedorIcons.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (readyApk != null) "Install Now" else stringResource(R.string.update_now),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { openExternalHttpsUrl(context, config.updateUrl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Download in Browser",
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!config.forceUpdate && !isDownloading) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("update_later_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_later),
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MaintenanceOverlayScreen(
    config: RemoteAppConfig,
    isRefreshing: Boolean,
    readyOfflineCount: Int,
    onRetry: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenSecretControl: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("maintenance_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, GlassHairline, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CineNovaBrandMark(
                    size = 68.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        tapCount = if (now - lastTapMs <= 2500L) tapCount + 1 else 1
                        lastTapMs = now
                        if (tapCount >= 7) {
                            tapCount = 0
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenSecretControl()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(CinemaGold.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Maintenance Mode",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CinemaGold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = config.maintenanceTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = config.maintenanceMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onRetry,
                    enabled = !isRefreshing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = OnPureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("maintenance_retry_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = OnPureWhite
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.maintenance_check_again),
                        fontWeight = FontWeight.Bold
                    )
                }

                if (readyOfflineCount > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenOfflineDownloads,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("maintenance_offline_button")
                    ) {
                        Icon(
                            imageVector = CinedorIcons.DownloadForOffline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.maintenance_watch_offline)} ($readyOfflineCount)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (config.supportUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { openExternalHttpsUrl(context, config.supportUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(config.supportLabel, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = CinedorIcons.OpenInNew,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretControlBottomSheet(
    preferences: UserPreferences,
    remoteState: RemoteConfigUiState,
    apiStatus: ApiStatusInfo?,
    isDualSiteActive: Boolean,
    onDismiss: () -> Unit,
    onSyncRemoteConfig: () -> Unit,
    onUpdateRemoteConfigUrl: (String) -> Unit,
    onUpdateSource: (ContentSource) -> Unit,
    onFollowRemoteSource: () -> Unit,
    onUpdateApiKey: (String) -> Unit,
    onPingEngine: () -> Unit
) {
    var configUrlDraft by remember {
        mutableStateOf(preferences.remoteConfigUrl.ifBlank { RemoteConfigRepository.DEFAULT_CONFIG_URL })
    }
    var apiKeyDraft by remember {
        mutableStateOf(preferences.customApiKey)
    }
    var revealKey by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
                .testTag("secret_control_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianCard)
                            .border(0.75.dp, GlassHairline, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CinedorIcons.Tune,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.secret_control_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextPrimary
                        )
                        Text(
                            text = "${stringResource(R.string.secret_control_subtitle)} • v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDualSiteActive) LiveEmerald.copy(alpha = 0.16f) else ObsidianCard)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isDualSiteActive) "DUAL-SITE" else "DIRECT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isDualSiteActive) LiveEmerald else TextSecondary
                    )
                }
            }

            // 1. GitHub Remote Config Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (remoteState.isLiveSynced) CinedorIcons.CloudDone else CinedorIcons.CloudOff,
                                contentDescription = null,
                                tint = if (remoteState.isLiveSynced) LiveEmerald else CinemaGold,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "GitHub Remote Config",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = when {
                                remoteState.isLoading -> "Syncing…"
                                remoteState.isLiveSynced -> "Synced"
                                else -> remoteState.lastError ?: "Default"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remoteState.isLiveSynced) LiveEmerald else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Active flags readout
                    val cfg = remoteState.config
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusMiniPill(
                            label = "Notice: ${if (cfg.hasActiveNotice) "ON" else "OFF"}",
                            active = cfg.hasActiveNotice,
                            modifier = Modifier.weight(1f)
                        )
                        StatusMiniPill(
                            label = "Maint: ${if (cfg.maintenanceMode) "ON" else "OFF"}",
                            active = cfg.maintenanceMode,
                            modifier = Modifier.weight(1f)
                        )
                        StatusMiniPill(
                            label = "Remote v${cfg.latestVersionName}",
                            active = cfg.hasUpdateAvailable,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = configUrlDraft,
                        onValueChange = { configUrlDraft = it },
                        singleLine = true,
                        label = { Text("Raw config.json URL (https://)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = PureWhite,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("secret_remote_config_url_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onUpdateRemoteConfigUrl(configUrlDraft) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = OnPureWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_remote_url_button")
                        ) {
                            Text("Save & Sync", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                configUrlDraft = RemoteConfigRepository.DEFAULT_CONFIG_URL
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Text("Default", color = TextSecondary)
                        }
                        IconButton(
                            onClick = onSyncRemoteConfig,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurface)
                                .testTag("sync_remote_config_button")
                        ) {
                            if (remoteState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = PureWhite
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.sync_remote_config),
                                    tint = PureWhite
                                )
                            }
                        }
                    }
                }
            }

            // 2. Streaming Source & Engine Health Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Catalog Source",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        if (preferences.hasLocalSourceOverride) {
                            TextButton(onClick = onFollowRemoteSource) {
                                Text("Follow Remote", color = PureWhite, fontSize = 12.sp)
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ContentSource.entries) { src ->
                            val selected = preferences.source == src
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateSource(src) },
                                label = { Text(src.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureWhite,
                                    selectedLabelColor = OnPureWhite,
                                    containerColor = ObsidianSurface,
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

                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Engine Diagnostics",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = apiStatus?.let {
                                    "${if (it.isOnline) "Online" else "Offline"} • ${it.statusText}"
                                } ?: "Tap Test Engine to check server response",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (apiStatus?.isOnline == true) LiveEmerald else TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onPingEngine,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("ping_engine_button")
                        ) {
                            Icon(
                                imageVector = CinedorIcons.Speed,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ping_engine), color = PureWhite)
                        }
                    }
                }
            }

            // 3. Optional Local API Key Override (Owner Device Only)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CinedorIcons.Key,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Local API Key Override",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "Optional device-only override for cloud API. Build key from Secrets is used automatically when empty.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        singleLine = true,
                        label = { Text("CINEPULSE_API_KEY (optional)") },
                        visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { revealKey = !revealKey }) {
                                Icon(
                                    imageVector = if (revealKey) CinedorIcons.VisibilityOff else CinedorIcons.Visibility,
                                    contentDescription = if (revealKey) "Hide key" else "Show key",
                                    tint = TextSecondary
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("secret_api_key_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onUpdateApiKey(apiKeyDraft) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = OnPureWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_secret_api_key_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apply Key", fontWeight = FontWeight.Bold)
                        }
                        if (preferences.customApiKey.isNotBlank() || apiKeyDraft.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    apiKeyDraft = ""
                                    onUpdateApiKey("")
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Text("Clear", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMiniPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ObsidianSurfaceVariant else ObsidianSurface)
            .border(
                width = 0.75.dp,
                color = if (active) PureWhite.copy(alpha = 0.45f) else ObsidianBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
            ),
            color = if (active) PureWhite else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
