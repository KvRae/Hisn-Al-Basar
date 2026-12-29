package com.kvrae.hisn.ui.common

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.DeepLight

/** The sky and the dunes by night, from top to bottom. The opening and the arch share them. */
object NightLand {
    val sky = listOf(Deep, DeepLight, Color(0xFF4F525B), Color(0xFFC9806F))
    val far = Color(0xFF7A4A50)
    val near = Color(0xFF5C3641)
    val road = Color(0xFFA57A6C)
    val castle = Color(0xFF33202B)
    val palm = Color(0xFF14282D)
    val moon = Color(0xFFFFF3DC)
}

/** The young moon, with a little light around it. */
fun DrawScope.crescent(centre: Offset, radius: Float) {
    val reach = radius * 2.6f
    drawCircle(Brush.radialGradient(listOf(NightLand.moon.copy(alpha = .28f), Color.Transparent), centre, reach), reach, centre)
    val full = Path().apply { addOval(Rect(centre, radius)) }
    val shade = Path().apply { addOval(Rect(centre + Offset(radius * .45f, -radius * .2f), radius * .86f)) }
    drawPath(Path.combine(PathOperation.Difference, full, shade), NightLand.moon)
}
