#!/usr/bin/env python3
"""Trains the model that tells whether a face is a woman's or a man's.

Data: FairFace with margin 1.25, https://huggingface.co/datasets/HuggingFaceM4/FairFace (CC BY 4.0)
Start: mobilenetv3_small_100.lamb_in1k from timm, trained on ImageNet (Apache License 2.0)

Usage:
  pip install torch timm pyarrow pillow
  tools/train_gender_model.py gender.pt epochs train-*.parquet
  (then tools/convert_gender_model.py turns gender.pt into the .tflite file)

The weights and measured results are in the private repository KvRae/hisn-al-basar-models.

The model takes 128x128 RGB pixels in 0..255 that show a square around the face, twice as large as
the face itself (1.3 times the box from YuNet), and gives the probability of a woman.
"""
import io
import math
import random
import sys
import time

import numpy as np
import pyarrow.parquet as parquet
import timm
import torch
from PIL import Image, ImageDraw, ImageEnhance

SIDE = 128
STORED = 176
STORED_FACES = 2.75  # width of a stored picture, in faces; the source shows 3.5
BATCH = 64
HELD_BACK = 2000


class GenderModel(torch.nn.Module):
    def __init__(self, pretrained=False):
        super().__init__()
        self.net = timm.create_model(
            "mobilenetv3_small_100.lamb_in1k", pretrained=pretrained, num_classes=1, drop_rate=0.2)
        # Random weights would turn the large features into wild guesses that take long to unlearn.
        torch.nn.init.zeros_(self.net.classifier.weight)
        torch.nn.init.zeros_(self.net.classifier.bias)
        self.register_buffer("mean", torch.tensor([0.485, 0.456, 0.406]).view(1, 3, 1, 1) * 255)
        self.register_buffer("std", torch.tensor([0.229, 0.224, 0.225]).view(1, 3, 1, 1) * 255)

    def logits(self, pixels):
        return self.net((pixels - self.mean) / self.std)[:, 0]

    def forward(self, pixels):
        return torch.sigmoid(self.logits(pixels))


def crop(image, faces, dx=0.0, dy=0.0):
    half = faces / STORED_FACES / 2
    box = [(0.5 + d) * image.width for d in (dx - half, dy - half, dx + half, dy + half)]
    return image.transform((SIDE, SIDE), Image.EXTENT, box, Image.BILINEAR)


def like_on_screen(image):
    """Makes a picture look like the ones on a phone: small, dark, off-centre or cut to a circle."""
    chance = random.random
    image = crop(image, random.uniform(1.5, 2.6), random.uniform(-0.06, 0.06), random.uniform(-0.06, 0.06))
    if chance() < 0.5:
        image = image.transpose(Image.FLIP_LEFT_RIGHT)
    if chance() < 0.5:
        small = random.randint(28, SIDE)
        image = image.resize((small, small), Image.BOX).resize((SIDE, SIDE), Image.BILINEAR)
    image = ImageEnhance.Brightness(image).enhance(random.uniform(0.6, 1.3))
    image = ImageEnhance.Contrast(image).enhance(random.uniform(0.6, 1.4))
    if chance() < 0.2:
        image = image.convert("L").convert("RGB")
    if chance() < 0.3:
        circle = Image.new("L", image.size, 0)
        edge = SIDE / 2 * (1 - random.uniform(0.6, 1.1))
        ImageDraw.Draw(circle).ellipse((edge, edge, SIDE - edge, SIDE - edge), fill=255)
        around = random.randint(0, 255)
        image = Image.composite(image, Image.new("RGB", image.size, (around,) * 3), circle)
    return image


class Faces(torch.utils.data.Dataset):
    def __init__(self, pictures, women, training):
        self.pictures, self.women, self.training = pictures, women, training

    def __len__(self):
        return len(self.pictures)

    def __getitem__(self, i):
        image = Image.open(io.BytesIO(self.pictures[i]))
        image = like_on_screen(image) if self.training else crop(image, 2.0)
        return torch.from_numpy(np.array(image)).permute(2, 0, 1), self.women[i]


def load(paths):
    pictures, women = [], []
    for path in paths:
        for batch in parquet.ParquetFile(path).iter_batches(256, columns=["image", "gender"]):
            for row in batch.to_pylist():
                image = Image.open(io.BytesIO(row["image"]["bytes"])).convert("RGB")
                edge = image.width * (1 - STORED_FACES / 3.5) / 2
                box = (edge, edge, image.width - edge, image.height - edge)
                out = io.BytesIO()
                image.resize((STORED, STORED), Image.BILINEAR, box).save(out, "JPEG", quality=92)
                pictures.append(out.getvalue())
                women.append(float(row["gender"]))
    return pictures, women


def accuracy(model, faces):
    model.eval()
    right = 0
    with torch.inference_mode():
        for pixels, women in torch.utils.data.DataLoader(faces, 256):
            right += ((model(pixels.float()) > 0.5) == (women > 0.5)).sum().item()
    return right / len(faces)


def main(target, epochs, *paths):
    epochs = int(epochs)
    random.seed(1)
    torch.manual_seed(1)
    pictures, women = load(paths)
    held_back = Faces(pictures[:HELD_BACK], women[:HELD_BACK], False)
    training = torch.utils.data.DataLoader(
        Faces(pictures[HELD_BACK:], women[HELD_BACK:], True), BATCH, shuffle=True, drop_last=True,
        num_workers=2, persistent_workers=True)
    model = GenderModel(pretrained=True).to(memory_format=torch.channels_last)
    optimizer = torch.optim.AdamW(model.parameters(), 1e-3, weight_decay=0.02)
    steps, warmup = len(training) * epochs, 200
    schedule = torch.optim.lr_scheduler.LambdaLR(optimizer, lambda step: min(
        (step + 1) / warmup, 0.02 + 0.49 * (1 + math.cos(math.pi * step / steps))))
    print(len(pictures), "pictures,", steps, "steps", flush=True)
    for epoch in range(epochs):
        model.train()
        start, recent = time.time(), 0.0
        for step, (pixels, women) in enumerate(training, 1):
            wanted = women.float() * 0.95 + 0.025
            loss = torch.nn.functional.binary_cross_entropy_with_logits(
                model.logits(pixels.float().contiguous(memory_format=torch.channels_last)), wanted)
            optimizer.zero_grad()
            loss.backward()
            optimizer.step()
            schedule.step()
            recent += loss.item() / 100
            if step % 100 == 0:
                speed = step * BATCH / (time.time() - start)
                print(f"{epoch} {step} loss {recent:.3f} {speed:.0f}/s", flush=True)
                recent = 0.0
        torch.save(model.state_dict(), target)
        print(f"epoch {epoch}: accuracy {accuracy(model, held_back):.4f}", flush=True)


if __name__ == "__main__":
    main(*sys.argv[1:])
