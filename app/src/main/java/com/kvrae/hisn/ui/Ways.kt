package com.kvrae.hisn.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

private const val WAY_MS = 260
private const val LEAVE_MS = 110
private const val CALM_MS = 450
private const val PART = 6

/** How a page opens from another one: deeper pages come from ahead, "back" from behind, and calm ones appear slowly. */
fun AnimatedContentTransitionScope<Place>.way(): ContentTransform =
    if (initialState.isCalm || targetState.isCalm) calmWay() else pageWay(targetState.isAhead(initialState))

/** Slides a part of the way only: enough to feel the direction, and less to paint. It follows the direction of the language. */
fun AnimatedContentTransitionScope<*>.pageWay(ahead: Boolean): ContentTransform {
    val to = if (ahead) SlideDirection.Start else SlideDirection.End
    val slide = tween<IntOffset>(WAY_MS, easing = FastOutSlowInEasing)
    val enter = slideIntoContainer(to, slide) { it / PART } + fadeIn(tween(WAY_MS - LEAVE_MS, LEAVE_MS / 2))
    val exit = slideOutOfContainer(to, slide) { it / PART } + fadeOut(tween(LEAVE_MS))
    // Both pages are as large as the screen, so there is no size to animate.
    return (enter togetherWith exit).using(null)
}

private fun AnimatedContentTransitionScope<*>.calmWay() =
    (fadeIn(tween(CALM_MS)) + scaleIn(tween(CALM_MS), .97f) togetherWith fadeOut(tween(CALM_MS / 2))).using(null)
