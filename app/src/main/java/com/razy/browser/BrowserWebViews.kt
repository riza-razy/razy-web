package com.razy.browser

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.os.Message
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Settings shared by the main WebView and login popups. */
internal fun WebView.applyRazyDefaults(incognito: Boolean) {
    // Without explicit MATCH_PARENT, Compose measures WebView as WRAP_CONTENT, which breaks
    // CSS viewport heights (collapsed or misplaced full-screen layers and login dialogs).
    layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.setSupportMultipleWindows(true)
    settings.safeBrowsingEnabled = true
    CookieManager.getInstance().setAcceptCookie(true)
    // Embedded sign-in frames need third-party cookies. Incognito keeps them blocked.
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, !incognito)
    if (incognito) importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
}

/**
 * Hosts a window.open() / target=_blank window in a dialog, so window.opener keeps working.
 * The header always shows the address, so people can see where they are signing in.
 */
internal fun openPopupWindow(
    activity: Activity,
    resultMsg: Message,
    incognito: Boolean,
    downloads: DownloadListener,
    overrideUrl: (WebResourceRequest) -> Boolean,
    onClosed: (Dialog) -> Unit,
): Dialog? {
    val transport = resultMsg.obj as? WebView.WebViewTransport ?: return null
    val dialog = Dialog(activity, android.R.style.Theme_Material_NoActionBar)
    val address = TextView(activity).apply {
        setTextColor(Color.WHITE)
        maxLines = 1
        setPadding(24, 0, 24, 0)
    }
    val popup = WebView(activity).apply {
        applyRazyDefaults(incognito)
        setDownloadListener(downloads)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                overrideUrl(request)

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                address.text = url
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                dialog.dismiss()
                return true
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onCloseWindow(window: WebView) = dialog.dismiss()
        }
    }
    val header = LinearLayout(activity).apply {
        gravity = android.view.Gravity.CENTER_VERTICAL
        addView(address, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(Button(activity).apply {
            text = "Close"
            setOnClickListener { dialog.dismiss() }
        })
    }
    val root = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        fitsSystemWindows = true
        addView(header)
        addView(popup, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }
    dialog.setContentView(root)
    dialog.setOnKeyListener { _, keyCode, event ->
        if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && popup.canGoBack()) {
            popup.goBack()
            true
        } else {
            false
        }
    }
    dialog.setOnDismissListener {
        root.removeView(popup)
        popup.destroy()
        onClosed(dialog)
    }
    dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    dialog.show()
    transport.webView = popup
    resultMsg.sendToTarget()
    return dialog
}
