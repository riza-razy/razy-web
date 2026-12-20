# Feature Status

| Feature | Status | Verification |
| --- | --- | --- |
| Compose dark blue UI | Implemented | Source-only |
| Address/search input | Implemented | Rust-independent URL unit tests pending Android run |
| Google/Bing/DuckDuckGo search | Implemented | Source-only |
| Quick shortcuts | Implemented | Source-only |
| History | Implemented in SharedPreferences | Source-only |
| Bookmarks | Implemented in SharedPreferences | Source-only |
| Grid tab manager | Implemented | Source-only |
| Metadata-only inactive tabs | Implemented | Source-only |
| Reload on tab restore | Implemented | Not device-tested |
| Back/forward/reload/stop | Implemented | Not device-tested |
| Loading progress | Implemented | Not device-tested |
| SSL/network error handling | Implemented | Not device-tested |
| Renderer recovery | Implemented as recreation/removal | Not device-tested |
| Incognito process and data suffix | Implemented | Not device-tested |
| Private cookie/Web Storage/cache cleanup | Implemented via supported APIs | Not device-tested |
| Data Saver | Implemented as image loading toggle | Not device-tested |
| Adaptive mode | Implemented as memory-pressure image toggle | Not device-tested |
| Android downloads | Implemented with DownloadManager | Not device-tested |
| In-app download list | Planned/incomplete | Not implemented |
| Find in page | Implemented | Not device-tested |
| Rust JNI | Implemented and host-built | Android ABI packaging pending |
| Signed release packaging | Not configured | Pending signing setup |

## Planned

- Persistent downloads UI.
- WebView state snapshots where supported.
- Automated emulator navigation suite.
- APK size and memory benchmarks.
