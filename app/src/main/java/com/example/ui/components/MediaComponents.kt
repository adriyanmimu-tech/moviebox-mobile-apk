package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.MediaItem
import com.example.data.model.SportsMatch
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldDeep
import com.example.ui.theme.BrandEmeraldTinted
import com.example.ui.theme.BrandGradientColors
import com.example.ui.theme.BrandTealButtonEnd
import com.example.ui.theme.BrandTealButtonStart
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.HotBadgeRed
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val sportsTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM d", Locale.US)
}

private val sportsClockFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("HH:mm", Locale.US)
}

fun formatShortPosterBadge(rawBadge: String): String {
    val cleaned = rawBadge.trim()
    if (cleaned.isBlank()) return ""
    val upper = cleaned.uppercase(Locale.US)
    return when {
        upper.contains("BENGALI") || upper.contains("BANGLA") || upper == "BN" -> "Bangla"
        upper.contains("HINDI") || upper == "HI" -> "Hindi"
        upper.contains("ENGLISH") || upper == "EN" -> "English"
        upper.contains("KOREAN") || upper == "KO" -> "Korean"
        upper.contains("JAPANESE") || upper == "JA" -> "Japanese"
        upper.contains("CHINESE") || upper.contains("MANDARIN") -> "Chinese"
        upper.contains("TAMIL") -> "Tamil"
        upper.contains("TELUGU") -> "Telugu"
        upper.contains("SPANISH") -> "Spanish"
        upper.contains("DUB") -> "Dub"
        upper.contains("SUB") -> "Sub"
        upper.contains("4K") || upper.contains("UHD") -> "4K"
        upper.contains("1080") -> "FHD"
        upper.contains("720") -> "HD"
        else -> cleaned.take(9)
    }
}

