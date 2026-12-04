package com.barcodesaver.app.barcode

import java.net.URI

/**
 * Returns a normalized `http://` or `https://` URL string when [text] represents an openable
 * web URL, or `null` otherwise.
 */
fun extractOpenableUrl(text: String): String? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null

    val lower = trimmed.lowercase()
    val candidate = when {
        lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
        lower.startsWith("www.") -> "https://$trimmed"
        else -> return null
    }

    val uri = try {
        URI(candidate)
    } catch (_: Exception) {
        return null
    }

    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null

    val host = uri.host ?: return null
    if (host.isBlank()) return null

    val isValidHost = host.equals("localhost", ignoreCase = true) ||
        (!host.startsWith(".") &&
            !host.endsWith(".") &&
            host.contains('.') &&
            host.split('.').all { it.isNotEmpty() })

    return if (isValidHost) candidate else null
}
