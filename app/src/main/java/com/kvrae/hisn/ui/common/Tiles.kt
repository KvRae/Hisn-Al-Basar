package com.kvrae.hisn.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.DeepLight
import kotlin.math.roundToInt

/** Andalusian patterns, the same as on the website. tools/draw_patterns.py makes the pictures. */
enum class Tiles(@DrawableRes val picture: Int) {
    /** Eight-pointed stars, for the dark walls. */
    ZELLIJ(R.drawable.tiles_zellij),

    /** The net of the Giralda in Seville. */
    SEBKA(R.drawable.tiles_sebka),

    /** Swirls after the bird tiles of the Alhambra. */
    BIRDS(R.drawable.tiles_birds),
}

/** Covers the ground with [tiles]. One tile is drawn once and then repeated, so that scrolling stays light. */
@Composable
fun Modifier.tiled(tiles: Tiles, color: Color): Modifier {
    val picture = painterResource(tiles.picture)
    val density = LocalDensity.current
    val brush = remember(picture, color, density) {
        ShaderBrush(ImageShader(picture.toTile(color, density), TileMode.Repeated, TileMode.Repeated))
    }
    return drawBehind { drawRect(brush) }
}

/** The dark ground of everything Hisn says in its own voice. */
@Composable
fun Modifier.wall() = background(Deep).tiled(Tiles.ZELLIJ, WallTiles)

/** The light ground of ordinary pages: quiet enough to read on. */
@Composable
fun Modifier.papered(tiles: Tiles) = tiled(tiles, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))

val WallTiles = DeepLight.copy(alpha = .6f)

private fun Painter.toTile(color: Color, density: Density): ImageBitmap {
    // Whole pixels, or a seam would show between the tiles.
    val tile = ImageBitmap(intrinsicSize.width.roundToInt(), intrinsicSize.height.roundToInt())
    val size = Size(tile.width.toFloat(), tile.height.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(tile), size) {
        draw(size, colorFilter = ColorFilter.tint(color))
    }
    return tile
}
