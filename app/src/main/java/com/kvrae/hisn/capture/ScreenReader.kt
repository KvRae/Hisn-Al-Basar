package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.kvrae.hisn.domain.sites.PageAddress
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Looks for warning labels among the words on the screen, and for the address of an open page. The words are compared and forgotten: they
 * are never kept, logged or sent. Passwords and whatever is being typed are not read at all.
 */
class ScreenReader(
    private val service: AccessibilityService,
    private val isWarning: (CharSequence) -> Boolean,
    private val isBlocked: (host: String) -> Boolean,
) {
    /** What [app] shows right now. */
    suspend fun read(app: String): Reading = withContext(dispatcher) {
        val waiting = ArrayDeque<Part>()
        root()?.takeIf { it.packageName == app }?.let { waiting += Part(it, inPage = false) }
        // A busy app can take long to answer at all. That must not use up the time for reading.
        val start = SystemClock.elapsedRealtime()
        var read = 0
        var hasLabel = false
        val address = PageAddress(isBlocked)
        // Each part has to be asked for from the other app, so huge pages are only read in part.
        while (!address.isOfBlockedSite && waiting.isNotEmpty() && read < MOST_PARTS && SystemClock.elapsedRealtime() - start < LONGEST_MS) {
            val (part, inPage) = waiting.removeFirst()
            // One label is enough. The address may still follow.
            if (inPage && hasLabel) continue
            read++
            if (!part.isVisibleToUser) continue
            val isPage = part.className == PAGE
            if (isPage) address.sawPage()
            if (part.isPrivate) continue
            if (!inPage) part.text?.let(address::sawBesidePage)
            hasLabel = hasLabel || part.text?.let(isWarning) == true || part.contentDescription?.let(isWarning) == true
            childrenOnScreen(part).mapTo(waiting) { Part(it, inPage || isPage) }
        }
        val isBlocked = address.isOfBlockedSite && !isTypingBesidePage()
        Log.d("HisnReader", "Read $read parts in ${SystemClock.elapsedRealtime() - start} ms, warning: $hasLabel, blocked: $isBlocked")
        Reading(hasLabel, isBlocked)
    }

    /** While someone types an address, the browser suggests others, which aren't open. */
    private fun isTypingBesidePage(): Boolean {
        val field = service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable } ?: return false
        return generateSequence(field) { it.parent }.take(DEEPEST).none { it.className == PAGE }
    }

    /** A part of the screen, and whether a web page holds it. */
    private data class Part(val node: AccessibilityNodeInfo, val inPage: Boolean)

    // Android would otherwise fetch whole pages ahead, which can take half a second.
    private fun root() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) service.getRootInActiveWindow(0)
        else service.rootInActiveWindow

    private fun AccessibilityNodeInfo.child(i: Int): AccessibilityNodeInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getChild(i, 0) else getChild(i)

    /** A web page can have thousands of children, in order, of which a few are on the screen. */
    private fun childrenOnScreen(part: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val count = part.childCount
        if (count <= MANY) return (0 until count).mapNotNull { part.child(it) }
        var first = 0
        var end = count
        while (first < end) {
            val middle = (first + end) / 2
            val child = part.child(middle)
            if (child != null && !child.isVisibleToUser && child.isAboveMiddle()) first = middle + 1 else end = middle
        }
        return (first until count).asSequence().map { part.child(it) }
            .takeWhile { it == null || it.isVisibleToUser }.filterNotNull().take(MANY).toList()
    }

    private fun AccessibilityNodeInfo.isAboveMiddle(): Boolean {
        val area = Rect().also(::getBoundsInScreen)
        return area.centerY() < service.resources.displayMetrics.heightPixels / 2
    }

    private val AccessibilityNodeInfo.isPrivate get() = isPassword || isEditable && isFocused

    private companion object {
        const val MOST_PARTS = 500
        const val LONGEST_MS = 200L
        const val MANY = 40
        const val DEEPEST = 60

        /** What browsers, and apps with a browser inside, call the page. */
        const val PAGE = "android.webkit.WebView"

        // Asking waits for the other app, which must not hold up our own pages.
        val dispatcher by lazy {
            Executors.newSingleThreadExecutor { Thread(it, "hisn-read") }.asCoroutineDispatcher()
        }
    }
}
