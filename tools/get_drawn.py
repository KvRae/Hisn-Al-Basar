#!/usr/bin/env python3
"""Cuts drawn people (paintings, cartoons, figures) out of the training part of Open Images V7.

Usage: get_drawn.py folder women men . Needs drawn.pkl of get_drawn_exam.py, whose pictures it leaves alone.
Writes drawn_people.pkl like people.pkl, and drawn_clash.txt: pictures of dolls, sculptures and posters, which
earlier versions learned as "nobody".
"""
import collections, csv, io, os, pickle, random, sys, urllib.request
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
S = os.path.join(sys.argv[1], ""); WOMEN, MEN = map(int, sys.argv[2:4])
names = {r[0]: r[1] for r in csv.reader(open(S + "classes.csv"))}
SEX, LIKE = {"Man", "Woman", "Boy", "Girl"}, {"Doll", "Sculpture", "Poster", "Toy", "Bronze sculpture"}
boxes, clash = collections.defaultdict(list), set()
for r in csv.DictReader(open(S + "box.csv", errors="ignore")):
    n = names.get(r["LabelName"])
    if None in r.values(): continue
    if n in LIKE: clash.add(r["ImageID"])
    if n in SEX and r["IsDepiction"] == "1" and r["IsGroupOf"] == "0": boxes[r["ImageID"]].append((n, *(float(r[k]) for k in ("XMin", "YMin", "XMax", "YMax"))))
gone = set(pickle.load(open(S + "drawn.pkl", "rb"))) | {f.split("_")[1][:-4] for d in ("held", "exam2") for f in os.listdir(S + d)}
rnd = random.Random(6); ids = sorted(i for i in boxes if i not in gone); rnd.shuffle(ids)
women = [i for i in ids if any(b[0] in ("Woman", "Girl") for b in boxes[i])]; rest = set(women); men = [i for i in ids if i not in rest]
print("with women", len(women), "only men", len(men), "clash", len(clash), flush=True)
def cut(i):
    out = []
    try:
        im = Image.open(io.BytesIO(urllib.request.urlopen(f"https://open-images-dataset.s3.amazonaws.com/train/{i}.jpg", timeout=30).read())).convert("RGB")
        for n, *b in sorted(boxes[i], key=lambda b: -(b[3] - b[1]) * (b[4] - b[2]))[:4]:
            c = im.crop([int(v * (im.width, im.height)[k % 2]) for k, v in enumerate(b)])
            if min(c.size) < 48: continue
            c.thumbnail((256, 256), Image.LANCZOS); o = io.BytesIO(); c.save(o, "JPEG", quality=88); out.append((i, n, o.getvalue()))
    except Exception: pass
    return out
rows = []
with ThreadPoolExecutor(24) as ex:
    for k, o in enumerate(ex.map(cut, women[:WOMEN] + men[:MEN])):
        rows += o
        if k % 2000 == 0: print(k, len(rows), flush=True)
pickle.dump(rows, open(S + "drawn_people.pkl", "wb")); open(S + "drawn_clash.txt", "w").write("\n".join(sorted(clash)))
print("done", collections.Counter(r[1] for r in rows), flush=True)
