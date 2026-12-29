package com.kvrae.hisn.capture

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lets pictures of the screen in only while they are wanted, and holds no more than the newest one. Closed at
 * first, and whatever it holds is dropped when it closes. [connect] and [disconnect] start and stop the pictures.
 * Everything runs under one lock, so no picture can slip in once [close] has returned.
 */
class FrameGate<F : AutoCloseable>(private val connect: () -> Unit, private val disconnect: () -> Unit) {
    private val lock = Any()
    private var isOpen = false
    private var hasEnded = false
    private var newest: F? = null

    /** Done once a picture has come in since the gate opened. */
    private var first = CompletableDeferred<Unit>()

    fun open(): Unit = synchronized(lock) {
        if (isOpen || hasEnded) return
        isOpen = true
        first = CompletableDeferred()
        connect()
    }

    fun close(): Unit = synchronized(lock) {
        if (!isOpen) return
        isOpen = false
        newest?.close()
        newest = null
        // Whoever waits for a picture gets none.
        first.complete(Unit)
        disconnect()
    }

    /** Closes for good. */
    fun end(): Unit = synchronized(lock) {
        close()
        hasEnded = true
    }

    /** A picture may be ready. [next] fetches it, and isn't asked while the gate is closed. */
    fun offer(next: () -> F?): Unit = synchronized(lock) {
        if (!isOpen) return
        next()?.let {
            newest?.close()
            newest = it
            first.complete(Unit)
        }
    }

    /**
     * The newest picture as [read] sees it, or null if nothing has changed since the last one. Right after opening,
     * the first one is still on its way, so wait for it up to [longestMs]: on a still screen no other would come.
     */
    suspend fun <R> take(longestMs: Long, read: (F) -> R): R? {
        val coming = synchronized(lock) { first.takeIf { isOpen } } ?: return null
        withTimeoutOrNull(longestMs) { coming.await() }
        return synchronized(lock) {
            val frame = newest ?: return null
            newest = null
            frame.use(read)
        }
    }
}
