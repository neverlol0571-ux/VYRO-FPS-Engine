#!/usr/bin/env python3
"""Generate a deterministic [1,4] -> [1,2] ONNX fixture for the JNI smoke test."""
import sys
import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper

output = sys.argv[1]
initializers = [
    numpy_helper.from_array(np.array([0], dtype=np.int64), name="starts"),
    numpy_helper.from_array(np.array([2], dtype=np.int64), name="ends"),
    numpy_helper.from_array(np.array([1], dtype=np.int64), name="axes"),
    numpy_helper.from_array(np.array([1], dtype=np.int64), name="steps"),
]
node = helper.make_node(
    "Slice",
    ["features", "starts", "ends", "axes", "steps"],
    ["decision"],
)
graph = helper.make_graph(
    [node],
    "vnae_deterministic_slice",
    [helper.make_tensor_value_info("features", TensorProto.FLOAT, [1, 4])],
    [helper.make_tensor_value_info("decision", TensorProto.FLOAT, [1, 2])],
    initializers,
)
model = helper.make_model(
    graph,
    producer_name="VYRO-FPS-Engine",
    opset_imports=[helper.make_opsetid("", 13)],
)
model.ir_version = 8
onnx.checker.check_model(model)
onnx.save(model, output)
print(f"Generated deterministic ONNX fixture: {output}")
