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
    private class Anchor(val node: AccessibilityNodeInfo, val first: Region, val pageThen: Shift)

    private val main = Handler(Looper.getMainLooper())
    private val screenHeight = service.resources.displayMetrics.heightPixels
    val motion = PageMotion()

    @Volatile private var anchor: Anchor? = null
    @Volatile private var searching = false

    /** Since when we look for another anchor, because the app reused the last one for something else. */
    @Volatile private var lostAt: Long? = null
    @Volatile private var lastMove = 0L
    @Volatile private var lastScroll = 0L
    private var unexplained: Long? = null

    /** Counts up when everything found so far is out of date. */
    @Volatile private var round = 0

    @Volatile private var isFollowing = false

    /** Whether [motion] is right, also once the page rests again. */
    val knowsTheWay get() = anchor != null || isFindingAnother(SystemClock.elapsedRealtime())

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
        if (anchor == null) return false.also { Log.d(TAG, "Nothing to follow") }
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
        lostAt = null
    }

    private fun step(app: String, started: Int) {
        if (started != round) return
        val used = anchor
        val bounds = used?.node?.takeIf { it.refresh() }?.bounds()
        val now = SystemClock.elapsedRealtime()
        if (started != round) return
        if (used == null || bounds == null || bounds.height <= 0) {
            // Lists reuse what leaves the screen. Patches go on at the present speed meanwhile.
            if (anchor === used) anchor = null
            val since = lostAt ?: now.also { lostAt = it }
            if (now - since >= SEARCH_MS) Log.d(TAG, "Lost the anchor")
            else {
                motion.record(now, motion.expectedAt(now))
                main.post(onMoved)
                search(app, null, screenHeight / 2)
            }
        } else {
            lostAt = null
            val page = used.pageThen + Shift.between(used.first, bounds)
            if (page != motion.now) lastMove = now
            val up = page.y < motion.now.y
            motion.record(now, page)
            main.post(onMoved)
            // The next one has to be found before this one leaves the screen.
            val middle = (bounds.top + bounds.bottom) / 2
            if (up && middle < screenHeight * NEAR_EDGE) search(app, null, (screenHeight * .7f).toInt())
            else if (!up && middle > screenHeight * (1 - NEAR_EDGE)) search(app, null, (screenHeight * .3f).toInt())
        }
        val isLost = anchor == null && !isFindingAnother(now)
        if (isLost || now - maxOf(lastMove, lastScroll) > REST_MS) isFollowing = false
        else follower.postDelayed({ step(app, started) }, FRAME_MS)
    }

    private fun search(app: String, x: Int?, y: Int) {
        if (searching) return
        searching = true
        val started = round
        finder.execute {
            try {
                val root = service.rootInActiveWindow?.takeIf { it.packageName == app } ?: return@execute
                val middle = service.resources.displayMetrics.widthPixels / 2
                val node = thingAt(root, x ?: middle, y)
                    ?: ELSEWHERE.firstNotNullOfOrNull { thingAt(root, middle, (screenHeight * it).toInt()) }
                    ?: return@execute
                // Both are read at almost the same time, so the page seems to go on without a jump.
                val page = anchor?.let { old ->
                    if (old.node.refresh()) old.pageThen + Shift.between(old.first, old.node.bounds()) else null
                } ?: motion.expectedAt(SystemClock.elapsedRealtime())
                if (!node.refresh()) return@execute
                if (started == round) anchor = Anchor(node, node.bounds(), page)
                Log.d(TAG, "Following ${node.className} at ${node.bounds()}")
            } finally {
                searching = false
            }
        }
    }

    /** The smallest thing there. Containers as large as the page don't move with it. */
    private fun thingAt(root: AccessibilityNodeInfo, x: Int, y: Int): AccessibilityNodeInfo? {
        var node = root
        val area = Rect()
        repeat(DEEPEST) {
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
        const val NEAR_EDGE = .3f
        const val TOO_LARGE = .8f
        const val DEEPEST = 60

        /** Heights to try when there is nothing to hold on to at the best one. */
        val ELSEWHERE = listOf(.5f, .35f, .65f, .2f, .8f)

        // Asking waits for the other app, which must not hold up our own pages.
        val follower by lazy { Handler(HandlerThread("hisn-follow").apply { start() }.looper) }
        val finder by lazy { Executors.newSingleThreadExecutor { Thread(it, "hisn-find") } }
    }
}
