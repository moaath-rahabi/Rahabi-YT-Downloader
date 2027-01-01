package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.CookieStore
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CookieStoreTest {

    @Test
    fun parseCookieHeader_parsesPairsAndSkipsMalformedOrControlEntries() {
        val raw = "sessionid=abc%3D123==; ds_user_id=998877; ; =broken; bad\nkey=1; badval=hello\tworld; csrftoken=xyz"
        val parsed = CookieStore.parseCookieHeader(raw)

        assertEquals(3, parsed.size)
        assertEquals("abc%3D123==", parsed["sessionid"])
        assertEquals("998877", parsed["ds_user_id"])
        assertEquals("xyz", parsed["csrftoken"])
        assertFalse(parsed.containsKey("bad\nkey"))
        assertFalse(parsed.containsKey("badval"))
    }

    @Test
    fun parseCookieHeader_handlesNullAndBlank() {
        assertTrue(CookieStore.parseCookieHeader(null).isEmpty())
        assertTrue(CookieStore.parseCookieHeader("   ").isEmpty())
    }

    @Test
    fun hasAuthCookies_validatesPlatformRequirements() {
        assertTrue(CookieStore.hasAuthCookies(SocialAccountPlatform.INSTAGRAM, mapOf("sessionid" to "abc")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.INSTAGRAM, mapOf("csrftoken" to "xyz")))

        // Facebook requires BOTH c_user and xs
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.FACEBOOK, mapOf("c_user" to "123")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.FACEBOOK, mapOf("xs" to "tok")))
        assertTrue(CookieStore.hasAuthCookies(SocialAccountPlatform.FACEBOOK, mapOf("c_user" to "123", "xs" to "tok")))

        // X / Twitter requires both auth_token and ct0
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.TWITTER_X, mapOf("auth_token" to "x_tok")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.TWITTER_X, mapOf("ct0" to "csrf")))
        assertTrue(CookieStore.hasAuthCookies(SocialAccountPlatform.TWITTER_X, mapOf("auth_token" to "x_tok", "ct0" to "csrf")))

        // Threads requires sessionid
        assertTrue(CookieStore.hasAuthCookies(SocialAccountPlatform.THREADS, mapOf("sessionid" to "th_tok")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.THREADS, mapOf("csrftoken" to "csrf")))

        // TikTok accepts any of sessionid, sid_tt, uid_tt
        assertTrue(CookieStore.hasAuthCookies(SocialAccountPlatform.TIKTOK, mapOf("sid_tt" to "tt123")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.TIKTOK, mapOf("tt_webid" to "anon")))

        // Placeholder / deleted / empty-quoted cookies must NOT count as active session
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.INSTAGRAM, mapOf("sessionid" to "\"\"")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.INSTAGRAM, mapOf("sessionid" to "deleted")))
        assertFalse(CookieStore.hasAuthCookies(SocialAccountPlatform.FACEBOOK, mapOf("c_user" to "123", "xs" to "null")))
    }

    @Test
    fun formatNetscapeCookies_writesValidHeaderAndTabSeparatedLines() {
        val formatted = CookieStore.formatNetscapeCookies(
            domains = listOf(".x.com", "twitter.com"),
            cookies = mapOf("auth_token" to "tok123", "ct0" to "csrf456"),
            expiryEpochSeconds = 1800000000L
        )
        val lines = formatted.trimEnd().lines()
        assertEquals("# Netscape HTTP Cookie File", lines[0])
        assertEquals("# Local cookies exported by Rahabi Downloader", lines[1])
        assertEquals(6, lines.size)

        val xAuthCols = lines[2].split('\t')
        assertEquals(7, xAuthCols.size)
        assertEquals(".x.com", xAuthCols[0])
        assertEquals("TRUE", xAuthCols[1])
        assertEquals("/", xAuthCols[2])
        assertEquals("TRUE", xAuthCols[3])
        assertEquals("1800000000", xAuthCols[4])
        assertEquals("auth_token", xAuthCols[5])
        assertEquals("tok123", xAuthCols[6])

        val twitterCols = lines[4].split('\t')
        assertEquals(7, twitterCols.size)
        assertEquals("twitter.com", twitterCols[0])
        assertEquals("FALSE", twitterCols[1])
    }

    @Test
    fun sanitizeWebViewUserAgent_removesWvAndVersionTokens() {
        val stockUa = "Mozilla/5.0 (Linux; Android 15; Pixel 10 Pro Build/AP3A; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.100 Mobile Safari/537.36"
        val clean = CookieStore.sanitizeWebViewUserAgent(stockUa)
        assertFalse(clean.contains("; wv"))
        assertFalse(clean.contains("Version/4.0"))
        assertTrue(clean.contains("Chrome/131.0.6778.100"))
        assertFalse(clean.contains("  "))
    }

    @Test
    fun platformForMedia_mapsSupportedAccountPlatformsOnly() {
        assertEquals(SocialAccountPlatform.INSTAGRAM, CookieStore.platformForMedia(MediaPlatform.INSTAGRAM))
        assertEquals(SocialAccountPlatform.FACEBOOK, CookieStore.platformForMedia(MediaPlatform.FACEBOOK))
        assertEquals(SocialAccountPlatform.TWITTER_X, CookieStore.platformForMedia(MediaPlatform.TWITTER_X))
        assertEquals(SocialAccountPlatform.THREADS, CookieStore.platformForMedia(MediaPlatform.THREADS))
        assertEquals(SocialAccountPlatform.TIKTOK, CookieStore.platformForMedia(MediaPlatform.TIKTOK))
        assertNull(CookieStore.platformForMedia(MediaPlatform.YOUTUBE))
        assertNull(CookieStore.platformForMedia(MediaPlatform.VIMEO))
        assertNull(CookieStore.platformForMedia(MediaPlatform.OTHER))
    }

    @Test
    fun parseNetscapeCookies_roundTripsFormattedCookiesAndInstagramDomains() {
        assertTrue(SocialAccountPlatform.INSTAGRAM.netscapeDomains.contains("i.instagram.com"))
        assertTrue(SocialAccountPlatform.INSTAGRAM.netscapeDomains.contains(".instagram.com"))

        val formatted = CookieStore.formatNetscapeCookies(
            domains = SocialAccountPlatform.INSTAGRAM.netscapeDomains,
            cookies = mapOf("sessionid" to "sess_abc", "csrftoken" to "csrf_xyz"),
            expiryEpochSeconds = 1900000000L
        )
        val parsed = CookieStore.parseNetscapeCookies(formatted)
        assertEquals("sess_abc", parsed["sessionid"])
        assertEquals("csrf_xyz", parsed["csrftoken"])
    }
}
