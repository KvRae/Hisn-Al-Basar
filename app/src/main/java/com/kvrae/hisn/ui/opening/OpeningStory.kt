package com.kvrae.hisn.ui.opening

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.kvrae.hisn.ui.common.Gates
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REST_MS = 200L
private const val FLY_IN_MS = 1_500
private const val FLY_OUT_MS = 1_700
private const val HURRY_MS = 600
private const val HOME_MS = 1_900L
private const val RETREAT_MS = 2_600
private const val DOME_MS = 900
const val WALK_MS = 20_000
private const val FIND_GATE_MS = 700L
private val Glide = CubicBezierEasing(.55f, 0f, .25f, 1f)

/**
 * The way into the app: the logo draws itself, and the camera flies through its gate to a family at home with their
 * screens. It backs away from their window until the whole fortress around them is to be seen, and a dome of light closes
 * over it. The verse writes itself in the sky, and the camera backs out through the gate of the page behind, as the sun rises.
 */
class OpeningStory {
    enum class Stage { LOGO, VERSE, PAGE }

    var stage by mutableStateOf(Stage.LOGO)
        private set

    /** The page is made while the camera rests, so that the flight back doesn't wait for it. */
    var pageNeeded by mutableStateOf(false)
        private set

    /** The doorway of the page. Without one, the desert fades. */
    var doorway by mutableStateOf<Rect?>(null)
        private set
    val gates = Gates()
    val drawn = Animatable(0f)
    val near = Animatable(0f)
    /** How near the window of the family is, and how far the dome has closed. */
    val home = Animatable(1f)
    val dome = Animatable(0f)
    val writing = Writing()
    val verse = Animatable(1f)
    val dawn = Animatable(0f)
    val walked = Animatable(0f)
    private val skipped = CompletableDeferred<Unit>()

    fun skip() {
        skipped.complete(Unit)
    }

    suspend fun play(words: String) = coroutineScope {
        val walk = launch { walked.animateTo(1f, tween(WALK_MS, easing = LinearEasing)) }
        val story = launch { tell(words) }
        val hurry = launch {
            skipped.await()
            story.cancel()
        }
        story.join()
        hurry.cancel()
        leave()
        walk.cancel()
    }

    private suspend fun tell(words: String) {
        delay(REST_MS)
        drawn.animateTo(1f, tween(LogoTiming.DURATION_MS, easing = LinearEasing))
        delay(REST_MS)
        near.animateTo(1f, tween(FLY_IN_MS, easing = Glide))
        stage = Stage.VERSE
        delay(HOME_MS)
        home.animateTo(0f, tween(RETREAT_MS, easing = Glide))
        dome.animateTo(1f, tween(DOME_MS))
        pageNeeded = true
        writing.write(words)
    }

    private suspend fun leave() = coroutineScope {
        // Whoever tapped early is still at the window. The way back starts before the page is made, which takes a moment.
        launch { home.animateTo(0f, tween(HURRY_MS * 2, easing = Glide)) }
        if (stage == Stage.LOGO) near.animateTo(1f, tween(HURRY_MS, easing = Glide))
        pageNeeded = true
        doorway = gates.find(FIND_GATE_MS)
        launch { dawn.animateTo(1f, tween(FLY_OUT_MS * 3 / 4)) }
        // The sun doesn't rise behind the verse.
        verse.animateTo(0f, tween(250))
        stage = Stage.PAGE
        near.animateTo(0f, tween(FLY_OUT_MS, easing = Glide))
        gates.arriving = false
    }
}
