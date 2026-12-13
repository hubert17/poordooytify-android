package com.eddyizm.tempus.util

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object CreatePluginUrlBuilder {

    @JvmStatic
    fun buildPluginUrl(
        baseUrl: String,
        username: String?,
        themeMode: String,
        accentHex: String,
        token: String?,
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val normalizedTheme = if (themeMode.equals("light", ignoreCase = true)) "light" else "dark"
        val normalizedAccent = accentHex.trim().ifEmpty { "#22c57e" }

        val params = LinkedHashMap<String, String>()
        params["client"] = "poordooytify"
        params["theme"] = normalizedTheme
        params["accent"] = normalizedAccent

        val cleanUser = username?.trim().orEmpty()
        if (cleanUser.isNotEmpty()) {
            params["username"] = cleanUser
        }

        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isNotEmpty()) {
            params["token"] = cleanToken
        }

        val query = params.entries.joinToString("&") { (k, v) ->
            "${encodeParam(k)}=${encodeParam(v)}"
        }
        val separator = if (cleanBase.contains("?")) "&" else "?"
        return "$cleanBase$separator$query"
    }

    /**
     * Signature used by CreatePlaylistViewModel to decide whether the retained WebView
     * needs a fresh load. Excludes themeMode so Dark/Light switches can update live via
     * window.__poordooytifySetTheme(...) without discarding unsaved drafts.
     */
    @JvmStatic
    fun buildLoadSignature(
        baseUrl: String,
        username: String?,
        accentHex: String,
        token: String?,
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cleanUser = username?.trim().orEmpty()
        val cleanAccent = accentHex.trim().lowercase(Locale.US)
        val tokenHash = token?.trim()?.hashCode() ?: 0
        return "$cleanBase|$cleanUser|$cleanAccent|$tokenHash"
    }

    @JvmStatic
    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            URI(url.trim()).host?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeParam(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
    }
}
