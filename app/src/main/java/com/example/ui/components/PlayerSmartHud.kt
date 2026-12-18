package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrandSanitizer
import com.example.data.model.CaptionTrack
import com.example.data.model.StreamOption
import com.example.data.remote.BanglaSubtitleEngine
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class GestureHudType {
    BRIGHTNESS,
    VOLUME
}

internal enum class SmartPanelTab(val label: String, val headerTitle: String) {
    ALL("Controls", "Smart Player"),
    QUALITY("Quality", "Quality & Stream"),
    SUBTITLES("CC", "Subtitles (CC)"),
    SPEED("Speed", "Speed & Fit")
}

internal enum class AudioBoostLevel(val label: String, val gainMb: Int) {
    OFF("Off", 0),
    MEDIUM("+50%", 750),
    HIGH("+100%", 1400),
    MAX("+150%", 2050)
}

internal enum class DolbyAudioProfile(val label: String) {
    OFF("Standard"),
    DOLBY_CINEMA("Dolby Cinema"),
    DOLBY_ATMOS("Dolby 3D Atmos"),
    VOICE_CLARITY("Voice Clear"),
    BASS_BOOST("Deep Bass")
}

internal fun brightnessIconFor(level: Float): ImageVector = when {
    level <= 0.30f -> CinedorIcons.BrightnessLow
    level <= 0.72f -> CinedorIcons.BrightnessMedium
    else -> CinedorIcons.BrightnessHigh
}

internal fun volumeIconFor(level: Float): ImageVector = when {
    level <= 0.01f -> CinedorIcons.VolumeOff
    level < 0.50f -> CinedorIcons.VolumeDown
    else -> CinedorIcons.VolumeUp
}

internal fun formatSleepTimer(remainingSeconds: Int): String {
    val safe = remainingSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format("%02d:%02d", mins, secs)
}

/**
 * MovieBox-exact sleek horizontal dark pill centered near top during vertical swipe
 * for Brightness (Left half) and Volume (Right half).
 */
@Composable
internal fun HorizontalTopMeterHud(
    visible: Boolean,
    type: GestureHudType,
    level: Float,
    modifier: Modifier = Modifier
) {
    val isBrightness = type == GestureHudType.BRIGHTNESS
    val maxLevel = if (isBrightness) 1f else 2f
    val clamped = level.coerceIn(0f, maxLevel)
    val barFraction = if (isBrightness) clamped else (clamped / 2f).coerceIn(0f, 1f)
    val animatedLevel by animateFloatAsState(
        targetValue = barFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "horizontal_hud_level"
    )
    val isBoosted = !isBrightness && clamped > 1.02f
    val fillColor = if (isBoosted) CinemaGold else PureWhite
    val icon = if (isBrightness) brightnessIconFor(clamped) else volumeIconFor(clamped)
    val contentDesc = if (isBrightness) "Brightness ${(clamped * 100f).roundToInt()}%" else "Sound ${(clamped * 100f).roundToInt()}%"

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.94f, animationSpec = tween(120)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC0A0B0E))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag(if (isBrightness) "player_brightness_hud" else "player_volume_hud"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fillColor,
                modifier = Modifier.size(18.dp)
            )
            Canvas(
                modifier = Modifier
                    .width(126.dp)
                    .height(3.5.dp)
            ) {
                val corner = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner
                )
                val fillW = (size.width * animatedLevel).coerceIn(0f, size.width)
                if (fillW > 0.5f) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset.Zero,
                        size = Size(fillW, size.height),
                        cornerRadius = corner
                    )
                }
            }
            if (isBoosted) {
                Text(
                    text = "${(clamped * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = CinemaGold
                )
            }
        }
    }
}

/**
 * Flagship vertical edge glass slider for Brightness (Left edge) and Volume (Right edge)
 * used on Android TV and when user pins the interactive brightness slider.
 */
