#!/usr/bin/env python3
"""Turns the result of train_body_model.py into the .tflite file Hisn uses.

Usage:
  pip install litert-torch litert-quantizer timm pillow
  tools/convert_body_model.py body.pt body_gender.tflite

The input is [1, 160, 160, 3], RGB pixels in 0..255. The output is [1], the probability of a woman.
The weights are stored in 16 bits, which halves the file.
"""
import sys

import litert_torch
import torch
from litert_quantizer import algorithm_manager, qtyping, quantizer

from train_body_model import SIDE, BodyModel


def main(source, target):
    model = BodyModel()
    model.load_state_dict(torch.load(source, weights_only=True, map_location="cpu"))
    channels_last = litert_torch.to_channel_last_io(model.eval(), args=[0])
    litert_torch.convert(channels_last, (torch.rand(1, SIDE, SIDE, 3) * 255,)).export(target)
    small = quantizer.Quantizer(target)
    for operation in (qtyping.TFLOperationName.CONV_2D, qtyping.TFLOperationName.DEPTHWISE_CONV_2D,
                      qtyping.TFLOperationName.FULLY_CONNECTED):
        small.add_weight_only_config(
            ".*", operation, num_bits=16, algorithm_key=algorithm_manager.AlgorithmName.FLOAT_CASTING)
    small.quantize().export_model(target, overwrite=True)


main(*sys.argv[1:])
