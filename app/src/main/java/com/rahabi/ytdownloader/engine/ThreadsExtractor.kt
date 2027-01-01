package com.rahabi.ytdownloader.engine

import android.content.Context
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.VideoPreview
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ThreadsAuthRequiredException(message: String) : IllegalStateException(message)

data class ThreadsVideoVariant(
    val url: String,
    val width: Int,
    val height: Int
)

data class ThreadsExtractedPost(
    val sourceUrl: String,
    val canonicalUrl: String,
    val shortcode: String?,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val videoVariants: List<ThreadsVideoVariant>,
    val carouselMediaUrls: List<String>,
    val photoUrls: List<String>
)

/**
 * Pure-Kotlin Threads media extractor (zero external servers).
 * Resolves mobile /share/ redirects, parses SSR JSON blocks (<script type="application/json">),
 * and supports optional local Threads cookies for audience-restricted posts.
 */
object ThreadsExtractor {

    private const val DEFAULT_DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val SHARE_RESOLVE_UA = "curl/8.4.0"

    private val shareRegex = Regex(
        """threads\.(?:com|net)/share/[A-Za-z0-9_-]+""",
        RegexOption.IGNORE_CASE
    )
    private val shortcodeRegex = Regex(
        """threads\.(?:com|net)/(?:@[^/]+/)?(?:post|t)/([A-Za-z0-9_-]{5,})""",
        RegexOption.IGNORE_CASE
    )
    private val jsonScriptRegex = Regex(
        """<script[^>]*type=["']application/json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun isShareUrl(rawUrl: String): Boolean = shareRegex.containsMatchIn(rawUrl.trim())

    fun extractShortcode(rawUrl: String): String? =
        shortcodeRegex.find(rawUrl.trim())?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

    fun normalizeCanonicalUrl(rawUrl: String): String {
        val noQuery = rawUrl.trim().substringBefore('?').substringBefore('#').trimEnd('/')
        return noQuery
            .replace(Regex("""^https?://(?:www\.)?threads\.net""", RegexOption.IGNORE_CASE), "https://www.threads.com")
            .replace(Regex("""^https?://threads\.com""", RegexOption.IGNORE_CASE), "https://www.threads.com")
    }

    fun isAudienceRestrictedHtml(html: String): Boolean {
        val lower = html.lowercase()
        return lower.contains("this content isn't available to everyone") ||
            lower.contains("this content isn&#039;t available to everyone") ||
            lower.contains("restricted to certain audiences") ||
            lower.contains("login_required") ||
            lower.contains("noindex,noimageindex")
    }

