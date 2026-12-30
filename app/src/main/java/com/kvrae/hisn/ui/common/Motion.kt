package com.kvrae.hisn.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/*
 * Everything here moves a layer that is drawn already. The values are read inside graphicsLayer, so no frame of a movement composes,
 * measures or draws a page again.
 */

private const val SUNK = .96f
private const val ARRIVE_MS = 280
private const val BETWEEN_MS = 45
private val Rise = 18.dp

/** Gives way under the finger and springs back. [touches] must be the ones of whatever is tapped. */
@Composable
fun Modifier.sinks(touches: InteractionSource): Modifier {
    val pressed by touches.collectIsPressedAsState()
    val size = animateFloatAsState(
        if (pressed) SUNK else 1f, spring(if (pressed) 1f else .5f, Spring.StiffnessMediumLow), label = "sinks"
    )
    return graphicsLayer {
        scaleX = size.value
        scaleY = size.value
    }
}

/** Rises into its place when the page opens, a moment after the one before it ([order] counts from 0). */
@Composable
fun Modifier.arrives(order: Int): Modifier {
    val there = remember { Animatable(0f) }
    LaunchedEffect(Unit) { there.animateTo(1f, tween(ARRIVE_MS, order * BETWEEN_MS, FastOutSlowInEasing)) }
    return graphicsLayer {
        // Without a picture of its own for each card, which would cost memory on weak phones.
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = there.value
        translationY = Rise.toPx() * (1 - there.value)
    }
}

/** Jumps up once when it gets [chosen], but not when the page opens with it. */
@Composable
fun Modifier.pops(chosen: Boolean): Modifier {
    val size = remember { Animatable(1f) }
    val before = remember { booleanArrayOf(chosen) }
    LaunchedEffect(chosen) {
        if (chosen && !before[0]) {
            size.snapTo(.8f)
            size.animateTo(1f, spring(.4f, Spring.StiffnessMediumLow))
        }
        before[0] = chosen
    }
    return graphicsLayer {
        scaleX = size.value
        scaleY = size.value
    }
}
