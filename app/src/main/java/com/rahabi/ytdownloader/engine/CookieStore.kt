package com.rahabi.ytdownloader.engine

import android.content.Context
import android.webkit.CookieManager
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.model.LinkedAccountStatus
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import java.io.File

data class SaveCookiesResult(
    val success: Boolean,
    val cookieCount: Int,
    val hasAuthSession: Boolean
)

/**
 * Stores and exports per-platform WebView cookies locally in Netscape format for yt-dlp.
 * Files reside under [Context.getNoBackupFilesDir] so session credentials never leave the device.
 */
object CookieStore {

    private val wvTokenRegex = Regex(""";\s*wv""", RegexOption.IGNORE_CASE)
    private val versionTokenRegex = Regex("""Version/\d+\.\d+\s*""", RegexOption.IGNORE_CASE)
    private val extraSpacesRegex = Regex("""\s{2,}""")

    fun platformForMedia(mediaPlatform: MediaPlatform): SocialAccountPlatform? =
        SocialAccountPlatform.entries.firstOrNull { it.mediaPlatform == mediaPlatform }

    fun parseCookieHeader(rawHeader: String?): Map<String, String> {
        if (rawHeader.isNullOrBlank()) return emptyMap()
        val parsed = linkedMapOf<String, String>()
        rawHeader.split(';').forEach { part ->
            val eqIndex = part.indexOf('=')
            if (eqIndex <= 0) return@forEach
            val name = part.substring(0, eqIndex).trim()
            val value = part.substring(eqIndex + 1).trim()
            if (name.isEmpty()) return@forEach
            if (name.any { it == '\r' || it == '\n' || it == '\t' }) return@forEach
            if (value.any { it == '\r' || it == '\n' || it == '\t' }) return@forEach
            parsed[name] = value
        }
        return parsed
    }

    private fun isMeaningfulCookieValue(raw: String?): Boolean {
        val cleaned = raw?.trim()?.trim('"') ?: return false
        return cleaned.isNotEmpty() &&
            !cleaned.equals("deleted", ignoreCase = true) &&
            !cleaned.equals("null", ignoreCase = true)
    }

    fun hasAuthCookies(platform: SocialAccountPlatform, cookies: Map<String, String>): Boolean {
        val hasAllRequired = platform.requiredAuthCookies.all { key ->
            isMeaningfulCookieValue(cookies[key])
        }
        if (!hasAllRequired) return false
        if (platform.anyAuthCookies.isNotEmpty()) {
            return platform.anyAuthCookies.any { key -> isMeaningfulCookieValue(cookies[key]) }
        }
        return cookies.values.any { isMeaningfulCookieValue(it) }
    }

    fun formatNetscapeCookies(
        domains: List<String>,
        cookies: Map<String, String>,
        expiryEpochSeconds: Long
    ): String {
        val sb = StringBuilder()
        sb.append("# Netscape HTTP Cookie File\n")
        sb.append("# Local cookies exported by Rahabi Downloader\n")
        val sortedEntries = cookies.entries.sortedBy { it.key }
        for (domain in domains) {
            val includeSubdomains = if (domain.startsWith(".")) "TRUE" else "FALSE"
            for ((name, value) in sortedEntries) {
                sb.append(domain)
                    .append('\t')
                    .append(includeSubdomains)
                    .append('\t')
                    .append("/")
                    .append('\t')
                    .append("TRUE")
                    .append('\t')
                    .append(expiryEpochSeconds)
                    .append('\t')
                    .append(name)
                    .append('\t')
                    .append(value)
                    .append('\n')
            }
        }
        return sb.toString()
    }

    fun sanitizeWebViewUserAgent(defaultUa: String): String =
        defaultUa
            .replace(wvTokenRegex, "")
            .replace(versionTokenRegex, "")
            .replace(extraSpacesRegex, " ")
            .trim()

    fun cookiesDir(context: Context): File = File(context.noBackupFilesDir, "cookies")

    fun cookieFile(context: Context, platform: SocialAccountPlatform): File =
        File(cookiesDir(context), "cookies_${platform.id}.txt")

    fun harvestCookiesFromWebView(platform: SocialAccountPlatform): Map<String, String> =
        runCatching {
            val cm = CookieManager.getInstance()
            val merged = linkedMapOf<String, String>()
            for (url in platform.cookieQueryUrls) {
                val parsed = parseCookieHeader(cm.getCookie(url))
                for ((name, value) in parsed) {
                    if (value.isNotBlank() || name !in merged) {
                        merged[name] = value
                    }
                }
            }
            merged.toMap()
        }.getOrDefault(emptyMap())

