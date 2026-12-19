# VYRO / Mojo native-plugin packaging probe

This is a buildable Android packaging probe based on the official MojoLauncher
NativesPlugin application contract. It is **not yet an AI backend** and must
not be installed as a replacement for the user's existing plugin.

## Why the application ID is unchanged

MojoLauncher discovers its native plugin through the exact application ID
`git.mojo.natives`. Android therefore will not allow an independent VYRO APK
with a different package ID to be discovered, nor can this APK coexist with
the official plugin under the same ID. A production build must be a controlled
fork of the upstream plugin and preserve its existing native libraries.

## What this stage verifies

- Android packages `libvnae_jni.so` under `lib/arm64-v8a/`.
- Official Mojo upstream AAR native libraries remain present in the APK.
- The official ONNX Runtime Android AAR is packaged, including
  `libonnxruntime.so` for ARM64.
- The JNI bridge exports a protocol handshake.
- The Fabric-side `VnaeNativeProbe` loads it only when explicitly called.

**Important:** this proves packaging only. The Fabric mod cannot directly use
the Android AAR's Java API from its own classloader. The next implementation
step is a JNI C-API bridge that loads ONNX Runtime from the plugin's native
library path, creates a session, runs a known tiny model, and destroys it.
Until that test passes, the ONNX capability bit remains disabled and VNAE
must not load a model.

## Build

From this directory, with Android SDK and NDK 27.2.12479018 installed:

```sh
gradle :app:assembleRelease --no-daemon
```

The APK is a smoke-test artifact only. Do not install it over the official
MojoLauncher Native Plugin until a controlled replacement has been tested in
the actual launcher and verified to preserve every upstream native library.

## Next gate

1. Add the JNI ONNX Runtime C-API bridge without changing Mojo's discovery
   contract.
2. Run a known tiny ONNX model in the native plugin process.
3. Verify repeat create/infer/destroy, error handling, and bounded memory.
4. Only then set the ONNX capability bit and expose a provider to VNAE.
