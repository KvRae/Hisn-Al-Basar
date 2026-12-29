package com.kvrae.hisn.ui.opening

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.wall
import com.kvrae.hisn.ui.theme.Dawn
import kotlinx.coroutines.delay

/** A breath before the pen starts, and time to read afterwards. */
private const val REST_MS = 200L
private const val MS_PER_LETTER = 55
private const val READ_MS = 2_200L

/** How far a text and then its source have appeared, from 0 to 1. */
class Writing {
    val text = Animatable(0f)
    val source = Animatable(0f)

    /** Writes both and leaves time to read them. */
    suspend fun write(words: String) {
        delay(REST_MS)
        text.animateTo(1f, tween(words.count(Char::isLetter) * MS_PER_LETTER, easing = LinearEasing))
        source.animateTo(1f, tween(500))
        delay(READ_MS)
    }
}

/** A prayer that writes itself below the logo, then its source. A tap goes on at once. */
@Composable
fun WrittenPage(words: Int, source: Int, onDone: () -> Unit) {
    val text = stringResource(words)
    val done by rememberUpdatedState(onDone)
    val writing = remember { Writing() }
    LaunchedEffect(Unit) {
        writing.write(text)
        done()
    }
    Column(
        Modifier.fillMaxSize().wall()
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = stringResource(R.string.dua_skip)) { done() }
            .systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        DrawnLogo({ 1f }, Modifier.requiredSize(LOGO_SIZE))
        WrittenWords(text, stringResource(source), writing)
    }
}

/** The text and under it where it comes from. */
@Composable
fun WrittenWords(text: String, source: String, writing: Writing) {
    WrittenText(text, { writing.text.value }, Modifier.fillMaxWidth())
    Text(
        source, Modifier.fillMaxWidth().graphicsLayer { alpha = writing.source.value },
        color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center
    )
}
