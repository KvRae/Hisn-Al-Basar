package com.kvrae.hisn.sites

import android.content.Context

/** The built-in list of adult sites. It is part of the app, and nothing is ever asked for or loaded. */
object AdultSites {
    /** Knows adult sites by their host name. Loads the list when first asked. */
    fun rule(context: Context): (host: String) -> Boolean {
        val list by lazy { BlockList.read(context.applicationContext.assets.open("blocklist.bin")) }
        return { host -> list.blocks(host) }
    }
}
