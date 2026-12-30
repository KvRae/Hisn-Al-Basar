package com.kvrae.hisn.channel

import com.kvrae.hisn.lock.DeviceAdminLock
import com.kvrae.hisn.restart.SecureSettingsRestart

/** Whoever installs Hisn from GitHub may choose the lock. */
val strongLock: StrongLock = DeviceAdminLock

/** Whoever installs Hisn from GitHub may allow it, with a computer. */
val selfRestart: SelfRestart = SecureSettingsRestart
