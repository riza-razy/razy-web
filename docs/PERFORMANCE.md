# Performance

## Extreme Lite

Extreme Lite is the default. It keeps only one reusable WebView, stores inactive tabs as URL/title records, avoids extra renderer instances, and avoids background services or prefetching.

Selecting an inactive tab reloads its recorded address. Unsaved state, authentication state, and form state can be lost.

## Balanced

Balanced permits a slightly larger metadata tab limit while preserving the same one-WebView model.

## Adaptive

Adaptive mode disables WebView image loading only after Android reports memory pressure. It does not attempt unsupported memory release or manipulate WebView internals aggressively.

## WebView lifecycle

The app:

- pauses and resumes WebView content with Activity lifecycle callbacks,
- pauses/resumes global timers without detaching normal WebViews,
- removes and destroys WebViews on teardown,
- recreates a destroyed renderer through recomposition,
- handles `onRenderProcessGone`,
- clears cache/history/form data for Incognito on destruction.

## Data Saver

Data Saver changes `WebSettings.loadsImagesAutomatically`. JavaScript remains enabled and requests are not intercepted. Some pages may lose layout or functionality if they require images; loading can be restored from Settings.

## Benchmark status

No benchmark results exist in this repository. Use Android Profiler and `dumpsys meminfo` on representative low-end devices. Report app PSS separately from WebView renderer PSS.
