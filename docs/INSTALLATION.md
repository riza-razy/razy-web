# Installation

## Development prerequisites

- JDK 17
- Android SDK Platform 35
- Android Build Tools
- Android NDK
- Gradle 8.9 or compatible
- Rust stable
- `cargo-ndk`
- Android device or emulator for instrumentation

## Android environment

Set `ANDROID_SDK_ROOT` and `ANDROID_NDK_HOME` to the installed SDK and NDK directories.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk --locked
```

## Import

Open the repository root in Android Studio. Allow Gradle to use the configured SDK and JDK 17. The project module is `app`.

## Native library fallback

Normal builds package Rust as Android JNI libraries through Gradle's `buildRustCore` task.

For Kotlin-only source development:

```sh
gradle -PbuildRust=false :app:assembleDebug
```

This fallback is not a release build and uses conservative Kotlin Rust defaults.
