package com.kvrae.hisn.ui.strength

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.Layer
import com.kvrae.hisn.domain.setup.Strength
import com.kvrae.hisn.ui.common.InfoRow
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Tiles
import com.kvrae.hisn.ui.common.WallTiles
import com.kvrae.hisn.ui.common.tiled
import com.kvrae.hisn.ui.theme.Deep

/** Every layer of protection: what is on, and what can still be added, in any order. */
@Composable
fun StrengthPage(strength: Strength, seen: MutableFloatState, onAdd: (Layer) -> Unit, onBack: () -> Unit) = Page(
    stringResource(R.string.strength_title),
    stringResource(if (strength.next == null) R.string.strength_full else R.string.strength_explanation), onBack = onBack
) {
    Surface(shape = MaterialTheme.shapes.large, color = Deep, contentColor = Color.White) {
        Box(Modifier.fillMaxWidth().tiled(Tiles.ZELLIJ, WallTiles).padding(16.dp)) { Standing(strength, seen) }
    }
    Surface(
        shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            for (layer in strength.layers) {
                val done = layer in strength.done
                InfoRow(
                    layer.icon, stringResource(layer.title), stringResource(layer.why),
                    stringResource(if (done) R.string.on else R.string.layer_add),
                    MaterialTheme.colorScheme.run { if (done) onSurfaceVariant else primary },
                    (if (done) Modifier else Modifier.clickable { onAdd(layer) }).padding(horizontal = 16.dp), opens = !done
                )
            }
        }
    }
}
