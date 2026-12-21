package com.razy.browser

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Background = Color(0xFF101722)
private val SurfaceColor = Color(0xFF192536)
private val SurfaceSecondary = Color(0xFF202F43)
private val Blue = Color(0xFF4C9EFF)
private val MainText = Color(0xFFF1F5FA)
private val SecondaryText = Color(0xFF9EADC1)
private val Border = Color(0xFF304158)
private const val START_PAGE = "https://www.google.com/"
private const val PREFS = "razy_browser"

internal data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = START_PAGE,
    val title: String = "New tab",
)

private enum class Page { HOME, BROWSER, TABS, HISTORY, BOOKMARKS, SETTINGS }

internal class BrowserModel(context: Context, val incognito: Boolean) {
    private val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val tabs = mutableStateListOf<BrowserTab>()
    val history = mutableStateListOf<Pair<String, String>>()
    val bookmarks = mutableStateListOf<Pair<String, String>>()
    val shortcuts = mutableStateListOf("Google", "YouTube", "GitHub")
    var activeId by mutableStateOf("")
        private set
    var dataSaver by mutableStateOf(false)
    var imagesEnabled by mutableStateOf(true)
    var adaptiveImagesPaused by mutableStateOf(false)
    var searchEngine by mutableStateOf("Google")
    var accentName by mutableStateOf("Blue")
    var homepageUrl by mutableStateOf(START_PAGE)
    var startupBehavior by mutableStateOf("Homepage")
    var errorMessage by mutableStateOf("")
    var activeFavicon by mutableStateOf<android.graphics.Bitmap?>(null)
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var findText by mutableStateOf("")
    var navigationRequest by mutableIntStateOf(0)
    var showFind by mutableStateOf(false)
    var performanceMode by mutableStateOf("Extreme Lite")

    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeId }
    val accentColor: Color
        get() = when (accentName) {
            "Teal" -> Color(0xFF43D6C5)
            "Violet" -> Color(0xFFB39DFF)
            "Amber" -> Color(0xFFFFC266)
            else -> Blue
        }
    val searchUrl: String
        get() = when (searchEngine) {
            "Bing" -> "https://www.bing.com/search?q="
            "DuckDuckGo" -> "https://duckduckgo.com/?q="
            else -> "https://www.google.com/search?q="
        }
    private val hardwareTabLimit: Int = RustCore.tabLimit(
        context.getSystemService(android.app.ActivityManager::class.java).memoryClass,
        (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_LARGE_HEAP) != 0,
    )
    val tabLimit: Int
        get() = if (performanceMode == "Balanced") (hardwareTabLimit + 8).coerceAtMost(40)
        else hardwareTabLimit

    init {
        if (!incognito) {
            loadPersistedState()
        }
        if (tabs.isEmpty()) {
            val tab = BrowserTab()
            tabs += tab
            activeId = tab.id
        }
        if (activeId.isBlank() || tabs.none { it.id == activeId }) activeId = tabs.first().id
    }

    fun setActive(tab: BrowserTab) {
        activeId = tab.id
        activeFavicon = null
        persist()
    }

    fun createTab(url: String = START_PAGE) {
        if (tabs.size >= tabLimit) {
            errorMessage = "The lightweight tab limit ($tabLimit) has been reached."
            return
        }
        val tab = BrowserTab(url = url)
        tabs += tab
        activeId = tab.id
        activeFavicon = null
        persist()
    }

    fun updateActive(url: String? = null, title: String? = null) {
        val index = tabs.indexOfFirst { it.id == activeId }
        if (index < 0) return
        val old = tabs[index]
        tabs[index] = old.copy(url = url ?: old.url, title = title?.let(RustCore::boundedTitle) ?: old.title)
        persist()
    }

    fun closeTab(tab: BrowserTab) {
        tabs.removeAll { it.id == tab.id }
        if (tabs.isEmpty()) {
            val replacement = BrowserTab()
            tabs += replacement
            activeId = replacement.id
            activeFavicon = null
        } else if (activeId == tab.id) {
            activeId = tabs.last().id
            activeFavicon = null
        }
        persist()
    }

    fun recordVisit(url: String, title: String) {
        if (incognito || url.isBlank() || !url.startsWith("http")) return
        history.removeAll { it.first == url }
        history.add(0, RustCore.boundedTitle(title.ifBlank { url }) to url)
        while (history.size > RustCore.historyEntryLimit) history.removeAt(history.lastIndex)
        persist()
    }

    fun addBookmark() {
        val tab = activeTab ?: return
        if (bookmarks.none { it.second == tab.url }) {
            bookmarks.add(0, RustCore.boundedTitle(tab.title) to tab.url)
        }
        persist()
    }

    fun removeBookmark(url: String) {
        bookmarks.removeAll { it.second == url }
        persist()
    }

    fun addShortcut(name: String) {
        val cleaned = name.trim()
        if (cleaned.isNotEmpty() && cleaned !in shortcuts) shortcuts.add(cleaned)
        persist()
    }

    fun removeShortcut(name: String) {
        shortcuts.remove(name)
        persist()
    }

    fun moveShortcut(from: Int, to: Int) {
        if (from !in shortcuts.indices || to !in shortcuts.indices) return
        val item = shortcuts.removeAt(from)
        shortcuts.add(to, item)
        persist()
    }

    fun loadPreferences() {
        dataSaver = preferences.getBoolean("data_saver", false)
        imagesEnabled = preferences.getBoolean("images_enabled", true)
        searchEngine = preferences.getString("search_engine", "Google") ?: "Google"
        accentName = preferences.getString("accent", "Blue") ?: "Blue"
        performanceMode = preferences.getString("performance_mode", "Extreme Lite") ?: "Extreme Lite"
        homepageUrl = preferences.getString("homepage", START_PAGE) ?: START_PAGE
        startupBehavior = preferences.getString("startup_behavior", "Homepage") ?: "Homepage"
    }

    fun savePreferences() {
        if (incognito) return
        preferences.edit()
            .putBoolean("data_saver", dataSaver)
            .putBoolean("images_enabled", imagesEnabled)
            .putString("search_engine", searchEngine)
            .putString("accent", accentName)
            .putString("performance_mode", performanceMode)
            .putString("homepage", homepageUrl)
            .putString("startup_behavior", startupBehavior)
            .apply()
        persist()
    }

    fun clearHistory() {
        history.clear()
        persist()
    }

    private fun loadPersistedState() {
        loadPreferences()
        readPairs("history").forEach { history += it }
        readPairs("bookmarks").forEach { bookmarks += it }
        val storedTabs = preferences.getString("tabs", null)
        if (!storedTabs.isNullOrBlank()) {
            val json = JSONArray(storedTabs)
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val url = item.optString("url")
                if (url.startsWith("https://") || url.startsWith("http://")) {
                    tabs += BrowserTab(item.optString("id", UUID.randomUUID().toString()), url,
                        item.optString("title", url))
                }
            }
            activeId = preferences.getString("active_tab", "").orEmpty()
        }
        val storedShortcuts = preferences.getString("shortcuts", null)
        if (!storedShortcuts.isNullOrBlank()) {
            shortcuts.clear()
            val json = JSONArray(storedShortcuts)
            for (index in 0 until json.length()) shortcuts += json.optString(index)
        }
    }

    private fun readPairs(key: String): List<Pair<String, String>> {
        val raw = preferences.getString(key, null) ?: return emptyList()
        val json = JSONArray(raw)
        return (0 until json.length()).mapNotNull { index ->
            val item = json.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url")
            if (url.isBlank()) null else item.optString("title", url) to url
        }
    }

    private fun persist() {
        if (incognito) return
        val tabJson = JSONArray().apply {
            tabs.forEach { put(JSONObject().put("id", it.id).put("url", it.url).put("title", it.title)) }
        }
        val historyJson = pairsJson(history)
        val bookmarkJson = pairsJson(bookmarks)
        val shortcutJson = JSONArray().apply { shortcuts.forEach { put(it) } }
        preferences.edit()
            .putString("tabs", tabJson.toString())
            .putString("active_tab", activeId)
            .putString("history", historyJson.toString())
            .putString("bookmarks", bookmarkJson.toString())
            .putString("shortcuts", shortcutJson.toString())
            .apply()
    }

    private fun pairsJson(pairs: List<Pair<String, String>>) = JSONArray().apply {
        pairs.forEach { (title, url) -> put(JSONObject().put("title", title).put("url", url)) }
    }
}

