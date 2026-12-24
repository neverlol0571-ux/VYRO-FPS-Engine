#!/usr/bin/env python3
"""Generate a deterministic [1,4] -> [1,2] ONNX fixture with a valid VNAE action."""
import sys
import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper

output = sys.argv[1]
# Valid VNAE output contract: action ID 2 (lower particle density),
# confidence 0.9. The graph still accepts the four-feature telemetry input.
decision = numpy_helper.from_array(
    np.array([[2.0, 0.9]], dtype=np.float32),
    name="decision_value",
)
node = helper.make_node(
    "Constant",
    [],
    ["decision"],
    value=decision,
)
graph = helper.make_graph(
    [node],
    "vnae_deterministic_valid_action",
    [helper.make_tensor_value_info("features", TensorProto.FLOAT, [1, 4])],
    [helper.make_tensor_value_info("decision", TensorProto.FLOAT, [1, 2])],
)
model = helper.make_model(
    graph,
    producer_name="VYRO-FPS-Engine",
    opset_imports=[helper.make_opsetid("", 13)],
)
model.ir_version = 8
onnx.checker.check_model(model)
onnx.save(model, output)
print(f"Generated deterministic VNAE action fixture: {output}")
