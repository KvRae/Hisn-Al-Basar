package com.kvrae.faraj

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.data.settings.inLanguage
import com.kvrae.faraj.ui.FarajScreen
import com.kvrae.faraj.ui.theme.FarajTheme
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
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            SettingsStore.get(this@MainActivity).settings.map { it.language }
                .distinctUntilChanged().drop(1).collect { reopen() }
        }
        setContent {
            FarajTheme { FarajScreen() }
        }
    }

    /** recreate() would keep the old window, which then no longer draws behind the system bars. */
    private fun reopen() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION))
        finish()
    }

    override fun onResume() {
        super.onResume()
        // The user came back alone, so don't pull them here if they enable the service later.
        ProtectionService.returnToAppWhenEnabled = false
    }
}
