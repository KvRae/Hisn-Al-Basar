package com.kvrae.hisn.ui.strength

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.Layer
import com.kvrae.hisn.domain.setup.Strength
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.TapCard
import com.kvrae.hisn.ui.common.Tiles
import com.kvrae.hisn.ui.common.WallTiles
import com.kvrae.hisn.ui.common.tiled
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/** How strong protection is, and the one layer to add next. A tap shows all of them. */
@Composable
fun StrengthCard(strength: Strength, seen: MutableFloatState, onAdd: (Layer) -> Unit, modifier: Modifier, onOpen: () -> Unit) =
    TapCard(onOpen, modifier, color = Deep, contentColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().tiled(Tiles.ZELLIJ, WallTiles).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Standing(strength, seen)
            strength.next?.let { next ->
                Text(
                    stringResource(R.string.layer_next, stringResource(next.why)),
                    style = MaterialTheme.typography.bodyMedium, color = OnDeep
                )
                MainButton(stringResource(R.string.layer_add_this, stringResource(next.title)), bright = true) { onAdd(next) }
            }
        }
    }

/** The castle, the level and its stones. */
@Composable
fun Standing(strength: Strength, seen: MutableFloatState) {
    val grown = growth(strength.share, seen)
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        GrowingCastle(grown, Modifier.width(128.dp).height(118.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(strength.stage.text), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.strength_level, strength.level, strength.layers.size),
                style = MaterialTheme.typography.bodyMedium, color = OnDeep
            )
            Stones(strength.layers.size, grown, Modifier.padding(top = 4.dp))
        }
    }
}
