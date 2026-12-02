package com.beckarby.daio.core.designsystem.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

fun <S> AnimatedContentTransitionScope<S>.daioSlideSpec(isForward: Boolean = true): ContentTransform =
    if (isForward) {
        (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(180)))
    } else {
        (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally(tween(200)) { it / 6 } + fadeOut(tween(180)))
    }

fun daioTabTransitionSpec(): ContentTransform =
    (fadeIn(tween(200)) + scaleIn(initialScale = 0.985f, animationSpec = tween(200))) togetherWith
        fadeOut(tween(150))

fun daioOverlayTransitionSpec(): ContentTransform =
    (slideInVertically(tween(240)) { it / 8 } + fadeIn(tween(220))) togetherWith
        (slideOutVertically(tween(180)) { it / 8 } + fadeOut(tween(160)))
