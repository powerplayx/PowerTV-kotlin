package com.powerplayx.powertv.util

/**
 * Resolves the logo value stored in the catalogue into a network URL.
 *
 * The Android package contains no channel artwork: relative logo paths are
 * served from [CATALOG_BASE_URL], and absolute image URLs stay on their
 * original host.
 */
object LogoUrl {
    const val CATALOG_BASE_URL = "https://powerplayx.com/PowerTV/"

    private val httpUrl = Regex("^https?://[^\\s]+$", RegexOption.IGNORE_CASE)
    private val otherScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    fun resolve(raw: String?, base: String = CATALOG_BASE_URL): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null

        val encoded = value
            .replace(" ", "%20")
            .replace("\"", "%22")
            .replace("<", "%3C")
            .replace(">", "%3E")

        if (httpUrl.matches(encoded)) return encoded
        if (encoded.startsWith("//")) return "https:$encoded"
        if (otherScheme.containsMatchIn(encoded)) return null

        val baseUrl = base.trimEnd('/') + "/"
        val origin = originOf(baseUrl) ?: return null
        if (encoded.startsWith("/")) return origin + encoded
        if (encoded.startsWith("PowerTV/", ignoreCase = true)) return "$origin/$encoded"
        return baseUrl + encoded.removePrefix("./")
    }

    private fun originOf(url: String): String? {
        val scheme = url.indexOf("://")
        if (scheme <= 0) return null
        val hostStart = scheme + 3
        val hostEnd = url.indexOf('/', hostStart).let { if (it == -1) url.length else it }
        return url.substring(0, hostEnd)
    }
}
