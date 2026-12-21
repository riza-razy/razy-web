# Contributing

## Scope

Keep Android UI, lifecycle, WebView configuration, downloads, and preferences in Kotlin/Compose. Keep WebView as the sole renderer/network owner. Keep Rust limited to small deterministic policies.

Do not add custom HTML/CSS rendering, proxy/network stacks, background services, unnecessary prefetching, or AI features.

## Before a change

- Inspect existing files and patterns.
- Preserve package `com.razy.browser`.
- Keep the dark blue visual system.
- Keep file/content access disabled and mixed content blocked.
- Cancel SSL errors; never bypass certificate validation.
- Preserve one active WebView unless a security or Android requirement explicitly justifies a change.

## Tests

Add focused Kotlin URL/navigation tests and Rust policy tests.

```sh
cargo test --manifest-path rust-core/Cargo.toml
gradle :app:testDebugUnitTest
gradle :app:connectedDebugAndroidTest
```

Do not describe device behavior as tested unless it was executed on an emulator or physical device.

## Pull requests

Explain implementation status, tests run, tests pending, and security/performance impact. Do not commit generated builds, keystores, secrets, or APKs.
