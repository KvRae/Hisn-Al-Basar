package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Looks for warning labels among the words on the screen. The words are compared and forgotten: they
 * are never kept, logged or sent. Passwords and whatever is being typed are not read at all.
 */
class ScreenReader(private val service: AccessibilityService, private val isWarning: (CharSequence) -> Boolean) {

    /** Whether [app] shows a warning label right now. */
    suspend fun findsWarning(app: String): Boolean = withContext(dispatcher) {
        val start = SystemClock.elapsedRealtime()
        val waiting = ArrayDeque<AccessibilityNodeInfo>()
        root()?.takeIf { it.packageName == app }?.let(waiting::add)
        var read = 0
        var found = false
        // Each part has to be asked for from the other app, so huge pages are only read in part.
        while (!found && waiting.isNotEmpty() && read < MOST_PARTS && SystemClock.elapsedRealtime() - start < LONGEST_MS) {
            val part = waiting.removeFirst()
            read++
            if (!part.isVisibleToUser || part.isPrivate) continue
            found = part.text?.let(isWarning) == true || part.contentDescription?.let(isWarning) == true
            waiting += childrenOnScreen(part)
        }
        Log.d("HisnReader", "Read $read parts in ${SystemClock.elapsedRealtime() - start} ms, warning: $found")
        found
    }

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

        // Asking waits for the other app, which must not hold up our own pages.
        val dispatcher by lazy {
            Executors.newSingleThreadExecutor { Thread(it, "hisn-read") }.asCoroutineDispatcher()
        }
    }
}