@Composable
internal fun VerticalEdgeMeterHud(
    visible: Boolean,
    type: GestureHudType,
    level: Float,
    isFullscreen: Boolean,
    onLevelChange: (Float) -> Unit,
    onInteractionFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isBrightness = type == GestureHudType.BRIGHTNESS
    val maxLevel = if (isBrightness) 1f else 2f
    val clamped = level.coerceIn(0f, maxLevel)
    val barFraction = if (isBrightness) clamped else (clamped / 2f).coerceIn(0f, 1f)
    val animatedLevel by animateFloatAsState(
        targetValue = barFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "vertical_hud_level"
    )
    val isBoosted = !isBrightness && clamped > 1.02f
    val fillColor = if (isBrightness || isBoosted) CinemaGold else PureWhite
    val icon = if (isBrightness) brightnessIconFor(clamped) else volumeIconFor(clamped)
    val percentText = "${(clamped * 100f).roundToInt()}%"
    val contentDesc = if (isBrightness) "Brightness $percentText" else "Sound $percentText"
    val trackHeightDp = if (isFullscreen) 132.dp else 92.dp

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.92f, animationSpec = tween(140)),
        exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(if (isFullscreen) 46.dp else 40.dp)
                .clip(RoundedCornerShape(23.dp))
                .background(Color(0xDE0B0B0E))
                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(23.dp))
                .padding(vertical = if (isFullscreen) 11.dp else 8.dp, horizontal = 6.dp)
                .testTag(if (isBrightness) "player_brightness_hud" else "player_volume_hud"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isFullscreen) 8.dp else 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fillColor,
                modifier = Modifier.size(if (isFullscreen) 19.dp else 17.dp)
            )

            // Interactive vertical frosted capsule bar (touch & drag up/down directly; volume supports 0..200%)
            Box(
                modifier = Modifier
                    .width(if (isFullscreen) 10.dp else 8.dp)
                    .height(trackHeightDp)
                    .pointerInput(isBrightness, maxLevel) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val minVal = if (isBrightness) 0.01f else 0f
                            onLevelChange(((1f - (down.position.y / h)).coerceIn(minVal, 1f)) * maxLevel)
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.changedToUpIgnoreConsumed() || !change.pressed) break
                                    change.consume()
                                    onLevelChange(((1f - (change.position.y / h)).coerceIn(minVal, 1f)) * maxLevel)
                                }
                            } finally {
                                onInteractionFinished()
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = CornerRadius(size.width / 2f, size.width / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.18f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = radius
                    )
                    val fillHeight = (size.height * animatedLevel).coerceIn(0f, size.height)
                    if (fillHeight > 0.5f) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(fillColor, if (isBoosted) PureWhite else fillColor),
                                startY = size.height - fillHeight,
                                endY = size.height
                            ),
                            topLeft = Offset(0f, size.height - fillHeight),
                            size = Size(size.width, fillHeight),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Text(
                text = "${(clamped * 100f).roundToInt()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isFullscreen) 10.5.sp else 9.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isBoosted) CinemaGold else PureWhite.copy(alpha = 0.90f),
                maxLines = 1
            )
        }
    }
}

/**
 * Sleek center glass preview card shown during horizontal swipe-to-seek or timeline scrubbing.
 */
@Composable
internal fun GestureSeekPreviewHud(
    visible: Boolean,
    targetPositionMs: Long,
    durationMs: Long,
    deltaMs: Long,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val fraction = (targetPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val totalDeltaSec = (deltaMs / 1000L).toInt()
    val absSec = abs(totalDeltaSec)
    val sign = when {
        totalDeltaSec > 0 -> "+"
        totalDeltaSec < 0 -> "-"
        else -> ""
    }
    val deltaText = when {
        absSec == 0 -> "0s"
        absSec < 60 -> "${sign}${absSec}s"
        absSec < 3600 -> {
            val m = absSec / 60
            val s = absSec % 60
            if (s == 0) "${sign}${m}m" else "${sign}${m}m ${s}s"
        }
        else -> {
            val h = absSec / 3600
            val m = (absSec % 3600) / 60
            if (m == 0) "${sign}${h}h" else "${sign}${h}h ${m}m"
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.94f, animationSpec = tween(120)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xE60B0B0E))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .testTag("player_gesture_seek_hud"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatPlayerTime(targetPositionMs),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White
                )
                Text(
                    text = "/ ${formatPlayerTime(durationMs)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = TextSecondary
                )
                if (deltaMs != 0L) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PureWhite
                        )
                    }
                }
            }

            // Mini visual timeline preview bar
            Canvas(
                modifier = Modifier
                    .width(156.dp)
                    .height(3.5.dp)
            ) {
                val corner = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner
                )
                val fillW = (size.width * fraction).coerceIn(0f, size.width)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(BrandGradientColors),
                        topLeft = Offset.Zero,
                        size = Size(fillW, size.height),
                        cornerRadius = corner
                    )
                }
            }
        }
    }
}

/**
 * Floating top-center pill while pressing & holding anywhere for instant 2x Speed Boost.
 */
