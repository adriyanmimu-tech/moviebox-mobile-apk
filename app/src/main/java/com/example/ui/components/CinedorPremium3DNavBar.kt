package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.GlassNavSurface
import com.example.ui.theme.HotBadgeRed
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextSecondary

enum class CinedorNavDestination(val labelRes: Int, val tag: String) {
    HOME(R.string.nav_home, "nav_home"),
    EXPLORE(R.string.nav_explore, "nav_explore"),
    REELS(R.string.nav_reels, "nav_reels"),
    DOWNLOADS(R.string.nav_downloads, "nav_downloads"),
    ME(R.string.nav_me, "nav_me")
}

/**
 * MovieBox-Exact 4-Tab Docked Dark Glass Bottom Navigation Bar:
 * - Rounded top corners with subtle top rim & ambient emerald-cyan active glow
 * - 4 primary tabs (Home, Shorts, Downloads, Me) — Search/Explore launches from top Home search bar
 * - Active icon in vibrant Mint-Emerald with Pure White label; inactive in clean outline gray
 */
@Composable
fun CinedorPremium3DNavBar(
    currentDestination: CinedorNavDestination,
    shortsThumbUrl: String?,
    activeDownloadCount: Int = 0,
    showMeBadge: Boolean = false,
    onSelectDestination: (CinedorNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val unusedThumb = shortsThumbUrl

    val dockShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(dockShape)
            .background(GlassNavSurface)
            .border(
                width = 0.6.dp,
                color = Color.White.copy(alpha = 0.08f),
                shape = dockShape
            )
    ) {
        // Subtle MovieBox-style emerald-cyan bottom ambient sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            BrandEmerald.copy(alpha = 0.06f),
                            BrandCyan.copy(alpha = 0.05f),
                            Color.Transparent,
                            BrandEmerald.copy(alpha = 0.04f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(62.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MovieBoxNavItem(
                destination = CinedorNavDestination.HOME,
                selectedIcon = CinedorIcons.HomeBoxFilled,
                unselectedIcon = CinedorIcons.HomeBoxOutlined,
                selected = currentDestination == CinedorNavDestination.HOME ||
                    currentDestination == CinedorNavDestination.EXPLORE,
                badgeCount = 0,
                showDotBadge = false,
                onClick = { onSelectDestination(CinedorNavDestination.HOME) },
                modifier = Modifier.weight(1f)
            )

            MovieBoxNavItem(
                destination = CinedorNavDestination.REELS,
                selectedIcon = CinedorIcons.CrownFilled,
                unselectedIcon = CinedorIcons.CrownOutlined,
                selected = currentDestination == CinedorNavDestination.REELS,
                badgeCount = 0,
                showDotBadge = false,
                onClick = { onSelectDestination(CinedorNavDestination.REELS) },
                modifier = Modifier.weight(1f)
            )

            MovieBoxNavItem(
                destination = CinedorNavDestination.DOWNLOADS,
                selectedIcon = CinedorIcons.DownloadSquareFilled,
                unselectedIcon = CinedorIcons.DownloadSquareOutlined,
                selected = currentDestination == CinedorNavDestination.DOWNLOADS,
                badgeCount = activeDownloadCount,
                showDotBadge = false,
                onClick = { onSelectDestination(CinedorNavDestination.DOWNLOADS) },
                modifier = Modifier.weight(1f)
            )

            MovieBoxNavItem(
                destination = CinedorNavDestination.ME,
                selectedIcon = CinedorIcons.PersonFilled,
                unselectedIcon = CinedorIcons.PersonOutlined,
                selected = currentDestination == CinedorNavDestination.ME,
                badgeCount = 0,
                showDotBadge = showMeBadge,
                onClick = { onSelectDestination(CinedorNavDestination.ME) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MovieBoxNavItem(
    destination: CinedorNavDestination,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    showDotBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = stringResource(destination.labelRes)
    val iconTint by animateColorAsState(
        targetValue = if (selected) BrandEmerald else Color(0xFFB5B8C2),
        animationSpec = tween(180),
        label = "nav_icon_tint_${destination.name}"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) BrandEmerald else TextSecondary,
        animationSpec = tween(180),
        label = "nav_label_tint_${destination.name}"
    )

    Column(
        modifier = modifier
            .height(62.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 36.dp, color = BrandEmerald.copy(alpha = 0.22f)),
                onClick = onClick
            )
            .testTag(destination.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                // Soft emerald halo behind active icon
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    BrandEmerald.copy(alpha = 0.24f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )
            }
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 7.dp, y = (-4).dp)
                        .clip(CircleShape)
                        .background(HotBadgeRed)
                        .border(1.dp, ObsidianBackground, CircleShape)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 9.5.sp
                        ),
                        color = PureWhite
                    )
                }
            } else if (showDotBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-1).dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(HotBadgeRed)
                        .border(1.dp, ObsidianBackground, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 11.sp,
                letterSpacing = 0.1.sp
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
