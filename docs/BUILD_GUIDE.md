# Build Guide

## Debug APK

```sh
./gradlew :app:assembleDebug
```

Output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The debug application ID is `com.razy.browser.debug`.

## Release APK

The project configures R8/ProGuard and resource shrinking for release builds.

```sh
./gradlew :app:assembleRelease
```

Output:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

The repository does not include a signing key or signing secrets. A signed release requires an explicitly managed keystore and Android signing configuration. Do not commit keystore files or passwords.

## Rust JNI build

The preBuild task runs `cargo ndk` for `arm64-v8a`, `armeabi-v7a`, and `x86_64`. The wrapper pins Gradle 8.9.

Required tools:

- Rust Android targets
- Android NDK
- `cargo-ndk`

Without those tools, the release build must not be claimed as complete.

## GitHub Actions

The Android release workflow builds and uploads the unsigned release APK on branch pushes, tag pushes, or manual dispatch. It does not publish a GitHub Release or create a tag.
