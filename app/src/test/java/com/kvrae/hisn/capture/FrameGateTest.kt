package com.kvrae.hisn.capture

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread

/** Nothing of an app that isn't checked may come in or stay. */
class FrameGateTest {
    private class Frame(val name: String) : AutoCloseable {
        @Volatile var isDropped = false
        override fun close() { isDropped = true }
    }

    private val calls = mutableListOf<String>()
    private val gate = FrameGate<Frame>({ calls += "connect" }, { calls += "disconnect" })

    private fun take(longestMs: Long = 0) = runBlocking { gate.take(longestMs) { it.name } }

    @Test fun startsClosed() {
        var asked = false
        gate.offer { asked = true; Frame("private") }
        assertFalse(asked)
        assertNull(take(LONG))
        assertEquals(emptyList<String>(), calls)
    }

    @Test fun keepsOnlyTheNewestUntilItIsTaken() {
        val (old, new) = Frame("old") to Frame("new")
        gate.open()
        gate.offer { old }
        gate.offer { new }
        assertTrue(old.isDropped)
        assertFalse(new.isDropped)
        assertEquals("new", take())
        assertTrue(new.isDropped)
        assertNull("the screen hasn't changed since", take())
    }

    @Test fun closingDropsWhatItHolds() {
        val held = Frame("held")
        gate.open()
        gate.offer { held }
        gate.close()
        assertTrue(held.isDropped)
        assertEquals(listOf("connect", "disconnect"), calls)
        gate.open()
        assertNull("nothing old comes back", take())
    }

    @Test fun repeatedCallsChangeNothing() {
        repeat(3) { gate.open() }
        repeat(3) { gate.close() }
        assertEquals(listOf("connect", "disconnect"), calls)
    }

    @Test fun waitsForTheFirstPictureAfterOpeningAgain() = runBlocking {
        gate.open()
        gate.offer { Frame("before") }
        gate.close()
        gate.open()
        val taken = async(start = CoroutineStart.UNDISPATCHED) { gate.take(LONG) { it.name } }
        assertFalse(taken.isCompleted)
        gate.offer { Frame("the still screen") }
        assertEquals("the still screen", taken.await())
    }

    @Test fun closingEndsTheWait() = runBlocking {
        gate.open()
        val taken = async(start = CoroutineStart.UNDISPATCHED) { gate.take(LONG) { it.name } }
        gate.close()
        assertNull(taken.await())
    }

    @Test fun givesUpIfNoPictureComes() {
        gate.open()
        assertNull(take(longestMs = 10))
    }

    @Test fun staysClosedAfterTheEnd() {
        gate.open()
        gate.end()
        gate.open()
        gate.offer { Frame("late") }
        assertNull(take())
        assertEquals(listOf("connect", "disconnect"), calls)
    }

    @Test fun holdsNothingAfterClosingWhilePicturesPourIn() {
        val made = java.util.Collections.synchronizedList(mutableListOf<Frame>())
        val started = CountDownLatch(1)
        val source = thread {
            repeat(20_000) {
                gate.offer { Frame("$it").also(made::add) }
                started.countDown()
            }
        }
        started.await()
        repeat(500) { gate.open(); gate.close() }
        source.join()
        assertTrue(made.all { it.isDropped })
    }

    private companion object {
        const val LONG = 60_000L
    }
}
