#!/usr/bin/env python3
"""Generate an input-sensitive [1,4] -> [1,2] ONNX fixture for VNAE JNI tests."""
import sys
import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper

output = sys.argv[1]
# Emit action ID 2 and copy features[0] into confidence. This verifies that
# JNI transfers the caller's actual tensor data into ONNX Runtime.
action = numpy_helper.from_array(
    np.array([[2.0]], dtype=np.float32),
    name="action_value",
)
confidence_index = numpy_helper.from_array(
    np.array([0], dtype=np.int64),
    name="confidence_index",
)
nodes = [
    helper.make_node(
        "Gather",
        ["features", "confidence_index"],
        ["confidence"],
        axis=1,
    ),
    helper.make_node(
        "Concat",
        ["action_value", "confidence"],
        ["decision"],
        axis=1,
    ),
]
graph = helper.make_graph(
    nodes,
    "vnae_input_sensitive_action_fixture",
    [helper.make_tensor_value_info("features", TensorProto.FLOAT, [1, 4])],
    [helper.make_tensor_value_info("decision", TensorProto.FLOAT, [1, 2])],
    initializer=[action, confidence_index],
)
model = helper.make_model(
    graph,
    producer_name="VYRO-FPS-Engine",
    opset_imports=[helper.make_opsetid("", 13)],
)
model.ir_version = 8
onnx.checker.check_model(model)
onnx.save(model, output)
print(f"Generated input-sensitive VNAE JNI fixture: {output}")
