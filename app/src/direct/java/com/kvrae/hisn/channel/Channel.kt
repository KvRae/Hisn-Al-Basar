package com.kvrae.hisn.channel

import com.kvrae.hisn.lock.DeviceAdminLock

/** Whoever installs Hisn from GitHub may choose the lock. */
val strongLock: StrongLock = DeviceAdminLock
