package com.kvrae.hisn.ui.disclosure

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.Point

/**
 * Asks those who agreed before Hisn could read words. Until they answer, and if they decline,
 * everything else goes on as they agreed to.
 */
@Composable
fun TextDisclosure(onAccept: () -> Unit, onDecline: () -> Unit) = DisclosurePage(
    title = stringResource(R.string.text_disclosure_title),
    explanation = stringResource(R.string.text_disclosure_explanation),
    off = stringResource(R.string.text_disclosure_off),
    decline = stringResource(R.string.text_disclosure_decline),
    onAccept = onAccept, onDecline = onDecline, onBack = null,
) {
    Point(stringResource(R.string.disclosure_text))
    Point(stringResource(R.string.text_disclosure_hide))
    Point(stringResource(R.string.disclosure_not_read))
}