@Composable
fun CinedorPosterImage(
    primaryUrl: String,
    fallbackUrl: String = "",
    title: String = "",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetWidthPx: Int = 520,
    targetHeightPx: Int = 780,
    showTitleOnError: Boolean = true
) {
    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }
    val effWidthPx = remember(targetWidthPx, isTvDevice) {
        if (isTvDevice) {
            if (targetWidthPx <= 600) minOf(targetWidthPx, 260) else minOf(targetWidthPx, 960)
        } else {
            if (targetWidthPx <= 600) minOf(targetWidthPx, 320) else minOf(targetWidthPx, 1080)
        }
    }
    val effHeightPx = remember(targetHeightPx, isTvDevice) {
        if (isTvDevice) {
            if (targetHeightPx <= 800) minOf(targetHeightPx, 390) else minOf(targetHeightPx, 540)
        } else {
            if (targetHeightPx <= 800) minOf(targetHeightPx, 480) else minOf(targetHeightPx, 640)
        }
    }
    val candidates = remember(primaryUrl, fallbackUrl) {
        listOf(primaryUrl.trim(), fallbackUrl.trim()).filter { it.isNotBlank() }.distinct()
    }
    var candidateIndex by remember(candidates) { mutableStateOf(0) }
    var imageState by remember(candidates) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val activeUrl = candidates.getOrNull(candidateIndex)

    Box(
        modifier = modifier.background(ObsidianCard),
        contentAlignment = Alignment.Center
    ) {
        if (activeUrl != null) {
            val request = remember(activeUrl, effWidthPx, effHeightPx) {
                ImageRequest.Builder(context)
                    .data(activeUrl)
                    .memoryCacheKey(activeUrl)
                    .diskCacheKey(activeUrl)
                    .size(effWidthPx, effHeightPx)
                    .precision(Precision.AUTOMATIC)
                    .allowRgb565(true)
                    .allowHardware(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = contentScale,
                onState = { state ->
                    imageState = state
                    if (state is AsyncImagePainter.State.Error && candidateIndex + 1 < candidates.size) {
                        candidateIndex += 1
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (activeUrl == null || imageState is AsyncImagePainter.State.Loading) {
            CinemaStaticPosterPlaceholder(modifier = Modifier.fillMaxSize())
        }

        if (activeUrl == null || (imageState is AsyncImagePainter.State.Error && candidateIndex + 1 >= candidates.size)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(ObsidianSurfaceVariant, ObsidianCard, ObsidianSurface)
                        )
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = CinedorIcons.Movie,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(26.dp)
                    )
                    if (showTitleOnError && title.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            ),
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun Modifier.tvFocusableCard(shape: Shape): Modifier {
    val context = LocalContext.current
    if (!context.isAndroidTvDevice()) return this
    var isFocused by remember { mutableStateOf(false) }
    return this
        .onFocusChanged { isFocused = it.isFocused }
        .then(
            if (isFocused) {
                Modifier
                    .graphicsLayer {
                        scaleX = 1.04f
                        scaleY = 1.04f
                    }
                    .border(2.5.dp, BrandEmerald, shape)
            } else {
                Modifier
            }
        )
}

/**
 * MovieBox-Exact Framed Poster Card:
 * - Unified rounded dark surface card (#1C1E24) with crisp artwork on top and attached 1-line title footer bar
 * - Top-right dark translucent language tag (English / Hindi / Bangla)
 * - Optional top-left emerald green "Free" / "New" badge
 * - Giant semi-transparent outlined watermark rank numeral (1, 2, 3...) bottom-right on Rankings shelves
 */
@Composable
fun PosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rankNumber: Int? = null,
    cardWidth: Dp? = 112.dp,
    showNewBadge: Boolean = false,
    highlightRating: Boolean = false
) {
    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }
    val effectiveCardWidth = if (isTvDevice && cardWidth != null) maxOf(cardWidth, 130.dp) else cardWidth
    val cardShape = RoundedCornerShape(8.dp)
    val badgeText = remember(item.languageBadge, item.qualityBadge) {
        formatShortPosterBadge(item.languageBadge.ifBlank { item.qualityBadge })
    }
    val sizeMod = if (effectiveCardWidth != null) modifier.width(effectiveCardWidth) else modifier

    Column(
        modifier = sizeMod
            .tvFocusableCard(cardShape)
            .clickable(onClick = onClick)
            .testTag("poster_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(cardShape)
                .background(ObsidianSurfaceVariant)
        ) {
            CinedorPosterImage(
                primaryUrl = item.posterUrl,
                fallbackUrl = item.backdropUrl,
                title = item.title,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom dark vignette when giant rank numeral or rating pill is shown
            if (rankNumber != null || (highlightRating && item.rating.isNotBlank())) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
            }

            // Optional top-left MovieBox green "Free" / "New" pill
            if (showNewBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BrandEmeraldDeep)
                        .padding(horizontal = 5.5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        text = if (item.year == "2026") "New" else "Free",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        color = PureWhite,
                        maxLines = 1
                    )
                }
            }

            // Top-right MovieBox translucent dark language badge
            if (badgeText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.64f))
                        .padding(horizontal = 5.5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.5.sp
                        ),
                        color = PureWhite.copy(alpha = 0.94f),
                        maxLines = 1
                    )
                }
            }

            // Gold rating badge bottom-start when highlighted (without rank clash)
            if (highlightRating && item.rating.isNotBlank() && rankNumber == null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = item.rating,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        color = PureWhite,
                        maxLines = 1
                    )
                }
            }

            // MovieBox-Exact Giant Outlined Watermark Rank Numeral bottom-right (1, 2, 3...)
            if (rankNumber != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                ) {
                    // Crisp white-silver outer stroke
                    Text(
                        text = rankNumber.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 46.sp,
                            lineHeight = 46.sp,
                            drawStyle = Stroke(width = 3.2f, join = StrokeJoin.Round)
                        ),
                        color = Color.White.copy(alpha = 0.56f),
                        maxLines = 1
                    )
                    // Translucent dark slate inner fill
                    Text(
                        text = rankNumber.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 46.sp,
                            lineHeight = 46.sp
                        ),
                        color = Color(0xAA161820),
                        maxLines = 1
                    )
                }
            }
        }

        // Clean borderless 1-line title directly on #111216 canvas (exact MovieBox video match)
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 15.sp
            ),
            color = if (rankNumber == 1) BrandEmerald else Color(0xFFEAECEF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}

