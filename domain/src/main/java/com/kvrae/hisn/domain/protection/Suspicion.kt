package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Strictness

enum class Verdict { ALLOW, LOOK_AGAIN, CLOSE }

/**
 * Decides from several looks at an app whether to close it. One very certain look is enough. Less
 * certain ones need a second, because half-drawn frames can look unsafe. The two don't have to
 * follow each other: in a video, the scores rise and fall from one frame to the next.
 * Times are monotonic milliseconds.
 */
class Suspicion(private val memoryMs: Long = 10_000L) {
    private var app: String? = null
    private var lastHit: Long? = null

    /** The last look at [app] was worrying, so the next one can't wait. */
    var isUrgent = false
        private set

    /** [opinion] is how sure the second model is about what [app] showed at [now]. */
    fun judge(app: String, opinion: Float, strictness: Strictness, now: Long): Verdict {
        forgetUnlessFor(app)
        val hitBefore = remembersHit(now)
        val isHit = strictness.blocks(opinion)
        if (isHit && (hitBefore || Strictness.isCertain(opinion))) {
            forgetUnlessFor(null)
            return Verdict.CLOSE
        }
        if (isHit) lastHit = now
        isUrgent = isHit || Strictness.isWorrying(opinion)
        return if (isUrgent) Verdict.LOOK_AGAIN else Verdict.ALLOW
    }

    /** Whether the app has to stay hidden until another look: it looked unsafe, and still might be. */
    fun mustHide(now: Long) = isUrgent && remembersHit(now)

    private fun remembersHit(now: Long) = lastHit.let { it != null && now - it <= memoryMs }

    /** What one app showed says nothing about the next. */
    fun forgetUnlessFor(app: String?) {
        if (app != null && app == this.app) return
        this.app = app
        lastHit = null
        isUrgent = false
    }
}
