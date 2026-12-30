package com.casediary.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object CaseDiaryMotion {
    const val TRANSITION_DURATION_MS = 200
    const val EXIT_DURATION_MS = 160
    const val FEEDBACK_BANNER_DURATION_MS = 2_800L

    fun <T> shortTween(): FiniteAnimationSpec<T> = tween(
        durationMillis = TRANSITION_DURATION_MS,
        easing = FastOutSlowInEasing,
    )

    fun <T> exitTween(): FiniteAnimationSpec<T> = tween(
        durationMillis = EXIT_DURATION_MS,
        easing = FastOutSlowInEasing,
    )

    fun slideTween(): FiniteAnimationSpec<IntOffset> = tween(
        durationMillis = TRANSITION_DURATION_MS,
        easing = FastOutSlowInEasing,
    )
}
