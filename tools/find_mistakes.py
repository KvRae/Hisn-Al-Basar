#!/usr/bin/env python3
"""Cuts out what Hisn's own detectors take for people and faces in pictures without anybody.

Usage: find_mistakes.py nobody.pkl assets_folder out.pkl part parts
Together with clothes and random parts, these are the examples of "nobody" for train_person_model.py.
"""
import io, os, pickle, random, sys
os.environ["TF_CPP_MIN_LOG_LEVEL"] = "3"; os.environ["CUDA_VISIBLE_DEVICES"] = ""
import numpy as np, tensorflow as tf
from PIL import Image

source, assets, out, part, parts = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]), int(sys.argv[5])


def net(name):
    i = tf.lite.Interpreter(os.path.join(assets, name), num_threads=2); i.allocate_tensors()
    a, b = i.get_input_details()[0], i.get_output_details()[0]
    def run(x): i.set_tensor(a["index"], x.astype("f4").reshape(a["shape"])); i.invoke(); return i.get_tensor(b["index"]).ravel().copy()
    return run


bodies, faces = net("bodies.tflite"), net("faces_832x384.tflite")


def find(im, run, w, h, grey, numbers, limit):
    s = min(w / im.width, h / im.height); page = Image.new("RGB", (w, h), (grey,) * 3)
    page.paste(im.resize((max(1, round(im.width * s)), max(1, round(im.height * s))), Image.BILINEAR), (0, 0))
    o = run(np.asarray(page)[:, :, ::-1]).reshape(-1, numbers); at = 0; found = []
    for st in (8, 16, 32):
        cols, n = w // st, (w // st) * (h // st); b = o[at:at + n]; at += n
        score, box = (np.sqrt(np.clip(b[:, 0], 0, 1)), b[:, 1:5]) if numbers == 5 else (b[:, 4] * b[:, 5], b[:, :4])
        for k in np.nonzero(score >= limit)[0]:
            x, y = (k % cols + box[k, 0]) * st, (k // cols + box[k, 1]) * st; a, e = np.exp(box[k, 2]) * st / 2, np.exp(box[k, 3]) * st / 2
            found.append((float(score[k]), (x - a) / s, (y - e) / s, (x + a) / s, (y + e) / s))
    keep = []
    for x in sorted(found, reverse=True):
        def same(y):
            i = max(0, min(x[3], y[3]) - max(x[1], y[1])) * max(0, min(x[4], y[4]) - max(x[2], y[2]))
            return i / ((x[3] - x[1]) * (x[4] - x[2]) + (y[3] - y[1]) * (y[4] - y[2]) - i) > .4
        if not any(map(same, keep)): keep.append(x)
    return keep


rnd = random.Random(part); res = []
for i, things, data in pickle.load(open(source, "rb"))[part::parts]:
    im = Image.open(io.BytesIO(data)).convert("RGB"); W, H = im.size
    boxes = [("body", b[1:]) for b in find(im, bodies, 416, 416, 114, 85, .15)[:3]]
    for s, x0, y0, x1, y1 in find(im, faces, 384, 832, 0, 5, .25)[:2]:
        w, h = x1 - x0, y1 - y0; boxes.append(("face", (x0 - w * .45, y0 - h * .5, x1 + w * .45, y1 + h * .6)))
    boxes += [("thing", (b[0] * W, b[1] * H, b[2] * W, b[3] * H)) for b in things[:2]]
    w, h = rnd.uniform(.2, .8) * W, rnd.uniform(.3, .9) * H; x, y = rnd.uniform(0, W - w), rnd.uniform(0, H - h); boxes.append(("part", (x, y, x + w, y + h)))
    for kind, b in boxes:
        b = [max(0, b[0]), max(0, b[1]), min(W, b[2]), min(H, b[3])]
        if min(b[2] - b[0], b[3] - b[1]) < 30: continue
        c = im.crop([int(v) for v in b]); s = 256 / max(c.size)
        if s < 1: c = c.resize((max(1, int(c.width * s)), max(1, int(c.height * s))), Image.LANCZOS)
        o = io.BytesIO(); c.save(o, "JPEG", quality=88); res.append((i, "Nobody:" + kind, o.getvalue()))
pickle.dump(res, open(out, "wb")); print(part, len(res), {k: sum(r[1].endswith(k) for r in res) for k in ("body", "face", "thing", "part")})