@Composable
internal fun SpeedBoostHoldPill(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.9f, animationSpec = tween(130)),
        exit = fadeOut(tween(160)),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xE60B0B0E),
            modifier = Modifier
                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .testTag("player_2x_boost_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = CinedorIcons.FastForward,
                    contentDescription = "2x speed boost",
                    tint = CinemaRed,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "2.0x Speed",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Curved side ripple overlay shown when double-tapping left (-10s) or right (+10s).
 */
@Composable
internal fun DoubleTapSeekOverlay(
    visible: Boolean,
    isForward: Boolean,
    accumulatedSeconds: Int,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.9f, animationSpec = tween(120)),
        exit = fadeOut(tween(240)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clip(
                    if (isForward) {
                        RoundedCornerShape(topStart = 90.dp, bottomStart = 90.dp)
                    } else {
                        RoundedCornerShape(topEnd = 90.dp, bottomEnd = 90.dp)
                    }
                )
                .background(
                    Brush.horizontalGradient(
                        colors = if (isForward) {
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.16f))
                        } else {
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                        }
                    )
                )
                .padding(
                    horizontal = if (isFullscreen) 44.dp else 22.dp,
                    vertical = if (isFullscreen) 32.dp else 18.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isForward) CinedorIcons.Forward10 else CinedorIcons.Replay10,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (isFullscreen) 34.dp else 26.dp)
                )
                Text(
                    text = if (isForward) "+${abs(accumulatedSeconds)}s" else "-${abs(accumulatedSeconds)}s",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * In-player glassmorphic smart settings drawer — works seamlessly inside both Portrait and Fullscreen Landscape
 * without exiting immersive mode or clipping dropdown menus!
 */
@Composable
internal fun SmartPlayerSettingsDrawer(
    visible: Boolean,
    activeTab: SmartPanelTab = SmartPanelTab.ALL,
    onSelectTab: (SmartPanelTab) -> Unit = {},
    isFullscreen: Boolean,
    brightnessLevel: Float,
    volumeLevel: Float,
    playbackSpeed: Float,
    resizeOption: VideoResizeOption,
    sleepTimerMinutes: Int,
    sleepRemainingSec: Int,
    streams: List<StreamOption>,
    selectedStream: StreamOption,
    captions: List<CaptionTrack>,
    selectedCaption: CaptionTrack?,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectResize: (VideoResizeOption) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onSelectStream: (StreamOption) -> Unit,
    onSelectCaption: (CaptionTrack?) -> Unit,
    onOpenAddSubtitle: () -> Unit = {},
    onTranslateCaptionToBangla: (CaptionTrack) -> Unit = {},
    isTranslatingBangla: Boolean = false,
    streamDialogueTranslateEnabled: Boolean = false,
    onToggleStreamDialogueTranslate: () -> Unit = {},
    onTranslateMovieToBangla: () -> Unit = {},
    subtitleScale: Float = 1.0f,
    subtitleColorKey: String = "WHITE",
    subtitlePillBg: Boolean = true,
    onSelectSubtitleScale: (Float) -> Unit = {},
    onSelectSubtitleColor: (String) -> Unit = {},
    onToggleSubtitleBg: (Boolean) -> Unit = {},
    backgroundAudioEnabled: Boolean = false,
    onToggleBackgroundAudio: (Boolean) -> Unit = {},
    audioBoostLevel: AudioBoostLevel = AudioBoostLevel.OFF,
    onSelectAudioBoost: (AudioBoostLevel) -> Unit = {},
    dolbyAudioProfile: DolbyAudioProfile = DolbyAudioProfile.OFF,
    onSelectDolbyProfile: (DolbyAudioProfile) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedOptions = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    val sleepOptions = remember { listOf(0, 15, 30, 45, 60) }
    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }
    val drawerCloseFocusRequester = remember { FocusRequester() }

    LaunchedEffect(visible, isTvDevice) {
        if (visible && isTvDevice) {
            delay(80L)
            runCatching { drawerCloseFocusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) + slideInHorizontally(initialOffsetX = { it / 3 }, animationSpec = tween(190)),
        exit = fadeOut(tween(150)) + slideOutHorizontally(targetOffsetX = { it / 3 }, animationSpec = tween(170)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
                color = Color(0xF5111114),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .widthIn(min = 240.dp, max = if (isFullscreen) 340.dp else 290.dp)
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("player_smart_settings_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // Header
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
                                imageVector = CinedorIcons.Tune,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = activeTab.headerTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .focusRequester(drawerCloseFocusRequester)
                                .tvFocusHighlight(CircleShape)
                                .testTag("player_settings_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close player settings",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Quick section tabs so Quality / CC / Speed never get buried in Portrait mode
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        items(SmartPanelTab.entries) { tab ->
                            if (tab == SmartPanelTab.QUALITY && streams.isEmpty()) return@items
                            SmartSettingPill(
                                text = tab.label,
                                selected = activeTab == tab,
                                onClick = { onSelectTab(tab) }
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val showControlsSection = activeTab == SmartPanelTab.ALL
                        val showSpeedSection = activeTab == SmartPanelTab.ALL || activeTab == SmartPanelTab.SPEED
                        val showQualitySection = activeTab == SmartPanelTab.ALL || activeTab == SmartPanelTab.QUALITY
                        val showSubtitlesSection = activeTab == SmartPanelTab.ALL || activeTab == SmartPanelTab.SUBTITLES

                        // 1. Brightness & Volume Precision Sliders + TV D-Pad -/+ Steppers
                        if (showControlsSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = brightnessIconFor(brightnessLevel),
                                        contentDescription = "Brightness",
                                        tint = CinemaGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Brightness",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                }
                                if (isTvDevice) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SmartSettingPill(
                                            text = "−",
                                            selected = false,
                                            onClick = { onBrightnessChange((brightnessLevel - 0.10f).coerceIn(0.15f, 1f)) }
                                        )
                                        Text(
                                            text = "${(brightnessLevel * 100f).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = CinemaGold
                                        )
                                        SmartSettingPill(
                                            text = "+",
                                            selected = false,
                                            onClick = { onBrightnessChange((brightnessLevel + 0.10f).coerceIn(0.15f, 1f)) }
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "${(brightnessLevel * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = CinemaGold
                                    )
                                }
                            }
                            Slider(
                                value = brightnessLevel.coerceIn(0.01f, 1f),
                                onValueChange = onBrightnessChange,
                                valueRange = 0.01f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CinemaGold,
                                    activeTrackColor = CinemaGold,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("player_brightness_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = volumeIconFor(volumeLevel),
                                        contentDescription = "Volume",
                                        tint = PureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Sound",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                }
                                if (isTvDevice) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SmartSettingPill(
                                            text = "−",
                                            selected = false,
                                            onClick = { onVolumeChange((volumeLevel - 0.10f).coerceIn(0f, 2f)) }
                                        )
                                        Text(
                                            text = "${(volumeLevel * 100f).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (volumeLevel > 1.02f) CinemaGold else PureWhite
                                        )
                                        SmartSettingPill(
                                            text = "+",
                                            selected = false,
                                            onClick = { onVolumeChange((volumeLevel + 0.10f).coerceIn(0f, 2f)) }
                                        )
                                    }
                                } else {
                                    Text(
                                        text = if (volumeLevel > 1.02f) "${(volumeLevel * 100f).roundToInt()}% Boost" else "${(volumeLevel * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (volumeLevel > 1.02f) CinemaGold else PureWhite
                                    )
                                }
                            }
                            Slider(
                                value = volumeLevel.coerceIn(0f, 2f),
                                valueRange = 0f..2f,
                                onValueChange = onVolumeChange,
                                colors = SliderDefaults.colors(
                                    thumbColor = PureWhite,
                                    activeTrackColor = if (volumeLevel > 1.02f) CinemaGold else CinemaRed,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("player_volume_slider")
                            )
                        }
                        }

                        // 1B. Dolby Audio master ON/OFF switch + individual sound profiles when ON
                        if (showControlsSection) {
                            val dolbyOn = dolbyAudioProfile != DolbyAudioProfile.OFF
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = CinedorIcons.HighQuality,
                                        contentDescription = "Dolby Audio",
                                        tint = if (dolbyOn) CinemaGold else TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Dolby Audio",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (dolbyOn) PureWhite else ObsidianCard)
                                        .border(
                                            0.8.dp,
                                            if (dolbyOn) PureWhite else ObsidianBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            // Passing OFF when already OFF tells Media3VideoPlayer to restore lastActiveDolbyProfile
                                            onSelectDolbyProfile(DolbyAudioProfile.OFF)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (dolbyOn) "ON" else "OFF",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (dolbyOn) OnPureWhite else TextSecondary
                                    )
                                }
                            }
                            if (dolbyOn) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(end = 4.dp)
                                ) {
                                    items(DolbyAudioProfile.entries.filter { it != DolbyAudioProfile.OFF }) { profile ->
                                        SmartSettingPill(
                                            text = profile.label,
                                            selected = dolbyAudioProfile == profile,
                                            onClick = { onSelectDolbyProfile(profile) }
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Playback Speed
                        if (showSpeedSection) {
                        SettingsSectionHeader(
                            icon = CinedorIcons.Speed,
                            title = "Playback Speed",
                            badge = "${playbackSpeed}x"
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(speedOptions) { spd ->
                                val active = abs(playbackSpeed - spd) < 0.01f
                                SmartSettingPill(
                                    text = if (spd == 1.0f) "1.0x" else "${spd}x",
                                    selected = active,
                                    onClick = { onSelectSpeed(spd) }
                                )
                            }
                        }
                        }

                        // 3. Video Quality & Original Streams
                        if (showQualitySection && streams.isNotEmpty()) {
                            SettingsSectionHeader(
                                icon = CinedorIcons.HighQuality,
                                title = "Quality & Stream",
                                badge = selectedStream.quality.ifBlank { "HD" }
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                streams.forEach { opt ->
                                    val isCurrent = opt.url == selectedStream.url
                                    val cleanLabel = BrandSanitizer.cleanStreamLabel(
                                        raw = opt.label,
                                        quality = opt.quality,
                                        format = opt.format
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrent) ObsidianBorder.copy(alpha = 0.6f) else ObsidianCard)
                                            .border(
                                                width = 0.85.dp,
                                                color = if (isCurrent) PureWhite.copy(alpha = 0.55f) else ObsidianBorder,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                onSelectStream(opt)
                                                onDismiss()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cleanLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isCurrent) PureWhite else TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = listOf(opt.format, opt.sizeText)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • ")
                                            if (meta.isNotBlank()) {
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = TextMuted,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected stream",
                                                tint = PureWhite,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Subtitles (Auto Bangla, Manual Add, Translate Track, & Live Voice -> Bangla)
                        if (showSubtitlesSection) {
                        SettingsSectionHeader(
                            icon = CinedorIcons.ClosedCaption,
                            title = "Subtitles (বাংলা)",
                            badge = when {
                                isTranslatingBangla -> "বাংলা হচ্ছে…"
                                selectedCaption != null -> selectedCaption.label
                                else -> "Off"
                            }
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            item {
                                SmartSettingPill(
                                    text = "+ Add",
                                    selected = false,
                                    onClick = {
                                        onDismiss()
                                        onOpenAddSubtitle()
                                    }
                                )
                            }
                            val canTranslateSelected = selectedCaption != null &&
                                !BanglaSubtitleEngine.isVerifiedAutoBanglaTrack(selectedCaption)
                            if (canTranslateSelected && selectedCaption != null) {
                                item {
                                    SmartSettingPill(
                                        text = "→ বাংলা অনুবাদ",
                                        selected = isTranslatingBangla,
                                        onClick = { onTranslateCaptionToBangla(selectedCaption) }
                                    )
                                }
                            }
                            item {
                                SmartSettingPill(
                                    text = "Off",
                                    selected = selectedCaption == null,
                                    onClick = { onSelectCaption(null) }
                                )
                            }
                            itemsIndexed(
                                captions,
                                key = { idx, track -> "hud_cap_${track.id}_${track.url}_$idx" }
                            ) { _, track ->
                                SmartSettingPill(
                                    text = track.label,
                                    selected = selectedCaption?.url == track.url,
                                    onClick = { onSelectCaption(track) }
                                )
                            }
                        }

                        // Subtitle Pro Appearance (Size • Color • Background)
                        val sizeChoices = remember { listOf("S" to 0.85f, "M" to 1.0f, "L" to 1.22f, "XL" to 1.45f) }
                        val colorChoices = remember { listOf("WHITE" to "White", "GOLD" to "Yellow", "CYAN" to "Cyan") }
                        val activeSizeLabel = sizeChoices.minByOrNull { kotlin.math.abs(it.second - subtitleScale) }?.first ?: "M"
                        SettingsSectionHeader(
                            icon = CinedorIcons.Tune,
                            title = "Subtitle Style",
                            badge = "$activeSizeLabel • ${if (subtitlePillBg) "Dark Box" else "Clear"}"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            sizeChoices.forEach { (label, scaleVal) ->
                                SmartSettingPill(
                                    text = label,
                                    selected = kotlin.math.abs(subtitleScale - scaleVal) < 0.08f,
                                    onClick = { onSelectSubtitleScale(scaleVal) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(colorChoices, key = { it.first }) { (key, label) ->
                                SmartSettingPill(
                                    text = label,
                                    selected = subtitleColorKey == key,
                                    onClick = { onSelectSubtitleColor(key) }
                                )
                            }
                            item {
                                SmartSettingPill(
                                    text = if (subtitlePillBg) "Box: Dark" else "Box: Clear",
                                    selected = subtitlePillBg,
                                    onClick = { onToggleSubtitleBg(!subtitlePillBg) }
                                )
                            }
                        }

                        // Movie Dialogue / Embedded Stream Language -> Bangla
                        SettingsSectionHeader(
                            icon = CinedorIcons.Translate,
                            title = "সংলাপ অনুবাদ → বাংলা",
                            badge = if (streamDialogueTranslateEnabled) "Auto ON" else "Off"
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            item {
                                SmartSettingPill(
                                    text = if (isTranslatingBangla) "বাংলা হচ্ছে…" else "সব ভাষা → বাংলা করুন",
                                    selected = isTranslatingBangla,
                                    onClick = {
                                        onDismiss()
                                        onTranslateMovieToBangla()
                                    }
                                )
                            }
                            item {
                                SmartSettingPill(
                                    text = if (streamDialogueTranslateEnabled) "লাইভ ক্যাপশন বাংলা ON" else "লাইভ ক্যাপশন বাংলা OFF",
                                    selected = streamDialogueTranslateEnabled,
                                    onClick = onToggleStreamDialogueTranslate
                                )
                            }
                        }
                        }

                        // 5. Display Zoom & Aspect Ratio (TV: full Zoom Out/In ladder; Mobile: clean Fit / Fill / Stretch)
                        if (showSpeedSection) {
                        SettingsSectionHeader(
                            icon = CinedorIcons.AspectRatio,
                            title = if (isTvDevice) "Screen Zoom & Fit" else "Screen Fit",
                            badge = resizeOption.label
                        )
                        if (isTvDevice) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(end = 4.dp)
                            ) {
                                items(VideoResizeOption.entries) { mode ->
                                    SmartSettingPill(
                                        text = mode.label,
                                        selected = resizeOption == mode,
                                        onClick = { onSelectResize(mode) }
                                    )
                                }
                            }
                        } else {
                            val mobileModes = remember {
                                listOf(VideoResizeOption.FIT, VideoResizeOption.ZOOM, VideoResizeOption.FILL)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                mobileModes.forEach { mode ->
                                    SmartSettingPill(
                                        text = mode.label,
                                        selected = resizeOption == mode,
                                        onClick = { onSelectResize(mode) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // 6. Sleep Timer
                        SettingsSectionHeader(
                            icon = CinedorIcons.Bedtime,
                            title = "Sleep Timer",
                            badge = if (sleepRemainingSec > 0) formatSleepTimer(sleepRemainingSec) else "Off"
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(sleepOptions) { mins ->
                                SmartSettingPill(
                                    text = if (mins == 0) "Off" else "${mins}m",
                                    selected = sleepTimerMinutes == mins,
                                    onClick = { onSelectSleepTimer(mins) }
                                )
                            }
                        }
                        }

                        // 7. Background Audio (Keep sound playing when screen locks)
                        if (showControlsSection) {
                        SettingsSectionHeader(
                            icon = CinedorIcons.VolumeUp,
                            title = "Background Audio",
                            badge = if (backgroundAudioEnabled) "ON" else "Off"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmartSettingPill(
                                text = if (backgroundAudioEnabled) "Screen-Off Audio: ON" else "Screen-Off Audio: OFF",
                                selected = backgroundAudioEnabled,
                                onClick = { onToggleBackgroundAudio(!backgroundAudioEnabled) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    badge: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
        }
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmartSettingPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) PureWhite else ObsidianSurface)
            .border(
                width = 0.8.dp,
                color = if (selected) PureWhite else ObsidianBorder,
                shape = RoundedCornerShape(9.dp)
            )
            .tvFocusHighlight(
                shape = RoundedCornerShape(9.dp),
                focusBorderColor = if (selected) CinemaRed else PureWhite
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (selected) OnPureWhite else TextSecondary,
            maxLines = 1
        )
    }
}
