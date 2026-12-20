# Razy Browser Project Overview

Razy Browser v1.0.0 is a lightweight Android browser built with Kotlin, Jetpack Compose, and Android System WebView. It preserves WebView as the sole HTML/CSS/JavaScript renderer and networking implementation.

## Purpose

- Fast, minimal browsing on low-memory Android devices.
- One reusable WebView and lightweight tab metadata.
- A dark blue interface with bottom navigation.
- Regular and isolated incognito profiles.
- Small Rust policy core accessed through JNI.

## Implemented areas

- Compose homepage, search/address input, quick shortcuts, recent visits.
- HTTP/HTTPS URL normalization and Google/Bing/DuckDuckGo search providers.
- WebView loading progress, reload/stop, back/forward, external link handling, SSL cancellation, network errors, and renderer-loss handling.
- Metadata-only tab cards, tab limit, switching, closing, and reload on restore.
- History, bookmarks, find-in-page, sharing, and Android DownloadManager downloads.
- Extreme Lite, Balanced, and Adaptive modes.
- Data Saver that disables WebView image loading only.
- Incognito activity in `:incognito` with WebView data suffix and private-session cleanup.
- Rust JNI policy for tab limits and bounded history/cache decisions.

## Explicitly not implemented

- A custom browser renderer or networking stack.
- A complete in-app download database or download manager UI.
- Guaranteed restoration of forms, sessions, scroll position, or service-worker state.
- A signed Play Store release.
- Verified benchmark figures or real-device QA results.
