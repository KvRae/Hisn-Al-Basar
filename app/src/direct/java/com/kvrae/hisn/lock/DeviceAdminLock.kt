package com.kvrae.hisn.lock

import android.accessibilityservice.AccessibilityService
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.channel.LockLayer
import com.kvrae.hisn.channel.StrongLock
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Android refuses to uninstall a device admin. Hisn uses it for nothing else and asks for none of its rights. */
object DeviceAdminLock : StrongLock {
    private const val CHECK_EVERY_MS = 100L
    private const val LONGEST_MS = 3_000L

    override fun holds(settings: Settings) = LockRule.holds(settings)

    override fun refresh(context: Context) {
        when (LockRule.next(SettingsStore.get(context).settings.value, isAdmin(context))) {
            LockStep.REMOVE_ADMIN -> manager(context).removeActiveAdmin(component(context))
            LockStep.FORGET_CHOICE -> forget(context)
            LockStep.NONE -> Unit
        }
    }

    override suspend fun release(context: Context) {
        val store = SettingsStore.get(context)
        if (holds(store.settings.value)) return
        forget(context)
        refresh(context)
        withTimeoutOrNull(LONGEST_MS) { while (isAdmin(context)) delay(CHECK_EVERY_MS) }
    }

    override fun watch(service: AccessibilityService, scope: CoroutineScope): (AccessibilityEvent) -> Unit {
        val settings = SettingsStore.get(service).settings
        return PageGuard(service, scope) { LockRule.guards(settings.value, isAdmin(service)) }::onEvent
    }

    override val layer = LockLayer(R.string.lock_title, R.string.lock_layer) {
        it.startActivity(Intent(it, LockActivity::class.java))
    }

    @Composable override fun Entry(settings: Settings) = LockEntry(settings.strongLock)

    @Composable override fun leaveNote() = stringResource(R.string.lock_leave)

    /** Android's own question, which has to be asked before [choose]. */
    fun question(context: Context): Intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.lock_admin_explanation))

    /** The user's own choice, so it can't be undone while protection is on. Returns whether the lock is on now. */
    fun choose(context: Context, on: Boolean): Boolean {
        val store = SettingsStore.get(context)
        store.update { WaitingTime.guard(it, it.copy(strongLock = on && isAdmin(context)), System.currentTimeMillis()) }
        return store.settings.value.strongLock
    }

    /** The lock is gone on Android's side, whatever was chosen. */
    fun forget(context: Context) = SettingsStore.get(context).update { it.copy(strongLock = false) }

    private fun isAdmin(context: Context) = manager(context).isAdminActive(component(context))
    private fun component(context: Context) = ComponentName(context, LockAdmin::class.java)
    private fun manager(context: Context) = context.getSystemService(DevicePolicyManager::class.java)
}

/** Without policies, all this does is tell when it was switched off. */
class LockAdmin : DeviceAdminReceiver() {
    override fun onDisabled(context: Context, intent: Intent) =
        DeviceAdminLock.forget(context.applicationContext)
}
