package com.casediary.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

object CaseDiaryMotion {
    const val TRANSITION_DURATION_MS = 220
    const val EXIT_DURATION_MS = 160
    const val COLOR_MORPH_DURATION_MS = 260
    const val FEEDBACK_BANNER_DURATION_MS = 2_800L

    fun <T> shortTween(): FiniteAnimationSpec<T> = tween(
        durationMillis = TRANSITION_DURATION_MS,
        easing = FastOutSlowInEasing,
    )

    fun <T> exitTween(): FiniteAnimationSpec<T> = tween(
        durationMillis = EXIT_DURATION_MS,
        easing = FastOutSlowInEasing,
    )

    fun colorMorphTween(): FiniteAnimationSpec<Color> = tween(
        durationMillis = COLOR_MORPH_DURATION_MS,
        easing = FastOutSlowInEasing,
    )

    fun slideTween(): FiniteAnimationSpec<IntOffset> = tween(
        durationMillis = TRANSITION_DURATION_MS,
        easing = FastOutSlowInEasing,
    )

    fun <T> tactileSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

@Composable
fun Modifier.tactilePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.985f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = CaseDiaryMotion.tactileSpring(),
        label = "tactilePressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
