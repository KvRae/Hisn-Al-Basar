package com.kvrae.hisn.lock

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.content.res.Resources
import android.os.LocaleList
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Goes back from Android's pages about Hisn and explains the way out. Only looks while [isOn], and only at
 * pages of [HisnPages.APPS]. What it reads there is compared at once, and never kept or logged.
 */
class PageGuard(
    private val service: AccessibilityService, scope: CoroutineScope, private val isOn: () -> Boolean,
) {
    private val looks = Channel<Unit>(Channel.CONFLATED)
    private var words: Pair<LocaleList, Map<Sign, Set<String>>>? = null

    /** The last screen that Android named. Its window tells whether it is still the one that is open. */
    @Volatile private var screen: Screen? = null

    /** Whoever has just switched the service on is still on Hisn's page, and isn't leaving. */
    private var excused = true

    init {
        scope.launch {
            for (look in looks) {
                if (isOn()) look()
                delay(PAUSE_MS)
            }
        }
    }

    fun onEvent(event: AccessibilityEvent) {
        val from = event.packageName?.toString() ?: return
        val isNewScreen = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (from !in HisnPages.APPS) {
            if (isNewScreen) excused = false
            return
        }
        val name = event.className?.toString()
        // Dialogs and parts of a page also report themselves, with classes of Android's own.
        if (isNewScreen && name != null && FRAMEWORK.none(name::startsWith)) {
            screen = Screen(event.windowId, name)
        }
        looks.trySend(Unit)
    }

    private suspend fun look() {
        val open = withContext(Dispatchers.IO) { find() }
        if (open == null) excused = false
        if (open == null || excused) return
        // Finding out took a moment. The user may be on another page by now, also of the same app and in the same
        // window, or have turned protection off. Back may only close Hisn's page.
        val still = withContext(Dispatchers.IO) { find() }
        if (still != open) {
            looks.trySend(Unit)
            return
        }
        if (!isOn()) return
        service.performGlobalAction(GLOBAL_ACTION_BACK)
        delay(BACK_MS)
        HeldBackActivity.open(service)
    }

    /** The page about Hisn that is open. */
    private fun find(): OpenPage? {
        val root = service.rootInActiveWindow ?: return null
        val open = root.packageName?.toString()?.takeIf { it in HisnPages.APPS } ?: return null
        val activity = screen?.takeIf { it.window == root.windowId }?.activity
        val page = HisnPages.find(open, activity, root.texts().take(MOST_TEXTS), currentWords())
        return if (page == null || isNameShared(service)) null else OpenPage(open, root.windowId)
    }

    /** Kept until the phone's language changes, because fetching them takes a while. */
    private fun currentWords(): Map<Sign, Set<String>> {
        val language = Resources.getSystem().configuration.locales
        words?.let { (of, known) -> if (of == language) return known }
        return wordsOn(service).also { words = language to it }
    }

    private fun AccessibilityNodeInfo.texts(): Sequence<CharSequence> = sequence {
        val open = ArrayDeque(listOf(this@texts))
        var seen = 0
        while (open.isNotEmpty() && seen++ < MOST_NODES) {
            val node = open.removeFirst()
            // Nothing that somebody types is of any use here.
            if (!node.isEditable && !node.isPassword) node.text?.let { yield(it) }
            for (i in 0 until node.childCount) node.getChild(i)?.let(open::add)
        }
    }

    /** Not which page it is: the first look may have seen only half of its words. */
    private data class OpenPage(val app: String, val window: Int)

    private data class Screen(val window: Int, val activity: String)

    private companion object {
        const val PAUSE_MS = 200L
        const val BACK_MS = 300L
        const val MOST_NODES = 400
        const val MOST_TEXTS = 150
        val FRAMEWORK = listOf("android.", "androidx.", "miuix.", "com.google.android.material.")
    }
}
