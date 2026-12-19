# VYRO / Mojo native-plugin packaging and ONNX bridge

This is an experimental ARM64 replacement build based on the official
MojoLauncher NativesPlugin application contract. It is **not ready to install**
over the official plugin and is not yet a validated VNAE AI provider.

## Why the application ID is unchanged

MojoLauncher discovers its native plugin through the exact application ID
`git.mojo.natives`. Android therefore will not allow an independent VYRO APK
with a different package ID to be discovered, nor can this APK coexist with
the official plugin under the same ID. A production build must be a controlled
fork of the upstream plugin and preserve its existing native libraries.

## What CI currently verifies

- Android packages `libvnae_jni.so` under `lib/arm64-v8a/`.
- Official Mojo upstream AAR native libraries remain present in the APK.
- The official ONNX Runtime Android AAR is packaged, including
  `libonnxruntime.so` for ARM64.
- JNI exports protocol v2 and opens the public ONNX Runtime C ABI.
- JNI contains a CPU session create / tensor / run / output-validation /
  destroy path using the pinned public C API.
- The Java wrapper enforces the `features` float32 [1,4] input and
  `decision` float32 [1,2] output contract, and checks the native handshake.

## What is not yet verified

CI compilation and APK packaging do **not** prove that inference works on a
real Android device. The native capability bit remains zero. No VNAE provider
is registered, no model is loaded during normal client startup, and no setting
is changed by this native code.

The remaining gate is a known, deterministic ONNX fixture tested on Android:
create session, infer expected output, repeat inference, destroy, and verify
memory/resource cleanup. Then test the controlled replacement plugin inside
MojoLauncher while preserving all upstream native functionality.

## Model contract

- Input name: `features`, float32, shape [1,4].
- Input order: normalized frame p95, heap percent, sample count, pressure tier.
- Output name: `decision`, float32, shape [1,2].
- Output values: action ID and confidence; Java contract rejects unknown,
  malformed, non-finite, or out-of-range values.
- CPU execution with one intra-op thread.
- Native session calls must run only on VNAE's bounded background worker,
  never on Minecraft client or render threads.

## Build

From this directory, with Android SDK and NDK 27.2.12479018 installed:

```sh
gradle :app:assembleRelease --no-daemon
```

The APK is a smoke-test artifact only. Do not install it over the official
MojoLauncher Native Plugin until the deterministic Android inference test and
a launcher compatibility test have passed.
