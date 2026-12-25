package com.rahabi.ytdownloader.engine

import android.content.Context
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.VideoPreview
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL

data class InstagramExtractedPost(
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val photoUrls: List<String>,
    val videoUrls: List<String> = emptyList()
)

/**
 * Pure-Kotlin Instagram photo, carousel, and fallback media resolver.
 * Uses the user's local WebView cookies against Instagram's mobile API
 * (i.instagram.com with iOS App ID) without requiring curl_cffi TLS impersonation.
 */
object InstagramPhotoExtractor {

    private const val IG_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private const val APP_ID_IOS = "124024574287414"
    private const val APP_ID_WEB = "936619743392459"
    private const val DEFAULT_DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val DEFAULT_MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val shortcodeRegex = Regex(
        """instagram\.com/(?:[^/]+/)?(?:p|reel|reels|tv)/([A-Za-z0-9_-]{5,})""",
        RegexOption.IGNORE_CASE
    )
    private val ogImageRegex = Regex(
        """<meta[^>]+(?:property|name)=["']og:image["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val ogImageAltRegex = Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']og:image["']""",
        RegexOption.IGNORE_CASE
    )
    private val ogTitleRegex = Regex(
        """<meta[^>]+(?:property|name)=["']og:title["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )

    fun extractShortcode(rawUrl: String): String? =
        shortcodeRegex.find(rawUrl.trim())?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

    fun shortcodeToMediaId(shortcode: String): String? {
        val clean = shortcode.trim().let { if (it.length > 28) it.dropLast(28) else it }
        if (clean.isEmpty()) return null
        var pk = BigInteger.ZERO
        val base = BigInteger.valueOf(64L)
        for (ch in clean) {
            val idx = IG_ALPHABET.indexOf(ch)
            if (idx < 0) return null
            pk = pk.multiply(base).add(BigInteger.valueOf(idx.toLong()))
        }
        return pk.toString()
    }

    private fun pickBestCandidateUrl(candidates: JSONArray?): String? {
        if (candidates == null || candidates.length() == 0) return null
        var bestUrl: String? = null
        var bestArea = -1L
        for (i in 0 until candidates.length()) {
            val item = candidates.optJSONObject(i) ?: continue
            val url = item.optString("url").trim()
            if (url.isEmpty()) continue
            val w = item.optLong("width", 0L).coerceAtLeast(0L)
            val h = item.optLong("height", 0L).coerceAtLeast(0L)
            val area = if (w > 0L && h > 0L) w * h else 0L
            if (bestUrl == null || area > bestArea) {
                bestArea = area
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun extractImageFromNode(node: JSONObject): String? {
        val imgVersions = node.optJSONObject("image_versions2")
        pickBestCandidateUrl(imgVersions?.optJSONArray("candidates"))?.let { return it }
        node.optString("display_url").takeIf { it.isNotBlank() }?.let { return it }
        return null
    }

    private fun extractVideoFromNode(node: JSONObject): String? {
        pickBestCandidateUrl(node.optJSONArray("video_versions"))?.let { return it }
        node.optString("video_url").takeIf { it.isNotBlank() }?.let { return it }
        return null
    }

    fun parseMediaInfoJson(jsonStr: String, sourceUrl: String): InstagramExtractedPost? {
        val trimmed = jsonStr.trim()
        if (!trimmed.startsWith("{")) return null
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null

        val item: JSONObject = root.optJSONArray("items")?.optJSONObject(0)
            ?: root.optJSONObject("data")?.optJSONObject("xdt_shortcode_media")
            ?: root.optJSONObject("data")
                ?.optJSONObject("xig_polaris_media")
                ?.optJSONObject("if_not_gated_logged_out")
            ?: root.optJSONObject("graphql")?.optJSONObject("shortcode_media")
            ?: return null

        val userObj = item.optJSONObject("user") ?: item.optJSONObject("owner")
        val username = userObj?.optString("username").orEmpty().trim()
        val uploader = if (username.isNotEmpty()) "@$username" else "Instagram"

        val captionText = item.optJSONObject("caption")?.optString("text")?.trim()
            ?: item.optJSONObject("edge_media_to_caption")
                ?.optJSONArray("edges")
                ?.optJSONObject(0)
                ?.optJSONObject("node")
                ?.optString("text")
                ?.trim()
            ?: ""

        val title = captionText
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(90)
            ?: if (username.isNotEmpty()) "Instagram Post · @$username" else "Instagram Post"

        val photos = mutableListOf<String>()
        val videos = mutableListOf<String>()

        val carouselMedia = item.optJSONArray("carousel_media")
        val sidecarEdges = item.optJSONObject("edge_sidecar_to_children")?.optJSONArray("edges")

        when {
            carouselMedia != null && carouselMedia.length() > 0 -> {
                for (i in 0 until carouselMedia.length()) {
                    val slide = carouselMedia.optJSONObject(i) ?: continue
                    val vid = extractVideoFromNode(slide)
                    if (vid != null) {
                        videos += vid
                    } else {
                        extractImageFromNode(slide)?.let { photos += it }
                    }
                }
            }
            sidecarEdges != null && sidecarEdges.length() > 0 -> {
                for (i in 0 until sidecarEdges.length()) {
                    val node = sidecarEdges.optJSONObject(i)?.optJSONObject("node") ?: continue
                    val vid = if (node.optBoolean("is_video", false)) extractVideoFromNode(node) else null
                    if (vid != null) {
                        videos += vid
                    } else {
                        extractImageFromNode(node)?.let { photos += it }
                    }
                }
            }
            else -> {
                val vid = extractVideoFromNode(item)
                if (vid != null) {
                    videos += vid
                } else {
                    extractImageFromNode(item)?.let { photos += it }
                }
            }
        }

        if (photos.isEmpty() && videos.isEmpty()) return null

        val thumb = photos.firstOrNull() ?: extractImageFromNode(item)
        return InstagramExtractedPost(
            sourceUrl = sourceUrl,
            title = title,
            uploader = uploader,
            thumbnailUrl = thumb,
            photoUrls = photos.distinct(),
            videoUrls = videos.distinct()
        )
    }

    private fun decodeHtmlEntities(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")

    fun parseOgImageFallback(html: String, sourceUrl: String): InstagramExtractedPost? {
        val rawImg = ogImageRegex.find(html)?.groupValues?.getOrNull(1)
            ?: ogImageAltRegex.find(html)?.groupValues?.getOrNull(1)
            ?: return null
        val imgUrl = decodeHtmlEntities(rawImg).trim()
        if (!imgUrl.startsWith("http")) return null
        if (imgUrl.contains("static.cdninstagram.com") || imgUrl.contains("rsrc.php")) return null

        val rawTitle = ogTitleRegex.find(html)?.groupValues?.getOrNull(1)
            ?.let { decodeHtmlEntities(it).trim() }
            ?.take(90)
            .orEmpty()
        return InstagramExtractedPost(
            sourceUrl = sourceUrl,
            title = rawTitle.ifBlank { "Instagram Photo" },
            uploader = "Instagram",
            thumbnailUrl = imgUrl,
            photoUrls = listOf(imgUrl),
            videoUrls = emptyList()
        )
    }

    fun toVideoPreview(post: InstagramExtractedPost): VideoPreview {
        val mediaUrls = if (post.photoUrls.isNotEmpty()) post.photoUrls else post.videoUrls
        val isPhotos = post.photoUrls.isNotEmpty()
        val label = when {
            isPhotos && post.photoUrls.size > 1 -> "${post.photoUrls.size} Photos · HD"
            isPhotos -> "Photo · HD"
            post.videoUrls.size > 1 -> "${post.videoUrls.size} Clips · HD"
            else -> "Video · HD"
        }
        val option = QualityOption(
            id = if (isPhotos) "ig_photos" else "ig_direct_video",
            label = label,
            height = null,
            ext = if (isPhotos) "jpg" else "mp4",
            formatSelector = "",
            estimatedBytes = null,
            isAudioOnly = false
        )
        return VideoPreview(
            url = post.sourceUrl,
            title = post.title,
            uploader = post.uploader,
            durationSeconds = 0L,
            thumbnailUrl = post.thumbnailUrl,
            options = listOf(option),
            playlistItemCount = 0,
            platform = MediaPlatform.INSTAGRAM,
            photoUrls = mediaUrls
        )
    }

    fun fetchInstagramPost(context: Context, rawUrl: String): InstagramExtractedPost? {
        val shortcode = extractShortcode(rawUrl) ?: return null
        val mediaId = shortcodeToMediaId(shortcode) ?: return null
        val cookies = CookieStore.readSavedCookiesMap(context, SocialAccountPlatform.INSTAGRAM)
        val userAgent = CookieStore.getActiveUserAgent(context, MediaPlatform.INSTAGRAM) ?: DEFAULT_MOBILE_UA
        val cookieHeader = cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
        val csrfToken = cookies["csrftoken"].orEmpty()

        val apiAttempts = listOf(
            "https://i.instagram.com/api/v1/media/$mediaId/info/" to APP_ID_IOS,
            "https://www.instagram.com/api/v1/media/$mediaId/info/" to APP_ID_WEB
        )

        if (cookieHeader.isNotBlank()) {
            val uaCandidates = listOfNotNull(
                DEFAULT_DESKTOP_UA,
                userAgent.takeIf { it != DEFAULT_DESKTOP_UA }
            )
            for ((endpoint, appId) in apiAttempts) {
                for (ua in uaCandidates) {
                    // Match yt-dlp's exact _api_headers (no Referer / no X-CSRFToken, no login redirect)
                    val body = httpGetText(
                        urlStr = endpoint,
                        userAgent = ua,
                        followRedirects = false,
                        extraHeaders = mapOf(
                            "X-IG-App-ID" to appId,
                            "X-ASBD-ID" to "359341",
                            "X-IG-WWW-Claim" to "0",
                            "Accept" to "*/*",
                            "Origin" to "https://www.instagram.com",
                            "Cookie" to cookieHeader
                        )
                    )
                    if (body != null) {
                        parseMediaInfoJson(body, rawUrl)?.let { return it }
                    }
                }
            }
        }

        // Public HTML og:image fallback (works on some open photo posts even without cookies)
        val html = httpGetText(
            urlStr = "https://www.instagram.com/p/$shortcode/",
            userAgent = userAgent,
            followRedirects = true,
            extraHeaders = buildMap {
                put("Accept", "text/html,application/xhtml+xml")
                if (cookieHeader.isNotBlank()) put("Cookie", cookieHeader)
            }
        )
        if (html != null) {
            parseOgImageFallback(html, rawUrl)?.let { return it }
        }
        return null
    }

    private fun httpGetText(
        urlStr: String,
        userAgent: String,
        followRedirects: Boolean = true,
        extraHeaders: Map<String, String>
    ): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = followRedirects
            connectTimeout = 10000
            readTimeout = 12000
            requestMethod = "GET"
            setRequestProperty("User-Agent", userAgent)
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
