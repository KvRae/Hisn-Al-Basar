package com.kvrae.hisn.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.PageMotion
import com.kvrae.hisn.domain.protection.Row
import com.kvrae.hisn.domain.protection.Shift
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

/** A strip has scrolled sideways [by] so many pixels. [source] tells which, but the app has to answer. */
class StripScroll(val by: Int, val source: () -> AccessibilityNodeInfo?)

/**
 * Follows a strip that scrolls sideways, such as stories, by asking where one of its cards is. The rest of the
 * page stands still meanwhile. Some apps draw their cards without telling where they are; then we go by how far the
 * strip says it has scrolled. [onMoved] and [onUnknown] are called on the main thread; use this there too.
 */
class RowFollower(
    service: AccessibilityService, private val onMoved: () -> Unit, private val onUnknown: () -> Unit
) {
    /** [along] is how far the row had gone when [node] was at [place]. */
    private class Card(val node: AccessibilityNodeInfo, val place: Region, val along: Shift)

    /** What is known about one strip. */
    private class Strip(val row: Row, val node: AccessibilityNodeInfo) {
        val motion = PageMotion()

        /** There is no card to ask about. */
        @Volatile var isGuessed = false
        var card: Card? = null
        var chosenAt = 0L
        var lastMove = 0L
    }

    private val main = Handler(Looper.getMainLooper())
    private val screenWidth = service.resources.displayMetrics.widthPixels
    @Volatile private var strip: Strip? = null
    @Volatile private var isFollowing = false
    @Volatile private var lastScroll = 0L

    /** How far strips have scrolled that nobody has followed yet. */
    private val unread = AtomicInteger()

    /** Counts up when everything found so far is out of date. */
    @Volatile private var round = 0

    /** The strip that moved last. */
    val row get() = strip?.row

    /** Whether [along] is only as good as what the app says about its scrolling, which comes late. */
    val isGuessed get() = strip?.isGuessed == true

    fun along(): Shift = strip?.motion?.now ?: Shift.NONE
    fun alongAt(time: Long): Shift = strip?.motion?.at(time) ?: Shift.NONE
    fun ahead(ms: Long): Shift = strip?.motion?.ahead(ms) ?: Shift.NONE

    /** Call for every [scroll]. The page is at [page]. */
    fun follow(page: Shift, scroll: StripScroll) {
        lastScroll = SystemClock.elapsedRealtime()
        if (!isFollowing || isGuessed) unread.addAndGet(scroll.by)
        if (isFollowing) return
        isFollowing = true
        val started = round
        worker.post { start(page, scroll, started) }
    }

    fun stop() {
        round++
        isFollowing = false
        strip = null
        unread.set(0)
    }

    private fun start(page: Shift, scroll: StripScroll, started: Int) {
        val node = scroll.source()
        val area = node?.bounds()
        if (started != round) return
        if (node == null || area == null || area.right <= area.left) {
            isFollowing = false
            main.post { if (started == round) onUnknown() }
            return
        }
        val known = strip?.takeIf { it.node == node }
        val used = known ?: Strip(Row(area, page), node)
        used.lastMove = SystemClock.elapsedRealtime()
        // We only hear of it once the strip has gone some way.
        val expected = used.motion.now + Shift(-unread.getAndSet(0), 0)
        // The app may have used the card for something else while the strip rested.
        used.card = used.card?.let { look(used, it) }?.takeIf { abs(it.along.x - expected.x) < screenWidth / 4 }
        used.motion.record(used.lastMove, used.card?.along ?: expected)
        strip = used
        step(used, started)
    }

    private fun step(strip: Strip, started: Int) {
        if (started != round) return
        val before = strip.card?.let { look(strip, it) }
        val now = SystemClock.elapsedRealtime()
        strip.card = if (before == null || now - strip.chosenAt > CHOOSE_MS) choose(strip, before) ?: before else before
        if (started != round) return
        val card = strip.card
        if (card == null) {
            if (!strip.isGuessed) Log.d(TAG, "No card to follow")
            strip.isGuessed = true
            isFollowing = false
            main.post(onMoved)
            return
        }
        strip.isGuessed = false
        val time = SystemClock.elapsedRealtime()
        if (card.along != strip.motion.now) strip.lastMove = time
        strip.motion.record(time, card.along)
        main.post(onMoved)
        if (time - maxOf(strip.lastMove, lastScroll) > REST_MS) isFollowing = false
        else worker.postDelayed({ step(strip, started) }, FRAME_MS)
    }

    /** The [card] as it is now, or null if it is gone or shows something else. */
    private fun look(strip: Strip, card: Card): Card? {
        val now = card.node.takeIf { it.refresh() }?.bounds()?.takeIf { it.right > it.left } ?: return null
        val along = card.along + Shift(Shift.between(card.place, now).x, 0)
        return Card(card.node, now, along).takeUnless { strip.motion.isLeapBack(along, screenWidth / 4) }
    }

    /** The card that shows most of itself, so that it stays for long. [known] tells how far the strip is. */
    private fun choose(strip: Strip, known: Card?): Card? {
        strip.chosenAt = SystemClock.elapsedRealtime()
        val row = strip.row.area
        var frame = strip.node
        while (frame.childCount == 1) frame = frame.getChild(0) ?: break
        val node = (0 until minOf(frame.childCount, MOST_CARDS))
            .mapNotNull { frame.getChild(it) }
            .map { it to it.bounds() }
            // Something as wide as the strip may be a frame around the part that moves.
            .filter { (_, place) -> place.right - place.left in 1 until row.right - row.left }
            .maxByOrNull { (_, place) -> minOf(place.right, row.right) - maxOf(place.left, row.left) }
            ?.first ?: return null
        val before = known?.let { look(strip, it) }
        val start = SystemClock.elapsedRealtime()
        if (!node.refresh()) return null
        val place = node.bounds()
        val middle = (start + SystemClock.elapsedRealtime()) / 2
        val after = before?.let { look(strip, it) }
        val along = if (before != null && after != null) before.along.halfwayTo(after.along) else strip.motion.expectedAt(middle)
        return Card(node, place, along)
    }

    private fun AccessibilityNodeInfo.bounds() =
        Rect().also(::getBoundsInScreen).let { Region(it.left, it.top, it.right, it.bottom) }

    private companion object {
        const val TAG = "HisnRow"
        const val FRAME_MS = 12L
        const val REST_MS = 400L

        /** How often to look for a card that stays longer. */
        const val CHOOSE_MS = 250L
        const val MOST_CARDS = 12

        // Asking waits for the other app, which must not hold up our own pages.
        val worker by lazy { Handler(HandlerThread("hisn-row").apply { start() }.looper) }
    }
}
