#!/usr/bin/env python3
"""Makes the silent videos: the one for the stores, the guide for the website, and the reviewer's recording.

Usage:
  make_videos.py SHOTS OUT Amiri-Bold.ttf ArefRuqaa-Bold.ttf path/to/ffmpeg [name ...]

SHOTS has plain screenshots in the folders ar and en (the direct version) and sar and sen (the store version), each
of the first two with taps.json: where the finger was on each picture. rev has rev.mp4, a recording of the store
version, and log.json with the time of each caption. The words are in video_scenes.py. No video has a sound track.
Needs Chrome, Pillow, NumPy and an ffmpeg with x264.
"""
import concurrent.futures
import html
import json
import math
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

from frame_screenshots import LISTING, page
from video_scenes import GUIDE, REVIEW_CUT, STORE

SIZE, FPS = (720, 1280), 30
SCALE = SIZE[0] / 1080  # the pages are drawn for a width of 1080
PHONE = (round(161 * SCALE), round(366 * SCALE), round(758 * SCALE), round(1450 * SCALE))  # x, y, width, height
STATUS_BAR = 0.036  # of the height of a screenshot, left out
FADE, TAP = 0.35, 0.7  # seconds
DAWN = (255, 180, 143)


def background(language, caption, step, fonts, chrome, logo=False):
    """The wall, the frame of the phone and the caption, with an empty phone. Or a page with the logo."""
    icon = (LISTING / ("ar" if language == "ar" else "en-US") / "images/icon.png").as_uri()
    text = html.escape(caption).replace("\n", "<br>")
    if logo:
        body = (f'<div class="glow"></div><img src="{icon}" style="position:absolute;left:290px;top:420px;width:500px;'
                f'mix-blend-mode:lighten"><h1 style="top:1000px;height:520px;font-size:76px">{text}</h1>')
    else:
        number = f'<div style="position:absolute;top:34px;width:100%;font-size:40px;color:#ffb48f">{step}</div>' if step else ""
        body = (f'<div class="glow"></div>{number}<h1 style="top:{70 if step else 0}px;height:{290 if step else 360}px;'
                f'inset-inline:60px;font-size:58px">{text}</h1><div class="phone" style="height:1462px"></div>')
    source = page("ar" if language == "ar" else "en-US", body, fonts).replace("100vh", "1920px")
    with tempfile.TemporaryDirectory() as folder:
        file, shot = Path(folder) / "page.html", Path(folder) / "shot.png"
        file.write_text(source, "utf-8")
        subprocess.run([chrome, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files",
                        f"--user-data-dir={folder}/profile", "--window-size=1080,2120", f"--screenshot={shot}",
                        file.as_uri()], check=True, capture_output=True, timeout=60)
        return Image.open(shot).convert("RGB").crop((0, 0, 1080, 1920)).resize(SIZE, Image.LANCZOS)


def corners():
    mask = Image.new("L", (PHONE[2] * 4, PHONE[3] * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, PHONE[2] * 4 - 1, PHONE[3] * 4 - 1), 58 * SCALE * 4, fill=255)
    return mask.resize(PHONE[2:], Image.LANCZOS)


def put(ground, file, mask):
    picture = Image.open(file).convert("RGB")
    picture = picture.crop((0, round(picture.height * STATUS_BAR), picture.width, picture.height))
    height = round(picture.height * PHONE[2] / picture.width)
    picture = picture.resize((PHONE[2], height), Image.LANCZOS).crop((0, 0, *PHONE[2:]))
    out = ground.copy()
    out.paste(picture, PHONE[:2], mask)
    return out


