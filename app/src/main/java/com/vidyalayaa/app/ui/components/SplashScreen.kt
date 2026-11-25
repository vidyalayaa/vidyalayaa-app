package com.vidyalayaa.app.ui.components

import android.view.animation.OvershootInterpolator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidyalayaa.app.ui.theme.brand
import kotlinx.coroutines.delay

/**
 * Animated splash overlay matching D:\AI\vidyalayaa\apps\web\src\components\SplashScreen.tsx.
 */
@Composable
fun VidyalayaaSplashOverlay(onFinished: () -> Unit) {
    val palette = MaterialTheme.brand
    val symbolScale = remember { Animatable(0f) }
    val symbolRotation = remember { Animatable(-20f) }
    val dotScale = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    var showWordmark by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        symbolScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 550,
                easing = { OvershootInterpolator(1.6f).getInterpolation(it) },
            ),
        )
    }
    LaunchedEffect(Unit) {
        symbolRotation.animateTo(
            targetValue = -4f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        )
    }
    LaunchedEffect(Unit) {
        delay(380)
        dotScale.animateTo(1f, animationSpec = tween(durationMillis = 250))
        showWordmark = true
        delay(950)
        exitAlpha.animateTo(0f, animationSpec = tween(durationMillis = 320))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(palette.canvas),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .scale(symbolScale.value)
                        .rotate(symbolRotation.value)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accent),
                ) {
                    Text(
                        text = "v",
                        color = palette.onAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 48.sp,
                        lineHeight = 48.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = (-3).dp, y = (-4).dp),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 9.dp, bottom = 12.dp)
                            .size(8.dp)
                            .scale(dotScale.value)
                            .clip(CircleShape)
                            .background(palette.onAccent),
                    )
                }

                AnimatedVisibility(
                    visible = showWordmark,
                    enter = fadeIn(tween(420)) + slideInHorizontally(tween(420)) { -20 },
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.padding(start = 14.dp),
                    ) {
                        Text(
                            text = "vidyalayaa",
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            letterSpacing = (-1.6).sp,
                        )
                        Text(
                            text = ".",
                            color = palette.muted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            AnimatedVisibility(
                visible = showWordmark,
                enter = fadeIn(tween(450, delayMillis = 120)),
            ) {
                Text(
                    text = "a connected school, a clearer day",
                    color = palette.muted,
                    fontSize = 13.sp,
                    letterSpacing = 0.2.sp,
                )
            }
        }
    }
}
