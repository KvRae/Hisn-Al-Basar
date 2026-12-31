#!/usr/bin/env python3
"""Turns the result of train_person_model.py into the .tflite file Hisn uses.

Usage:
  pip install litert-torch litert-quantizer timm pillow
  tools/convert_person_model.py person.pt person.tflite

The input is [1, 160, 160, 3], RGB pixels in 0..255. The output is [1, 2]: the probabilities of
somebody at all, and of a woman.
The weights are stored in 16 bits, which halves the file.
"""
import sys

import litert_torch
import torch
from litert_quantizer import algorithm_manager, qtyping, quantizer

from train_person_model import SIDE, PersonModel


def main(source, target):
    model = PersonModel()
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
