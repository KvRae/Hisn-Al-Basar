#!/usr/bin/env python3
"""Turns the result of train_gender_model.py into the .tflite file Faraj uses.

Usage:
  pip install litert-torch timm pyarrow pillow
  tools/convert_gender_model.py gender.pt gender.tflite

The input is [1, 128, 128, 3], RGB pixels in 0..255. The output is [1], the probability of a woman.
"""
import sys

import litert_torch
import torch

from train_gender_model import SIDE, GenderModel


def main(source, target):
    model = GenderModel()
    model.load_state_dict(torch.load(source, weights_only=True))
    channels_last = litert_torch.to_channel_last_io(model.eval(), args=[0])
    litert_torch.convert(channels_last, (torch.rand(1, SIDE, SIDE, 3) * 255,)).export(target)


main(*sys.argv[1:])
