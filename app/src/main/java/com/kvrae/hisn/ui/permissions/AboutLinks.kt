package com.kvrae.hisn.ui.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.PrivacyLink
import com.kvrae.hisn.ui.common.QuietLink

/** Small, at the end of the page. */
@Composable
fun AboutLinks(onLicences: () -> Unit) =
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        QuietLink(R.string.licences, onLicences)
        PrivacyLink()
    }
