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
import kotlinx.coroutines.launch

private const val REST_MS = 200
private const val FLY_IN_MS = 1_500
private const val FLY_OUT_MS = 1_700
private const val HURRY_MS = 600
private const val CALM_MS = 1_200
private const val SHADOW_MS = 1_200
private const val GAZE_MS = 500
private const val COVER_MS = 1_000
private const val HOME_MS = 700
private const val RETREAT_MS = 2_600
private const val BRIEF_DRAW_MS = 1_000
private const val BRIEF_FLIGHT_MS = 650
private const val LIFE_MS = 60_000
private const val FIND_GATE_MS = 700L
private val Glide = CubicBezierEasing(.55f, 0f, .25f, 1f)

/**
 * The way into the app: the logo draws itself, and the camera flies through its gate to a family at home with their
 * screens. A shadow comes out of one of them and darkens the room. The boy lowers his gaze, the star of Hisn covers the
 * screen, and the light returns. The camera backs away, and the windows of the fortress light up. The verse writes itself in the sky, and the camera backs out through the gate of the page behind, as the sun rises.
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
    /** How near the window of the family is. */
    val home = Animatable(1f)
    val writing = Writing()
    val verse = Animatable(1f)
    val dawn = Animatable(0f)
    /** The seconds since the beginning, for whatever moves by itself. */
    val seconds = Animatable(0f)
    private val skipped = CompletableDeferred<Unit>()

    private val shadow = Animatable(0f)
    private val gaze = Animatable(0f)
    private val covered = Animatable(0f)
    private val lit = Animatable(0f)
    val evening get() = Evening(seconds.value, shadow.value, gaze.value, covered.value, lit.value)

    /** Not before the family is to be seen. */
    fun skip() {
        if (stage == Stage.VERSE) skipped.complete(Unit)
    }

    suspend fun play(words: String) = coroutineScope {
        val life = launch { seconds.animateTo(LIFE_MS / 1000f, tween(LIFE_MS, easing = LinearEasing)) }
        val story = launch { tell(words) }
        val hurry = launch {
            skipped.await()
            story.cancel()
        }
        story.join()
        hurry.cancel()
        leave()
        life.cancel()
    }

    /** For everybody who knows the story: the logo, and through its gate straight to the page, under a sky that is light already. */
    suspend fun playBriefly() {
        home.snapTo(0f)
        for (part in listOf(gaze, covered, lit, dawn)) part.snapTo(1f)
        verse.snapTo(0f)
        drawn.animateTo(1f, tween(BRIEF_DRAW_MS, easing = LinearEasing))
        // While the logo stands still, so that making the page interrupts nothing.
        pageNeeded = true
        doorway = gates.find(FIND_GATE_MS)
        near.animateTo(1f, tween(BRIEF_FLIGHT_MS, easing = Glide))
        stage = Stage.PAGE
        near.animateTo(0f, tween(BRIEF_FLIGHT_MS, easing = Glide))
        gates.arriving = false
    }

    private suspend fun tell(words: String) {
        rest(REST_MS)
        drawn.animateTo(1f, tween(LogoTiming.DURATION_MS, easing = LinearEasing))
        rest(REST_MS)
        near.animateTo(1f, tween(FLY_IN_MS, easing = Glide))
        stage = Stage.VERSE
        rest(CALM_MS)
        shadow.animateTo(1f, tween(SHADOW_MS))
        gaze.animateTo(1f, tween(GAZE_MS))
        covered.animateTo(1f, tween(COVER_MS))
        rest(HOME_MS)
        coroutineScope {
            launch { home.animateTo(0f, tween(RETREAT_MS, easing = Glide)) }
            launch { lit.animateTo(1f, tween(RETREAT_MS, easing = LinearEasing)) }
        }
        pageNeeded = true
        writing.write(words)
    }

    /** Counts only while the app is on the screen, unlike a delay, which would pass the family by unseen. */
    private suspend fun rest(ms: Int) {
        Animatable(0f).animateTo(1f, tween(ms, easing = LinearEasing))
    }

    private suspend fun leave() = coroutineScope {
        // Whoever tapped early is still at the window. The way back starts before the page is made, which takes a moment.
        launch { home.animateTo(0f, tween(HURRY_MS * 2, easing = Glide)) }
        // Even then, it ends well.
        for (part in listOf(gaze, covered, lit)) launch { part.animateTo(1f, tween(HURRY_MS)) }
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
