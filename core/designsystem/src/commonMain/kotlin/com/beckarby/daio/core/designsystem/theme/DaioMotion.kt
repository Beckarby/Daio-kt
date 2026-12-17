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
        (slideInHorizontally(tween(150)) { it / 4 } + fadeIn(tween(130))) togetherWith
            (slideOutHorizontally(tween(120)) { -it / 6 } + fadeOut(tween(100)))
    } else {
        (slideInHorizontally(tween(150)) { -it / 4 } + fadeIn(tween(130))) togetherWith
            (slideOutHorizontally(tween(120)) { it / 6 } + fadeOut(tween(100)))
    }

fun daioTabTransitionSpec(): ContentTransform =
    (fadeIn(tween(90))) togetherWith
        fadeOut(tween(60))

fun daioOverlayTransitionSpec(): ContentTransform =
    (slideInVertically(tween(150)) { it / 8 } + fadeIn(tween(130))) togetherWith
        (slideOutVertically(tween(100)) { it / 8 } + fadeOut(tween(100)))
