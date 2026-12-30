package com.kvrae.hisn.update

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.core.content.edit
import com.kvrae.hisn.BuildConfig
import com.kvrae.hisn.channel.SelfUpdate
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONException

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Looking : UpdateState

    /** Only told to somebody who asked. */
    data object UpToDate : UpdateState
    data object Unreachable : UpdateState

    data class Offered(val release: Release) : UpdateState
    data class Downloading(val release: Release, val part: Float) : UpdateState

    /** Android has the file, and asks the user. */
    data class Installing(val release: Release) : UpdateState
    data class Failed(val problem: Problem) : UpdateState
}

/** [OTHER_KEY]: this Hisn was signed with another key, so Android never replaces it. */
enum class Problem { UNKNOWN, NO_SPACE, OTHER_KEY, OTHER_PHONE }

/** Gets new versions from GitHub. The work goes on while the user is on another page. Use it on the main thread. */
object GithubUpdate : SelfUpdate {
    private const val TAG = "HisnUpdate"
    private const val AUTOMATIC = "automatic"
    private const val LAST_LOOK = "lastLook"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var work: Job? = null
    /** Whether the user would see a question now. Android ignores those that apps ask in the background. */
    private var isVisible = false
    private var question: Intent? = null

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    @Composable override fun Offer() = UpdateOffer(this)
    @Composable override fun Choice(locked: Boolean) = UpdateChoice(this, locked)

    fun isAutomatic(context: Context) = prefs(context).getBoolean(AUTOMATIC, true)
    fun setAutomatic(context: Context, on: Boolean) = prefs(context).edit { putBoolean(AUTOMATIC, on) }

    fun onVisible(context: Context) {
        isVisible = true
        val waiting = question
        question = null
        when {
            waiting != null -> context.startActivity(waiting)
            // Back from Android's question. If the answer was yes, the new version is about to start.
            _state.value is UpdateState.Installing -> close(context)
            else -> lookNowAndThen(context)
        }
    }

    fun onHidden() {
        isVisible = false
    }

    fun onQuestion(context: Context, asked: Intent) {
        if (isVisible) context.startActivity(asked) else question = asked
    }

    /** Looks once a day, if the user hasn't switched that off. Stays silent unless there is something new. */
    private fun lookNowAndThen(context: Context) {
        if (!isAutomatic(context) || !isTimeToLook(prefs(context).getLong(LAST_LOOK, 0), System.currentTimeMillis())) return
        look(context, asked = false)
    }

    fun look(context: Context, asked: Boolean = true) {
        if (work?.isActive == true || _state.value is UpdateState.Installing) return
        val app = context.applicationContext
        if (asked) _state.value = UpdateState.Looking
        work = scope.launch {
            val result = try {
                val newest = GithubReleases.latest()?.takeIf { it.isNewerThan(BuildConfig.VERSION_NAME) }
                if (newest == null) {
                    remember(app)
                    file(app).delete()
                }
                newest?.let(UpdateState::Offered) ?: if (asked) UpdateState.UpToDate else UpdateState.Idle
            } catch (e: IOException) {
                unreachable(e, asked)
            } catch (e: JSONException) {
                unreachable(e, asked)
            }
            finish(result)
        }
    }

    /** Not before the user has decided: allowing an app to install others can end it, and then the question has to come back. */
    private fun remember(context: Context) = prefs(context).edit { putLong(LAST_LOOK, System.currentTimeMillis()) }

    private fun unreachable(e: Exception, asked: Boolean): UpdateState {
        Log.w(TAG, "Couldn't look for a new version", e)
        return if (asked) UpdateState.Unreachable else UpdateState.Idle
    }

    fun update(context: Context, release: Release) {
        val before = work
        if (before?.isActive == true) return
        val app = context.applicationContext
        _state.value = UpdateState.Downloading(release, 0f)
        work = scope.launch {
            // A stopped download may still be writing into the same file.
            before?.join()
            val result = try {
                GithubReleases.download(release, file(app)) { part ->
                    _state.update { if (it is UpdateState.Downloading) it.copy(part = part) else it }
                }
                _state.value = UpdateState.Installing(release)
                UpdateInstaller.install(app, file(app))
                return@launch
            } catch (e: IOException) {
                Log.w(TAG, "Couldn't get the new version", e)
                UpdateState.Failed(if (app.cacheDir.usableSpace < release.size) Problem.NO_SPACE else Problem.UNKNOWN)
            } catch (e: SecurityException) {
                Log.w(TAG, "Android doesn't let us install", e)
                UpdateState.Failed(Problem.UNKNOWN)
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Android gave up the installation", e)
                UpdateState.Failed(Problem.UNKNOWN)
            }
            finish(result)
        }
    }

    /** Whoever stopped the work doesn't want to hear how it ended. A stopped download also ends with an error. */
    private fun CoroutineScope.finish(result: UpdateState) {
        ensureActive()
        _state.value = result
    }

    /** Not now. Also stops a download, which then starts from the beginning the next time. */
    fun close(context: Context) {
        remember(context)
        work?.cancel()
        _state.value = UpdateState.Idle
    }

    /** What came of the installation. Without a [problem], the user said no. */
    fun onAnswer(context: Context, problem: Problem?) {
        remember(context)
        _state.value = if (problem != null) UpdateState.Failed(problem) else UpdateState.Idle
    }

    private fun file(context: Context) = File(context.cacheDir, "hisn-update.apk")
    private fun prefs(context: Context) = context.getSharedPreferences("update", Context.MODE_PRIVATE)
}