open class MainActivity : ComponentActivity() {
    private var browserWebView: WebView? = null
    private var currentModel: BrowserModel? = null
    private var webViewTimersPaused = false
    private var popupWindow: android.app.Dialog? = null
    protected open val incognito: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 23, 34)
        window.navigationBarColor = android.graphics.Color.rgb(16, 23, 34)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            val model = remember(this) { BrowserModel(this, incognito) }
            currentModel = model
            BrowserTheme(model.accentColor) {
                BrowserApp(this, model, incognito)
            }
        }
    }

    private fun overrideUrl(request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        val scheme = request.url.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") return false
        if (scheme != "mailto" && scheme != "tel" && scheme != "sms") return true
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, request.url))
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this@MainActivity, "No app can open this link", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private val downloads = DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
        if (incognito) {
            Toast.makeText(this@MainActivity, "Downloads are disabled in Incognito", Toast.LENGTH_SHORT).show()
        } else {
            try {
                val downloadUri = Uri.parse(url)
                if (downloadUri.scheme != "https" && downloadUri.scheme != "http") {
                    Toast.makeText(this@MainActivity, "Only web downloads are allowed", Toast.LENGTH_SHORT).show()
                    return@DownloadListener
                }
                val fileName = android.webkit.URLUtil
                    .guessFileName(url, contentDisposition, mimeType)
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .take(200)
                    .ifBlank { "download" }
                val request = DownloadManager.Request(downloadUri)
                    .setMimeType(mimeType)
                    .addRequestHeader("User-Agent", userAgent)
                    .setTitle(fileName)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(
                        android.os.Environment.DIRECTORY_DOWNLOADS,
                        fileName,
                    )
                getSystemService(DownloadManager::class.java).enqueue(request)
                Toast.makeText(this@MainActivity, "Download started", Toast.LENGTH_SHORT).show()
            } catch (error: IllegalArgumentException) {
                Toast.makeText(this@MainActivity, "Could not start this download", Toast.LENGTH_SHORT).show()
            }
        }
    }

    internal fun obtainWebView(model: BrowserModel): WebView {
        browserWebView?.let { return it }
        return WebView(this).apply {
            browserWebView = this
            currentModel = model
            setBackgroundColor(android.graphics.Color.rgb(16, 23, 34))
            applyRazyDefaults(incognito)
            settings.loadsImagesAutomatically = model.imagesEnabled && !model.adaptiveImagesPaused
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                    overrideUrl(request)

                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    model.loading = true
                    model.errorMessage = ""
                    model.activeFavicon = null
                    model.updateActive(url = url)
                }

                override fun onPageFinished(view: WebView, url: String) {
                    model.loading = false
                    model.progress = 100
                    val title = view.title.orEmpty().ifBlank { url }
                    model.updateActive(url = url, title = title)
                    model.recordVisit(url, title)
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) {
                        model.errorMessage = "This page could not be loaded. Check your connection and try again."
                        model.loading = false
                    }
                }

                override fun onReceivedSslError(
                    view: WebView,
                    handler: android.webkit.SslErrorHandler,
                    error: android.net.http.SslError,
                ) {
                    handler.cancel()
                    model.errorMessage = "The secure connection could not be verified. The page was not opened."
                    model.loading = false
                }

                override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                    model.errorMessage = "The page renderer stopped unexpectedly. Reopen the page to continue."
                    browserWebView = null
                    view.destroy()
                    return true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message,
                ): Boolean {
                    if (!isUserGesture) return false
                    popupWindow?.dismiss()
                    popupWindow = openPopupWindow(
                        this@MainActivity, resultMsg, incognito, downloads, ::overrideUrl,
                    ) { closed -> if (popupWindow === closed) popupWindow = null }
                    return popupWindow != null
                }

                override fun onReceivedIcon(view: WebView, icon: android.graphics.Bitmap) {
                    model.activeFavicon = if (icon.width > 48 || icon.height > 48) {
                        android.graphics.Bitmap.createScaledBitmap(icon, 48, 48, true)
                    } else {
                        icon
                    }
                }

                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    model.progress = newProgress
                    model.loading = newProgress < 100
                }
            }
            setDownloadListener(downloads)
        }
    }

    fun currentWebView(): WebView? = browserWebView

    fun clearBrowserCache() {
        val view = browserWebView ?: WebView(this)
        view.clearCache(true)
        if (view !== browserWebView) view.destroy()
    }

    fun clearBrowserHistory() {
        browserWebView?.clearHistory()
    }

    fun suspendWebView() {
        popupWindow?.dismiss()
        popupWindow = null
        browserWebView?.let { view ->
            view.stopLoading()
            (view.parent as? ViewGroup)?.removeView(view)
            view.destroy()
        }
        browserWebView = null
    }

    protected fun clearPrivateSessionData() {
        browserWebView?.apply {
            clearCache(true)
            clearHistory()
            clearFormData()
        }
        CookieManager.getInstance().removeAllCookies {
            CookieManager.getInstance().flush()
        }
        WebStorage.getInstance().deleteAllData()
        android.webkit.WebViewDatabase.getInstance(this).clearHttpAuthUsernamePassword()
    }

    override fun onPause() {
        browserWebView?.onPause()
        if (browserWebView != null) {
            browserWebView?.pauseTimers()
            webViewTimersPaused = true
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (webViewTimersPaused) {
            browserWebView?.resumeTimers()
            webViewTimersPaused = false
        }
        browserWebView?.onResume()
        val memoryInfo = android.app.ActivityManager.MemoryInfo()
        getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(memoryInfo)
        if (!memoryInfo.lowMemory) currentModel?.adaptiveImagesPaused = false
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        val model = currentModel
        if (model?.performanceMode == "Adaptive" &&
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ) {
            model.adaptiveImagesPaused = true
            browserWebView?.settings?.loadsImagesAutomatically = false
        }
    }

    override fun onDestroy() {
        suspendWebView()
        super.onDestroy()
    }
}

