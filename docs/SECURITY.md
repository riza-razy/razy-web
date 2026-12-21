# Security

## Web security

- HTTPS is added to bare host navigation.
- `usesCleartextTraffic=false`.
- Mixed content is never allowed.
- File and content access are disabled.
- SSL errors cancel the request; the app never proceeds after certificate validation failure.
- Safe Browsing is enabled where the Android WebView implementation supports it.
- External schemes are limited and delegate supported mail/telephone/SMS intents to Android.
- Downloads accept only HTTP/HTTPS URIs and use Android DownloadManager.

## Permissions

The manifest requests internet access. It does not request storage permissions. Android DownloadManager writes through Android-managed downloads storage.

## Incognito

Incognito:

- uses the dedicated `:incognito` process,
- sets a dedicated WebView data suffix before WebView initialization,
- does not persist history or bookmarks,
- does not expose app download persistence,
- clears cache, history, form data, cookies, Web Storage, and HTTP auth storage through supported APIs at exit.

Incognito cleanup is process-level privacy, not forensic secure deletion. Android, WebView, operating-system caches, downloaded files outside the app, and external apps may retain independent data.
