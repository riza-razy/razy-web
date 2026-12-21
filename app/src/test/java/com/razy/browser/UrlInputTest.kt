package com.razy.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlInputTest {
    @Test
    fun addsHttpsToBareHost() {
        assertEquals("https://example.com", UrlInput.resolve("example.com"))
    }

    @Test
    fun preservesExplicitHttpScheme() {
        assertEquals("http://example.com/path", UrlInput.resolve("http://example.com/path"))
    }

    @Test
    fun encodesSearchQueries() {
        assertEquals(
            "https://www.google.com/search?q=razy+browser",
            UrlInput.resolve("razy browser"),
        )
    }

    @Test
    fun supportsAlternativeSearchEngine() {
        assertEquals(
            "https://duckduckgo.com/?q=rust+browser",
            UrlInput.resolve("rust browser", "https://duckduckgo.com/?q="),
        )
    }

    @Test
    fun rejectsEmptyInput() {
        assertNull(UrlInput.resolve("  "))
    }

    @Test
    fun treatsMalformedUrlAsSearchText() {
        assertEquals(
            "https://www.google.com/search?q=https%3A%2F%2F%5Bbroken",
            UrlInput.resolve("https://[broken"),
        )
    }
}
