package com.kvrae.hisn.ui.strength

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.ui.theme.Dawn
import kotlinx.coroutines.delay

private const val LOOK_FIRST_MS = 350L

/** Grows from what the user has [seen] last to [share], so that a new layer shows its effect once they are back. */
@Composable
fun growth(share: Float, seen: MutableFloatState): () -> Float {
    val grown = remember { Animatable(seen.floatValue) }
    LaunchedEffect(share) {
        if (grown.value == share) return@LaunchedEffect
        delay(LOOK_FIRST_MS)
        seen.floatValue = share
        grown.animateTo(share, spring(.5f, Spring.StiffnessVeryLow, visibilityThreshold = .001f))
    }
    return grown::value
}

/** One stone for each of the [layers], laid one after the other as [strength] grows. */
@Composable
fun Stones(layers: Int, strength: () -> Float, modifier: Modifier = Modifier) = Canvas(modifier.fillMaxWidth().height(12.dp)) {
    val gap = 4.dp.toPx()
    val stone = Size((size.width - gap * (layers - 1)) / layers, size.height)
    val corner = CornerRadius(3.dp.toPx())
    // In Arabic, the first one is on the right.
    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
        for (i in 0 until layers) {
            val place = Offset(i * (stone.width + gap), 0f)
            drawRoundRect(Color.White, place, stone, corner, alpha = .16f)
            val laid = (strength() * layers - i).coerceIn(0f, 1f)
            if (laid > 0f) drawRoundRect(Dawn, place, Size(stone.width * laid, stone.height), corner)
        }
    }
}