def finger(frame, tap, part):
    """A soft dot that comes down on [tap], and a ring that spreads from there. [part]: 0 to 1."""
    x = PHONE[0] + tap[0] / 1080 * PHONE[2]
    y = PHONE[1] + (tap[1] - 2145 * STATUS_BAR) / 1080 * PHONE[2]
    layer = Image.new("RGBA", frame.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    size = 24 - 7 * math.sin(math.pi * min(1, part * 1.6))
    draw.ellipse((x - size, y - size, x + size, y + size), fill=(*DAWN, round(190 * min(1, part * 5))), outline=(16, 38, 42, 200), width=2)
    if part > .45:
        spread = (part - .45) / .55
        ring = 20 + 34 * spread
        draw.ellipse((x - ring, y - ring, x + ring, y + ring), outline=(*DAWN, round(255 * (1 - spread))), width=5)
    return Image.alpha_composite(frame.convert("RGBA"), layer).convert("RGB")


class Film:
    def __init__(self, ffmpeg, out):
        out.parent.mkdir(parents=True, exist_ok=True)
        self.out, self.last, self.frames = out, None, 0
        self.pipe = subprocess.Popen(
            [ffmpeg, "-hide_banner", "-loglevel", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "%dx%d" % SIZE,
             "-r", str(FPS), "-i", "-", "-an", "-c:v", "libx264", "-preset", "medium", "-crf", "23", "-tune", "animation",
             "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(out)], stdin=subprocess.PIPE)

    def show(self, frame, seconds):
        data = frame.tobytes()
        for _ in range(round(seconds * FPS)):
            self.pipe.stdin.write(data)
            self.frames += 1
        self.last = frame

    def fade_to(self, frame):
        if self.last is not None:
            old, new = (np.asarray(f, np.float32) for f in (self.last, frame))
            count = round(FADE * FPS)
            for i in range(1, count):
                part = i / count
                part = part * part * (3 - 2 * part)
                self.pipe.stdin.write((old + (new - old) * part).round().astype(np.uint8).tobytes())
                self.frames += 1
        self.last = frame

    def tap(self, tap):
        still = self.last
        for i in range(round(TAP * FPS)):
            self.show(finger(still, tap, i / (TAP * FPS)), 1 / FPS)

    def end(self):
        self.pipe.stdin.close()
        if self.pipe.wait():
            raise SystemExit("ffmpeg failed")
        return f"{self.out.name}: {self.frames / FPS:.0f} s, {self.out.stat().st_size // 1000} kB"


def film(name, scenes, language, shots, folders, out, fonts, ffmpeg, chrome="google-chrome"):
    mask = corners()
    taps = json.loads((shots / language / "taps.json").read_text())
    steps = sum(1 for s in scenes if s.get("step"))
    number, pages = 0, []
    for scene in scenes:
        number += bool(scene.get("step"))
        step = f"{number} {'من' if language == 'ar' else 'of'} {steps}" if scene.get("step") else ""
        pages.append((scene, step))
    with concurrent.futures.ThreadPoolExecutor(3) as pool:
        grounds = list(pool.map(lambda p: background(language, p[0][language], p[1], fonts, chrome, "shots" not in p[0]), pages))
    video = Film(ffmpeg, out / f"{name}-{language}.mp4")
    for (scene, _), ground in zip(pages, grounds):
        reading = max(3.0, len(scene[language]) / 15 + 1.2)
        if "shots" not in scene:
            video.fade_to(ground)
            video.show(ground, reading)
            continue
        each = max(scene.get("least", 1.4), reading / len(scene["shots"]))
        for shot in scene["shots"]:
            shot, _, spot = shot.partition("@")
            file = next(f for f in (shots / folder / f"{shot}.png" for folder in folders) if f.exists())
            frame = put(ground, file, mask)
            video.fade_to(frame)
            tap = taps.get(spot) if spot else None
            video.show(frame, each - (TAP if tap else 0))
            if tap:
                video.tap(tap)
                video.last = frame
    return video.end()


def review(shots, out, fonts, ffmpeg, chrome="google-chrome"):
    """The recording as it is, inside the frame, with a caption for each part. Only [REVIEW_CUT] is left out."""
    log = json.loads((shots / "rev/log.json").read_text())
    parts = []
    for (start, caption), (end, _) in zip(log, log[1:]):
        for a, b in ((start, min(end, REVIEW_CUT[0])), (max(start, REVIEW_CUT[1]), end)):
            if b > a:
                parts.append((a, b, caption))
    x, y, width, height = PHONE
    encode = ["-an", "-c:v", "libx264", "-threads", "2", "-pix_fmt", "yuv420p", "-r", str(FPS)]
    with tempfile.TemporaryDirectory() as folder, concurrent.futures.ThreadPoolExecutor(3) as pool:
        folder = Path(folder)

        def run(*arguments):
            subprocess.run([ffmpeg, "-hide_banner", "-loglevel", "error", "-nostdin", "-y", *map(str, arguments)], check=True)

        # A recording has no new pictures while the screen is still, so it is made even first. Then it can be cut.
        run("-i", shots / "rev/rev.mp4", "-vf", f"fps={FPS}:start_time=0,crop=iw:ih*{1 - STATUS_BAR}:0:ih*{STATUS_BAR},"
            f"scale={width + 1}:{height + 1}", *encode, "-preset", "veryfast", "-crf", "12", folder / "even.mp4")
        corners().save(folder / "mask.png")

        def part(job):
            i, (start, end, caption) = job
            background("en", caption, "", fonts, chrome).save(folder / f"{i}.png")
            still = f"loop=-1:1,setpts=N/{FPS}/TB"
            run("-ss", start, "-t", end - start, "-i", folder / "even.mp4", "-i", folder / f"{i}.png", "-i", folder / "mask.png",
                "-filter_complex", f"[0:v]format=rgba,crop={width}:{height}:0:0[p];[2:v]format=gray,{still}[m];[p][m]alphamerge[phone];"
                f"[1:v]{still}[wall];[wall][phone]overlay={x}:{y}:shortest=1[v]", "-map", "[v]", "-t", end - start, *encode,
                "-preset", "medium", "-crf", "23", folder / f"{i}.mp4")

        list(pool.map(part, enumerate(parts)))
        (folder / "list.txt").write_text("".join(f"file '{folder / f'{i}.mp4'}'\n" for i in range(len(parts))))
        target = out / "review-en.mp4"
        target.parent.mkdir(parents=True, exist_ok=True)
        run("-f", "concat", "-safe", "0", "-i", folder / "list.txt", "-c", "copy", "-movflags", "+faststart", target)
    return f"{target.name}: {sum(b - a for a, b, _ in parts):.0f} s, {target.stat().st_size // 1000} kB"


def main():
    shots, out, fonts, ffmpeg, wanted = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3:5], sys.argv[5], sys.argv[6:]
    jobs = {f"{name}-{language}": (film, name, scenes, language, shots, [f for f in (prefix + language, language) if f], out, fonts, ffmpeg)
            for name, scenes, prefix in (("store", STORE, "s"), ("guide", GUIDE, "")) for language in ("ar", "en")}
    jobs["review-en"] = (review, shots, out, fonts, ffmpeg)
    with concurrent.futures.ProcessPoolExecutor(3) as pool:
        for result in [pool.submit(*job) for name, job in jobs.items() if not wanted or name in wanted]:
            print(result.result(), flush=True)


if __name__ == "__main__":
    main()
