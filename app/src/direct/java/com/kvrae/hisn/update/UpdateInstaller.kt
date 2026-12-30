package com.kvrae.hisn.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.IntentCompat
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hands a new version to Android, which asks the user. Android refuses it if it isn't Hisn, is older, or wasn't signed
 * with the same key as this one.
 */
object UpdateInstaller {
    suspend fun install(context: Context, file: File) = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        // Left over from a question that was never answered.
        for (old in installer.mySessions) runCatching { installer.abandonSession(old.sessionId) }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        params.setSize(file.length())
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("hisn", 0, file.length()).use { to ->
                file.inputStream().use { it.copyTo(to) }
                session.fsync(to)
            }
            session.commit(answerTo(context, id).intentSender)
        }
    }

    /** Android adds its answer to this, so it has to be changeable. It names our own receiver, so it goes nowhere else. */
    private fun answerTo(context: Context, id: Int) = PendingIntent.getBroadcast(
        context, id, Intent(context, UpdateReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
    )
}

/** What Android says about the installation. After a success, the new version runs and nobody is left to hear it. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val question = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                if (question != null) GithubUpdate.onQuestion(context, question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            // The user said no.
            PackageInstaller.STATUS_FAILURE_ABORTED -> GithubUpdate.onAnswer(context, null)
            PackageInstaller.STATUS_FAILURE_CONFLICT -> GithubUpdate.onAnswer(context, Problem.OTHER_KEY)
            PackageInstaller.STATUS_FAILURE_STORAGE -> GithubUpdate.onAnswer(context, Problem.NO_SPACE)
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> GithubUpdate.onAnswer(context, Problem.OTHER_PHONE)
            else -> GithubUpdate.onAnswer(context, Problem.UNKNOWN)
        }
    }
}
