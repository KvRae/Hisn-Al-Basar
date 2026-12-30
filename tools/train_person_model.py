#!/usr/bin/env python3
"""Trains the model that looks at a whole person: is this somebody at all, and if so, a woman or a man?

Data: people and things cut out of Open Images V7 (boxes CC BY 4.0, pictures listed as CC BY 2.0),
      https://storage.googleapis.com/openimages/web/index.html
      collected with get_person_pictures.py, get_body_pictures.py, find_mistakes.py, get_more_people.py,
      get_modest.py and cut_modest.py
Start: mobilenetv3_large_100.ra_in1k from timm, trained on ImageNet (Apache License 2.0)

Usage: train_person_model.py person.pt epochs data.pkl...
START=older.pt goes on from an earlier version. EXAM=ids.txt names pictures that must never be trained on.

The .pkl files hold (picture id, label, ..., JPEG). The model takes 160x160 RGB pixels in 0..255, the person in
the top left corner on grey, and gives two probabilities: somebody, and a woman or girl. Many heads are cut off
in training, as in shop photos, and some pictures show only head and shoulders, as around a found face.
"""
import io, math, os, pickle, random, sys, time
import numpy as np, timm, torch
from PIL import Image, ImageEnhance

SIDE, GREY, BATCH = 160, (114, 114, 114), 64
DEVICE = "cuda" if torch.cuda.is_available() else "cpu"
BACKBONE = os.environ.get("BACKBONE", "mobilenetv3_large_100.ra_in1k")
WORKERS = 6 if DEVICE == "cuda" else 3


class PersonModel(torch.nn.Module):
    def __init__(self, pretrained=False):
        super().__init__()
        self.net = timm.create_model(BACKBONE, pretrained=pretrained, num_classes=2, drop_rate=0.2)
        torch.nn.init.zeros_(self.net.classifier.weight); torch.nn.init.zeros_(self.net.classifier.bias)
        self.register_buffer("mean", torch.tensor([0.485, 0.456, 0.406]).view(1, 3, 1, 1) * 255)
        self.register_buffer("std", torch.tensor([0.229, 0.224, 0.225]).view(1, 3, 1, 1) * 255)

    def logits(self, pixels):
        return self.net((pixels - self.mean) / self.std)

    def forward(self, pixels):
        return torch.sigmoid(self.logits(pixels))


def head_height(im):
    """Roughly how much of the box is the head: less of a standing person than of a portrait."""
    return min(0.45, 0.17 * max(1.0, 2.6 * im.width / im.height))


def fit(im):
    """Like the app does it: in the top left corner, scaled without smoothing first."""
    s = SIDE / max(im.size)
    size = (max(1, round(im.width * s)), max(1, round(im.height * s)))
    out = Image.new("RGB", (SIDE, SIDE), GREY)
    out.paste(im.transform(size, Image.EXTENT, (0, 0, *im.size), Image.BILINEAR), (0, 0))
    return np.asarray(out)


def load(data, headless):
    at, size = data
    im = Image.open(io.BytesIO(PICTURES[at:at + size].tobytes())).convert("RGB")
    if headless: im = im.crop((0, int(im.height * head_height(im)), im.width, im.height))
    return im


def augment(data, r):
    im = load(data, False)
    # A portrait without its head would show nothing.
    body = im.height > 1.3 * im.width
    if r.random() < 0.2: im = im.crop((0, 0, im.width, int(im.height * min(1, r.uniform(.5, .9) * im.width / im.height)) or 1)) if im.height > im.width else im; body = False
    top = head_height(im) * r.uniform(0.7, 1.4) if body and r.random() < 0.65 else r.uniform(0, 0.04)
    bottom = r.uniform(0, 0.45) if r.random() < 0.4 else r.uniform(0, 0.04)
    if top + bottom > 0.75: bottom = 0
    l, rr = r.uniform(0, 0.1), r.uniform(0, 0.1)
    im = im.crop((int(im.width * l), int(im.height * top), max(int(im.width * (1 - rr)), int(im.width * l) + 8), max(int(im.height * (1 - bottom)), int(im.height * top) + 8)))
    if r.random() < 0.5: im = im.transpose(Image.FLIP_LEFT_RIGHT)
    if r.random() < 0.35:
        s = r.uniform(0.15, 0.6); im = im.resize((max(8, int(im.width * s)), max(8, int(im.height * s))), Image.BILINEAR)
    for e in (ImageEnhance.Brightness, ImageEnhance.Contrast, ImageEnhance.Color):
        if r.random() < 0.5: im = e(im).enhance(r.uniform(0.6, 1.4))
    if r.random() < 0.1: im = im.convert("L").convert("RGB")
    return fit(im)


def nobody(row): return row[1].startswith("Nobody")


