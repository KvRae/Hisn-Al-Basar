#!/usr/bin/env python3
"""Draws the logo of Hisn Al-Basar: the name in Amiri Bold, inside the eight-pointed star of Andalusian tiles.

Usage:
  pip install fonttools uharfbuzz skia-pathops
  draw_logo.py Amiri-Bold.ttf app/src/main/res/drawable

Amiri: https://github.com/aliftype/amiri, SIL Open Font License 1.1
"""
import math
import sys
from pathlib import Path

import pathops
import uharfbuzz as hb
from fontTools.pens.areaPen import AreaPen
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

FONT, OUT = sys.argv[1], Path(sys.argv[2])
WORDS = ("\u062d\u0635\u0646", "\u0627\u0644\u0628\u0635\u0631")
LINE = 0.8  # from one line of the name to the next, in ems
font = TTFont(FONT)
glyphs = font.getGlyphSet()


def contours(text):
    """Shapes the text and returns every closed outline on its own, with y pointing up."""
    shaper, buffer = hb.Font(hb.Face(Path(FONT).read_bytes())), hb.Buffer()
    buffer.add_str(text)
    buffer.guess_segment_properties()
    hb.shape(shaper, buffer)
    x, found = 0, []
    for info, pos in zip(buffer.glyph_infos, buffer.glyph_positions):
        pen = DecomposingRecordingPen(glyphs)
        glyphs[font.getGlyphName(info.codepoint)].draw(pen)
        shift, x, part = (1, 0, 0, 1, x + pos.x_offset, pos.y_offset), x + pos.x_advance, []
        for step in pen.value:
            part.append(step)
            if step[0] in ("closePath", "endPath"):
                found.append((shift, part))
                part = []
    return found


def bounds(shapes):
    pen = BoundsPen(None)
    for shift, steps in shapes:
        play(steps, TransformPen(pen, shift))
    return pen.bounds


def area(shape):
    pen = AreaPen(None)
    play(shape[1], pen)
    return pen.value


def play(steps, pen):
    for name, args in steps:
        getattr(pen, name)(*args)


def path(shapes, size, box):
    """Fits the shapes into the middle of a square canvas; `box` is the longer side of the drawing."""
    left, low, right, high = bounds(shapes)
    k = box / max(right - left, high - low)
    fit = (k, 0, 0, -k, size / 2 - k * (left + right) / 2, size / 2 + k * (low + high) / 2)

    def of(some):
        pen = SVGPathPen(None, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
        for shift, steps in some:
            play(steps, TransformPen(TransformPen(pen, fit), shift))
        return pen.getCommands()
    return of


def joined(shapes):
    """One outline around letters that overlap. The opening screen traces it, and seams inside would show."""
    outline = pathops.Path()
    for shift, steps in shapes:
        play(steps, TransformPen(outline.getPen(glyphSet=None), shift))
    outline.simplify(fix_winding=True, keep_starting_points=False)
    pen = DecomposingRecordingPen(None)
    outline.draw(pen)
    return [((1, 0, 0, 1, 0, 0), pen.value)]


def star(middle, radius):
    """The khatam: two squares, one turned by an eighth. Its tips lie on the circle."""
    dent = radius * math.cos(math.pi / 4) / math.cos(math.pi / 8)
    tips = [(radius if i % 2 == 0 else dent, i * math.pi / 8) for i in range(16)]
    return "M" + "L".join(f"{middle + r * math.cos(a):.2f},{middle + r * math.sin(a):.2f}" for r, a in tips) + "Z"


def gate(middle, width, height):
    """The gate of the fort, small enough for the status bar."""
    l, r, low = middle - width / 2, middle + width / 2, middle + height / 2
    top, side = low - height, low - height * .55
    return (f"M{l:.2f},{low:.2f}V{side:.2f}Q{l:.2f},{top + height * .14:.2f} {middle:.2f},{top:.2f}"
            f"Q{r:.2f},{top + height * .14:.2f} {r:.2f},{side:.2f}V{low:.2f}Z")


def filled(colour, d, rule=""):
    return f'android:fillColor="{colour}"' + rule + f'\n        android:pathData="{d}"'


def lined(colour, d, width):
    return (f'android:strokeColor="{colour}"\n        android:strokeWidth="{width}"\n'
            f'        android:strokeLineJoin="round"\n        android:pathData="{d}"')


def write(name, size, dp, paths):
    body = "".join(f"    <path\n        {p} />\n" for p in paths)
    (OUT / f"{name}.xml").write_text(
        f'<!-- Made by tools/draw_logo.py from the font Amiri Bold. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{dp}dp"\n    android:height="{dp}dp"\n'
        f'    android:viewportWidth="{size}"\n    android:viewportHeight="{size}">\n{body}</vector>\n')


DAWN, SUN, TILE, INK = "#FFB48F", "#FFF3DC", "#1C4A50", "#FF000000"

# Two lines under each other, both in the middle.
first, second = map(contours, WORDS)
(a, _, b, _), (c, _, d, _) = bounds(first), bounds(second)
down = LINE * font["head"].unitsPerEm
name = first + [((1, 0, 0, 1, e + (a + b - c - d) / 2, f - down), steps) for (_, _, _, _, e, f), steps in second]
# The dots are the sun of the logo. They are small and filled; a small outline that turns the other way is a hole.
largest = area(max(name, key=lambda o: abs(area(o))))
marks = [c for c in name if 0 < abs(area(c)) < 0.03 * font["head"].unitsPerEm ** 2 and area(c) * largest > 0]
letters = joined([c for c in name if c not in marks])

of = path(name, 108, 39)
write("ic_launcher_foreground", 108, 108,
      [filled(TILE, star(54, 34.5)), filled("#0F2E33", star(54, 31)), lined(DAWN, star(54, 31), 1),
       filled(DAWN, of(letters)), filled(SUN, of(marks))])
write("ic_launcher_monochrome", 108, 108, [lined(INK, star(54, 32), 1.6), filled(INK, of(letters) + of(marks))])
# Too small for words: the star with the gate in it.
write("ic_hisn", 24, 24, [filled(INK, star(12, 11.5) + gate(12, 7.6, 11), '\n        android:fillType="evenOdd"')])
# The opening screen takes these apart: letters, star, dots. See DrawnLogo.kt.
of = path(name, 288, 120)
write("logo_word", 288, 288, [filled(DAWN, of(letters)), lined(DAWN, star(144, 96), 1.6), filled(SUN, of(marks))])
