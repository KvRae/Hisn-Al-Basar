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
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val REST_MS = 200
private const val FLY_IN_MS = 1_500
private const val FLY_OUT_MS = 1_700
private const val HURRY_MS = 600
private const val HOME_MS = 1_900
private const val RETREAT_MS = 2_600
private const val LIFE_MS = 60_000
private const val FIND_GATE_MS = 700L
private val Glide = CubicBezierEasing(.55f, 0f, .25f, 1f)

/**
 * The way into the app: the logo draws itself, and the camera flies through its gate to a family at home with their
 * screens. It backs away from their window until the whole fortress around them is to be seen. The verse writes itself in the sky, and the camera backs out through the gate of the page behind, as the sun rises.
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
    private val hurried = CompletableDeferred<Unit>()
    private val skipped = CompletableDeferred<Unit>()

    /** At the logo, a tap only leads to the family sooner, since many tap while an app starts. After that, it ends the story. */
    fun skip() {
        (if (stage == Stage.LOGO) hurried else skipped).complete(Unit)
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

    private suspend fun tell(words: String) {
        logo()
        stage = Stage.VERSE
        rest(HOME_MS)
        home.animateTo(0f, tween(RETREAT_MS, easing = Glide))
        pageNeeded = true
        writing.write(words)
    }

    private suspend fun logo() = coroutineScope {
        val calm = launch {
            rest(REST_MS)
            drawn.animateTo(1f, tween(LogoTiming.DURATION_MS, easing = LinearEasing))
            rest(REST_MS)
            near.animateTo(1f, tween(FLY_IN_MS, easing = Glide))
        }
        val hurry = launch {
            hurried.await()
            calm.cancelAndJoin()
            near.animateTo(1f, tween(HURRY_MS, easing = Glide))
        }
        calm.join()
        if (hurried.isCompleted) hurry.join() else hurry.cancel()
    }

    /** Counts only while the app is on the screen, unlike a delay, which would pass the family by unseen. */
    private suspend fun rest(ms: Int) {
        Animatable(0f).animateTo(1f, tween(ms, easing = LinearEasing))
    }

    private suspend fun leave() = coroutineScope {
        // Whoever tapped early is still at the window. The way back starts before the page is made, which takes a moment.
        launch { home.animateTo(0f, tween(HURRY_MS * 2, easing = Glide)) }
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
