package com.kvrae.hisn.ui.leaving

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.setup.Leaving
import com.kvrae.hisn.ui.Place
import com.kvrae.hisn.ui.home.TurnOffQuestion
import com.kvrae.hisn.ui.waiting.StopPage
import kotlinx.coroutines.launch

/**
 * The page before uninstalling, and what follows. If the strong lock is on, turning protection off comes first,
 * in the same way as on Home. After that, this page is back and uninstalling works. [onTurnOff] may start a wait.
 */
@Composable
fun LeaveFlow(settings: Settings, onTurnOff: () -> Unit, onOpen: (Place) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stopping by rememberSaveable { mutableStateOf(false) }
    val held = strongLock.holds(settings)
    if (stopping && held && settings.waitHours == 0)
        return StopPage(onStop = { stopping = false; onTurnOff() }, onKeep = { stopping = false })
    LeavePage(
        canChange = settings.consented,
        note = if (held) strongLock.leaveNote() else null,
        onOpen = onOpen,
        onUninstall = {
            when {
                !held -> scope.launch {
                    strongLock.release(context)
                    Leaving.uninstall(context)
                }
                settings.waiting.any { it.choice == Choice.PROTECTION } -> onOpen(Place.WAITING)
                else -> stopping = true
            }
        },
        onKeep = { onOpen(Place.HOME) },
    )
    if (stopping && held) TurnOffQuestion(settings.waitHours, onKeep = { stopping = false }) {
        stopping = false
        onTurnOff()
        onOpen(Place.WAITING)
    }
}
