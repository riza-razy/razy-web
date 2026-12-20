# Known Limitations

1. Android SDK/NDK/Gradle availability was absent during release preparation, so an APK was not built.
2. Kotlin unit and instrumentation tests were not executed.
3. Device/emulator behavior, WebView lifecycle, downloads, incognito cleanup, and memory metrics are not verified.
4. Inactive tabs store URL/title only. Form state, scroll position, authentication, and in-page state are not guaranteed.
5. The app has no persistent in-app download management screen.
6. Browser history and bookmarks use SharedPreferences with JSON strings, which is suitable for small metadata but not a large database.
7. Renderer recreation reloads the active URL; it may not restore previous page state.
8. Incognito cleanup is limited to supported Android/WebView APIs and is not forensic secure deletion.
9. Data Saver may affect image-dependent layouts or lazy image loading.
10. No APK signing configuration or release keystore is included.
