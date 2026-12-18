package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant

/**
 * Shared shimmer progress provider so loading lists drive a single animation
 * instead of spawning 15-20 separate infinite transitions per screen.
 */
val LocalShimmerProgress = compositionLocalOf { 0.4f }

@Composable
fun ProvideCinemaShimmer(content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "cinema_shared_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cinema_shimmer_progress"
    )
    CompositionLocalProvider(LocalShimmerProgress provides progress, content = content)
}

@Composable
fun rememberCinemaShimmerBrush(): Brush {
    val p = LocalShimmerProgress.current
    val x = p * 900f
    return Brush.linearGradient(
        colors = listOf(
            ObsidianCard,
            ObsidianSurfaceVariant.copy(alpha = 0.85f),
            ObsidianCard
        ),
        start = Offset(x - 360f, 0f),
        end = Offset(x, 360f)
    )
}

@Composable
fun CinemaStaticPosterPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(ObsidianSurfaceVariant.copy(alpha = 0.48f), ObsidianCard, ObsidianSurface)
            )
        )
    )
}

@Composable
fun ShimmerPosterRow(modifier: Modifier = Modifier) {
    val brush = rememberCinemaShimmerBrush()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(3) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.67f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
            }
        }
    }
}

@Composable
fun HeroLoadingSkeleton(modifier: Modifier = Modifier) {
    ProvideCinemaShimmer {
        val brush = rememberCinemaShimmerBrush()
        Column(modifier = modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(258.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(brush)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.25f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurfaceVariant)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurfaceVariant)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            ShimmerPosterRow()
            Spacer(modifier = Modifier.height(22.dp))
            ShimmerPosterRow()
        }
    }
}

@Composable
fun RankedChartSkeletonRows(modifier: Modifier = Modifier) {
    ProvideCinemaShimmer {
        val brush = rememberCinemaShimmerBrush()
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 66.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReelsHubSkeleton(modifier: Modifier = Modifier) {
    ProvideCinemaShimmer {
        val brush = rememberCinemaShimmerBrush()
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(386.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(330.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(386.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(330.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(brush)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(brush)
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            ShimmerPosterRow(modifier = Modifier.padding(horizontal = 0.dp))
        }
    }
}
