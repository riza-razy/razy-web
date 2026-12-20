# Razy Browser contribution instructions

## Architecture

- Keep Android UI, app navigation, preferences, lifecycle, downloads, and WebView setup in Kotlin/Jetpack Compose.
- Android System WebView exclusively owns page rendering, JavaScript, website networking, cookies, TLS validation, and HTTP cache.
- Keep Rust in `rust-core` for small, deterministic application/resource policies. JNI should remain coarse-grained; do not make per-resource or per-frame calls.
- The regular browser owns one active WebView. Other tabs are lightweight URL/title records and must be described as reload-on-restore.
- Incognito runs in the dedicated `:incognito` process. Keep `WebView.setDataDirectorySuffix` before WebView initialization and clear supported session storage on process exit.

## Kotlin conventions

- Prefer standard Android/Compose APIs and existing dependencies. Avoid services, background polling, prefetching, custom networking, and renderer implementations.
- Keep WebView file/content access disabled and mixed content blocked. Never proceed after an SSL error; cancel the request.
- Use SharedPreferences only for small regular-profile metadata. Do not write incognito history or session metadata.
- Handle renderer loss, main-frame navigation errors, downloads, and Activity/WebView teardown explicitly.
- Keep visual changes aligned with the dark/blue palette and use lightweight layouts and animations.

## Rust conventions

- Keep Rust modules dependency-light and independently unit-testable.
- Do not build an HTML/CSS engine, HTTP client, duplicate cache, or download manager in Rust.
- Preserve the JNI ABI in `RustCore.kt` and `rust-core/src/lib.rs`; update both sides together.

## Performance and security

- Favor one WebView, metadata-only inactive tabs, and user-initiated work.
- Data Saver may change image loading only; do not disable scripts or intercept every request.
- Use supported WebView settings, Safe Browsing, HTTPS, and Android-managed TLS/cookies. Do not bypass certificate failures.
- Do not persist private browsing state. Do not claim secure deletion beyond the APIs actually called.
- Measure app and WebView renderer memory separately on representative devices; never invent benchmark results.

## Testing

- Add focused Kotlin URL/navigation tests and Rust policy tests for changed behavior.
- Run `cargo test --manifest-path rust-core/Cargo.toml` and the relevant Gradle unit/instrumentation tests when toolchains are available.
- Clearly distinguish static checks from Android device/emulator verification.
