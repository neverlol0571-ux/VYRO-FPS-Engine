# VYRO / Mojo native-plugin packaging probe

This is a buildable ARM64 packaging probe based on the official MojoLauncher
NativesPlugin application contract. It is **not an AI backend** and must not be
distributed or installed as a replacement for the user's existing plugin.

## Why the application ID is unchanged

MojoLauncher discovers its native plugin through the exact application ID
`git.mojo.natives`. Android therefore will not allow an independent VYRO APK
with a different package ID to be discovered, nor can this APK coexist with
the official plugin under the same ID. A production build must be a controlled
fork of the upstream plugin and preserve its existing native libraries.

## What this probe verifies

- Android packages `libvnae_jni.so` under `lib/arm64-v8a/`.
- The library exports a tiny JNI protocol handshake.
- The Fabric-side `VnaeNativeProbe` loads it only when explicitly called.
- The capability mask is zero: there is no ONNX Runtime, model, or inference.

## Build

From this directory, with Android SDK and NDK 27.2.12479018 installed:

```sh
gradle :app:assembleRelease --no-daemon
```

The APK is a smoke-test artifact only. Do not install it over the official
MojoLauncher Native Plugin until a replacement package has been assembled from
the upstream source and verified to preserve every upstream native library.

## Next gate

1. Fork the official `MojoLauncher/NativesPlugin` source and preserve its
   current packaging and native payload.
2. Add the JNI bridge and verify `System.loadLibrary("vnae_jni")` from the
   actual Minecraft/Fabric process on the target launcher.
3. Link a real ONNX Runtime C API build, load a known test model, and verify
   inference plus clean session destruction.
4. Only then set the ONNX capability bit and expose a provider to VNAE.
