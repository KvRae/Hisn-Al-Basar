#!/usr/bin/env python3
"""Converts Marqo/nsfw-image-detection-384 (Apache 2.0) for Hisn.

Usage: python3 convert_second_opinion.py model.safetensors second_opinion.tflite
The result takes 1 x 384 x 384 x 3 pixels in 0..255, red first, and gives the probability that the
picture is sexual.
"""
import sys

import litert_torch
import numpy as np
import timm
import torch
from ai_edge_litert.interpreter import Interpreter
from litert_quantizer import quantizer, recipe
from safetensors.torch import load_file

SIDE = 384


class SecondOpinion(torch.nn.Module):
    def __init__(self, weights):
        super().__init__()
        self.net = timm.create_model("vit_tiny_patch16_384", num_classes=2)
        self.net.load_state_dict(load_file(weights))

    def forward(self, pixels):
        return self.net(pixels.permute(0, 3, 1, 2) / 127.5 - 1).softmax(-1)[:, :1]


def run(path, picture):
    net = Interpreter(path, num_threads=4)
    net.allocate_tensors()
    net.set_tensor(net.get_input_details()[0]["index"], picture)
    net.invoke()
    return float(net.get_tensor(net.get_output_details()[0]["index"]).ravel()[0])


if __name__ == "__main__":
    weights, output = sys.argv[1:]
    model = SecondOpinion(weights).eval()
    example = torch.rand(1, SIDE, SIDE, 3) * 255
    full = output + ".full"
    litert_torch.convert(model, (example,)).export(full)
    small = quantizer.Quantizer(full, recipe.dynamic_wi8_afp32())
    small.quantize().export_model(output, overwrite=True)
    for _ in range(5):
        picture = (np.random.rand(1, SIDE, SIDE, 3) * 255).astype("f4")
        print(float(model(torch.from_numpy(picture))), run(full, picture), run(output, picture))
