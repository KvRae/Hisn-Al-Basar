package com.kvrae.hisn

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.data.settings.inLanguage
import com.kvrae.hisn.setup.Leaving
import com.kvrae.hisn.ui.HisnScreen
import com.kvrae.hisn.ui.theme.DayAndNight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val language = SettingsStore.get(newBase).settings.value.language
        super.attachBaseContext(newBase.inLanguage(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val leaving = intent.getBooleanExtra(Leaving.EXTRA, false)
        val opening = !leaving && !intent.getBooleanExtra(REOPENED, false)
        // Our own page has the same ground, so a fade would only hide the start of the drawing.
        installSplashScreen().setOnExitAnimationListener { it.remove() }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Leaving.offerShortcut(this)
        lifecycleScope.launch {
            SettingsStore.get(this@MainActivity).settings.map { it.language }
                .distinctUntilChanged().drop(1).collect { reopen() }
        }
        setContent {
            DayAndNight { HisnScreen(opening, leaving) }
        }
    }

    /** recreate() would keep the old window, which then no longer draws behind the system bars. */
    private fun reopen() {
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(REOPENED, true)
        )
        finish()
    }

    override fun onResume() {
        super.onResume()
        // The user came back alone, so don't pull them here if they enable the service later.
        ProtectionService.returnToAppWhenEnabled = false
    }

    private companion object {
        /** Only the language changed, so the opening isn't shown again. */
        const val REOPENED = "reopened"
    }
}
