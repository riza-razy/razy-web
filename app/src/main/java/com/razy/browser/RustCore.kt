package com.razy.browser

import android.util.Log

internal object RustCore {
    private const val TAG = "RAZY-Rust"
    private val loaded: Boolean = try {
        System.loadLibrary("razy_core")
        true
    } catch (error: UnsatisfiedLinkError) {
        Log.w(TAG, "Rust core is not packaged; using conservative Kotlin defaults", error)
        false
    }

    fun tabLimit(memoryClassMb: Int, largeHeap: Boolean): Int =
        if (loaded) nativeTabLimit(memoryClassMb, largeHeap) else 8

    private val maxTitleBytes: Int by lazy {
        if (loaded) nativeHistoryTitleLimit() else 256
    }

    val historyEntryLimit: Int by lazy {
        if (loaded) nativeHistoryEntryLimit() else 100
    }

    fun shouldClearCache(requested: Boolean): Boolean =
        if (loaded) nativeShouldClearCache(requested) else requested

    fun boundedTitle(title: String): String {
        val limit = maxTitleBytes
        var index = 0
        var bytes = 0
        return buildString {
            while (index < title.length) {
                val codePoint = Character.codePointAt(title, index)
                val charCount = Character.charCount(codePoint)
                val width = when {
                    codePoint <= 0x7f -> 1
                    codePoint <= 0x7ff -> 2
                    codePoint <= 0xffff -> 3
                    else -> 4
                }
                if (bytes + width > limit) break
                appendCodePoint(codePoint)
                bytes += width
                index += charCount
            }
        }
    }

    @JvmStatic
    private external fun nativeTabLimit(memoryClassMb: Int, largeHeap: Boolean): Int

    @JvmStatic
    private external fun nativeHistoryTitleLimit(): Int

    @JvmStatic
    private external fun nativeHistoryEntryLimit(): Int

    @JvmStatic
    private external fun nativeShouldClearCache(requested: Boolean): Boolean
}
