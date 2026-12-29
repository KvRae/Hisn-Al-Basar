#!/usr/bin/env python3
"""Gets the pictures for train_person_model.py from the training part of Open Images V7.

Usage: get_person_pictures.py folder people nobody held_back

The folder needs classes.csv, box.csv and lab.csv: the first part of oidv6-train-annotations-bbox.csv and
train-annotations-human-imagelabels-boxable.csv. Writes people.pkl with (picture id, label, JPEG) for each
person, nobody.pkl with (picture id, boxes of clothes and things, JPEG) for pictures in which somebody
checked that there is no person, and whole pictures into held/, which must never be trained on.
"""
import collections, csv, io, os, pickle, random, sys, urllib.request
from concurrent.futures import ThreadPoolExecutor
from PIL import Image

S = os.path.join(sys.argv[1], ""); PEOPLE, NOBODY, HELD = map(int, sys.argv[2:5])
names = {r[0]: r[1] for r in csv.reader(open(S + "classes.csv"))}
SEX = {"Man", "Woman", "Boy", "Girl"}
HUMAN = SEX | {"Person"} | {n for n in names.values() if n.startswith("Human ")}
WORN = {"Clothing", "Dress", "Shirt", "Jeans", "Jacket", "Suit", "Coat", "Trousers", "Skirt", "Towel", "Scarf", "Swimwear", "Shorts", "Sock", "Tie", "Curtain", "Bed", "Pillow", "Handbag", "Hat", "Footwear", "Glove", "Doll", "Toy", "Sculpture", "Teddy bear", "Backpack", "Couch", "Brassiere", "Miniskirt", "Fashion accessory", "Umbrella", "Poster"}


def rows(name):
    with open(S + name, errors="ignore") as f:
        for r in csv.DictReader(f):
            if None not in r.values(): yield r


sexed, things, human = collections.defaultdict(list), collections.defaultdict(list), set()
for r in rows("box.csv"):
    n, i = names.get(r["LabelName"]), r["ImageID"]
    if n in HUMAN: human.add(i)
    try: b = tuple(float(r[k]) for k in ("XMin", "YMin", "XMax", "YMax"))
    except ValueError: continue
    if n in SEX and r["IsGroupOf"] == "0" and r["IsDepiction"] == "0": sexed[i].append((n, *b))
    if n in WORN: things[i].append((n, *b))
said = collections.defaultdict(dict)
for r in rows("lab.csv"):
    n = names.get(r["LabelName"])
    if n in HUMAN: said[r["ImageID"]][n] = r["Confidence"]
empty = [i for i, l in said.items() if i not in human and not any(c == "1" for c in l.values()) and (l.get("Person") == "0" or (l.get("Man") == "0" and l.get("Woman") == "0"))]
rnd = random.Random(1)
women = sorted(i for i, b in sexed.items() if {x[0] for x in b} <= {"Woman", "Girl"}); men = sorted(i for i, b in sexed.items() if {x[0] for x in b} <= {"Man", "Boy"}); both = sorted(set(sexed) - set(women) - set(men))
worn = sorted(i for i in empty if things.get(i)); rest = sorted(i for i in empty if not things.get(i))
for l in (women, men, both, worn, rest): rnd.shuffle(l)
print("women", len(women), "men", len(men), "both", len(both), "clothes or toys but nobody", len(worn), "nothing like it", len(rest), flush=True)


def large(ids, n):
    return [i for i in ids if any(b[4] - b[2] > .35 for b in sexed[i])][:n]


held = {"man": large(men, HELD), "woman": large(women, HELD), "cloth": worn[:HELD], "none": rest[:HELD // 2]}
gone = {i for l in held.values() for i in l}
fresh = lambda l: [i for i in l if i not in gone]
take = fresh(women)[:PEOPLE * 9 // 20] + fresh(men)[:PEOPLE * 8 // 20] + fresh(both)[:PEOPLE * 3 // 20]


def picture(i):
    d = urllib.request.urlopen(f"https://open-images-dataset.s3.amazonaws.com/train/{i}.jpg", timeout=30).read()
    return d, Image.open(io.BytesIO(d)).convert("RGB")


def jpeg(im, side):
    s = side / max(im.size)
    if s < 1: im = im.resize((max(1, int(im.width * s)), max(1, int(im.height * s))), Image.LANCZOS)
    o = io.BytesIO(); im.save(o, "JPEG", quality=88); return o.getvalue()


def person(i):
    out = []
    try:
        _, im = picture(i)
        for n, *b in sorted(sexed[i], key=lambda b: -(b[3] - b[1]) * (b[4] - b[2]))[:4]:
            b = [v * (im.width, im.height)[k % 2] for k, v in enumerate(b)]
            if min(b[2] - b[0], b[3] - b[1]) >= 60: out.append((i, n, jpeg(im.crop([int(v) for v in b]), 256)))
    except Exception: pass
    return out


def nobody(i):
    try: return [(i, [b[1:] for b in things.get(i, [])][:4], jpeg(picture(i)[1], 640))]
    except Exception: return []


def keep(a):
    try: open(S + f"held/{a[0]}_{a[1]}.jpg", "wb").write(jpeg(picture(a[1])[1], 1024)); return [1]
    except Exception: return []


def run(what, ids, name):
    if os.path.exists(S + name + ".pkl") or name == "held" and len(os.listdir(S + "held")) >= len(ids):
        return print(name, "is there already", flush=True)
    out = []
    with ThreadPoolExecutor(32) as ex:
        for k, o in enumerate(ex.map(what, ids)):
            out += o
            if k % 4000 == 0: print(name, k, len(out), flush=True)
    if name != "held": pickle.dump(out, open(S + name + ".pkl", "wb"))
    print(name, "done", len(out), flush=True)


os.makedirs(S + "held", exist_ok=True)
run(keep, [(g, i) for g, l in held.items() for i in l], "held")
run(nobody, fresh(worn)[:NOBODY * 2 // 3] + fresh(rest)[:NOBODY // 3], "nobody")
run(person, take, "people")
