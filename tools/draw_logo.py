#!/usr/bin/env python3
"""Draws Hisn's logo from the Noto Nastaliq Urdu font: the letter for the icon, the whole name for the splash.

Usage:
  pip install fonttools uharfbuzz skia-pathops
  draw_logo.py NotoNastaliqUrdu-Bold.ttf app/src/main/res/drawable

Noto Nastaliq Urdu: https://github.com/notofonts/nastaliq, SIL Open Font License 1.1
"""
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
SECOND, SIDE, RISE = 0.66, 0.68, 0.3  # the second line against the first: size, middle from the left, and overlap
# The icon is sad, the letter that both words share. Its loop has the shape of an eye.
LETTER, WORDS = "\u0635", ("\u062d\u0635\u0646", "\u0627\u0644\u0628\u0635\u0631")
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


def write(name, size, dp, paths):
    body = "".join(f'    <path\n        android:fillColor="{c}"\n        android:pathData="{d}" />\n' for c, d in paths)
    (OUT / f"{name}.xml").write_text(
        f'<!-- Made by tools/draw_logo.py from the Noto Nastaliq Urdu font. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{dp}dp"\n    android:height="{dp}dp"\n'
        f'    android:viewportWidth="{size}"\n    android:viewportHeight="{size}">\n{body}</vector>\n')


DAWN, SUN = "#FFB48F", "#FFF3DC"
letter = contours(LETTER)
of = path(letter, 108, 46)
write("ic_launcher_foreground", 108, 108, [(DAWN, of(letter))])
write("ic_launcher_monochrome", 108, 108, [("#000000", of(letter))])
write("ic_hisn", 24, 24, [("#FF000000", path(letter, 24, 20)(letter))])


def moved(shapes, k, x, y):
    """The same shapes, scaled by k, with the middle at x and the top at y."""
    left, _, right, high = bounds(shapes)
    dx, dy = x - k * (left + right) / 2, y - k * high
    return [((k * a, k * b, k * c, k * d, k * e + dx, k * f + dy), steps) for (a, b, c, d, e, f), steps in shapes]


# Two lines: the fort is large, and what it guards stands in its shelter, in the free space at the lower right.
first, second = map(contours, WORDS)
left, low, right, high = bounds(first)
second = moved(second, SECOND, left + SIDE * (right - left), low + RISE * (high - low))
name = first + second
# The dots are the sun of the logo. They are small and filled; a small outline that turns the other way is a hole.
largest = area(max(name, key=lambda o: abs(area(o))))
marks = [c for c in name if 0 < abs(area(c)) < 0.03 * font["head"].unitsPerEm ** 2 and area(c) * largest > 0]
of = path(name, 288, 160)
write("logo_word", 288, 288, [(DAWN, of(joined([c for c in name if c not in marks]))), (SUN, of(marks))])
