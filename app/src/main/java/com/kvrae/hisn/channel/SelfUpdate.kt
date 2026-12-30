package com.kvrae.hisn.channel

import androidx.compose.runtime.Composable

/**
 * Getting new versions without a store. Google Play forbids it for the apps it hands out, so all of it is in
 * src/direct, for whoever installed Hisn from GitHub.
 */
interface SelfUpdate {
    /** Looks for a new version now and then, and offers it. Shows nothing if there is none. */
    @Composable fun Offer()

    /** Whether to look by itself, and a button to look now. */
    @Composable fun Choice(locked: Boolean)
}
