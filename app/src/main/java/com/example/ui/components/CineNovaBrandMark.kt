package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Realistic 3D glossy MovieBox Play-Filmstrip + Download Arrow emblem.
 * Matches the official MovieBox APK app icon across Top Bar, Launch Splash, Profile, and dialogs.
 */
@Composable
fun CineNovaBrandMark(
    size: Dp = 34.dp,
    cornerRadius: Dp = 10.dp,
    showContainer: Boolean = false,
    modifier: Modifier = Modifier
) {
    val effectiveRadius = if (showContainer) cornerRadius else (size * 0.24f)
    val shape = RoundedCornerShape(effectiveRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF0D1017))
            .border(
                width = if (showContainer) 0.9.dp else 0.6.dp,
                color = Color.White.copy(alpha = if (showContainer) 0.16f else 0.10f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.moviebox_logo_real),
            contentDescription = "MovieBox",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = 1.12f,
                    scaleY = 1.12f
                )
        )
    }
}
