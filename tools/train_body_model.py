#!/usr/bin/env python3
"""Trains the model that tells whether a body is a woman's or a man's when no face can tell.

Data: people cut out of Open Images V7 (boxes CC BY 4.0, pictures listed as CC BY 2.0),
      https://storage.googleapis.com/openimages/web/index.html
Start: mobilenetv3_large_100.ra_in1k from timm, trained on ImageNet (Apache License 2.0)

Usage: train_body_model.py body.pt epochs held_back.pkl train.pkl

The .pkl files hold (picture id, label, truncated, JPEG) for each person. The model takes 160x160 RGB
pixels in 0..255, the body in the top left corner on grey, and gives the probability of a woman or girl. Many heads
are cut off in training, as in shop photos, so that it learns bodies and clothes and not faces.
"""
import io, math, os, pickle, random, sys, time
import numpy as np, timm, torch
from PIL import Image, ImageEnhance

SIDE, GREY, BATCH = 160, (114, 114, 114), 64
DEVICE = "cuda" if torch.cuda.is_available() else "cpu"
BACKBONE = os.environ.get("BACKBONE", "mobilenetv3_large_100.ra_in1k")
WORKERS = 6 if DEVICE == "cuda" else 3


class BodyModel(torch.nn.Module):
    def __init__(self, pretrained=False):
        super().__init__()
        self.net = timm.create_model(BACKBONE, pretrained=pretrained, num_classes=1, drop_rate=0.2)
        torch.nn.init.zeros_(self.net.classifier.weight); torch.nn.init.zeros_(self.net.classifier.bias)
        self.register_buffer("mean", torch.tensor([0.485, 0.456, 0.406]).view(1, 3, 1, 1) * 255)
        self.register_buffer("std", torch.tensor([0.229, 0.224, 0.225]).view(1, 3, 1, 1) * 255)

    def logits(self, pixels):
        return self.net((pixels - self.mean) / self.std)[:, 0]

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
    im = Image.open(io.BytesIO(data)).convert("RGB")
    if headless: im = im.crop((0, int(im.height * head_height(im)), im.width, im.height))
    return im


def augment(data, r):
    im = load(data, False)
    # A portrait without its head would show nothing.
    body = im.height > 1.3 * im.width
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


class People(torch.utils.data.Dataset):
    def __init__(self, rows, mode): self.rows, self.mode = rows, mode
    def __len__(self): return len(self.rows)
    def __getitem__(self, i):
        _, name, _, data = self.rows[i]
        x = augment(data, random) if self.mode == "train" else fit(load(data, self.mode == "headless"))
        return torch.from_numpy(x.copy()).permute(2, 0, 1).float(), float(name in ("Woman", "Girl"))


def predict(model, rows, mode):
    model.eval(); out = []
    with torch.inference_mode():
        for x, _ in torch.utils.data.DataLoader(People(rows, mode), 128, num_workers=WORKERS): out.append(model(x.to(DEVICE)).cpu())
    return torch.cat(out).numpy()


def report(p, rows):
    w = np.array([r[1] in ("Woman", "Girl") for r in rows])
    s = f"right {((p > .5) == w).mean():.3f} (women {(p[w] > .5).mean():.3f} men {(p[~w] < .5).mean():.3f})"
    for t in (.1, .2, .3): s += f" | <{t}: women left clear {(p[w] < t).mean():.3f}, men left clear {(p[~w] < t).mean():.3f}"
    return s


if __name__ == "__main__":
    out, epochs = sys.argv[1], int(sys.argv[2])
    held = [r for r in pickle.load(open(sys.argv[3], "rb")) if (lambda z: z[1] > 1.5 * z[0])(Image.open(io.BytesIO(r[3])).size)]
    rows = [r for f in sys.argv[4:] for r in pickle.load(open(f, "rb"))]
    torch.set_num_threads(5); random.seed(1); torch.manual_seed(1)
    woman = np.array([r[1] in ("Woman", "Girl") for r in rows])
    print(len(rows), "people,", int(woman.sum()), "women; held back", len(held), flush=True)
    weight = np.where(woman, .5 / woman.mean(), .5 / (1 - woman.mean()))
    model = BodyModel(True).to(DEVICE); ema = BodyModel().to(DEVICE); ema.load_state_dict(model.state_dict())
    n = len(rows); steps = epochs * (n // BATCH); opt = torch.optim.AdamW(model.parameters(), 1e-3, weight_decay=0.02); k = 0; t0 = time.time()
    for e in range(epochs):
        model.train(); total = 0.
        sampler = torch.utils.data.WeightedRandomSampler(weight, n)
        for x, y in torch.utils.data.DataLoader(People(rows, "train"), BATCH, sampler=sampler, num_workers=WORKERS, drop_last=True):
            x, y = x.to(DEVICE), y.to(DEVICE)
            for g in opt.param_groups: g["lr"] = 1e-3 * min(1, (k + 1) / 200) * (0.02 + 0.98 * (1 + math.cos(math.pi * k / steps)) / 2)
            loss = torch.nn.functional.binary_cross_entropy_with_logits(model.logits(x), y.float() * .94 + .03)
            opt.zero_grad(); loss.backward(); torch.nn.utils.clip_grad_norm_(model.parameters(), 2.); opt.step(); k += 1; total += loss.item()
            d = min(.998, (k + 1) / (k + 20))
            with torch.no_grad():
                for a, b in zip(ema.state_dict().values(), model.state_dict().values()):
                    a.copy_(a * d + b * (1 - d) if a.is_floating_point() else b)
        torch.save(ema.state_dict(), out)
        print(f"epoch {e+1} loss {total / (n // BATCH):.3f} {time.time()-t0:.0f}s\n  headless {report(predict(ema, held, 'headless'), held)}\n  whole    {report(predict(ema, held, 'whole'), held)}", flush=True)