/**
 * MovieBox-Exact Football / Live Sports Match Card:
 * - Centered league name at top
 * - Left home crest+name, center date & bold kickoff time (or score), right away crest+name
 * - Full-width dark-teal gradient CTA button with Mint-Emerald "Notify" / "Watch Live" label
 */
@Composable
fun SportsMatchCard(
    match: SportsMatch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = 296.dp
) {
    val parsedDateAndClock = remember(match.startTime) {
        val raw = match.startTime.trim()
        val millis = raw.toLongOrNull()
        if (millis != null && millis > 1_000_000_000L) {
            val adjusted = if (millis < 10_000_000_000L) millis * 1000L else millis
            val date = Date(adjusted)
            val d = runCatching { sportsTimeFormatter.get()?.format(date).orEmpty() }.getOrDefault("")
            val t = runCatching { sportsClockFormatter.get()?.format(date).orEmpty() }.getOrDefault(raw)
            d to t
        } else {
            val parts = raw.split("•", " ", limit = 2).map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size == 2) parts[0] to parts[1] else "" to raw
        }
    }
    val hasStream = match.streamUrl.isNotBlank() || match.streamOptions.isNotEmpty()
    val sizeMod = if (cardWidth != null) modifier.width(cardWidth) else modifier
    val cardShape = RoundedCornerShape(12.dp)

    Box(
        modifier = sizeMod
            .tvFocusableCard(cardShape)
            .clip(cardShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF1A2133),
                        Color(0xFF1B1B26),
                        Color(0xFF281620)
                    )
                )
            )
            .border(
                width = 0.7.dp,
                color = if (match.isLive) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.07f),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .testTag("sports_card_${match.id}")
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            // Top-left live dot + league title matching MovieBox Football Live card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (match.isLive) HotBadgeRed else BrandEmerald)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = match.league.ifBlank { "Football Live" },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = Color(0xFFB8BDC8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Home Team | Bold Score | Away Team
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SportsTeamBadge(
                    name = match.homeTeam,
                    logoUrl = match.homeLogo,
                    modifier = Modifier.weight(1f)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = match.scoreText.ifBlank { parsedDateAndClock.second.ifBlank { "0 - 0" } },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        ),
                        color = PureWhite
                    )
                }

                SportsTeamBadge(
                    name = match.awayTeam,
                    logoUrl = match.awayLogo,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Full-width subtle translucent Details button matching MovieBox video 00:02–00:03
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.10f)),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        hasStream && match.isLive -> "Watch Live"
                        else -> "Details"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = PureWhite
                )
            }
        }
    }
}

