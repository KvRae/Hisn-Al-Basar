package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.os.Process
import android.os.SystemClock
import android.util.Log
import com.google.ai.edge.litert.LiteRtException
import com.kvrae.hisn.domain.detection.BlurRule
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.ScanResult
import com.kvrae.hisn.domain.detection.Scores
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.detection.lookAreas
import com.kvrae.hisn.domain.detection.matches
import com.kvrae.hisn.domain.detection.movingPicture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/** Owns the models. Frames are only read in memory; nothing is stored or sent anywhere. */
object ScanEngine {
    private const val TAG = "HisnEngine"

    /** Each takes a while on the CPU. Asking about more areas hardly finds more. */
    private const val MAX_OPINIONS = 6

    /** So many areas are looked at before the most suspicious of them are judged. */
    private const val GROUP = 4

    /**
     * The open app goes first when both need the same core. The models' own threads take this over. From 10 on,
     * Android would leave us only the slowest cores.
     */
    private const val BEHIND_THE_APP = 5

    private val dispatcher = Executors.newSingleThreadExecutor { work ->
        Thread({ Process.setThreadPriority(BEHIND_THE_APP); work.run() }, "hisn-model")
    }.asCoroutineDispatcher()
    private val loading = Mutex()
    private var classifier: NsfwClassifier? = null
    @Volatile private var secondOpinion: SecondOpinion? = null
    private var peopleFinder: PeopleFinder? = null

    private val _state = MutableStateFlow<EngineState>(EngineState.Idle)
    val state: StateFlow<EngineState> = _state.asStateFlow()

    /** Returns true once the model is usable. Safe to call repeatedly. */
    suspend fun load(context: Context): Boolean = loading.withLock {
        withContext(dispatcher) {
            if (classifier != null) return@withContext true
            // While retrying, keep showing what went wrong.
            if (_state.value !is EngineState.Failed) _state.value = EngineState.Loading
            try {
                val app = context.applicationContext
                val environment = ModelRuntime.environment
                peopleFinder = PeopleFinder(app, environment)
                secondOpinion = secondOpinion ?: SecondOpinion(app, environment)
                classifier = NsfwClassifier(app, environment)
                _state.value = EngineState.Ready
                true
            } catch (e: CancellationException) {
                _state.value = EngineState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Model failed to load", e)
                _state.value = EngineState.Failed(e.message ?: e.javaClass.simpleName)
                false
            }
        }
    }

    /** Areas showing people that [rule] includes, or null if a model can't run. */
    suspend fun findPeople(bitmap: Bitmap, rule: BlurRule): List<Region>? = withContext(dispatcher) {
        try {
            peopleFinder?.find(bitmap, rule)
        } catch (e: LiteRtException) {
            Log.e(TAG, "Finding people failed", e)
            null
        }
    }

    /**
     * The quick model looks at every picture, and the second one judges what looks most suspicious. What has just
     * changed comes first, then a few pictures at a time, so that the rest of the page can't hold up a clear case.
     * Returns null if the models aren't loaded. Regions outside [changed] are skipped, so they must
     * have been allowed before. The models are free for something more urgent during [pause].
     */
    suspend fun scan(
        bitmap: Bitmap,
        strictness: Strictness,
        thorough: Boolean,
        changed: Region = Region(0, 0, bitmap.width, bitmap.height),
        pause: suspend () -> Unit = {},
    ): ScanResult? {
        var took = 0L
        suspend fun <T> work(step: () -> T): T = withContext(dispatcher) {
            val start = SystemClock.elapsedRealtime()
            step().also { took += SystemClock.elapsedRealtime() - start }
        }
        val second = secondOpinion ?: return null
        val groups = work { areasToLookAt(bitmap, thorough, changed) }
        val all = mutableListOf<Pair<Region, Scores>>()
        var opinion = 0f
        var left = MAX_OPINIONS
        for ((i, areas) in groups.withIndex()) {
            if (i > 0) pause()
            val scores = work { quickLook(bitmap, areas) } ?: return null
            all += scores
            val suspicious = scores.suspicious(left)
            left -= suspicious.size
            opinion = maxOf(opinion, worstOpinion(suspicious, strictness::blocks, pause) { work { second.on(bitmap, it) } })
            if (strictness.blocks(opinion)) break
        }
        val worst = all.maxByOrNull { it.second.suspicion }?.second ?: return null
        return ScanResult(strictness.blocks(opinion), worst, opinion, all.size, took)
    }

    /** The areas in [changed], in groups that are judged one after the other. */
    private fun areasToLookAt(bitmap: Bitmap, thorough: Boolean, changed: Region): List<List<Region>> {
        val areas = lookAreas(PictureFinder(bitmap).all(), bitmap.width, bitmap.height, thorough)
            .filter { it.overlaps(changed) }
        val moving = movingPicture(changed, bitmap.width, bitmap.height)?.takeIf { new -> areas.none(new::matches) }
        return listOfNotNull(moving?.let(::listOf)) + areas.chunked(GROUP)
    }

    /** Each of the [areas] with its scores, the most suspicious first. */
    private fun quickLook(bitmap: Bitmap, areas: List<Region>): List<Pair<Region, Scores>>? {
        val quick = classifier ?: return null
        return areas.map { it to quick.classify(bitmap, it) }.sortedByDescending { (_, scores) -> scores.suspicion }
    }

    private fun List<Pair<Region, Scores>>.suspicious(most: Int) =
        filter { it.second.isSuspicious }.take(most).map { it.first }
}
