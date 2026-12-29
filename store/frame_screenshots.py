#!/usr/bin/env python3
"""Puts screenshots of the app into the frames for the stores, and draws Google's feature graphic.

Usage:
  frame_screenshots.py SHOTS Amiri-Bold.ttf ArefRuqaa-Bold.ttf [path/to/chrome]

SHOTS has the folders ar and en-US, each with 1.png, 2.png and so on, as in store/SCREENSHOTS.md. The captions are
below. Needs Chrome and Pillow. Nothing is loaded from the internet.
"""
import concurrent.futures
import html
import io
import math
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
LISTING = ROOT / "fastlane/metadata/android"
STATUS_BAR = 0.036  # of the height of a screenshot, left out
CAPTIONS = {
    "en-US": ["A calmer phone", "What is on your screen stays on your phone", "You choose how strict it is",
              "Blocks sites on the built-in list", "Time to think in a weak moment", "See every permission and why"],
    "ar": ["هاتف أهدأ", "ما على شاشتك يبقى على هاتفك", "أنت تختار درجة التشدد", "يحجب المواقع الموجودة في القائمة",
           "وقت للتفكير في لحظة الضعف", "كل إذن وسببه"],
}
SLOGAN = {"en-US": "A calmer phone starts here", "ar": "بداية أهدأ لهاتفك"}
# The page about sites names search engines further down, and Huawei wants no other brands. It ends before that,
# at this part of the screen's height, and the logo fills the rest.
END = {("en-US", 4): 0.612, ("ar", 4): 0.587}


def star(radius, x, y):
    dent = radius * math.cos(math.pi / 4) / math.cos(math.pi / 8)
    points = [(radius if i % 2 == 0 else dent, i * math.pi / 8) for i in range(16)]
    return "M" + "L".join(f"{x + r * math.cos(a):.2f} {y + r * math.sin(a):.2f}" for r, a in points) + "Z"


def tiles():
    corners = "".join(star(27, x, y) for x in (0, 120) for y in (0, 120))
    return (f'<svg width="100%" height="100%" class="tiles"><pattern id="p" width="120" height="120" '
            f'patternUnits="userSpaceOnUse"><path d="{star(60, 60, 60)}{star(27, 60, 60)}{corners}"/></pattern>'
            '<rect width="100%" height="100%" fill="url(#p)"/></svg>')


def page(language, body, fonts):
    amiri, ruqaa = (Path(font).resolve().as_uri() for font in fonts)
    return f"""<!DOCTYPE html><html lang="{language[:2]}" dir="{'rtl' if language == 'ar' else 'ltr'}"><meta charset="utf-8"><style>
@font-face {{ font-family: Title; src: url({ruqaa if language != 'ar' else amiri}); }}
* {{ margin: 0; box-sizing: border-box; }}
body {{ position: relative; height: 100vh; overflow: hidden; background: #0f2e33; color: #fff3dc; text-align: center; font-family: Title; }}
.tiles {{ position: absolute; inset: 0; fill: none; stroke: #2b5d63; stroke-width: 2; opacity: .55; }}
.glow {{ position: absolute; inset: 0; background: radial-gradient(circle at 50% 62%, #ffb48f55, #0f2e3300 62%); }}
h1 {{ position: absolute; inset: 0 70px auto; height: 360px; display: grid; place-items: center; text-wrap: balance; font-size: 80px; line-height: {1.35 if language == 'ar' else 1.15}; }}
.phone {{ position: absolute; top: 360px; left: 155px; width: 770px; overflow: hidden; border: 6px solid #ffb48f; border-radius: 64px; box-shadow: 0 0 90px #06181b; }}
.phone img {{ display: block; width: 100%; }}
.logo {{ position: absolute; left: 370px; bottom: 90px; width: 340px; mix-blend-mode: lighten; }}
.wide {{ position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; gap: 50px; font-size: 64px; line-height: 1.4; }}
.wide img {{ width: 400px; mix-blend-mode: lighten; }}
.wide p {{ width: 420px; text-align: start; text-wrap: balance; }}
</style>{tiles()}{body}</html>"""


def screen(shot, number, folder):
    """The screenshot without its status bar, and for some pages without their end."""
    picture = Image.open(shot).convert("RGB")
    top, end = round(picture.height * STATUS_BAR), END.get((shot.parent.name, number), 1)
    picture = picture.crop((0, top, picture.width, top + round((picture.height - top) * end)))
    file = Path(folder) / f"{shot.parent.name}-{number}.png"
    picture.save(file)
    return file.as_uri()


def draw(chrome, text, size, out):
    with tempfile.TemporaryDirectory() as folder:
        source, shot = Path(folder) / "page.html", Path(folder) / "shot.png"
        source.write_text(text, "utf-8")
        subprocess.run([chrome, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files",
                        f"--user-data-dir={folder}/profile", f"--window-size={size[0]},{size[1] + 200}",
                        f"--screenshot={shot}", source.as_uri()], check=True, capture_output=True, timeout=60)
        picture = Image.open(io.BytesIO(shot.read_bytes())).convert("RGB").crop((0, 0, *size))
    out.parent.mkdir(parents=True, exist_ok=True)
    picture.save(out, optimize=True)
    return f"{out.relative_to(ROOT)}: {picture.width} x {picture.height}, {out.stat().st_size // 1000} kB"


def main():
    shots, fonts = Path(sys.argv[1]), sys.argv[2:4]
    chrome = sys.argv[4] if len(sys.argv) > 4 else "google-chrome"
    with tempfile.TemporaryDirectory() as folder, concurrent.futures.ThreadPoolExecutor(3) as pool:
        jobs = []
        for language, captions in CAPTIONS.items():
            images = LISTING / language / "images"
            for number, caption in enumerate(captions, 1):
                logo = f'<img class="logo" src="{(images / "icon.png").as_uri()}">' if (language, number) in END else ""
                body = (f'<div class="glow"></div><h1>{html.escape(caption)}</h1><div class="phone">'
                        f'<img src="{screen(shots / language / f"{number}.png", number, folder)}"></div>{logo}')
                text = page(language, body, fonts).replace("100vh", "1920px")
                jobs.append(pool.submit(draw, chrome, text, (1080, 1920), images / "phoneScreenshots" / f"{number}.png"))
            body = f'<div class="wide"><img src="{(images / "icon.png").as_uri()}"><p>{SLOGAN[language]}</p></div>'
            text = page(language, body, fonts).replace("100vh", "500px")
            jobs.append(pool.submit(draw, chrome, text, (1024, 500), images / "featureGraphic.png"))
        for job in jobs:
            print(job.result())


if __name__ == "__main__":
    main()
