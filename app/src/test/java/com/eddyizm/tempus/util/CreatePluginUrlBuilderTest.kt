package com.eddyizm.tempus.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatePluginUrlBuilderTest {

    @Test
    fun buildPluginUrl_encodesParamsAndIncludesTokenWhenPresent() {
        val url = CreatePluginUrlBuilder.buildPluginUrl(
            baseUrl = "https://ytm-deck.bernardgabon.com/",
            username = "hubert 17+test",
            themeMode = "light",
            accentHex = "#22c57e",
            token = "sec ret=1",
        )

        assertTrue(url.startsWith("https://ytm-deck.bernardgabon.com?"))
        assertTrue(url.contains("client=poordooytify"))
        assertTrue(url.contains("theme=light"))
        assertTrue(url.contains("accent=%2322c57e"))
        assertTrue(url.contains("username=hubert%2017%2Btest"))
        assertTrue(url.contains("token=sec%20ret%3D1"))
    }

    @Test
    fun buildPluginUrl_omitsBlankTokenAndUsernameAndDefaultsThemeToDark() {
        val url = CreatePluginUrlBuilder.buildPluginUrl(
            baseUrl = "https://ytm-deck.bernardgabon.com",
            username = "   ",
            themeMode = "unexpected",
            accentHex = "#10b981",
            token = "",
        )

        assertTrue(url.contains("client=poordooytify"))
        assertTrue(url.contains("theme=dark"))
        assertTrue(url.contains("accent=%2310b981"))
        assertFalse(url.contains("username="))
        assertFalse(url.contains("token="))
    }

    @Test
    fun buildLoadSignature_ignoresThemeChangesAndTracksIdentityOrHostChanges() {
        val darkSig = CreatePluginUrlBuilder.buildLoadSignature(
            baseUrl = "https://ytm-deck.bernardgabon.com/",
            username = "hubert17",
            accentHex = "#22C57E",
            token = "abc",
        )
        val normalizedSig = CreatePluginUrlBuilder.buildLoadSignature(
            baseUrl = "https://ytm-deck.bernardgabon.com",
            username = "hubert17",
            accentHex = "#22c57e",
            token = "abc",
        )
        val otherUserSig = CreatePluginUrlBuilder.buildLoadSignature(
            baseUrl = "https://ytm-deck.bernardgabon.com",
            username = "alice",
            accentHex = "#22c57e",
            token = "abc",
        )

        assertEquals(darkSig, normalizedSig)
        assertNotEquals(darkSig, otherUserSig)
    }

    @Test
    fun extractHost_parsesValidUrlsAndReturnsNullOnInvalidOrBlank() {
        assertEquals(
            "ytm-deck.bernardgabon.com",
            CreatePluginUrlBuilder.extractHost("https://YTM-Deck.bernardgabon.com:8443/path?a=1"),
        )
        assertNull(CreatePluginUrlBuilder.extractHost("   "))
        assertNull(CreatePluginUrlBuilder.extractHost("not a valid uri :::"))
    }
}
