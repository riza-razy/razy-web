package com.razy.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class StartupTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homepageShowsBrandAndSearchField() {
        composeRule.onNodeWithText("RAZY").assertIsDisplayed()
        composeRule.onNodeWithText("Search or enter address").assertIsDisplayed()
    }
}
