package com.example.data

import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Locale

private val trackingParameters = setOf("fbclid", "gclid", "ref")
private val hexDigits = "0123456789abcdef"

internal fun canonicalizeArticleUrl(raw: String): String {
    val trimmed = raw.trim()
    val url = runCatching { URI(trimmed) }.getOrNull() ?: return trimmed
    val host = url.host ?: return trimmed
    val authority = url.rawAuthority
    val hostStart = authority.lastIndexOf('@') + 1
    val canonicalAuthority = authority.replaceRange(hostStart, hostStart + host.length, host.lowercase(Locale.ROOT))
    val query = url.rawQuery?.split('&')?.filterNot { parameter ->
        val rawName = parameter.substringBefore('=')
        val name = runCatching { URLDecoder.decode(rawName, "UTF-8") }.getOrDefault(rawName)
            .lowercase(Locale.ROOT)
        name.startsWith("utm_") || name in trackingParameters
    }

    return buildString {
        append(url.scheme).append("://").append(canonicalAuthority).append(url.rawPath)
        if (!query.isNullOrEmpty()) append('?').append(query.joinToString("&"))
        url.rawFragment?.let { append('#').append(it) }
    }
}

internal fun stableArticleId(sourceName: String, canonicalUrl: String): String {
    val hash = MessageDigest.getInstance("SHA-256")
        .digest("$sourceName\n$canonicalUrl".toByteArray(Charsets.UTF_8))
    // Store 128 bits of the digest in lowercase hex.
    return buildString(32) {
        for (byte in hash.take(16)) {
            val value = byte.toInt() and 0xff
            append(hexDigits[value ushr 4])
            append(hexDigits[value and 0x0f])
        }
    }
}
