package com.razy.browser

import java.net.URI
import java.net.URLEncoder

internal object UrlInput {
    fun resolve(input: String, searchEngine: String = "https://www.google.com/search?q="): String? {
        val value = input.trim()
        if (value.isEmpty()) return null

        if (value.any { it.isWhitespace() }) {
            return searchEngine + URLEncoder.encode(value, "UTF-8")
        }

        val candidate = if ("://" in value) value else "https://$value"
        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host
            if ((scheme != "http" && scheme != "https") || host.isNullOrBlank()) {
                searchEngine + URLEncoder.encode(value, "UTF-8")
            } else {
                uri.toASCIIString()
            }
        } catch (_: IllegalArgumentException) {
            searchEngine + URLEncoder.encode(value, "UTF-8")
        } catch (_: java.net.URISyntaxException) {
            searchEngine + URLEncoder.encode(value, "UTF-8")
        }
    }
}
