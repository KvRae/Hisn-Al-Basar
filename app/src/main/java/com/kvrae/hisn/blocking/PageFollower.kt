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
import com.kvrae.hisn.domain.protection.Shift
import java.util.concurrent.Executors

/**
 * Follows a page while it scrolls. Android tells nobody how far another app has scrolled at each
 * moment, but it does say where a thing on the page is, so we keep asking about one of them.
 * [onMoved] is called on the main thread. Use the rest on the main thread too.
 */
class PageFollower(private val service: AccessibilityService, private val onMoved: () -> Unit) {
    /** [page] is where the page was when [node] was at [place]. */
    private class Anchor(val node: AccessibilityNodeInfo, val place: Region, val page: Shift)

    private val main = Handler(Looper.getMainLooper())
    private val screenHeight = service.resources.displayMetrics.heightPixels
    val motion = PageMotion()

    @Volatile private var anchor: Anchor? = null
    /** Takes over at once when the app reuses the anchor for something else. */
    @Volatile private var spare: Anchor? = null
    @Volatile private var searching = false

    /** Since when [motion] is right without a gap. */
    @Volatile private var knownSince = 0L
    @Volatile private var hasGap = false

    /** Since when we look for another anchor, because the app reused the last one for something else. */
    @Volatile private var lostAt: Long? = null
    @Volatile private var lastMove = 0L
    @Volatile private var lastScroll = 0L
    /** The part of the page that scrolls. */
    @Volatile private var list: AccessibilityNodeInfo? = null
    @Volatile private var lastSearch = 0L
    private var unexplained: Long? = null

    /** Counts up when everything found so far is out of date. */
    @Volatile private var round = 0

    @Volatile private var isFollowing = false

    /** Whether [motion] is right, also once the page rests again. */
    val knowsTheWay get() = anchor != null || isFindingAnother(SystemClock.elapsedRealtime())

    /** Whether something seen at [time] can still be found now. */
    fun knowsTheWaySince(time: Long) = knowsTheWay && time >= knownSince

    private fun isFindingAnother(now: Long) = lostAt.let { it != null && now - it < SEARCH_MS }

    /** Chooses something at [y] on the still page of [app], ready for when it moves. */
    fun prepare(app: String, x: Int, y: Int) = search(app, x, y)

    /** Starts to follow. Returns false if that is impossible or the page moves without our anchor. */
    fun follow(app: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        lastScroll = now
        // The app says that it scrolls, but our anchor stands still: it isn't on the part that moves.
        if (!isFollowing || now - lastMove < STUCK_MS) unexplained = null
        else if (unexplained == null) unexplained = now
        if (isFollowing) return (now - (unexplained ?: now) < STUCK_MS)
            .also { if (!it) Log.d(TAG, "The page moves without our anchor") }
        if (anchor == null && isFindingAnother(now)) return true
        if (anchor == null) {
            Log.d(TAG, "Nothing to follow")
            hasGap = true
            search(app)
            return false
        }
        isFollowing = true
        lastMove = now
        val started = round
        follower.post { step(app, started) }
        return true
    }

    fun stop() {
        round++
        isFollowing = false
        anchor = null
        spare = null
        list = null
        lostAt = null
    }

    /** The anchor as it is now, or else the spare one. */
    private fun look(): Anchor? {
        while (true) {
            val used = anchor ?: return null
            val seen = used.look()
            // Someone may have found a better one meanwhile.
            if (anchor !== used) continue
            // Going on from here each time, because apps report only the part of a thing that is visible.
            if (seen != null) return seen.also { anchor = it }
            anchor = spare
            spare = null
            Log.d(TAG, if (anchor != null) "Took the spare anchor" else "The anchor is gone")
        }
    }

    /** This as it is now, or null if it is gone or has become something else. */
    private fun Anchor.look(): Anchor? {
        val now = node.takeIf { it.refresh() }?.bounds()?.takeIf { it.height > 0 }
            ?: return null
        val pageNow = page + Shift.between(place, now)
        return Anchor(node, now, pageNow).takeUnless { motion.isLeapBack(pageNow, (screenHeight * LEAP).toInt()) }
    }

    /** Makes an anchor of [node]. The page may move while we ask, so [known] is asked before and after. */
    private fun anchorAt(node: AccessibilityNodeInfo, known: Anchor?): Anchor? {
        val before = known?.look()
        val start = SystemClock.elapsedRealtime()
        if (!node.refresh()) return null
        val place = node.bounds()
        val middle = (start + SystemClock.elapsedRealtime()) / 2
        val after = before?.look()
        val page = if (before != null && after != null) before.page.halfwayTo(after.page) else motion.expectedAt(middle)
        return Anchor(node, place, page)
    }

