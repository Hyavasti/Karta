package com.karta.budget.ui.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val PIN_DOT_COUNT = 4

@Composable
fun PinDotIndicator(
    pinLength: Int,
    hasError: Boolean,
    isLoading: Boolean,
    errorTrigger: Int = 0,
    filledColor: Color = Color.White,
    emptyBorderColor: Color = Color.White.copy(alpha = 0.65f),
    errorColor: Color = Color(0xFFFFB4AB),
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(hasError, errorTrigger) {
        if (hasError) {
            shakeOffset.snapTo(0f)
            val offsets = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 42, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pin_dot_pulse")

    Row(
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .semantics {
                contentDescription = "$pinLength of $PIN_DOT_COUNT PIN digits entered"
            }
    ) {
        for (index in 0 until PIN_DOT_COUNT) {
            val bounceOffset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = if (isLoading) -8f else 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 360,
                        delayMillis = index * 90,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_bounce_$index"
            )

            val isFilled = index < pinLength
            val dotFill = when {
                hasError && isFilled -> errorColor
                isFilled -> filledColor
                else -> Color.Transparent
            }
            val dotBorder = when {
                hasError -> errorColor
                isFilled -> filledColor
                else -> emptyBorderColor
            }

            Box(
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        translationY = if (isLoading) bounceOffset else 0f
                    }
                    .clip(CircleShape)
                    .background(dotFill)
                    .border(1.75.dp, dotBorder, CircleShape)
            )
        }
    }
}
