package com.kvrae.hisn.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.hisn.data.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val SPREAD_MS = 850

/** Turns day into night and back. The change spreads from the given place of the window. */
val LocalTurnDay = staticCompositionLocalOf<(from: Offset) -> Unit> { {} }

/** The colours the user chose, or those of the phone. */
@Composable
fun ChosenTheme(content: @Composable () -> Unit) {
    val settings by SettingsStore.get(LocalContext.current).settings.collectAsStateWithLifecycle()
    HisnTheme(settings.daylight.isNight(isSystemInDarkTheme()), content)
}

/** [ChosenTheme], in which a lantern can turn day into night. */
@Composable
fun DayAndNight(content: @Composable () -> Unit) {
    val store = SettingsStore.get(LocalContext.current)
    val phone = isSystemInDarkTheme()
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val turn = remember(layer, scope) { DayTurn(layer, scope) }
    Box {
        Box(Modifier.drawWithContent { turn.draw(this) { drawContent() } }) {
            CompositionLocalProvider(
                LocalTurnDay provides { from -> turn.start(from) { store.update { it.copy(daylight = it.daylight.turned(phone)) } } }
            ) { ChosenTheme(content) }
        }
        turn.before?.let { before -> Canvas(Modifier.fillMaxSize()) { turn.spread(this, before) } }
    }
}

/** Keeps a picture of how it was, in memory only, and cuts a growing hole into it. */
private class DayTurn(private val layer: GraphicsLayer, private val scope: CoroutineScope) {
    var before by mutableStateOf<ImageBitmap?>(null)
        private set
    private var taking by mutableStateOf(false)
    private var from = Offset.Zero
    private val reach = Animatable(0f)
    private var job: Job? = null

    fun start(place: Offset, change: () -> Unit) {
        if (job?.isActive == true) return
        job = scope.launch {
            from = place
            taking = true
            repeat(2) { withFrameNanos {} }
            // Without the picture, the colours simply change at once.
            val picture = runCatching { layer.toImageBitmap() }.getOrNull()
            taking = false
            reach.snapTo(0f)
            before = picture
            change()
            // The new colours take a moment. They are ready before the circle grows.
            repeat(2) { withFrameNanos {} }
            if (picture != null) reach.animateTo(1f, tween(SPREAD_MS, easing = FastOutSlowInEasing))
            before = null
        }
    }

    fun draw(scope: DrawScope, content: () -> Unit) = with(scope) {
        if (!taking) return@with content()
        layer.record { content() }
        drawLayer(layer)
    }

    fun spread(scope: DrawScope, before: ImageBitmap) = with(scope) {
        val farthest = listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height))
            .maxOf { (it - from).getDistance() }
        val radius = farthest * reach.value
        val hole = Path().apply { addOval(Rect(from, radius)) }
        clipPath(hole, ClipOp.Difference) { drawImage(before) }
        drawCircle(Dawn, radius, from, alpha = .7f * (1 - reach.value), style = Stroke(3.dp.toPx()))
    }
}
