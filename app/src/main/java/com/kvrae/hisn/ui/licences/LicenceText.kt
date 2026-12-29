package com.kvrae.hisn.ui.licences

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The full text in its own language, English, so it runs from left to right in Arabic too. */
@Composable
fun LicenceText(name: String, file: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val paragraphs by produceState<List<String>?>(null, file) {
        value = null
        value = withContext(Dispatchers.IO) { paragraphs(context.licence(file)) }
    }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp)) {
        item {
            IconButton(onBack, Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
            }
            Text(
                name, Modifier.padding(bottom = 16.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineMedium
            )
        }
        // The notices of LiteRT are as long as a few books, and take a moment.
        if (paragraphs == null) item { CircularProgressIndicator() }
        items(paragraphs.orEmpty()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(it, Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * The files break their lines for a wide screen. A phone breaks them where it needs to. What goes on for pages
 * without a gap is shown in parts, because drawing it in one piece would hold up the screen.
 */
internal fun paragraphs(text: String): List<String> = text.trim().split(Regex("\\n\\s*\\n"))
    .flatMap { part -> part.lines().chunked(MOST_LINES) }
    .map { lines -> lines.joinToString(" ") { it.trim() } }

internal const val MOST_LINES = 25

private fun Context.licence(file: String) = assets.open("licenses/$file.txt").bufferedReader().use { it.readText() }
