#!/usr/bin/env python3
"""Checks the store texts. Usage: python3 store/check_store.py [merged AndroidManifest.xml]"""
import re
import struct
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LISTING = ROOT / "fastlane/metadata/android"
ANDROID = "{http://schemas.android.com/apk/res/android}"
# The stricter store counts: Google allows 4000 characters, Huawei 8000.
LIMITS = {"title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000}
NEW_FEATURES = 500
BRANDS = ["google", "bing", "youtube", "huawei", "xiaomi", "redmi", "samsung", "apple", "iphone", "ios",
          "play store", "appgallery", "github"]
NOT_GENTLE = ["porn", "nude", "nudity", "nsfw", "xxx", "sex", "sexual", "إباح", "جنس", "عاري", "عري"]
ONLY_DIRECT = ["strong lock", "device admin", "device administrator", "مشرف الجهاز", "القفل القوي"]

problems = []


def has(word, text):
    """Latin words count only as whole words, so that "Bing" isn't found inside another one."""
    text = text.lower()
    return re.search(rf"\b{re.escape(word)}\b", text) if word.isascii() else word in text


def check(name, text, limit, banned):
    size = len(text)
    print(f"{size:5} of {limit:4}  {name}")
    if size == 0:
        problems.append(f"{name} is empty")
    if size > limit:
        problems.append(f"{name} has {size} characters, {limit} are allowed")
    for word in banned:
        if has(word, text):
            problems.append(f"{name} contains “{word}”")


def check_listings():
    code = "1"
    version = ROOT / "version.properties"
    if version.exists():
        code = re.search(r"^VERSION_CODE=(\d+)", version.read_text(), re.M).group(1)
    for language in ("ar", "en-US"):
        for file, limit in {**LIMITS, f"changelogs/{code}.txt": NEW_FEATURES}.items():
            path = LISTING / language / file
            text = path.read_text("utf-8").strip() if path.exists() else ""
            check(f"{language}/{file}", text, limit, BRANDS + NOT_GENTLE + ONLY_DIRECT)


def check_pictures():
    """Huawei takes 3 to 8 screenshots of up to 2 MB, Google up to 8. Sizes are in SCREENSHOTS.md."""
    for language in ("ar", "en-US"):
        images = LISTING / language / "images"
        shots = sorted((images / "phoneScreenshots").glob("*.png"))
        if not 3 <= len(shots) <= 8:
            problems.append(f"{language} has {len(shots)} screenshots, not 3 to 8")
        for path, size in [*((shot, (1080, 1920)) for shot in shots), (images / "featureGraphic.png", (1024, 500))]:
            data = path.read_bytes() if path.exists() else b""
            # Width, height, depth and kind of colour from the header of the PNG; 2 is without transparency.
            if data[16:26] != struct.pack(">IIBB", *size, 8, 2) or len(data) > 2_000_000:
                problems.append(f"{path.relative_to(ROOT)} isn't a PNG of {size[0]} x {size[1]} without transparency, up to 2 MB")
        print(f"{len(shots)} screenshots  {language}")


def check_blocks():
    """Every text to paste says its limit, as in ```text max=500."""
    for path in sorted((ROOT / "store").rglob("*.md")):
        for i, (limit, text) in enumerate(re.findall(r"```text max=(\d+)\n(.*?)\n```", path.read_text("utf-8"), re.S), 1):
            check(f"{path.relative_to(ROOT)} text {i}", text.strip(), int(limit), NOT_GENTLE + ONLY_DIRECT)


def check_buttons():
    """What is quoted as **“…”** must be written like that in the app."""
    strings = ET.parse(ROOT / "app/src/main/res/values-en/strings.xml").getroot()
    known = {"".join(s.itertext()).replace("\\'", "'") for s in strings.iter("string")}
    for path in sorted((ROOT / "store").rglob("*.md")):
        for quote in re.findall(r"\*\*“([^”…]+)”\*\*", path.read_text("utf-8")):
            if quote not in known:
                problems.append(f"{path.relative_to(ROOT)}: the app has no “{quote}”")


def check_permissions(manifests):
    asked, removed = set(), set()
    for manifest in manifests:
        root = ET.parse(manifest).getroot()
        for tag in root.iter("uses-permission"):
            away = tag.get("{http://schemas.android.com/tools}node") == "remove"
            (removed if away else asked).add(tag.get(ANDROID + "name"))
        for tag in root.iter():
            if tag.tag in ("service", "receiver") and (tag.get(ANDROID + "permission") or "").startswith("android.permission.BIND_"):
                asked.add(tag.get(ANDROID + "permission"))
    asked -= removed
    if "android.permission.BIND_DEVICE_ADMIN" in asked:
        problems.append("this is not the store build: it has a device administrator")
    explained = set(re.findall(r"^### (\S+\.\S+)$", (ROOT / "store/huawei/PERMISSIONS.md").read_text("utf-8"), re.M))
    for name in sorted(asked - explained):
        problems.append(f"{name} is not explained in PERMISSIONS.md")
    # AndroidX adds its own permission only while building.
    for name in sorted(explained - asked):
        if len(manifests) == 1 or name.startswith("android."):
            problems.append(f"PERMISSIONS.md explains {name}, which the app doesn't ask for")
    print(f"{len(asked)} permissions compared")


check_listings()
check_pictures()
check_blocks()
check_buttons()
check_permissions(sys.argv[1:2] or [ROOT / "app/src/main/AndroidManifest.xml", ROOT / "sites/src/main/AndroidManifest.xml"])
print("\n".join(f"PROBLEM: {p}" for p in problems) or "No problems found")
sys.exit(bool(problems))
