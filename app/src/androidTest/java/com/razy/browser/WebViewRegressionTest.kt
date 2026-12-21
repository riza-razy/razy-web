package com.razy.browser

import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.CookieManager
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WebViewRegressionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun webViewIsConfiguredForTouchAndLogin() {
        composeRule.runOnUiThread {
            val activity = composeRule.activity
            val view = activity.obtainWebView(BrowserModel(activity, false))
            assertEquals(MATCH_PARENT, view.layoutParams.width)
            assertEquals(MATCH_PARENT, view.layoutParams.height)
            assertTrue(view.settings.supportMultipleWindows())
            assertTrue(CookieManager.getInstance().acceptThirdPartyCookies(view))
        }
    }
}
