package com.kvrae.hisn.ui.opening

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.StatusBarIcons
import com.kvrae.hisn.ui.common.LocalGates
import com.kvrae.hisn.ui.common.doorway
import com.kvrae.hisn.ui.common.wall
import com.kvrae.hisn.ui.opening.OpeningStory.Stage
import com.kvrae.hisn.ui.theme.LocalNight

val LOGO_SIZE = 288.dp

/** So much of the height belongs to the verse. On a low screen it needs more. */
private const val SKY = .54f
private const val SKY_WHEN_LOW = .8f
private val LOW = 560.dp

/** Within this last part of the flight, the desert gives way to the picture in the gate of the page. */
private const val BLEND = .1f

/** Leads through the gate of the logo and the verse the app is built on (24:30) to the [page], if [active]. When [brief], without the story. */
@Composable
fun Opening(active: Boolean, brief: Boolean, onOpened: () -> Unit, page: @Composable () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val story = remember { OpeningStory() }
    val screen = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
    val back = remember(story.doorway, screen) { story.doorway?.let { Flight(it, screen) } }
    // Always at the same place here, so that the page stays the same one when the opening is over.
    CompositionLocalProvider(LocalGates provides story.gates.takeIf { active }) {
        val waiting = if (active) Modifier.seenFrom { back?.at(story.near.value) }
            .onPlaced { story.gates.page = it }.clearAndSetSemantics {} else Modifier
        Box(waiting.fillMaxSize()) { if (!active || story.pageNeeded) page() }
    }
    if (!active) return@BoxWithConstraints

    StatusBarIcons(onDark = true)
    val opened by rememberUpdatedState(onOpened)
    val words = stringResource(R.string.verse)
    LaunchedEffect(Unit) {
        if (brief) story.playBriefly() else story.play(words)
        opened()
    }
    val night = LocalNight.current
    val sky = if (maxHeight < LOW) SKY_WHEN_LOW else SKY
    // Touching the picture does nothing, and doesn't reach the page behind it either.
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures {} }) {
        when (story.stage) {
            Stage.LOGO -> LogoGate(story, sky, screen)
            Stage.VERSE -> Land(story, sky)
            Stage.PAGE -> Canvas(Modifier.fillMaxSize()) {
                val near = story.near.value
                if (back == null) land(null, null, near) { scene(story, sky, night) }
                else land(back.at(near), doorway, near / BLEND) { scene(story, sky, night) }
            }
        }
    }
    if (story.stage == Stage.VERSE) Skip(story, Modifier.align(Alignment.BottomEnd))
}

private fun DrawScope.scene(story: OpeningStory, sky: Float, night: Boolean) =
    desert(sky, story.dawn.value, story.evening, night, story.home.value)

/** The only way to end the story early. It goes with the verse. */
@Composable
private fun Skip(story: OpeningStory, modifier: Modifier) = TextButton(
    story::skip, modifier.navigationBarsPadding().padding(12.dp).graphicsLayer { alpha = .8f * story.verse.value }
) { Text(stringResource(R.string.opening_skip), color = Color.White) }

/** The logo on its wall, and behind its gate already the desert. */
@Composable
private fun LogoGate(story: OpeningStory, sky: Float, screen: Size) {
    val night = LocalNight.current
    val image = ImageVector.vectorResource(R.drawable.logo_word)
    val gate = remember(image) { gateOf(image) }
    val logo = with(LocalDensity.current) { LOGO_SIZE.toPx() }
    val flight = remember(gate, screen, logo) {
        val corner = Offset(screen.width - logo, screen.height - logo) / 2f
        val bounds = gate.getBounds()
        Flight(Rect(corner + bounds.topLeft * logo, bounds.size * logo), screen)
    }
    // As one picture: drawing the logo anew at every size of the flight made it stutter.
    val wall = Modifier.fillMaxSize().seenFrom(CompositingStrategy.Offscreen) { flight.at(story.near.value) }
    Box(wall.wall(), Alignment.Center) {
        DrawnLogo({ story.drawn.value }, Modifier.requiredSize(LOGO_SIZE))
    }
    Canvas(Modifier.fillMaxSize()) {
        val near = story.near.value
        if (near > 0f) land(flight.at(near), gate, near / BLEND) { scene(story, sky, night) }
    }
}

/** The desert, with the verse in its sky. */
@Composable
private fun Land(story: OpeningStory, sky: Float) {
    val night = LocalNight.current
    Canvas(Modifier.fillMaxSize()) { scene(story, sky, night) }
    Column(
        Modifier.fillMaxHeight(sky).statusBarsPadding().graphicsLayer { alpha = story.verse.value }
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) { WrittenWords(stringResource(R.string.verse), stringResource(R.string.verse_source), story.writing) }
}

/** Shows a page as the camera sees it. */
private fun Modifier.seenFrom(
    strategy: CompositingStrategy = CompositingStrategy.Auto, view: () -> Flight.View?,
) = graphicsLayer {
    compositingStrategy = strategy
    val now = view() ?: return@graphicsLayer
    transformOrigin = TransformOrigin(0f, 0f)
    scaleX = now.zoom
    scaleY = now.zoom
    translationX = now.shift.x
    translationY = now.shift.y
}

/** What lies behind a [gate] seen in this [view], or without a gate the whole of it. */
private fun DrawScope.land(view: Flight.View?, gate: Path?, shown: Float, draw: DrawScope.() -> Unit) {
    val alpha = shown.coerceIn(0f, 1f)
    if (alpha <= 0f) return
    val canvas = drawContext.canvas
    if (alpha < 1f) canvas.saveLayer(Rect(Offset.Zero, size), Paint().also { it.alpha = alpha })
    if (view == null || gate == null) draw()
    else withTransform({
        clipPath(gate.placedAt(view.frame))
        translate(view.landCentre.x - size.width / 2 * view.land, view.landCentre.y - size.height / 2 * view.land)
        scale(view.land, view.land, Offset.Zero)
    }) { draw() }
    if (alpha < 1f) canvas.restore()
}

private fun Path.placedAt(frame: Rect): Path {
    val bounds = getBounds()
    val matrix = Matrix().apply {
        translate(frame.left, frame.top)
        scale(frame.width / bounds.width, frame.height / bounds.height)
        translate(-bounds.left, -bounds.top)
    }
    return Path().also { it.addPath(this); it.transform(matrix) }
}
