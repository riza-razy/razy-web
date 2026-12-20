# Architecture

## Runtime components

```text
Compose UI
  -> MainActivity / IncognitoActivity
  -> BrowserModel metadata and preferences
  -> one Android WebView
  -> Android System WebView renderer/network stack
Rust JNI policy
  -> tab and history limits / cache clear decision
```

## Kotlin

`MainActivity.kt` contains the Compose screens, browser state, WebView host, lifecycle callbacks, downloads, history, bookmarks, and settings. `BrowserModel` stores small regular-profile metadata in SharedPreferences.

The regular activity uses a single `WebView` instance. Tab changes update lightweight `BrowserTab` records. Re-opening an inactive tab updates the active URL and reloads the page.

## Compose

Jetpack Compose renders the homepage, browser toolbar, grid tab manager, bottom sheet menu, lists, settings, and dialogs. The visual language uses `#101722`, `#192536`, `#202F43`, `#4C9EFF`, `#F1F5FA`, `#9EADC1`, and `#304158`.

## WebView

Android WebView is responsible for HTML, CSS, JavaScript, network requests, TLS, cookies, cache, and renderer processes. The app disables file/content access, blocks mixed content, enables Safe Browsing where supported, and cancels SSL errors.

The app handles main-frame network errors, external schemes, download requests, renderer termination, pause/resume timers, and activity teardown.

## Rust JNI

`rust-core` exports:

- `nativeTabLimit`
- `nativeHistoryTitleLimit`
- `nativeHistoryEntryLimit`
- `nativeShouldClearCache`

Rust does not contain an HTTP client, HTML engine, WebView cache, or download manager. Kotlin fallback defaults remain usable if native libraries are not packaged.

## Process isolation

The main activity and `IncognitoActivity` run in the `razy_browser` and `:incognito` processes respectively. Incognito sets a dedicated WebView data suffix before initialization and clears supported private data on activity destruction.
