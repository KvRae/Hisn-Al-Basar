package com.kvrae.hisn.lock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.MainActivity
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.StatusBarIcons
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.HisnTheme
import com.kvrae.hisn.ui.theme.OnDeep

/** Why Android's page about Hisn went away, and how to get there after all. */
class HeldBackActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inChosenLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HisnTheme {
                StatusBarIcons(onDark = true)
                HeldBack(onKeep = ::finish, onOpen = ::openHisn)
            }
        }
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

@Composable
private fun HeldBack(onKeep: () -> Unit, onOpen: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Deep).systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
) {
    Arch(.3f, Modifier.fillMaxWidth().height(172.dp), from = 1f)
    Text(
        stringResource(R.string.lock_held_title), Modifier.fillMaxWidth().semantics { heading() },
        color = Color.White, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
    )
    for (text in listOf(R.string.lock_held, R.string.lock_out)) Text(
        stringResource(text), Modifier.fillMaxWidth(),
        color = OnDeep, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
    )
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeep)
    TextButton(onOpen, Modifier.fillMaxWidth()) { Text(stringResource(R.string.lock_open_hisn), color = OnDeep) }
}
