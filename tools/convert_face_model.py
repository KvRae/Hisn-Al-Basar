#!/usr/bin/env python3
"""Prepares YuNet for conversion to the two .tflite files Faraj uses.

Source: https://huggingface.co/opencv/face_detection_yunet (face_detection_yunet_2023mar.onnx, MIT)

Usage:
  pip install onnx onnx2tf tensorflow-cpu
  tools/convert_face_model.py face_detection_yunet_2023mar.onnx faces_832x384.onnx 832 384
  onnx2tf -i faces_832x384.onnx -o out -n
  (and the same with 384 832 for landscape)

The result takes BGR pixels in 0..255 and has one output, [1, cells, 5]: score squared, then the
box as x, y, log width, log height. Cells of stride 8 come first, then 16, then 32.
"""
import sys

import onnx
from onnx import TensorProto, helper, numpy_helper


def main(source, target, height, width):
    height, width = int(height), int(width)
    model = onnx.load(source)
    graph = model.graph
    constants = {t.name: t for t in graph.initializer}
    for node in graph.node:
        if node.op_type == "Reshape":  # these are fixed to 640x640 in the original
            shape = numpy_helper.to_array(constants[node.input[1]]).copy()
            shape[1] = -1
            constants[node.input[1]].CopyFrom(numpy_helper.from_array(shape, node.input[1]))
    graph.input[0].type.tensor_type.shape.dim[2].dim_value = height
    graph.input[0].type.tensor_type.shape.dim[3].dim_value = width

    strides = (8, 16, 32)
    for s in strides:
        graph.node.append(helper.make_node("Mul", [f"cls_{s}", f"obj_{s}"], [f"score_{s}"]))
        graph.node.append(helper.make_node("Concat", [f"score_{s}", f"bbox_{s}"], [f"cells_{s}"], axis=2))
    graph.node.append(helper.make_node("Concat", [f"cells_{s}" for s in strides], ["faces"], axis=1))
    cells = sum((height // s) * (width // s) for s in strides)
    del graph.output[:]
    graph.output.append(helper.make_tensor_value_info("faces", TensorProto.FLOAT, [1, cells, 5]))
    del graph.value_info[:]

    # Drop the facial landmarks, which nothing uses any more.
    while True:
        used = {name for node in graph.node for name in node.input} | {"faces"}
        unused = [node for node in graph.node if not any(name in used for name in node.output)]
        if not unused:
            break
        for node in unused:
            graph.node.remove(node)
    for tensor in [t for t in graph.initializer if t.name not in used]:
        graph.initializer.remove(tensor)
    onnx.checker.check_model(onnx.shape_inference.infer_shapes(model, strict_mode=True))
    onnx.save(model, target)


main(*sys.argv[1:])
