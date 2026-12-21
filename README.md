# Razy Browser 1.0.0

RAZY is a small Android browser shell built with Kotlin, Jetpack Compose, Android System WebView, and a Rust library for bounded resource-policy decisions. WebView remains responsible for page rendering, JavaScript, networking, cookies, and its own HTTP cache. The application does not implement a renderer, proxy, or parallel website downloader.

## Features

- Dark blue Compose interface with selectable accent colors, address/search input, editable search provider, shortcuts, and recently visited pages.
- HTTPS-by-default input normalization; Google is the default search provider (Bing and DuckDuckGo are selectable).
- One reusable WebView in the normal app process. Other tabs persist only their address and title and reload when selected; page-local state can be lost.
- A separate `:incognito` app process and WebView data-directory suffix for private sessions. Incognito history/bookmarks/downloads are not persisted; cookies, Web Storage, and WebView cache are cleared on exit. Downloads are disabled in Incognito.
- Safe Browsing where supported, file/content URL access disabled, mixed content blocked, and SSL errors explicitly cancelled.
- Data Saver disables WebView image loading without disabling scripts. Adaptive mode temporarily disables images after Android reports memory pressure.
- History, bookmarks, downloads through Android DownloadManager, sharing, and find-in-page.
- Renderer-process termination and main-frame network errors are surfaced in the UI.

Minimum supported Android version is 9 (API 28), needed to isolate the Incognito WebView data directory safely in its own process.

## Architecture

| Area | Responsibility |
| --- | --- |
| `app/src/main/java/com/razy/browser` | Compose UI, navigation metadata, preferences, WebView lifecycle/configuration, downloads, and privacy actions |
| Android System WebView | HTML/CSS/JavaScript, network requests, TLS, cookies, and HTTP caching |
| `rust-core` | JNI-exported tab metadata budget based on Android's memory class; small tested history/cache policy helpers |
| `SharedPreferences` | Small regular-profile tab, history, bookmark, shortcut, and settings metadata |

Rust is deliberately kept out of page networking and WebView cache ownership. A few coarse-grained JNI policy calls provide tab/history bounds and defer WebView cache clearing to its owner; if a developer explicitly disables native compilation, the app logs that the library is absent and uses conservative Kotlin defaults.

## Project layout

```text
app/
  src/main/AndroidManifest.xml
  src/main/java/com/razy/browser/     Compose browser and WebView host
  src/test/                           URL normalization unit tests
  src/androidTest/                    Compose startup smoke test
rust-core/
  src/lib.rs                          JNI entry point
  src/history.rs                      Bounded history-title policy
  src/cache.rs                        Cache ownership/policy helper
  src/manager.rs                      Memory-class tab metadata budget
```

## Build

Install JDK 17, Android SDK Platform 35, Android Build Tools, Android NDK, Gradle 8.9 or a compatible Gradle 8.x distribution, Rust stable with the Android targets below, and `cargo-ndk`.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk --locked
cargo test --manifest-path rust-core/Cargo.toml
gradle :app:assembleDebug
```

The Gradle `preBuild` task compiles and packages the Rust library for arm64, ARMv7, and x86_64 by default. `ANDROID_NDK_HOME` or `ANDROID_SDK_ROOT` must point to an installed NDK for `cargo-ndk` to find it. For Kotlin-only development, `gradle -PbuildRust=false :app:assembleDebug` skips the native library; this is not the normal release build.

Expected debug APK path: `app/build/outputs/apk/debug/app-debug.apk`. No APK is checked into source control.

## Tests

```sh
cargo test --manifest-path rust-core/Cargo.toml
gradle :app:testDebugUnitTest
gradle :app:connectedDebugAndroidTest
```

The Kotlin unit tests cover bare-host HTTPS normalization, explicit HTTP, search-query encoding, alternate search providers, and empty input. The Compose instrumentation smoke test checks the homepage branding and search field. URL navigation, WebView back/forward/reload, process termination, incognito storage cleanup, downloads, and lifecycle behavior still require Android device/emulator testing.

## Performance and benchmarking

Extreme Lite is the default. The browser does not keep a WebView per tab, run a service, or prefetch pages. Tab cards marked suspended contain only navigation metadata; selecting one reloads its address. Balanced permits a few additional lightweight tab records. Adaptive mode only adjusts image loading in response to Android memory callbacks and does not attempt to reclaim memory owned by Android/WebView.

No performance measurements have been collected in this environment. On a physical low-end device, record:

1. Cold and warm launch durations with `adb shell am start -W com.razy.browser/.MainActivity`.
2. Navigation timing from tap/submit to `onPageFinished`, using the same test pages and network.
3. App and renderer PSS with `adb shell dumpsys meminfo com.razy.browser` before and after 1, 5, and 10 suspended tabs.
4. APK size with `du -h app/build/outputs/apk/debug/app-debug.apk`; separately inspect ABI splits for release distribution.
5. Active renderer/process counts with `adb shell ps -A | grep -E 'razy|webview'` and background behavior after pressing Home.

Record device model, Android version, WebView provider/version, network, build type, and repetitions. Renderer memory is separate from the app process, so report both and the total.

## Known limitations

- The repository was initially empty. This implementation has not been built or run on Android in the current environment; no Gradle executable, Android SDK/NDK, emulator, or device is available here.
- Saved tabs restore only their URL/title; authentication state, form data, scroll position, and in-page state are not guaranteed.
- Android WebView owns HTTP caching. Clear cache invokes WebView's cache API; Rust does not duplicate it.
- Incognito data cleanup uses WebView's cookie, Web Storage, and cache APIs in the isolated process. It is not a forensic secure-erasure guarantee for every Android/WebView-managed artifact.
- Downloads use Android DownloadManager and are stored in the user's Downloads directory; there is no in-app download database/manager UI.
- No benchmark figures or real-device compatibility claims are made.

## Release documentation

- [Project overview](docs/PROJECT_OVERVIEW.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Installation](docs/INSTALLATION.md)
- [Build guide](docs/BUILD_GUIDE.md)
- [Feature status](docs/FEATURES.md)
- [Performance](docs/PERFORMANCE.md)
- [Security](docs/SECURITY.md)
- [Testing](docs/TESTING.md)
- [Known limitations](docs/KNOWN_LIMITATIONS.md)
- [Changelog](docs/CHANGELOG.md)
- [Release notes](docs/RELEASE_NOTES.md)
- [Contributing](docs/CONTRIBUTING.md)
- [Roadmap](docs/ROADMAP.md)
