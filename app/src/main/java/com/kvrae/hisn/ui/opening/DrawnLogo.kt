package com.kvrae.hisn.ui.opening

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.res.vectorResource
import com.kvrae.hisn.R

private const val PEN_WIDTH = 1f

/** So wide is the edge in which the ink flows in, in the units of the drawing. */
private const val SOFT_EDGE = 44f
private val layer = Paint()

/**
 * The walls of the fortress rise around the name. In them, a fine line runs along both edges of the letters, then
 * ink fills them from the right, as Arabic is written. The dots light up, and last the gate. In the end it is
 * exactly the logo. [done] goes from 0 to 1.
 */
@Composable
fun DrawnLogo(done: () -> Float, modifier: Modifier = Modifier) {
    val image = ImageVector.vectorResource(R.drawable.logo_word)
    val logo = remember(image) { LogoShapes(image) }
    Spacer(modifier.drawWithCache {
        val zoom = size.width / image.viewportWidth
        val line = Path()
        onDrawBehind {
            val now = LogoTiming.at(done())
            scale(zoom, Offset.Zero) {
                build(logo, now.walls, line)
                trace(logo, now, line)
                fill(logo, now.ink)
                logo.dots.forEachIndexed { i, dot -> light(dot, logo.dotColour, now.dots[i]) }
            }
        }
    })
}

private fun DrawScope.build(logo: LogoShapes, pace: Float, line: Path) {
    if (pace <= 0f) return
    line.rewind()
    logo.walls.upTo(pace, line)
    drawPath(line, logo.wallColour, style = Stroke(logo.wallWidth, join = StrokeJoin.Round))
}

/** The line fades as the ink arrives, so that the letters don't end up bolder than the logo. */
private fun DrawScope.trace(logo: LogoShapes, now: LogoTiming, line: Path) {
    if (now.ink >= 1f) return
    val pen = Stroke(PEN_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (outline in logo.outlines) {
        val pace = LogoTiming.inTurn(now.pen[outline.line], outline.wait)
        if (pace <= 0f) continue
        line.rewind()
        outline.upTo(pace, line)
        drawPath(line, logo.letterColour, alpha = 1 - now.ink, style = pen)
    }
}

private fun DrawScope.fill(logo: LogoShapes, ink: Float) {
    if (ink <= 0f) return
    if (ink >= 1f) return drawPath(logo.letters, logo.letterColour)
    val area = logo.area
    val edge = area.right - ink * (area.width + SOFT_EDGE)
    drawIntoCanvas { it.saveLayer(area.inflate(PEN_WIDTH), layer) }
    drawPath(logo.letters, logo.letterColour)
    drawRect(
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), edge, edge + SOFT_EDGE),
        area.topLeft - Offset(PEN_WIDTH, PEN_WIDTH), area.inflate(PEN_WIDTH).size, blendMode = BlendMode.DstIn
    )
    drawIntoCanvas { it.restore() }
}

/** Grows out of its middle, with a glow that is gone again when it has its full size. */
private fun DrawScope.light(dot: Path, colour: Color, shown: Float) {
    if (shown <= 0f) return
    val middle = dot.getBounds().center
    if (shown < 1f) {
        val radius = dot.getBounds().maxDimension * (.6f + 1.4f * shown)
        val glow = colour.copy(alpha = .55f * (1 - shown))
        drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), middle, radius), radius, middle)
    }
    scale(shown, middle) { drawPath(dot, colour) }
}

/** The gate of the logo, measured in widths of the logo. */
fun gateOf(image: ImageVector): Path {
    val gate = Path().apply { addPath(LogoShapes(image).dots.last()) }
    return gate.apply { transform(Matrix().apply { scale(1 / image.viewportWidth, 1 / image.viewportWidth) }) }
}

/** The parts of the logo, taken from the drawing that tools/draw_logo.py makes. */
private class LogoShapes(image: ImageVector) {
    private val parts = image.root.filterIsInstance<VectorPath>()
    val walls = Outline(parts[1].path(), line = 0, wait = 0f) { it.y }
    val wallColour = (parts[1].stroke as SolidColor).value
    val wallWidth = parts[1].strokeLineWidth
    val letterColour = parts.first().colour()
    val dotColour = parts.last().colour()
    val letters = parts.first().path()
    val area: Rect = letters.getBounds()
    val dots = parts.last().path().closedLines().sortedBy { it.getBounds().top }
    val outlines = letters.closedLines().let { all ->
        val (first, second) = all.partition { it.getBounds().center.y < area.center.y }
        listOf(first, second).flatMapIndexed { line, paths ->
            val right = paths.maxOf { it.getBounds().right }
            val width = right - paths.minOf { it.getBounds().left }
            paths.map { Outline(it, line, wait = (right - it.getBounds().right) / width) }
        }
    }

    private fun VectorPath.colour() = (fill as SolidColor).value
    private fun VectorPath.path() = pathData.toPath()
}

/** Every closed line as a path of its own. */
private fun Path.closedLines(): List<Path> {
    val found = mutableListOf<Path>()
    for (segment in this) {
        val p = segment.points
        if (segment.type == PathSegment.Type.Move) found += Path()
        val line = found.lastOrNull() ?: continue
        when (segment.type) {
            PathSegment.Type.Move -> line.moveTo(p[0], p[1])
            PathSegment.Type.Line -> line.lineTo(p[2], p[3])
            PathSegment.Type.Quadratic -> line.quadraticTo(p[2], p[3], p[4], p[5])
            PathSegment.Type.Cubic -> line.cubicTo(p[2], p[3], p[4], p[5], p[6], p[7])
            PathSegment.Type.Close -> line.close()
            else -> Unit
        }
    }
    return found
}

/**
 * One closed line around a letter, or around the hole in one. [line] is the line of the logo it
 * stands in, and [wait] how far into that line it begins. The pen starts where [first] is largest.
 */
private class Outline(path: Path, val line: Int, val wait: Float, first: (Offset) -> Float = { it.x }) {
    private val measure = PathMeasure().apply { setPath(path, forceClosed = true) }
    private val length = measure.length
    private val start = (0 until STEPS).map { it * length / STEPS }.maxBy { first(measure.getPosition(it)) }

    /** Both ways at once, until they meet. */
    fun upTo(pace: Float, into: Path) {
        val way = pace * length / 2
        part(start, start + way, into)
        part(start - way, start, into)
    }

    /** The way may run over the point where the line begins and ends. */
    private fun part(from: Float, to: Float, into: Path) {
        measure.getSegment(maxOf(from, 0f), minOf(to, length), into, true)
        if (from < 0f) measure.getSegment(length + from, length, into, true)
        if (to > length) measure.getSegment(0f, to - length, into, true)
    }

    private companion object { const val STEPS = 200 }
}
