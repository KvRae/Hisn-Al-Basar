package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Strictness

enum class Verdict { ALLOW, LOOK_AGAIN, CLOSE }

/**
 * Decides from several looks at an app whether to close it. One very certain look is enough. Less
 * certain ones need a second, because half-drawn frames can look unsafe. The two don't have to
 * follow each other: in a video, the scores rise and fall from one frame to the next.
 * A doubtful picture is hidden for a moment too: drawings seldom look certain, however many looks they get.
 * A warning label on the screen hides the app until two looks were safe, and makes one hit enough.
 * Times are monotonic milliseconds.
 */
class Suspicion(private val memoryMs: Long = 10_000L) {
    private var app: String? = null
    private var lastHit: Long? = null
    private var isWorried = false

    /** When the doubtful looks in a row began. */
    private var worriedSince = 0L

    /** The app shows a warning label. */
    private var isLabelled = false
    private var labelledAt = 0L

    /** So many more looks have to be safe before an app with a new label is shown. */
    private var looksLeft = 0

    /** The next look can't wait. */
    val isUrgent get() = isWorried || looksLeft > 0

    /** [opinion] is how sure the second model is about what [app] showed at [now]. */
    fun judge(app: String, opinion: Float, strictness: Strictness, now: Long): Verdict {
        forgetUnlessFor(app)
        val oneIsEnough = isLabelled || remembersHit(now) || Strictness.isCertain(opinion)
        val isHit = strictness.blocks(opinion)
        if (isHit && oneIsEnough) {
            forgetUnlessFor(null)
            return Verdict.CLOSE
        }
        if (isHit) lastHit = now
        val worries = isHit || Strictness.isWorrying(opinion)
        if (worries && !isWorried) worriedSince = now
        isWorried = worries
        if (!isWorried) sawNothingNew()
        // A doubtful page isn't hidden for good.
        if (now - labelledAt > memoryMs) looksLeft = 0
        return if (isUrgent) Verdict.LOOK_AGAIN else Verdict.ALLOW
    }

    /** Call when [app] still looks as it did when it was allowed. */
    fun sawNothingNew() {
        if (looksLeft > 0) looksLeft--
    }

    /** Call after reading what [app] shows. Returns true if a label has just appeared. */
    fun onRead(app: String, hasLabel: Boolean, now: Long): Boolean {
        forgetUnlessFor(app)
        val isNew = hasLabel && !isLabelled
        isLabelled = hasLabel
        if (isNew) {
            labelledAt = now
            looksLeft = SAFE_LOOKS
        }
        return isNew
    }

    /** Whether the app has to stay hidden until another look: it looked unsafe, and still might be. */
    fun mustHide(now: Long) = looksLeft > 0 || isWorried && (remembersHit(now) || now - worriedSince < DOUBT_MS)

    private fun remembersHit(now: Long) = lastHit.let { it != null && now - it <= memoryMs }

    /** What one app showed says nothing about the next. */
    fun forgetUnlessFor(app: String?) {
        if (app != null && app == this.app) return
        this.app = app
        lastHit = null
        isWorried = false
        isLabelled = false
        looksLeft = 0
    }

    private companion object {
        /** Long enough for two or three more looks. After that, a doubtful page without a hit is shown again. */
        const val DOUBT_MS = 3_000L

        /** At the first one, the picture that the label is about may still be loading. */
        const val SAFE_LOOKS = 2
    }
}
