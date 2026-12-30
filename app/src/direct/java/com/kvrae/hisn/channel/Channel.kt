package com.kvrae.hisn.channel

import com.kvrae.hisn.BuildConfig
import com.kvrae.hisn.lock.DeviceAdminLock
import com.kvrae.hisn.restart.SecureSettingsRestart
import com.kvrae.hisn.update.GithubUpdate

/** Whoever installs Hisn from GitHub may choose the lock. */
val strongLock: StrongLock = DeviceAdminLock

/** Whoever installs Hisn from GitHub may allow it, with a computer. */
val selfRestart: SelfRestart = SecureSettingsRestart

/** Where to support Hisn with money, outside the app. Null hides it from the menu until there is an address. */
val SUPPORT_ADDRESS: String? = null

/** No store brings new versions to whoever installed Hisn from GitHub. */
val selfUpdate: SelfUpdate? = if (BuildConfig.SELF_UPDATE) GithubUpdate else null
