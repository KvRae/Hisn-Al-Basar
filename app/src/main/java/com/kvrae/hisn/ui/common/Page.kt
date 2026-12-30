package com.kvrae.hisn.ui.common


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R

/**
 * One subject on one page: what it is about in large letters, then a plain explanation. [footer] stays in view while
 * the rest scrolls.
 */
@Composable
fun Page(
    title: String,
    explanation: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Column(modifier.fillMaxSize().papered(Tiles.BIRDS).statusBarsPadding()) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onBack != null) IconButton(onBack, Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
        }
        LocalProgress.current?.let { ProgressBar(it) }
        Text(
            title,
            Modifier.padding(top = if (onBack == null) 24.dp else 0.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            explanation,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
    if (footer != null) Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) { footer() }
}