    private fun extractVideoVariants(node: JSONObject): List<ThreadsVideoVariant> {
        val arr = node.optJSONArray("video_versions") ?: return emptyList()
        val seen = HashSet<String>()
        val list = mutableListOf<ThreadsVideoVariant>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val u = obj.optString("url").trim()
            if (!u.startsWith("http", ignoreCase = true) || !seen.add(u)) continue
            val w = obj.optInt("width", 0).coerceAtLeast(0)
            val h = obj.optInt("height", 0).coerceAtLeast(0)
            list += ThreadsVideoVariant(url = u, width = w, height = h)
        }
        return list.sortedByDescending { it.width.toLong() * it.height.toLong() }
    }

    private fun pickBestImageUrl(node: JSONObject): String? {
        val candidates = node.optJSONObject("image_versions2")?.optJSONArray("candidates") ?: return null
        var bestUrl: String? = null
        var bestArea = -1L
        for (i in 0 until candidates.length()) {
            val obj = candidates.optJSONObject(i) ?: continue
            val u = obj.optString("url").trim()
            if (!u.startsWith("http", ignoreCase = true)) continue
            val area = obj.optLong("width", 0L).coerceAtLeast(0L) * obj.optLong("height", 0L).coerceAtLeast(0L)
            if (bestUrl == null || area > bestArea) {
                bestArea = area
                bestUrl = u
            }
        }
        return bestUrl
    }

    private fun hasAnyMedia(node: JSONObject): Boolean {
        val vv = node.optJSONArray("video_versions")
        if (vv != null && vv.length() > 0) return true
        val cm = node.optJSONArray("carousel_media")
        if (cm != null && cm.length() > 0) return true
        val imgs = node.optJSONObject("image_versions2")?.optJSONArray("candidates")
        return imgs != null && imgs.length() > 0
    }

    private fun searchNode(
        current: Any?,
        expectedShortcode: String?,
        exactMatches: MutableList<JSONObject>,
        fallbackMatches: MutableList<JSONObject>
    ) {
        when (current) {
            is JSONObject -> {
                val code = current.optString("code", "").trim()
                val mediaPresent = hasAnyMedia(current)
                if (expectedShortcode != null && code == expectedShortcode && mediaPresent) {
                    exactMatches += current
                } else if (expectedShortcode == null && code.isNotEmpty() && mediaPresent) {
                    fallbackMatches += current
                }
                val keys = current.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    searchNode(current.opt(k), expectedShortcode, exactMatches, fallbackMatches)
                }
            }
            is JSONArray -> {
                for (i in 0 until current.length()) {
                    searchNode(current.opt(i), expectedShortcode, exactMatches, fallbackMatches)
                }
            }
        }
    }

    fun parsePostFromHtml(
        html: String,
        sourceUrl: String,
        canonicalUrl: String,
        expectedShortcode: String?
    ): ThreadsExtractedPost? {
        val exactMatches = mutableListOf<JSONObject>()
        val fallbackMatches = mutableListOf<JSONObject>()

        for (match in jsonScriptRegex.findAll(html)) {
            val body = match.groupValues.getOrNull(1)?.trim() ?: continue
            if (body.isEmpty() || !body.startsWith("{")) continue
            if (expectedShortcode != null && !body.contains(expectedShortcode)) continue
            if (!body.contains("video_versions") &&
                !body.contains("carousel_media") &&
                !body.contains("image_versions2")
            ) continue
            val root = runCatching { JSONObject(body) }.getOrNull() ?: continue
            searchNode(root, expectedShortcode, exactMatches, fallbackMatches)
            if (exactMatches.isNotEmpty()) break
        }

        val node = exactMatches.firstOrNull {
            val vv = it.optJSONArray("video_versions")
            (vv != null && vv.length() > 0) || (it.optJSONArray("carousel_media")?.length() ?: 0) > 0
        } ?: exactMatches.firstOrNull()
            ?: fallbackMatches.firstOrNull()
            ?: return null

        val username = node.optJSONObject("user")?.optString("username").orEmpty().trim()
        val uploader = if (username.isNotEmpty()) "@$username" else "Threads"
        val captionFirstLine = node.optJSONObject("caption")?.optString("text")
            ?.lineSequence()
            ?.firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(90)
            .orEmpty()
        val title = captionFirstLine.ifBlank {
            if (username.isNotEmpty()) "Threads Post · @$username" else "Threads Post"
        }

        val thumb = pickBestImageUrl(node)
        val videoVariants = extractVideoVariants(node)

        val carouselArr = node.optJSONArray("carousel_media")
        val carouselUrls = mutableListOf<String>()
        val photoUrls = mutableListOf<String>()

        if (carouselArr != null && carouselArr.length() > 0) {
            for (i in 0 until carouselArr.length()) {
                val slide = carouselArr.optJSONObject(i) ?: continue
                val slideVid = extractVideoVariants(slide).firstOrNull()?.url
                val slideImg = pickBestImageUrl(slide)
                if (slideVid != null) {
                    carouselUrls += slideVid
                } else if (slideImg != null) {
                    carouselUrls += slideImg
                    photoUrls += slideImg
                }
            }
        } else if (videoVariants.isEmpty() && thumb != null) {
            photoUrls += thumb
        }

        if (videoVariants.isEmpty() && carouselUrls.isEmpty() && photoUrls.isEmpty()) {
            return null
        }

        val firstSlideThumb = if (thumb == null && carouselArr != null && carouselArr.length() > 0) {
            carouselArr.optJSONObject(0)?.let { pickBestImageUrl(it) }
        } else thumb

        return ThreadsExtractedPost(
            sourceUrl = sourceUrl,
            canonicalUrl = canonicalUrl,
            shortcode = node.optString("code").takeIf { it.isNotBlank() } ?: expectedShortcode,
            title = title,
            uploader = uploader,
            thumbnailUrl = firstSlideThumb ?: photoUrls.firstOrNull(),
            videoVariants = videoVariants,
            carouselMediaUrls = carouselUrls.distinct(),
            photoUrls = photoUrls.distinct()
        )
    }

    fun toVideoPreview(post: ThreadsExtractedPost): VideoPreview {
        // Multi-slide carousel
        if (post.carouselMediaUrls.size > 1) {
            val allPhotos = post.carouselMediaUrls.all { it in post.photoUrls }
            val label = if (allPhotos) "${post.carouselMediaUrls.size} Photos · HD"
            else "${post.carouselMediaUrls.size} Items · HD"
            return VideoPreview(
                url = post.sourceUrl,
                title = post.title,
                uploader = post.uploader,
                durationSeconds = 0L,
                thumbnailUrl = post.thumbnailUrl,
                options = listOf(
                    QualityOption(
                        id = "threads_carousel",
                        label = label,
                        height = null,
                        ext = if (allPhotos) "jpg" else "mp4",
                        formatSelector = "",
                        estimatedBytes = null,
                        isAudioOnly = false
                    )
                ),
                platform = MediaPlatform.THREADS,
                photoUrls = post.carouselMediaUrls
            )
        }

        // Single video (or single-slide carousel video)
        val singleVideoVariants = when {
            post.videoVariants.isNotEmpty() -> post.videoVariants
            post.carouselMediaUrls.size == 1 && post.carouselMediaUrls.first() !in post.photoUrls ->
                listOf(ThreadsVideoVariant(post.carouselMediaUrls.first(), 0, 0))
            else -> emptyList()
        }
        if (singleVideoVariants.isNotEmpty()) {
            val options = mutableListOf<QualityOption>()
            val seenHeights = HashSet<String>()
            singleVideoVariants.forEachIndexed { idx, variant ->
                val label = if (variant.height > 0) "${variant.height}p MP4" else "HD MP4"
                val key = if (variant.height > 0) "${variant.height}" else "hd_$idx"
                if (seenHeights.add(key)) {
                    options += QualityOption(
                        id = "threads_v_$idx",
                        label = label,
                        height = variant.height.takeIf { it > 0 },
                        ext = "mp4",
                        formatSelector = variant.url,
                        estimatedBytes = null,
                        isAudioOnly = false
                    )
                }
            }
            options += QualityOption(
                id = "audio_mp3",
                label = "Audio MP3",
                height = null,
                ext = "mp3",
                formatSelector = singleVideoVariants.first().url,
                estimatedBytes = null,
                isAudioOnly = true
            )
            return VideoPreview(
                url = post.sourceUrl,
                title = post.title,
                uploader = post.uploader,
                durationSeconds = 0L,
                thumbnailUrl = post.thumbnailUrl,
                options = options,
                platform = MediaPlatform.THREADS,
                photoUrls = emptyList()
            )
        }

        // Photo-only post
        return VideoPreview(
            url = post.sourceUrl,
            title = post.title,
            uploader = post.uploader,
            durationSeconds = 0L,
            thumbnailUrl = post.thumbnailUrl ?: post.photoUrls.firstOrNull(),
            options = listOf(
                QualityOption(
                    id = "threads_photo",
                    label = "Photo · HD",
                    height = null,
                    ext = "jpg",
                    formatSelector = "",
                    estimatedBytes = null,
                    isAudioOnly = false
                )
            ),
            platform = MediaPlatform.THREADS,
            photoUrls = post.photoUrls
        )
    }

    fun fetchThreadsPost(context: Context, rawUrl: String): ThreadsExtractedPost {
        val resolvedUrl = if (isShareUrl(rawUrl)) {
            resolveRedirectLocation(rawUrl.trim()) ?: rawUrl.trim()
        } else {
            rawUrl.trim()
        }
        val canonicalUrl = normalizeCanonicalUrl(resolvedUrl)
        val shortcode = extractShortcode(canonicalUrl)

        val cookies = CookieStore.readSavedCookiesMap(context, SocialAccountPlatform.THREADS)
        val cookieHeader = cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
        val userAgent = CookieStore.getActiveUserAgent(context, MediaPlatform.THREADS) ?: DEFAULT_DESKTOP_UA

        val attempts = buildList {
            if (cookieHeader.isNotBlank()) add(cookieHeader to userAgent)
            add("" to DEFAULT_DESKTOP_UA)
        }

        var lastHtml = ""
        for ((cookieHdr, ua) in attempts) {
            val html = httpGetText(
                urlStr = canonicalUrl,
                userAgent = ua,
                followRedirects = true,
                extraHeaders = buildMap {
                    put("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    put("Accept-Language", "en-US,en;q=0.9")
                    put("Sec-Fetch-Mode", "navigate")
                    put("Sec-Fetch-Dest", "document")
                    put("Sec-Fetch-Site", "none")
                    if (cookieHdr.isNotBlank()) put("Cookie", cookieHdr)
                }
            ) ?: continue
            lastHtml = html
            parsePostFromHtml(html, rawUrl, canonicalUrl, shortcode)?.let { return it }
        }

        if (lastHtml.isNotEmpty() && isAudienceRestrictedHtml(lastHtml)) {
            throw ThreadsAuthRequiredException(
                "Threads login required — this post is restricted to certain audiences. Connect your Threads account in Settings."
            )
        }
        throw IllegalStateException("No downloadable video or photo found in this Threads post.")
    }

    private fun resolveRedirectLocation(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 10000
            readTimeout = 10000
            requestMethod = "GET"
            setRequestProperty("User-Agent", SHARE_RESOLVE_UA)
            setRequestProperty("Accept", "*/*")
        }
        try {
            val code = conn.responseCode
            if (code in 300..399) {
                conn.getHeaderField("Location")?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun httpGetText(
        urlStr: String,
        userAgent: String,
        followRedirects: Boolean,
        extraHeaders: Map<String, String>
    ): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = followRedirects
            connectTimeout = 12000
            readTimeout = 15000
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
