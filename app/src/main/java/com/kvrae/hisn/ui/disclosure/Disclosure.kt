package com.kvrae.hisn.ui.disclosure

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.capture.ScreenCaptureService
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.PrivacyLink

/** What Hisn sees, does and keeps. Google Play requires this before the accessibility service. */
@Composable
fun Disclosure(onAccept: () -> Unit, onDecline: () -> Unit, onBack: () -> Unit) = DisclosurePage(
    title = stringResource(R.string.disclosure_title),
    explanation = stringResource(R.string.disclosure_service),
    off = stringResource(R.string.disclosure_off),
    decline = stringResource(R.string.decline),
    onAccept = onAccept, onDecline = onDecline, onBack = onBack,
) {
    Point(stringResource(R.string.disclosure_app))
    Point(stringResource(R.string.disclosure_pictures))
    Point(stringResource(R.string.disclosure_text))
    Point(stringResource(R.string.disclosure_not_read))
    Point(stringResource(R.string.disclosure_cover))
    Point(stringResource(R.string.disclosure_blur))
}

/** The [points] say what Hisn does. What happens to the data and the question are always the same. */
@Composable
internal fun DisclosurePage(
    title: String, explanation: String, off: String, decline: String,
    onAccept: () -> Unit, onDecline: () -> Unit, onBack: (() -> Unit)?,
    points: @Composable ColumnScope.() -> Unit,
) = Column {
    Page(title, explanation, Modifier.weight(1f), onBack) {
        points()
        Surface(
            shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.disclosure_kept),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(
                        if (ScreenCaptureService.isNeeded) R.string.disclosure_private_capture
                        else R.string.disclosure_private
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                Point(stringResource(R.string.disclosure_never_saved))
                Point(stringResource(R.string.disclosure_never_sent))
            }
        }
        Text(
            off,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Surface(shadowElevation = 8.dp) {
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                stringResource(R.string.disclosure_question),
                style = MaterialTheme.typography.titleSmall
            )
            // Always in sight, because nobody should have to agree before they can read it.
            Box(Modifier.offset(x = (-12).dp)) { PrivacyLink() }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onDecline, Modifier.weight(1f).heightIn(min = 54.dp),
                    shape = MaterialTheme.shapes.medium
                ) { Text(decline) }
                MainButton(stringResource(R.string.accept), Modifier.weight(1.3f), onClick = onAccept)
            }
        }
    }
}