    fun saveCookiesFromWebView(
        context: Context,
        platform: SocialAccountPlatform,
        userAgent: String? = null
    ): SaveCookiesResult {
        runCatching { CookieManager.getInstance().flush() }
        val cookies = harvestCookiesFromWebView(platform)
        val hasSession = hasAuthCookies(platform, cookies)
        if (cookies.isEmpty() || !hasSession) {
            return SaveCookiesResult(success = false, cookieCount = cookies.size, hasAuthSession = false)
        }

        val dir = cookiesDir(context).apply { mkdirs() }
        val target = cookieFile(context, platform)
        val tmp = File(dir, "cookies_${platform.id}.tmp")
        val expiryEpochSeconds = (System.currentTimeMillis() / 1000L) + 180L * 24L * 3600L
        val content = formatNetscapeCookies(platform.netscapeDomains, cookies, expiryEpochSeconds)
        tmp.writeText(content, Charsets.UTF_8)
        if (target.exists()) {
            target.delete()
        }
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }

        val repo = SettingsRepository(context)
        repo.saveAccountLinked(platform, cookies.size)
        if (!userAgent.isNullOrBlank()) {
            repo.saveAccountUserAgent(platform, sanitizeWebViewUserAgent(userAgent))
        }
        return SaveCookiesResult(
            success = true,
            cookieCount = cookies.size,
            hasAuthSession = true
        )
    }

    fun disconnectPlatform(context: Context, platform: SocialAccountPlatform) {
        runCatching { cookieFile(context, platform).delete() }
        SettingsRepository(context).clearAccountLinked(platform)
        runCatching {
            val cm = CookieManager.getInstance()
            for (url in platform.cookieQueryUrls) {
                val existing = parseCookieHeader(cm.getCookie(url))
                for (name in existing.keys) {
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/")
                    for (domain in platform.netscapeDomains) {
                        cm.setCookie(url, "$name=; Max-Age=0; Path=/; Domain=$domain")
                    }
                }
            }
            cm.flush()
        }
    }

    fun getLinkedStatuses(context: Context): List<LinkedAccountStatus> {
        val repo = SettingsRepository(context)
        return SocialAccountPlatform.entries.map { platform ->
            val file = cookieFile(context, platform)
            val connected = file.isFile && file.length() > 0L
            LinkedAccountStatus(
                platform = platform,
                isConnected = connected,
                cookieCount = if (connected) repo.loadAccountCookieCount(platform) else 0,
                linkedAtMs = if (connected) repo.loadAccountLinkedAt(platform) else 0L
            )
        }
    }

    fun getActiveCookiesFilePath(context: Context, mediaPlatform: MediaPlatform): String? {
        if (!SettingsRepository(context).isUseCookiesEnabled()) return null
        val accountPlatform = platformForMedia(mediaPlatform) ?: return null
        val file = cookieFile(context, accountPlatform)
        return if (file.isFile && file.length() > 0L) file.absolutePath else null
    }

    fun getActiveUserAgent(context: Context, mediaPlatform: MediaPlatform): String? {
        val repo = SettingsRepository(context)
        if (!repo.isUseCookiesEnabled()) return null
        val accountPlatform = platformForMedia(mediaPlatform) ?: return null
        val file = cookieFile(context, accountPlatform)
        if (!file.isFile || file.length() <= 0L) return null
        return repo.loadAccountUserAgent(accountPlatform)
    }

    fun parseNetscapeCookies(content: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val cols = trimmed.split('\t')
            if (cols.size >= 7) {
                val name = cols[5].trim()
                val value = cols[6].trim()
                if (name.isNotEmpty() && value.isNotEmpty()) {
                    result[name] = value
                }
            }
        }
        return result
    }

    fun readSavedCookiesMap(context: Context, platform: SocialAccountPlatform): Map<String, String> {
        if (!SettingsRepository(context).isUseCookiesEnabled()) return emptyMap()
        val file = cookieFile(context, platform)
        if (!file.isFile || file.length() <= 0L) return emptyMap()
        return runCatching {
            parseNetscapeCookies(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyMap())
    }
}
