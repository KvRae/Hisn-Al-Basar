package com.kvrae.hisn.ui.opening

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import kotlinx.coroutines.delay

/** The logo rests a moment first, so that nobody sees Android's one being replaced by ours. */
private const val REST_MS = 350L
private const val RISE_MS = 700
private const val MS_PER_LETTER = 55
private const val READ_MS = 2_200L

/**
 * Follows the splash screen: the logo rises from where Android showed it, and the verse the app is
 * built on (24:30) writes itself below. A tap goes on at once.
 */
@Composable
fun OpeningVerse(onDone: () -> Unit) {
    val verse = stringResource(R.string.verse)
    val done by rememberUpdatedState(onDone)
    val rise = remember { Animatable(0f) }
    val written = remember { Animatable(0f) }
    val source = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(REST_MS)
        rise.animateTo(1f, tween(RISE_MS))
        written.animateTo(1f, tween(verse.count(Char::isLetter) * MS_PER_LETTER, easing = LinearEasing))
        source.animateTo(1f, tween(500))
        delay(READ_MS)
        done()
    }

    val screenHeight = LocalWindowInfo.current.containerSize.height
    var logoCentre by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier.fillMaxSize().background(Deep)
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = stringResource(R.string.verse_skip)) { done() }
            .systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier.height(150.dp).onPlaced { logoCentre = it.boundsInRoot().center.y }.graphicsLayer {
                // Before the first placement there is nothing to rise from.
                if (logoCentre != 0f) translationY = (screenHeight / 2f - logoCentre) * (1 - rise.value)
            },
            contentAlignment = Alignment.Center
        ) {
            Image(painterResource(R.drawable.logo_word), null, Modifier.requiredSize(288.dp))
        }
        WrittenText(verse, { written.value }, Modifier.fillMaxWidth())
        Text(
            stringResource(R.string.verse_source),
            Modifier.fillMaxWidth().graphicsLayer { alpha = source.value },
            color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center
        )
    }
}
