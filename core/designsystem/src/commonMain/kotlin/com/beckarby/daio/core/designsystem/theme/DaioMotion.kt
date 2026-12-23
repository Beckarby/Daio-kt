package com.beckarby.daio.core.designsystem.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

fun <S> AnimatedContentTransitionScope<S>.daioSlideSpec(isForward: Boolean = true): ContentTransform =
    if (isForward) {
        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 } +
            fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
            (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 6 } +
                fadeOut(tween(180, easing = FastOutSlowInEasing)))
    } else {
        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } +
            fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
            (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 } +
                fadeOut(tween(180, easing = FastOutSlowInEasing)))
    }

fun daioTabTransitionSpec(): ContentTransform =
    fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
        fadeOut(tween(160, easing = FastOutSlowInEasing))

fun daioOverlayTransitionSpec(): ContentTransform =
    (slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 10 } +
        fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
        (slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 10 } +
            fadeOut(tween(160, easing = FastOutSlowInEasing)))
