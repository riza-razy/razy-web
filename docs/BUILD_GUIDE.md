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

This command requires environment variables for a signing keystore and key:

`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` must be supplied through a secure local secret manager.

Never put these values in source control, shell history, command-line arguments, or build logs. Keep the keystore outside the repository and restrict its filesystem permissions.

Output:

```text
app/build/outputs/apk/release/app-release.apk
```

## GitHub Actions signing

Configure these **repository Actions secrets** before manually dispatching the workflow:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded upload/release keystore bytes.
- `ANDROID_KEYSTORE_PASSWORD`: Keystore password.
- `ANDROID_KEY_ALIAS`: Signing key alias.
- `ANDROID_KEY_PASSWORD`: Signing key password.

The workflow writes the decoded keystore to the runner's temporary directory with mode `0600`, passes credentials to the Gradle process only as environment variables, verifies the APK with `apksigner`, checks package/version metadata, and uploads the APK with its SHA-256 checksum. The keystore is not saved to the workspace or artifact.

Use the same signing key for future updates to this application ID. Back up the key and passwords securely; losing the signing key may prevent upgrading existing installations. The current workflow creates an unsigned artifact only when no signing credentials are supplied for developer use; the release workflow itself fails early when required signing secrets are absent.

## Rust JNI build

The preBuild task runs `cargo ndk` for `arm64-v8a`, `armeabi-v7a`, and `x86_64`. The wrapper pins Gradle 8.9.

Required tools:

- Rust Android targets
- Android NDK
- `cargo-ndk`

Without those tools, the release build must not be claimed as complete.

## GitHub Actions

The Android release workflow runs only on manual dispatch. This avoids exposing signing secrets to arbitrary branch pushes or tags. It builds and uploads the signed release APK and checksum; it does not publish a GitHub Release or create a tag.
