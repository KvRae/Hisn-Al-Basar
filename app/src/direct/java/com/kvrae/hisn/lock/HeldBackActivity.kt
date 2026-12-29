package com.kvrae.hisn.lock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.hisn.MainActivity
import com.kvrae.hisn.R
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.ui.StatusBarIcons
import com.kvrae.hisn.ui.theme.ChosenTheme

/**
 * Why Android's page about Hisn went away, and the way out. It is all in here, so that nobody is held back if the
 * rest of Hisn doesn't open.
 */
class HeldBackActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inChosenLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChosenTheme {
                StatusBarIcons(onDark = true)
                val settings by SettingsStore.get(this).settings.collectAsStateWithLifecycle()
                val holds = LockRule.holds(settings)
                LaunchedEffect(holds) { if (!holds) leave() }
                HeldBackFlow(settings, onClose = ::finish, onOpen = ::openHisn)
            }
        }
    }

    /** Back to Android's page, which stays open now. */
    private fun leave() {
        Toast.makeText(this, R.string.status_off, Toast.LENGTH_LONG).show()
        finish()
    }

    private fun openHisn() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        fun open(context: Context) = context.startActivity(
            Intent(context, HeldBackActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
