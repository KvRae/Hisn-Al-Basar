package com.kvrae.hisn.channel

import android.content.Context
import androidx.compose.runtime.Composable

/**
 * Switching screen checking back on without the user, after a banking break. Android only lets an app do that with a
 * permission given from a computer, so only the build for GitHub offers it, in src/direct.
 */
interface SelfRestart {
    /** Whether the user gave the permission. It can be taken back at any time. */
    fun isAllowed(context: Context): Boolean

    /** Returns false if Android refused. Whether the service then starts is another matter. */
    fun switchOn(context: Context): Boolean

    /** Takes back a [switchOn] that didn't start the service, so that the next one is a change again. */
    fun switchOff(context: Context)

    /** Whether Hisn comes back by itself, and how to allow it. */
    @Composable fun Explanation()
}
