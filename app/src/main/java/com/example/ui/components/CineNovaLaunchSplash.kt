package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ObsidianBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean MovieBox-style launch splash screen:
 * Centered Play-Filmstrip + Download Arrow brand emblem on deep charcoal #111216,
 * with bottom brand wordmark & tagline. Dismisses smoothly into Home (or immediately on tap / TV remote key).
 */
@Composable
fun CineNovaLaunchSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val footerAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    var isExiting by remember { mutableStateOf(false) }
    val splashFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { splashFocusRequester.requestFocus() }
    }

    LaunchedEffect(isExiting) {
        if (!isExiting) {
            launch {
                logoAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            }
            launch {
                logoScale.animateTo(
                    1f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            delay(140L)
            footerAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            delay(540L)
            isExiting = true
        } else {
            exitAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(splashFocusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    isExiting = true
                    true
                } else {
                    false
                }
            }
            .graphicsLayer { alpha = exitAlpha.value }
            .background(ObsidianBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                isExiting = true
            }
    ) {
        // Centered crisp brand emblem
        CineNovaBrandMark(
            size = 116.dp,
            showContainer = false,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 44.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
        )

        // Bottom brand wordmark + subtitle matching screenshot
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 40.dp)
                .graphicsLayer { alpha = footerAlpha.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.4).sp
                ),
                color = Color(0xFF8C8F99)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Box of Movies and TV shows",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    letterSpacing = 0.2.sp
                ),
                color = Color(0xFF666973)
            )
        }
    }
}
