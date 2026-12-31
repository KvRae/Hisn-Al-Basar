package com.kvrae.hisn.lock

import android.content.ActivityNotFoundException
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.data.settings.inLanguage
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.StatusBarIcons
import com.kvrae.hisn.ui.theme.ChosenTheme

/** The page of the strong lock. Turning it on takes Hisn's explanation first, then Android's own question. */
class LockActivity : ComponentActivity() {
    private var failed by mutableStateOf(false)

    // Android's page doesn't always say what was answered, so look at what is the case.
    private val question = registerForActivityResult(StartActivityForResult()) {
        DeviceAdminLock.choose(this, on = true)
    }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inChosenLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChosenTheme {
                StatusBarIcons(onDark = false)
                val settings by SettingsStore.get(this).settings.collectAsStateWithLifecycle()
                Surface {
                    Box(Modifier.navigationBarsPadding()) {
                        LockPage(settings.strongLock, WaitingTime.isLocked(settings) && settings.strongLock, failed, ::change, ::finish)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        DeviceAdminLock.refresh(this)
    }

    private fun change(on: Boolean) {
        if (!on) {
            DeviceAdminLock.choose(this, on = false)
            return
        }
        try {
            question.launch(DeviceAdminLock.question(this))
        } catch (_: ActivityNotFoundException) {
            failed = true
        }
    }
}

internal fun Context.inChosenLanguage() = inLanguage(SettingsStore.get(this).settings.value.language)
