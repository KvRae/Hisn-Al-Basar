#!/usr/bin/env python3
"""Whole pictures of drawn people (paintings, cartoons, figures) from Open Images V7, for an exam. Never train on them.

Usage: get_drawn_exam.py folder women men . The folder is the one of get_person_pictures.py; writes drawn/ in it.
"""
import collections, csv, io, os, pickle, random, sys, urllib.request
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
S = os.path.join(sys.argv[1], ""); want = dict(zip(("drawnwoman", "drawnman"), map(int, sys.argv[2:4])))
names = {r[0]: r[1] for r in csv.reader(open(S + "classes.csv"))}
who = {"Woman": "drawnwoman", "Girl": "drawnwoman", "Man": "drawnman", "Boy": "drawnman"}
every, large = collections.defaultdict(set), collections.defaultdict(list)
for r in csv.DictReader(open(S + "box.csv", errors="ignore")):
    n = names.get(r["LabelName"])
    if None in r.values() or n not in who and n != "Person": continue
    every[r["ImageID"]].add((who.get(n, "person"), r["IsDepiction"]))
    if n in who and r["IsDepiction"] == "1" and r["IsGroupOf"] == "0" and float(r["YMax"]) - float(r["YMin"]) > .3:
        large[r["ImageID"]].append((who[n], *(float(r[k]) for k in ("XMin", "YMin", "XMax", "YMax"))))
gone = {r[0] for f in ("people.pkl", "more.pkl") for r in pickle.load(open(S + f, "rb"))}
gone |= {f.split("_")[1][:-4] for d in ("held", "exam2") for f in os.listdir(S + d)}
rnd = random.Random(5); take = []
for g, n in want.items():
    # Only drawn people, and only of one kind, so that a blur can't be for somebody else.
    l = sorted(i for i, b in large.items() if i not in gone and every[i] <= {(g, "1"), ("person", "1")} and b)
    print(g, len(l)); rnd.shuffle(l); take += [(g, i) for i in l[:n]]
os.makedirs(S + "drawn", exist_ok=True)
def keep(a):
    try:
        im = Image.open(io.BytesIO(urllib.request.urlopen(f"https://open-images-dataset.s3.amazonaws.com/train/{a[1]}.jpg", timeout=20).read())).convert("RGB")
        im.thumbnail((1024, 1024), Image.LANCZOS); im.save(S + f"drawn/{a[0]}_{a[1]}.jpg", quality=88); return 1
    except Exception: return 0
with ThreadPoolExecutor(32) as ex: print("saved", sum(ex.map(keep, take)), "of", len(take))
pickle.dump({i: large[i] for _, i in take}, open(S + "drawn.pkl", "wb"))