@Composable
private fun SportsTeamBadge(
    name: String,
    logoUrl: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(ObsidianSurfaceVariant)
                .border(0.6.dp, GlassSoftRim, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (logoUrl.isNotBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = name.take(2).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            ),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * MovieBox-Exact Compact Image-Tinted Category Tile (Categories / Explore by Genre row).
 */
@Composable
fun CategoryBannerChip(
    label: String,
    previewImageUrl: String?,
    accentColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipShape = RoundedCornerShape(8.dp)
    val overlayTint = remember(label, accentColors) {
        if (accentColors.size >= 2 && accentColors.first() != ObsidianCard) {
            accentColors
        } else {
            when (label.hashCode().and(0x7fffffff) % 5) {
                0 -> listOf(Color(0xCC123846), Color(0x991C5052))
                1 -> listOf(Color(0xCC262F48), Color(0x99354566))
                2 -> listOf(Color(0xCC3C2E1E), Color(0x99583E26))
                3 -> listOf(Color(0xCC15392F), Color(0x991F5746))
                else -> listOf(Color(0xCC2D243C), Color(0x99423257))
            }
        }
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .width(114.dp)
            .tvFocusableCard(chipShape)
            .clip(chipShape)
            .background(ObsidianCard)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!previewImageUrl.isNullOrBlank()) {
            CinedorPosterImage(
                primaryUrl = previewImageUrl,
                title = label,
                targetWidthPx = 220,
                targetHeightPx = 110,
                showTitleOnError = false,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(overlayTint))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

/**
 * MovieBox-Exact Coming Soon Poster Card:
 * - Unified dark card with top-left emerald-dark date badge ("Dec 18")
 * - Top-right notification bell icon button (turns BrandEmerald when reminded)
 * - Attached dark footer bar with 1-line title
 */
@Composable
fun UpcomingReleaseCard(
    item: MediaItem,
    isReminded: Boolean,
    onToggleReminder: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = 118.dp
) {
    val sizeMod = if (cardWidth != null) modifier.width(cardWidth) else modifier
    val rawDate = remember(item.releaseDate, item.year) {
        item.releaseDate.ifBlank { item.year.ifBlank { "Soon" } }
    }
    val shortDateParts = remember(rawDate) {
        val tokens = rawDate.replace(",", " ").split(" ", "-").filter { it.isNotBlank() }
        when {
            tokens.size >= 3 && tokens[0].length == 4 -> {
                val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                val m = tokens[1].toIntOrNull()?.let { monthNames.getOrNull(it - 1) } ?: tokens[1]
                m to tokens[2].take(2)
            }
            tokens.size >= 2 -> tokens[0].take(3) to tokens[1].take(4)
            else -> "" to rawDate.take(6)
        }
    }
    val cardShape = RoundedCornerShape(8.dp)

    Column(
        modifier = sizeMod
            .tvFocusableCard(cardShape)
            .clickable(onClick = onClick)
            .testTag("upcoming_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(cardShape)
                .background(ObsidianSurfaceVariant)
        ) {
            CinedorPosterImage(
                primaryUrl = item.posterUrl,
                fallbackUrl = item.backdropUrl,
                title = item.title,
                modifier = Modifier.fillMaxSize()
            )

            // Top-left MovieBox emerald-dark date corner badge
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE6144B3A))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (shortDateParts.first.isNotBlank()) {
                    Text(
                        text = shortDateParts.first,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.sp,
                            lineHeight = 10.sp
                        ),
                        color = PureWhite.copy(alpha = 0.9f),
                        maxLines = 1
                    )
                }
                Text(
                    text = shortDateParts.second,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        lineHeight = 12.sp
                    ),
                    color = PureWhite,
                    maxLines = 1
                )
            }

            // Top-right Notification Bell toggle
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (isReminded) BrandEmerald else Color.Black.copy(alpha = 0.56f)
                    )
                    .tvFocusHighlight(CircleShape, BrandEmerald)
                    .clickable(onClick = onToggleReminder),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isReminded) Icons.Rounded.Check else CinedorIcons.NotificationsNone,
                    contentDescription = stringResource(if (isReminded) R.string.reminded else R.string.notify_me),
                    tint = if (isReminded) OnPureWhite else PureWhite,
                    modifier = Modifier.size(15.dp)
                )
            }

            // Bottom dark scrim with release date label
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f)))
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isReminded) "Reminded" else rawDate,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.5.sp
                    ),
                    color = if (isReminded) BrandEmerald else PureWhite.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Clean borderless 1-line title directly on #111216 canvas
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            ),
            color = Color(0xFFEAECEF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}

/**
 * MovieBox-Exact Section Header Row:
 * - Clean bold white headline on the left (ZERO left colored vertical bar)
 * - Subtle gray "All >" action link on the right
 */