def often(row):
    """How often to show an example: boys, long robes and veils are rare in the data."""
    if isinstance(row[2], dict): return 8. if row[2]["covered"] else 2.
    return 2. if row[1] == "Boy" else 1.


class People(torch.utils.data.Dataset):
    def __init__(self, rows, mode): self.rows, self.mode = rows, mode
    def __len__(self): return len(self.rows)
    def __getitem__(self, i):
        row = self.rows[i]
        x = augment(row[-1], random) if self.mode == "train" else fit(load(row[-1], self.mode == "headless" and not nobody(row)))
        return torch.from_numpy(x.copy()).permute(2, 0, 1).float(), float(not nobody(row)), float(row[1] in ("Woman", "Girl"))


def report(model, rows, mode):
    model.eval(); out = []
    with torch.inference_mode():
        for x, *_ in torch.utils.data.DataLoader(People(rows, mode), 128, num_workers=WORKERS): out.append(model(x.to(DEVICE)).cpu())
    p = torch.cat(out).numpy(); someone = np.array([not nobody(r) for r in rows]); w = np.array([r[1] in ("Woman", "Girl") for r in rows]); m = someone & ~w
    return f"people kept {(p[someone, 0] > .5).mean():.3f}, nobody seen {(p[~someone, 0] < .5).mean():.3f} | women right {(p[w, 1] > .5).mean():.3f} men right {(p[m, 1] < .5).mean():.3f}"


if __name__ == "__main__":
    out, epochs = sys.argv[1], int(sys.argv[2])
    # The pictures stay in one file on disk: copies in every worker would need too much memory.
    rows = []; exam = set(open(os.environ["EXAM"]).read().split()) if "EXAM" in os.environ else set(); left = 0
    with open(out + ".pictures", "wb") as f:
        for name in sys.argv[3:]:
            for r in pickle.load(open(name, "rb")):
                if r[0] in exam: left += 1; continue
                rows.append((r[0], r[1], r[2] if len(r) > 3 else None, (f.tell(), len(r[-1])))); f.write(r[-1])
    print("left out, they are in an exam:", left, flush=True)
    PICTURES = np.memmap(out + ".pictures", mode="r")
    torch.set_num_threads(5); random.seed(1); torch.manual_seed(1)
    # Whole pictures are held back, so that nobody is in both parts.
    late = lambda r: int(r[0][-2:], 16) < 8
    held = [r for r in rows if late(r)]; rows = [r for r in rows if not late(r)]
    kind = np.array([2 if nobody(r) else int(r[1] in ("Woman", "Girl")) for r in rows]); rare = np.array([often(r) for r in rows])
    print(len(rows), "examples: men, women, nobody", np.bincount(kind), "held back", len(held), flush=True)
    weight = rare * (np.array([.36, .37, .27]) / np.bincount(kind, rare))[kind]
    model = PersonModel("START" not in os.environ).to(DEVICE)
    if "START" in os.environ: model.load_state_dict(torch.load(os.environ["START"], map_location=DEVICE))
    top = 4e-4 if "START" in os.environ else 1e-3
    ema = PersonModel().to(DEVICE); ema.load_state_dict(model.state_dict())
    n = min(len(rows), 150_000); steps = epochs * (n // BATCH); opt = torch.optim.AdamW(model.parameters(), 1e-3, weight_decay=0.02); k = 0; t0 = time.time()
    for e in range(epochs):
        model.train(); total = 0.
        sampler = torch.utils.data.WeightedRandomSampler(weight, n)
        for x, s, y in torch.utils.data.DataLoader(People(rows, "train"), BATCH, sampler=sampler, num_workers=WORKERS, drop_last=True):
            x, s, y = x.to(DEVICE, non_blocking=True), s.to(DEVICE).float(), y.to(DEVICE).float()
            for g in opt.param_groups: g["lr"] = top * min(1, (k + 1) / 200) * (0.02 + 0.98 * (1 + math.cos(math.pi * k / steps)) / 2)
            bce = torch.nn.functional.binary_cross_entropy_with_logits; o = model.logits(x)
            loss = bce(o[:, 0], s * .96 + .02) + (bce(o[:, 1], y * .94 + .03, reduction='none') * s).sum() / s.sum()
            opt.zero_grad(); loss.backward(); torch.nn.utils.clip_grad_norm_(model.parameters(), 2.); opt.step(); k += 1; total += loss.item()
            d = min(.998, (k + 1) / (k + 20))
            with torch.no_grad():
                for a, b in zip(ema.state_dict().values(), model.state_dict().values()):
                    a.copy_(a * d + b * (1 - d) if a.is_floating_point() else b)
        torch.save(ema.state_dict(), out)
        print(f"epoch {e+1} loss {total / (n // BATCH):.3f} {time.time()-t0:.0f}s\n  headless {report(ema, held, 'headless')}\n  whole    {report(ema, held, 'whole')}", flush=True)
