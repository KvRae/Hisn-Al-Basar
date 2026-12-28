package com.kvrae.hisn.ui.sites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.opening.WrittenText
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/**
 * Before adult sites open up again: the warning in Quran 19:59, then the hope in 19:60. The way to stay
 * protected is always in reach, and leaving the page changes nothing.
 */
@Composable
fun SitesOffPage(onTurnOff: () -> Unit, onKeep: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Deep).statusBarsPadding().padding(horizontal = 24.dp)
) {
    IconButton(onKeep, Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back), tint = Color.White)
    }
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Verse(R.string.sites_off_verse, R.string.sites_off_verse_source, R.string.sites_off_meaning)
        Verse(R.string.sites_off_hope, R.string.sites_off_hope_source, R.string.sites_off_hope_meaning)
    }
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeep)
    TextButton(onTurnOff, Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(stringResource(R.string.sites_turn_off), color = OnDeep)
    }
}

@Composable
private fun Verse(text: Int, source: Int, meaning: Int) {
    WrittenText(stringResource(text), { 1f }, Modifier.fillMaxWidth())
    Text(
        stringResource(source), Modifier.fillMaxWidth(),
        color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center
    )
    Surface(
        shape = MaterialTheme.shapes.large, color = Color.White.copy(alpha = .08f), contentColor = Color.White
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.sites_off_meaning_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(meaning), color = OnDeep, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
