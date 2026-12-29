package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.LiteRtException
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.ScanResult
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
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executors

/** Owns the models. Frames are only read in memory; nothing is stored or sent anywhere. */
object ScanEngine {
    private const val TAG = "HisnEngine"

    /** Play services may have to download the runtime first, or may never answer when offline. */
    private const val MAX_WAIT_MS = 60_000L

    /** Each takes a while on the CPU. Asking about more areas hardly finds more. */
    private const val MAX_OPINIONS = 4

    private val dispatcher = Executors.newSingleThreadExecutor { Thread(it, "hisn-model") }
        .asCoroutineDispatcher()
    private val loading = Mutex()
    private var classifier: NsfwClassifier? = null
    private var secondOpinion: SecondOpinion? = null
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
                val environment = withTimeoutOrNull(MAX_WAIT_MS) {
                    PlayServicesEnvironment.get(app)
                } ?: error("Google Play services did not answer")
                peopleFinder = PeopleFinder(app, environment)
                secondOpinion = secondOpinion ?: SecondOpinion(app, environment)
                val used = try {
                    classifier = NsfwClassifier(app, Accelerator.GPU, environment)
                    Accelerator.GPU
                } catch (e: LiteRtException) {
                    Log.i(TAG, "GPU unavailable, using CPU", e)
                    classifier = NsfwClassifier(app, Accelerator.CPU, environment)
                    Accelerator.CPU
                }
                _state.value = EngineState.Ready(used.name)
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

    /** Areas showing people that [target] includes, or null if a model can't run. */
    suspend fun findPeople(bitmap: Bitmap, target: BlurTarget): List<Region>? = withContext(dispatcher) {
        try {
            peopleFinder?.find(bitmap, target)
        } catch (e: LiteRtException) {
            Log.e(TAG, "Finding people failed", e)
            null
        }
    }

    /**
     * The quick model looks everywhere, and the second one judges what looks most suspicious.
     * Returns null if the models aren't loaded. Regions outside [changed] are skipped, so they must
     * have been allowed before.
     */
    suspend fun scan(
        bitmap: Bitmap,
        strictness: Strictness,
        thorough: Boolean,
        changed: Region = Region(0, 0, bitmap.width, bitmap.height),
    ): ScanResult? = withContext(dispatcher) {
        val quick = classifier ?: return@withContext null
        val second = secondOpinion ?: return@withContext null
        val start = SystemClock.elapsedRealtime()
        val areas = scanRegions(bitmap.width, bitmap.height, thorough).filter { it.overlaps(changed) } +
            listOfNotNull(movingPicture(changed, bitmap.width, bitmap.height))
        val scores = areas
            .map { it to quick.classify(bitmap, it) }
            .sortedByDescending { (_, scores) -> scores.suspicion }
        var opinion = 0f
        for ((region, _) in scores.filter { it.second.isSuspicious }.take(MAX_OPINIONS)) {
            opinion = maxOf(opinion, second.on(bitmap, region))
            if (strictness.blocks(opinion)) break
        }
        ScanResult(
            strictness.blocks(opinion), scores.first().second, opinion, scores.size,
            SystemClock.elapsedRealtime() - start
        )
    }
}
