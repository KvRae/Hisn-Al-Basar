package com.kvrae.hisn.ui.opening

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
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

/** The text and under it where it comes from. */
@Composable
fun WrittenWords(text: String, source: String, writing: Writing) {
    WrittenText(text, { writing.text.value }, Modifier.fillMaxWidth())
    Text(
        source, Modifier.fillMaxWidth().graphicsLayer { alpha = writing.source.value },
        color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center
    )
}
