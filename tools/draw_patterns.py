#!/usr/bin/env python3
"""Turns the Andalusian tiles of the website into drawables, so that both show the same ones.

Usage: draw_patterns.py WEBSITE/site/assets/img app/src/main/res/drawable
"""
import re
import sys
from pathlib import Path

SOURCE, OUT = map(Path, sys.argv[1:3])
WIDTH_DP = {"zellij": 120, "sebka": 60, "birds": 72}

for name, width in WIDTH_DP.items():
    svg = (SOURCE / f"{name}.svg").read_text("utf-8")
    w, h = map(float, re.search(r'viewBox="0 0 ([\d.]+) ([\d.]+)"', svg).groups())
    path, line = re.search(r' d="([^"]+)"', svg)[1], re.search(r'stroke-width="([\d.]+)"', svg)[1]
    (OUT / f"tiles_{name}.xml").write_text(f"""<!-- Drawn by tools/draw_patterns.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{width}dp" android:height="{width * h / w:.2f}dp"
    android:viewportWidth="{w:g}" android:viewportHeight="{h:g}">
    <path android:strokeColor="#FF000000" android:strokeWidth="{line}" android:pathData="{path}" />
</vector>
""", "utf-8")