class IncognitoActivity : MainActivity() {
    override val incognito: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WebView.setDataDirectorySuffix("razy_incognito")
        }
        super.onCreate(savedInstanceState)
    }

    override fun onDestroy() {
        clearPrivateSessionData()
        super.onDestroy()
    }
}

@Composable
private fun BrowserTheme(accent: Color, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = Background,
            background = Background,
            surface = SurfaceColor,
            onSurface = MainText,
            secondary = SecondaryText,
        ),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserApp(activity: MainActivity, model: BrowserModel, incognito: Boolean) {
    var page by remember {
        mutableStateOf(
            when {
                model.startupBehavior == "Last tab" && model.activeTab?.url != START_PAGE -> Page.BROWSER
                model.startupBehavior == "Homepage" && model.homepageUrl != START_PAGE -> Page.BROWSER
                else -> Page.HOME
            },
        )
    }
    var showMenu by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var shortcutDraft by remember { mutableStateOf("") }
    var address by remember { mutableStateOf(model.activeTab?.url.orEmpty()) }
    val webView = if (page == Page.BROWSER) activity.obtainWebView(model) else activity.currentWebView()
    val context = LocalContext.current

    BackHandler(enabled = page != Page.HOME || (page == Page.BROWSER && webView?.canGoBack() == true)) {
        if (page == Page.BROWSER && webView?.canGoBack() == true) webView.goBack() else page = Page.HOME
    }

    LaunchedEffect(Unit) {
        if (page == Page.BROWSER && model.startupBehavior == "Homepage" &&
            model.homepageUrl != START_PAGE
        ) {
            navigate(model, model.homepageUrl)
        }
    }

    LaunchedEffect(model.activeTab?.id, page, model.navigationRequest) {
        if (page == Page.BROWSER && webView != null) {
            val url = model.activeTab?.url ?: START_PAGE
            if (webView.url != url) webView.loadUrl(url)
        }
    }
    LaunchedEffect(model.activeTab?.url) {
        address = model.activeTab?.url.orEmpty()
    }
    LaunchedEffect(model.imagesEnabled, model.adaptiveImagesPaused) {
        webView?.settings?.loadsImagesAutomatically = model.imagesEnabled
            && !model.adaptiveImagesPaused
    }

    Surface(
        color = Background,
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (page) {
                Page.HOME -> HomePage(
                    model = model,
                    incognito = incognito,
                    onSearch = { text ->
                        UrlInput.resolve(text, model.searchUrl)?.let { navigate(model, it) }
                        page = Page.BROWSER
                    },
                    onOpen = { navigate(model, it); page = Page.BROWSER },
                    onAddShortcut = { shortcutDraft = ""; showShortcutDialog = true },
                    onRemoveShortcut = model::removeShortcut,
                    onMoveShortcut = model::moveShortcut,
                    onMenu = { showMenu = true },
                )
                Page.BROWSER -> BrowserPage(
                    model = model,
                    webView = webView ?: error("Browser WebView was not created"),
                    address = address,
                    onAddressChange = { address = it },
                    onNavigate = { text ->
                        UrlInput.resolve(text, model.searchUrl)?.let { navigate(model, it) }
                    },
                    onMenu = { showMenu = true },
                )
                Page.TABS -> TabsPage(
                    model = model,
                    onSelect = { model.setActive(it); page = Page.BROWSER },
                    onClose = model::closeTab,
                    onNew = { model.createTab(); page = Page.BROWSER },
                )
                Page.HISTORY -> ListPage(
                    title = "History",
                    items = model.history,
                    onOpen = { navigate(model, it); page = Page.BROWSER },
                    onRemove = { url -> model.history.removeAll { it.second == url }; model.savePreferences() },
                )
                Page.BOOKMARKS -> ListPage(
                    title = "Bookmarks",
                    items = model.bookmarks,
                    onOpen = { navigate(model, it); page = Page.BROWSER },
                    onRemove = model::removeBookmark,
                )
                Page.SETTINGS -> SettingsPage(
                    model = model,
                    activity = activity,
                    webView = webView,
                    incognito = incognito,
                    onEditHomepage = { model.homepageUrl = it; model.savePreferences() },
                    onOpenDownloads = {
                        try {
                            context.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "Downloads are unavailable", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
                }
            }
            BottomBar(
                page = page,
                backEnabled = page == Page.BROWSER && webView?.canGoBack() == true,
                forwardEnabled = page == Page.BROWSER && webView?.canGoForward() == true,
                onBack = { if (webView?.canGoBack() == true) webView.goBack() },
                onForward = { if (webView?.canGoForward() == true) webView.goForward() },
                onHome = {
                    if (model.homepageUrl == START_PAGE) page = Page.HOME
                    else { navigate(model, model.homepageUrl); page = Page.BROWSER }
                },
                onTabs = { page = Page.TABS },
                onSettings = { page = Page.SETTINGS },
                incognito = incognito,
                tabCount = model.tabs.size,
            )
        }
    }

    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = SurfaceColor,
            contentWindowInsets = { WindowInsets.navigationBars },
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
                Text(if (incognito) "Incognito options" else "More", color = MainText, fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                MenuAction("New tab") { model.createTab(); page = Page.BROWSER; showMenu = false }
                MenuAction(if (incognito) "Close Incognito" else "New incognito tab") {
                    showMenu = false
                    if (incognito) activity.finish() else {
                        page = Page.HOME
                        activity.suspendWebView()
                        ContextCompat.startActivity(activity, Intent(activity, IncognitoActivity::class.java), null)
                    }
                }
                MenuAction("History") { page = Page.HISTORY; showMenu = false }
                MenuAction("Bookmarks") { page = Page.BOOKMARKS; showMenu = false }
                MenuAction("Bookmark page") { model.addBookmark(); page = Page.BROWSER; showMenu = false }
                MenuAction("Share page") {
                    model.activeTab?.url?.let { sharePage(activity, it) }
                    showMenu = false
                }
                MenuAction("Find in page") { model.showFind = true; showMenu = false }
                MenuAction("Settings") { page = Page.SETTINGS; showMenu = false }
            }
        }
    }

    if (showShortcutDialog) {
        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            containerColor = SurfaceColor,
            title = { Text("Add shortcut", color = MainText) },
            text = {
                OutlinedTextField(
                    value = shortcutDraft,
                    onValueChange = { shortcutDraft = it },
                    label = { Text("Website URL") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    model.addShortcut(shortcutDraft)
                    showShortcutDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showShortcutDialog = false }) { Text("Cancel") } },
        )
    }

    if (model.showFind) {
        AlertDialog(
            onDismissRequest = { model.showFind = false },
            containerColor = SurfaceColor,
            title = { Text("Find in page", color = MainText) },
            text = {
                OutlinedTextField(
                    value = model.findText,
                    onValueChange = { model.findText = it; webView?.findAllAsync(it) },
                    label = { Text("Text") },
                    singleLine = true,
                )
            },
            confirmButton = { TextButton(onClick = { webView?.clearMatches(); model.showFind = false }) { Text("Done") } },
        )
    }

    if (model.errorMessage.isNotBlank() && page == Page.BROWSER) {
        AlertDialog(
            onDismissRequest = { model.errorMessage = "" },
            containerColor = SurfaceColor,
            title = { Text("Page unavailable", color = MainText) },
            text = { Text(model.errorMessage, color = SecondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    model.errorMessage = ""
                    val view = webView
                    val url = model.activeTab?.url
                    if (view?.url.isNullOrBlank() && url != null) view?.loadUrl(url) else view?.reload()
                }) { Text("Retry") }
            },
            dismissButton = { TextButton(onClick = { model.errorMessage = "" }) { Text("Close") } },
        )
    }
}

