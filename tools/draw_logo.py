#!/usr/bin/env python3
"""Draws Faraj's logo from the Rakkas font: the letter for the icon, the whole word for the splash.

Usage:
  pip install fonttools uharfbuzz
  draw_logo.py Rakkas-Regular.ttf app/src/main/res/drawable

Rakkas: https://github.com/zeynepakay/Rakkas, SIL Open Font License 1.1
"""
import sys
from pathlib import Path

import uharfbuzz as hb
from fontTools.pens.areaPen import AreaPen
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

FONT, OUT = sys.argv[1], Path(sys.argv[2])
LETTER, WORD = "\u0641", "\u0641\u064e\u0631\u064e\u062c"  # always with vowels, see values/strings.xml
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


def write(name, size, dp, paths):
    body = "".join(f'    <path\n        android:fillColor="{c}"\n        android:pathData="{d}" />\n' for c, d in paths)
    (OUT / f"{name}.xml").write_text(
        f'<!-- Made by tools/draw_logo.py from the Rakkas font. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{dp}dp"\n    android:height="{dp}dp"\n'
        f'    android:viewportWidth="{size}"\n    android:viewportHeight="{size}">\n{body}</vector>\n')


DAWN, SUN = "#FFB48F", "#FFF3DC"
letter = contours(LETTER)
dot = max(letter, key=lambda c: bounds([c])[1])  # the highest outline; it is the sun of the logo
rest = [c for c in letter if c is not dot]
of = path(letter, 108, 46)
write("ic_launcher_foreground", 108, 108, [(DAWN, of(rest)), (SUN, of([dot]))])
write("ic_launcher_monochrome", 108, 108, [("#000000", of(letter))])
write("ic_faraj", 24, 24, [("#FF000000", path(letter, 24, 20)(letter))])

word = contours(WORD)
# Dots and vowels are small and filled; a small outline that turns the other way is a hole.
marks = [c for c in word if 0 < abs(area(c)) < 30_000 and area(c) * area(max(word, key=lambda o: abs(area(o)))) > 0]
of = path(word, 288, 138)
write("logo_word", 288, 288, [(DAWN, of([c for c in word if c not in marks])), (SUN, of(marks))])
