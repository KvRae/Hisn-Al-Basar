package com.kvrae.hisn.ui.leaving

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.Place
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.opening.Dua
import com.kvrae.hisn.ui.opening.WrittenText
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/**
 * Hope before uninstalling (Quran 39:53), then help with whatever is wrong. Uninstalling is always one tap
 * away and never has to wait: Google Play forbids getting in its way. Only the strong lock of the build for
 * GitHub does, and [note] says so. The answer isn't kept.
 */
@Composable
fun LeavePage(
    canChange: Boolean, note: String?, onOpen: (Place) -> Unit, onUninstall: () -> Unit, onKeep: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf<Reason?>(null) }
    val back = { if (reason == null) onKeep() else reason = null }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(Deep).systemBarsPadding().padding(horizontal = 24.dp)) {
        IconButton(back, Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back), tint = Color.White)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val chosen = reason) {
                null -> {
                    Written(R.string.leave_verse, R.string.leave_verse_source)
                    Explanation(R.string.leave_text)
                    if (canChange) Question { reason = it }
                }
                else -> {
                    if (chosen == Reason.WEAK_MOMENT) Written(Dua.FIRMNESS.text, Dua.FIRMNESS.source)
                    Explanation(chosen.advice)
                    if (chosen.fix != null) Choice(stringResource(R.string.leave_open, stringResource(chosen.fixLabel))) { onOpen(chosen.fix) }
                }
            }
        }
        if (note != null) Text(
            note, Modifier.fillMaxWidth().padding(bottom = 12.dp),
            color = OnDeep, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
        )
        MainButton(stringResource(R.string.leave_keep), bright = true, onClick = onKeep)
        TextButton(onUninstall, Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(R.string.leave_uninstall), color = OnDeep)
        }
    }
}

@Composable
private fun Written(text: Int, source: Int) {
    WrittenText(stringResource(text), { 1f }, Modifier.fillMaxWidth())
    Text(
        stringResource(source), Modifier.fillMaxWidth(),
        color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center
    )
}

@Composable
private fun Explanation(text: Int) =
    Text(stringResource(text), color = Color.White, style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Question(onAnswer: (Reason) -> Unit) {
    Text(
        stringResource(R.string.leave_question), Modifier.padding(top = 8.dp),
        color = Color.White, style = MaterialTheme.typography.titleMedium
    )
    Reason.entries.forEach { Choice(stringResource(it.label)) { onAnswer(it) } }
    Text(stringResource(R.string.leave_private), color = OnDeep, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Choice(label: String, onClick: () -> Unit) = Surface(
    onClick, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
    color = Color.White.copy(alpha = .08f), contentColor = Color.White
) { Text(label, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge) }
