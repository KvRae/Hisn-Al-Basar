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
import com.kvrae.hisn.domain.detection.movingPicture
import com.kvrae.hisn.domain.detection.scanRegions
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
    private const val MAX_OPINIONS = 4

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
     * The quick model looks everywhere, and the second one judges what looks most suspicious. What has just
     * changed comes first, so that the rest of the page can't hold up a clear case.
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
        val new = listOfNotNull(movingPicture(changed, bitmap.width, bitmap.height))
        val newScores = work { quickLook(bitmap, new) } ?: return null
        val first = worstOpinion(newScores.suspicious(MAX_OPINIONS), strictness::blocks, pause) { work { second.on(bitmap, it) } }
        if (strictness.blocks(first)) return ScanResult(true, newScores.first().second, first, newScores.size, took)

        val around = scanRegions(bitmap.width, bitmap.height, thorough).filter { it.overlaps(changed) }
        val scores = work { quickLook(bitmap, around) } ?: return null
        val left = MAX_OPINIONS - newScores.suspicious(MAX_OPINIONS).size
        val opinion = maxOf(first, worstOpinion(scores.suspicious(left), strictness::blocks, pause) { work { second.on(bitmap, it) } })
        val all = newScores + scores
        return ScanResult(strictness.blocks(opinion), all.maxBy { it.second.suspicion }.second, opinion, all.size, took)
    }

    /** Each of the [areas] with its scores, the most suspicious first. */
    private fun quickLook(bitmap: Bitmap, areas: List<Region>): List<Pair<Region, Scores>>? {
        val quick = classifier ?: return null
        return areas.map { it to quick.classify(bitmap, it) }.sortedByDescending { (_, scores) -> scores.suspicion }
    }

    private fun List<Pair<Region, Scores>>.suspicious(most: Int) =
        filter { it.second.isSuspicious }.take(most).map { it.first }
}