@Composable
private fun HomePage(
    model: BrowserModel,
    incognito: Boolean,
    onSearch: (String) -> Unit,
    onOpen: (String) -> Unit,
    onAddShortcut: () -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onMoveShortcut: (Int, Int) -> Unit,
    onMenu: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("RAZY", color = MainText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(if (incognito) "PRIVATE BROWSING" else "LIGHT. FAST. YOURS.",
                    color = SecondaryText, fontSize = 11.sp, letterSpacing = 1.4.sp)
            }
            TextButton(onClick = onMenu) { Text("More", color = SecondaryText) }
        }
        Spacer(Modifier.height(26.dp))
        TextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search or enter address", color = SecondaryText) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go,
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { onSearch(search) }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SurfaceColor,
                unfocusedContainerColor = SurfaceColor,
                focusedTextColor = MainText,
                unfocusedTextColor = MainText,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        Spacer(Modifier.height(26.dp))
        SectionTitle("Quick access")
        Spacer(Modifier.height(10.dp))
        model.shortcuts.chunked(2).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { columnIndex, name ->
                    val index = rowIndex * 2 + columnIndex
                    ShortcutCard(
                        name = name,
                        onClick = {
                            val url = when (name.lowercase()) {
                                "google" -> "https://www.google.com"
                                "youtube" -> "https://www.youtube.com"
                                "github" -> "https://github.com"
                                else -> UrlInput.resolve(name, model.searchUrl) ?: return@ShortcutCard
                            }
                            onOpen(url)
                        },
                        onRemove = { onRemoveShortcut(name) },
                        onMoveUp = { if (index > 0) onMoveShortcut(index, index - 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        Card(
            onClick = onAddShortcut,
            colors = CardDefaults.cardColors(containerColor = SurfaceColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(62.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("+  Add shortcut", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(26.dp))
        SectionTitle("Recently visited")
        Spacer(Modifier.height(8.dp))
        if (model.history.isEmpty()) {
            Text("Your recent pages will appear here.", color = SecondaryText, fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 12.dp))
        } else {
            model.history.take(5).forEach { (title, url) ->
                TextButton(onClick = { onOpen(url) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(title, color = MainText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(url, color = SecondaryText, fontSize = 12.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutCard(
    name: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.height(72.dp).combinedClickable(onClick = onClick, onLongClick = onRemove),
        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(SurfaceSecondary),
                contentAlignment = Alignment.Center,
            ) {
                Text(name.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Text(name, color = MainText, fontSize = 14.sp, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onMoveUp, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("↕", color = SecondaryText)
            }
        }
    }
}

@Composable
private fun BrowserPage(
    model: BrowserModel,
    webView: WebView,
    address: String,
    onAddressChange: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onMenu: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(Background).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (model.activeTab?.url?.startsWith("https://") == true) "HTTPS" else "HTTP",
                color = if (model.activeTab?.url?.startsWith("https://") == true) {
                    MaterialTheme.colorScheme.primary
                } else SecondaryText,
                fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(6.dp))
            TextField(
                value = address,
                onValueChange = onAddressChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Search or enter address") },
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { onNavigate(address) }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SurfaceColor,
                    unfocusedContainerColor = SurfaceColor,
                    focusedTextColor = MainText,
                    unfocusedTextColor = MainText,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
            TextButton(onClick = {
                if (model.loading) {
                    webView.stopLoading()
                    model.loading = false
                } else {
                    webView.reload()
                }
            }) {
                Text(if (model.loading) "×" else "↻", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
            }
            TextButton(onClick = onMenu) { Text("⋮", color = MainText, fontSize = 20.sp) }
        }
        if (model.loading) {
            androidx.compose.material3.LinearProgressIndicator(
                progress = { model.progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Background,
            )
        } else {
            Spacer(Modifier.height(2.dp))
        }
        key(webView) {
            AndroidView(
                // The same WebView is reused, so detach it from its previous holder first.
                factory = { webView.apply { (parent as? ViewGroup)?.removeView(this) } },
                // Keep the native view from drawing over the toolbar and its menu button.
                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            )
        }
    }
}

@Composable
private fun TabsPage(
    model: BrowserModel,
    onSelect: (BrowserTab) -> Unit,
    onClose: (BrowserTab) -> Unit,
    onNew: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tabs", color = MainText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f))
            Text("${model.tabs.size} / ${model.tabLimit}", color = SecondaryText)
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onNew) { Text("+ New", color = MaterialTheme.colorScheme.primary) }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 155.dp),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(model.tabs, key = { it.id }) { tab ->
                Card(
                    onClick = { onSelect(tab) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (tab.id == model.activeId) SurfaceSecondary else SurfaceColor,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(142.dp),
                ) {
                    Column(Modifier.fillMaxSize().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val favicon = if (tab.id == model.activeId) model.activeFavicon else null
                            if (favicon != null) {
                                Image(
                                    bitmap = favicon.asImageBitmap(),
                                    contentDescription = "Page favicon",
                                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(5.dp)),
                                )
                            } else {
                                Text(
                                    "●",
                                    color = if (tab.id == model.activeId) MaterialTheme.colorScheme.primary
                                    else SecondaryText,
                                    fontSize = 10.sp,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (tab.id == model.activeId) "Active" else "Suspended",
                                color = SecondaryText, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onClose(tab) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                                Text("×", color = MainText, fontSize = 18.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tab.title, color = MainText, fontWeight = FontWeight.Medium,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(5.dp))
                        Text(tab.url, color = SecondaryText, fontSize = 11.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Text(
            "Inactive tabs keep only their address and title. Restoring one reloads the page; unsaved site state may be lost.",
            color = SecondaryText, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}

@Composable
private fun ListPage(
    title: String,
    items: List<Pair<String, String>>,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Text(title, color = MainText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 18.dp))
        if (items.isEmpty()) Text("Nothing here yet.", color = SecondaryText)
        items.forEach { (label, url) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onOpen(url) }, modifier = Modifier.weight(1f)) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(label, color = MainText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(url, color = SecondaryText, fontSize = 12.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
                TextButton(onClick = { onRemove(url) }) { Text("×", color = SecondaryText) }
            }
            Divider(color = Border)
        }
    }
}

@Composable
private fun SettingsPage(
    model: BrowserModel,
    activity: MainActivity,
    webView: WebView?,
    incognito: Boolean,
    onEditHomepage: (String) -> Unit,
    onOpenDownloads: () -> Unit,
) {
    var showHomepageDialog by remember { mutableStateOf(false) }
    var homepageDraft by remember(model.homepageUrl) { mutableStateOf(model.homepageUrl) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Text("Settings", color = MainText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 18.dp))
        SettingsSection("Performance")
        Text("Mode", color = SecondaryText, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf("Extreme Lite", "Balanced", "Adaptive").forEach { mode ->
                TextButton(
                    onClick = {
                        model.performanceMode = mode
                        model.adaptiveImagesPaused = false
                        model.savePreferences()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (model.performanceMode == mode) MaterialTheme.colorScheme.primary
                        else SecondaryText,
                    ),
                ) { Text(mode, fontSize = 11.sp) }
            }
        }
        Text(
            when (model.performanceMode) {
                "Adaptive" -> "Pauses webpage images temporarily when Android reports memory pressure."
                "Balanced" -> "Keeps normal image loading and uses one active WebView."
                else -> "One active WebView; inactive tabs retain lightweight metadata."
            },
            color = SecondaryText, fontSize = 12.sp,
        )
        SettingsSection("Appearance")
        Text("Dark theme", color = MainText)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Blue", "Teal", "Violet", "Amber").forEach { accent ->
                TextButton(
                    onClick = { model.accentName = accent; model.savePreferences() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (model.accentName == accent) MaterialTheme.colorScheme.primary
                        else SecondaryText,
                    ),
                ) { Text(accent, fontSize = 12.sp) }
            }
        }
        SettingToggle("Data Saver", "Turn off webpage images; scripts remain enabled.",
            model.dataSaver, onChecked = {
                model.dataSaver = it
                model.imagesEnabled = !it
                model.savePreferences()
                webView?.settings?.loadsImagesAutomatically =
                    model.imagesEnabled && !model.adaptiveImagesPaused
            })
        SettingsSection("Privacy")
        SettingToggle("Load images", "Allow webpage images when Data Saver is off.",
            model.imagesEnabled, onChecked = {
                model.imagesEnabled = it
                if (it) model.dataSaver = false
                model.savePreferences()
                webView?.settings?.loadsImagesAutomatically = it && !model.adaptiveImagesPaused
            })
        SettingAction("Clear browsing history") {
            model.clearHistory()
            activity.clearBrowserHistory()
            Toast.makeText(activity, "History cleared", Toast.LENGTH_SHORT).show()
        }
        SettingAction("Clear WebView cache") {
            if (RustCore.shouldClearCache(true)) activity.clearBrowserCache()
            Toast.makeText(activity, "WebView cache cleared", Toast.LENGTH_SHORT).show()
        }
        SettingAction("Clear cookies") {
            CookieManager.getInstance().removeAllCookies { removed ->
                CookieManager.getInstance().flush()
                Toast.makeText(activity, if (removed) "Cookies cleared" else "No cookies to clear",
                    Toast.LENGTH_SHORT).show()
            }
        }
        SettingsSection("Browser")
        Text("Default search engine", color = SecondaryText, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            listOf("Google", "Bing", "DuckDuckGo").forEach { engine ->
                TextButton(
                    onClick = { model.searchEngine = engine; model.savePreferences() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (model.searchEngine == engine) MaterialTheme.colorScheme.primary
                        else SecondaryText,
                    ),
                ) { Text(engine) }
            }
        }
        SettingAction("Homepage: ${model.homepageUrl}") { showHomepageDialog = true }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Homepage", "Last tab").forEach { behavior ->
                TextButton(
                    onClick = { model.startupBehavior = behavior; model.savePreferences() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (model.startupBehavior == behavior) MaterialTheme.colorScheme.primary
                        else SecondaryText,
                    ),
                ) { Text("Start: $behavior", fontSize = 11.sp) }
            }
        }
        SettingsSection("Downloads")
        SettingAction("Open downloads") { onOpenDownloads() }
        SettingsSection("About")
        Text("Razy Browser 1.0.0", color = MainText, modifier = Modifier.padding(vertical = 5.dp))
        val webViewVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.getCurrentWebViewPackage()?.versionName ?: "unknown"
        } else {
            "system WebView"
        }
        Text("Android System WebView $webViewVersion", color = SecondaryText, fontSize = 13.sp)
        Text(
            if (incognito) "Incognito runs in an isolated app process. Session storage is cleared when it closes."
            else "Extreme Lite: one active WebView; other tabs retain navigation metadata only.",
            color = SecondaryText, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp),
        )
        Spacer(Modifier.height(16.dp))
    }

    if (showHomepageDialog) {
        AlertDialog(
            onDismissRequest = { showHomepageDialog = false },
            containerColor = SurfaceColor,
            title = { Text("Homepage URL", color = MainText) },
            text = {
                OutlinedTextField(
                    value = homepageDraft,
                    onValueChange = { homepageDraft = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    UrlInput.resolve(homepageDraft)?.let(onEditHomepage)
                    showHomepageDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHomepageDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingToggle(
    title: String,
    description: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MainText)
            Text(description, color = SecondaryText, fontSize = 12.sp)
        }
        Checkbox(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
private fun SettingAction(title: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(title, color = MainText, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun MenuAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = MainText, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = MainText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun BottomBar(
    page: Page,
    backEnabled: Boolean,
    forwardEnabled: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onTabs: () -> Unit,
    onSettings: () -> Unit,
    incognito: Boolean,
    tabCount: Int,
) {
    Row(
        Modifier.fillMaxWidth().background(SurfaceColor).padding(horizontal = 4.dp, vertical = 5.dp)
            .imePadding(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavButton("‹", "Back", backEnabled, onBack)
        NavButton("›", "Forward", forwardEnabled, onForward)
        NavButton("⌂", "Home", page == Page.HOME, onHome)
        NavButton("${if (incognito) "◉" else "▢"} $tabCount", "Tabs", page == Page.TABS, onTabs)
        NavButton("⚙", "Settings", page == Page.SETTINGS, onSettings)
    }
}

@Composable
private fun NavButton(symbol: String, label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = label !in setOf("Back", "Forward") || selected,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(symbol, color = if (selected) MaterialTheme.colorScheme.primary else SecondaryText, fontSize = 17.sp)
            Text(label, color = if (selected) MaterialTheme.colorScheme.primary else SecondaryText, fontSize = 9.sp)
        }
    }
}

private fun navigate(model: BrowserModel, url: String) {
    model.updateActive(url = url, title = url)
    model.errorMessage = ""
    model.navigationRequest++
}

private fun sharePage(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
    }
    context.startActivity(Intent.createChooser(intent, "Share page"))
}