@Composable
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.3).sp
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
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
        if (actionLabel != null && onActionClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .tvFocusHighlight(RoundedCornerShape(8.dp), BrandEmerald)
                    .clickable(onClick = onActionClick)
                    .padding(start = 8.dp, end = 0.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = TextSecondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * Wide Editorial Spotlight Card aligned with CineNova Emerald-Cyan design language.
 */
@Composable
fun EditorialSpotlightCard(
    item: MediaItem,
    inWatchlist: Boolean,
    onPlayClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier,
    badgeLabel: String = "FEATURED"
) {
    val cardShape = RoundedCornerShape(14.dp)
    val metaLine = remember(item.year, item.mediaType, item.genres, item.country) {
        buildList {
            if (item.year.isNotBlank()) add(item.year)
            add(item.mediaType.label)
            item.genres.take(2).forEach { g ->
                if (g.isNotBlank() && none { it.equals(g, ignoreCase = true) }) add(g)
            }
            if (size < 3 && item.country.isNotBlank()) add(item.country)
        }.joinToString(" | ")
    }

    val context = LocalContext.current
    val isTvDevice = remember(context) { context.isAndroidTvDevice() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aspectRatio(1.62f)
            .clip(cardShape)
            .background(ObsidianCard)
            .border(0.6.dp, GlassSoftRim, cardShape)
            .then(if (!isTvDevice) Modifier.clickable(onClick = onPlayClick) else Modifier)
            .testTag("editorial_spotlight_card")
    ) {
        CinedorPosterImage(
            primaryUrl = item.backdropUrl.ifBlank { item.posterUrl },
            fallbackUrl = item.posterUrl,
            title = item.title,
            targetWidthPx = if (isTvDevice) 960 else 1080,
            targetHeightPx = if (isTvDevice) 540 else 640,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBackground.copy(alpha = 0.22f),
                        0.45f to ObsidianBackground.copy(alpha = 0.16f),
                        0.74f to ObsidianBackground.copy(alpha = 0.84f),
                        1.0f to ObsidianBackground.copy(alpha = 0.96f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ScrimDeep)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(BrandEmerald)
            )
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                ),
                color = PureWhite
            )
            if (item.rating.isNotBlank()) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = item.rating,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    ),
                    color = PureWhite
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    lineHeight = 22.sp
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metaLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.horizontalGradient(BrandGradientColors))
                        .tvFocusHighlight(RoundedCornerShape(8.dp), PureWhite)
                        .clickable(onClick = onPlayClick)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = OnPureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Play",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = OnPureWhite
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (inWatchlist) BrandEmeraldTinted else ObsidianSurfaceVariant.copy(alpha = 0.88f))
                        .border(
                            width = 0.8.dp,
                            color = if (inWatchlist) BrandEmerald else ObsidianBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .tvFocusHighlight(RoundedCornerShape(8.dp), BrandEmerald)
                        .clickable(onClick = onToggleWatchlist),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (inWatchlist) CinedorIcons.Bookmark else CinedorIcons.BookmarkBorder,
                        contentDescription = if (inWatchlist) "Saved" else "Add to list",
                        tint = if (inWatchlist) BrandEmerald else PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ApiErrorOrKeyCard(
    message: String,
    isApiKeyMissing: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(
                0.75.dp,
                if (isApiKeyMissing) CinemaGold.copy(alpha = 0.45f) else GlassSoftRim,
                RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isApiKeyMissing) CinedorIcons.Key else Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = if (isApiKeyMissing) CinemaGold else BrandEmerald,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isApiKeyMissing) stringResource(R.string.api_key_missing_title) else "Unable to Load Content",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isApiKeyMissing) stringResource(R.string.api_key_missing_body) else message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(BrandGradientColors))
                    .tvFocusHighlight(RoundedCornerShape(10.dp), PureWhite)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 24.dp)
                    .testTag("retry_api_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = OnPureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.retry),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = OnPureWhite
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyLibraryCard(
    icon: ImageVector = CinedorIcons.Bookmark,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .border(0.6.dp, GlassSoftRim, RoundedCornerShape(14.dp))
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BrandEmerald,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
