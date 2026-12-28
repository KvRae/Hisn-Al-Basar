package com.kvrae.faraj.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.settings.Language
import com.kvrae.faraj.ui.common.Arch
import com.kvrae.faraj.ui.common.LanguageChoice
import com.kvrae.faraj.ui.common.MainButton
import com.kvrae.faraj.ui.theme.Dawn
import com.kvrae.faraj.ui.theme.Deep
import com.kvrae.faraj.ui.theme.OnDeep

/** What Faraj is for, in one sentence, before it asks for anything. */
@Composable
fun Welcome(language: Language, onLanguage: (Language) -> Unit, onNext: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Deep).systemBarsPadding().padding(horizontal = 24.dp)
) {
    LanguageChoice(language, onLanguage, Modifier.align(Alignment.End), color = OnDeep)
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Arch(1f, Modifier.fillMaxWidth().height(280.dp).padding(bottom = 16.dp))
        Text(
            stringResource(R.string.welcome_title), Modifier.semantics { heading() },
            style = MaterialTheme.typography.displaySmall, color = Color.White
        )
        Text(
            stringResource(R.string.welcome_text),
            style = MaterialTheme.typography.bodyLarge, color = OnDeep
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_lock), null, tint = Dawn)
            Text(
                stringResource(R.string.welcome_private),
                style = MaterialTheme.typography.bodyMedium, color = Color.White
            )
        }
    }
    MainButton(
        stringResource(R.string.welcome_next), Modifier.padding(vertical = 20.dp),
        bright = true, onClick = onNext
    )
}