    private fun step(app: String, started: Int) {
        if (started != round) return
        val seen = look()
        val now = SystemClock.elapsedRealtime()
        if (started != round) return
        if (seen == null) {
            // Patches go on at the present speed meanwhile.
            val since = lostAt ?: now.also { lostAt = it }
            if (now - since >= SEARCH_MS) {
                Log.d(TAG, "Lost the anchor")
                hasGap = true
            } else {
                motion.record(now, motion.expectedAt(now))
                main.post(onMoved)
                search(app)
            }
        } else {
            lostAt = null
            val bounds = seen.place
            val page = seen.page
            if (page != motion.now) lastMove = now
            motion.record(now, page)
            main.post(onMoved)
            // The next one has to be found before this one leaves the screen.
            val way = motion.ahead(LOOK_AHEAD_MS).y
            val isLeaving = way < 0 && bounds.bottom + way < 0 || way > 0 && bounds.top + way > screenHeight
            if (isLeaving || way != 0 && spare == null) search(app)
        }
        val isLost = anchor == null && !isFindingAnother(now)
        if (isLost || now - maxOf(lastMove, lastScroll) > REST_MS) isFollowing = false
        else follower.postDelayed({ step(app, started) }, FRAME_MS)
    }

    /** Looks for an anchor at [x] and [y], or else where it stays on the screen for longest. */
    private fun search(app: String, x: Int? = null, y: Int? = null) {
        val now = SystemClock.elapsedRealtime()
        if (searching || y == null && anchor != null && now - lastSearch < SEARCH_PAUSE_MS) return
        searching = true
        lastSearch = now
        val started = round
        finder.execute {
            try {
                // Each question waits for the app, so ask only about the part that moves once we know it.
                val root = list?.takeIf { anchor != null && it.refresh() }
                    ?: service.rootInActiveWindow?.takeIf { it.packageName == app } ?: return@execute
                val middle = service.resources.displayMetrics.widthPixels / 2
                val node = y?.let { thingAt(root, x ?: middle, it) }
                    ?: bestHeights().firstNotNullOfOrNull { thingAt(root, middle, it) }
                    ?: return@execute
                val found = anchorAt(node, anchor) ?: return@execute
                if (started != round) return@execute
                if (hasGap) {
                    knownSince = SystemClock.elapsedRealtime()
                    hasGap = false
                    lostAt = null
                }
                anchor = found
                Log.d(TAG, "Following ${node.className} at ${node.bounds()}")
                spare = findSpare(root, middle, found).takeIf { started == round }
            } finally {
                searching = false
            }
        }
    }

    /** Where to look for an anchor. What has just come onto the screen stays there for longest. */
    private fun bestHeights(): List<Int> {
        val way = motion.ahead(LOOK_AHEAD_MS).y
        val best = when {
            way < 0 -> HEIGHTS.sortedDescending()
            way > 0 -> HEIGHTS.sorted()
            else -> HEIGHTS
        }
        return best.map { (screenHeight * it).toInt() }
    }

    /** Something else, well above or below [used]. */
    private fun findSpare(root: AccessibilityNodeInfo, x: Int, used: Anchor): Anchor? {
        val far = screenHeight * FAR
        val node = bestHeights()
            .filter { it < used.place.top - far || it > used.place.bottom + far }
            .firstNotNullOfOrNull { y -> thingAt(root, x, y)?.takeIf { it != used.node } } ?: return null
        return anchorAt(node, used)
    }

    /** The smallest thing there. Containers as large as the page don't move with it. */
    private fun thingAt(root: AccessibilityNodeInfo, x: Int, y: Int): AccessibilityNodeInfo? {
        var node = root
        val area = Rect()
        repeat(DEEPEST) {
            // A strip of stories scrolls too, but leaves with the page.
            if (node.isScrollable && node.bounds().height > screenHeight / 2) list = node
            // The last child is drawn on top.
            node = (node.childCount - 1 downTo 0).firstNotNullOfOrNull { i ->
                node.getChild(i)?.takeIf { it.getBoundsInScreen(area); area.contains(x, y) }
            } ?: return node.takeIf { it.bounds().height < screenHeight * TOO_LARGE }
        }
        return null
    }

    private fun AccessibilityNodeInfo.bounds() =
        Rect().also(::getBoundsInScreen).let { Region(it.left, it.top, it.right, it.bottom) }

    private val Region.height get() = bottom - top

    private companion object {
        const val TAG = "HisnFollow"
        const val FRAME_MS = 12L
        const val REST_MS = 400L
        const val STUCK_MS = 250L
        const val SEARCH_MS = 200L

        /** Finding an anchor takes about this long in a slow app. */
        const val LOOK_AHEAD_MS = 250L
        const val SEARCH_PAUSE_MS = 150L
        const val TOO_LARGE = .8f
        const val DEEPEST = 60

        /** No page turns around and goes this far, in screens, between two looks. */
        const val LEAP = .25f

        /** How far away the spare anchor is at least, in screens. */
        const val FAR = .05f

        /** Heights to try, in screens. The edges are left out, because bars can be there. */
        val HEIGHTS = listOf(.5f, .35f, .65f, .2f, .8f)

        // Asking waits for the other app, which must not hold up our own pages.
        val follower by lazy { Handler(HandlerThread("hisn-follow").apply { start() }.looper) }
        val finder by lazy { Executors.newSingleThreadExecutor { Thread(it, "hisn-find") } }
    }
}
