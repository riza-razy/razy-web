# Testing

## Automated Rust tests

Executed in this repository preparation:

```sh
cargo fmt --manifest-path rust-core/Cargo.toml -- --check
cargo test --manifest-path rust-core/Cargo.toml
cargo build --manifest-path rust-core/Cargo.toml
```

Result: formatting passed, 5 Rust unit tests passed, host library built, and four JNI symbols were exported.

## Android tests

Source tests exist for URL normalization and Compose startup, but no Android SDK, Gradle executable, emulator, or device was available to run them.

Commands for an equipped environment:

```sh
gradle :app:testDebugUnitTest
gradle :app:connectedDebugAndroidTest
```

## Pending device matrix

- Cold and warm launch
- Google/Bing/DuckDuckGo search
- Back/forward/reload/stop
- SSL failure
- DNS/offline/no internet
- tab switching and reload
- tab suspension and process teardown
- incognito process isolation and cleanup
- downloads
- Data Saver
- Adaptive memory callbacks
- renderer termination
- low-end 3 GB RAM device
