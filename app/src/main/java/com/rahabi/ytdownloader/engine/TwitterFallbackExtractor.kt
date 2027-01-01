package com.rahabi.ytdownloader.engine

import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.VideoPreview
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

data class TweetUrlInfo(
    val tweetId: String,
    val screenName: String?,
    val mediaIndex: Int?
)

data class TwitterVideoVariant(
    val url: String,
    val width: Int,
    val height: Int,
    val bitrate: Long
)

data class TwitterExtractedPost(
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val videoVariants: List<TwitterVideoVariant>,
    val multiVideoUrls: List<String>,
    val photoUrls: List<String>
)

/**
 * Pure-Kotlin resilient fallback extractor for X / Twitter posts using FxTwitter and VxTwitter APIs
 * when yt-dlp's GraphQL/syndication extractors fail or bounce.
 */
object TwitterFallbackExtractor {

    private const val FALLBACK_UA = "RahabiDownloader/1.9 (+https://github.com/moaath-rahabi/Rahabi-YT-Downloader)"

    private val tweetRegex = Regex(
        """(?:x\.com|twitter\.com|fxtwitter\.com|vxtwitter\.com|fixupx\.com|fixvx\.com)/(?:([^/]+)/)?status/(\d+)(?:/(?:video|photo)/(\d+))?""",
        RegexOption.IGNORE_CASE
    )
    private val resolutionInUrlRegex = Regex("""/vid/(?:avc1/)?(\d+)x(\d+)/""", RegexOption.IGNORE_CASE)

    fun extractTweetInfo(rawUrl: String): TweetUrlInfo? {
        val m = tweetRegex.find(rawUrl.trim()) ?: return null
        val screen = m.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() && !it.equals("i", ignoreCase = true) }
        val id = m.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() } ?: return null
        val mediaIdx = m.groupValues.getOrNull(3)?.toIntOrNull()?.takeIf { it >= 1 }
        return TweetUrlInfo(tweetId = id, screenName = screen, mediaIndex = mediaIdx)
    }

    private fun inferDimensions(url: String, fallbackW: Int, fallbackH: Int): Pair<Int, Int> {
        val m = resolutionInUrlRegex.find(url)
        if (m != null) {
            val w = m.groupValues[1].toIntOrNull() ?: fallbackW
            val h = m.groupValues[2].toIntOrNull() ?: fallbackH
            return w to h
        }
        return fallbackW to fallbackH
    }

    fun parseFxTwitterJson(jsonStr: String, sourceUrl: String, mediaIndex: Int? = null): TwitterExtractedPost? {
        val trimmed = jsonStr.trim()
        if (!trimmed.startsWith("{")) return null
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
        if (root.optInt("code", 200) != 200) return null
        val tweet = root.optJSONObject("tweet") ?: return null

        val screen = tweet.optJSONObject("author")?.optString("screen_name").orEmpty().trim()
        val uploader = if (screen.isNotEmpty()) "@$screen" else "X / Twitter"
        val textFirstLine = tweet.optString("text")
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(90)
            .orEmpty()
        val title = textFirstLine.ifBlank {
            if (screen.isNotEmpty()) "X Post · @$screen" else "X Post"
        }

        val mediaObj = tweet.optJSONObject("media") ?: return null
        val videosArr = mediaObj.optJSONArray("videos")
        val photosArr = mediaObj.optJSONArray("photos")

        val videoVariants = mutableListOf<TwitterVideoVariant>()
        val multiVideoUrls = mutableListOf<String>()
        var thumb: String? = null
        var durationSec = 0L

        if (videosArr != null && videosArr.length() > 0) {
            if (videosArr.length() > 1 && mediaIndex == null) {
                for (i in 0 until videosArr.length()) {
                    val vObj = videosArr.optJSONObject(i) ?: continue
                    if (thumb == null) thumb = vObj.optString("thumbnail_url").takeIf { it.isNotBlank() }
                    val bestUrl = extractBestFxVariantUrl(vObj)
                    if (bestUrl != null) multiVideoUrls += bestUrl
                }
            } else {
                val chosenIdx = ((mediaIndex ?: 1) - 1).coerceIn(0, videosArr.length() - 1)
                val vObj = videosArr.optJSONObject(chosenIdx)
                if (vObj != null) {
                    thumb = vObj.optString("thumbnail_url").takeIf { it.isNotBlank() }
                    durationSec = (vObj.optLong("duration_ms", 0L) / 1000L).coerceAtLeast(0L)
                        .takeIf { it > 0L } ?: vObj.optDouble("duration", 0.0).toLong().coerceAtLeast(0L)
                    val fbW = vObj.optInt("width", 0).coerceAtLeast(0)
                    val fbH = vObj.optInt("height", 0).coerceAtLeast(0)
                    val variantsArr = vObj.optJSONArray("variants")
                    val seen = HashSet<String>()
                    if (variantsArr != null) {
                        for (j in 0 until variantsArr.length()) {
                            val vr = variantsArr.optJSONObject(j) ?: continue
                            val ct = vr.optString("content_type").lowercase(Locale.US)
                            val u = vr.optString("url").trim()
                            if (ct == "video/mp4" && u.startsWith("http", ignoreCase = true) && seen.add(u)) {
                                val (w, h) = inferDimensions(u, fbW, fbH)
                                videoVariants += TwitterVideoVariant(
                                    url = u,
                                    width = w,
                                    height = h,
                                    bitrate = vr.optLong("bitrate", 0L).coerceAtLeast(0L)
                                )
                            }
                        }
                    }
                    if (videoVariants.isEmpty()) {
                        val direct = vObj.optString("url").trim()
                        if (direct.startsWith("http", ignoreCase = true)) {
                            videoVariants += TwitterVideoVariant(direct, fbW, fbH, 0L)
                        }
                    }
                    videoVariants.sortWith(
                        compareByDescending<TwitterVideoVariant> { it.bitrate }
                            .thenByDescending { it.width.toLong() * it.height.toLong() }
                    )
                }
            }
        }

        val photos = mutableListOf<String>()
        if (photosArr != null && photosArr.length() > 0) {
            for (i in 0 until photosArr.length()) {
                val pObj = photosArr.optJSONObject(i) ?: continue
                val u = pObj.optString("url").trim()
                if (u.startsWith("http", ignoreCase = true)) photos += u
            }
        }

        if (videoVariants.isEmpty() && multiVideoUrls.isEmpty() && photos.isEmpty()) return null
        return TwitterExtractedPost(
            sourceUrl = sourceUrl,
            title = title,
            uploader = uploader,
            durationSeconds = durationSec,
            thumbnailUrl = thumb ?: photos.firstOrNull(),
            videoVariants = videoVariants,
            multiVideoUrls = multiVideoUrls.distinct(),
            photoUrls = photos.distinct()
        )
    }

    private fun extractBestFxVariantUrl(vObj: JSONObject): String? {
        val variantsArr = vObj.optJSONArray("variants")
        if (variantsArr != null) {
            var bestUrl: String? = null
            var bestBitrate = -1L
            for (i in 0 until variantsArr.length()) {
                val vr = variantsArr.optJSONObject(i) ?: continue
                if (vr.optString("content_type").lowercase(Locale.US) != "video/mp4") continue
                val u = vr.optString("url").trim()
                val br = vr.optLong("bitrate", 0L)
                if (u.startsWith("http", ignoreCase = true) && (bestUrl == null || br > bestBitrate)) {
                    bestBitrate = br
                    bestUrl = u
                }
            }
            if (bestUrl != null) return bestUrl
        }
        return vObj.optString("url").trim().takeIf { it.startsWith("http", ignoreCase = true) }
    }

    fun parseVxTwitterJson(jsonStr: String, sourceUrl: String, mediaIndex: Int? = null): TwitterExtractedPost? {
        val trimmed = jsonStr.trim()
        if (!trimmed.startsWith("{")) return null
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
        val mediaArr = root.optJSONArray("media_extended") ?: return null
        if (mediaArr.length() == 0) return null

        val screen = root.optString("user_screen_name").trim()
        val uploader = if (screen.isNotEmpty()) "@$screen" else "X / Twitter"
        val textFirstLine = root.optString("text")
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(90)
            .orEmpty()
        val title = textFirstLine.ifBlank {
            if (screen.isNotEmpty()) "X Post · @$screen" else "X Post"
        }

        val videos = mutableListOf<TwitterVideoVariant>()
        val multiVideoUrls = mutableListOf<String>()
        val photos = mutableListOf<String>()
        var thumb: String? = null
        var durationSec = 0L

        val videoItems = mutableListOf<JSONObject>()
        for (i in 0 until mediaArr.length()) {
            val m = mediaArr.optJSONObject(i) ?: continue
            when (m.optString("type").lowercase(Locale.US)) {
                "video", "gif" -> videoItems += m
                "image" -> {
                    val u = m.optString("url").trim()
                    if (u.startsWith("http", ignoreCase = true)) photos += u
                }
            }
        }

        if (videoItems.size > 1 && mediaIndex == null) {
            for (v in videoItems) {
                val u = v.optString("url").trim()
                if (u.startsWith("http", ignoreCase = true)) multiVideoUrls += u
                if (thumb == null) thumb = v.optString("thumbnail_url").takeIf { it.isNotBlank() }
            }
        } else if (videoItems.isNotEmpty()) {
            val chosen = videoItems[((mediaIndex ?: 1) - 1).coerceIn(0, videoItems.size - 1)]
            val u = chosen.optString("url").trim()
            val sizeObj = chosen.optJSONObject("size")
            val w = sizeObj?.optInt("width", 0)?.coerceAtLeast(0) ?: 0
            val h = sizeObj?.optInt("height", 0)?.coerceAtLeast(0) ?: 0
            thumb = chosen.optString("thumbnail_url").takeIf { it.isNotBlank() }
            durationSec = (chosen.optLong("duration_millis", 0L) / 1000L).coerceAtLeast(0L)
            if (u.startsWith("http", ignoreCase = true)) {
                videos += TwitterVideoVariant(u, w, h, 0L)
            }
        }

        if (videos.isEmpty() && multiVideoUrls.isEmpty() && photos.isEmpty()) return null
        return TwitterExtractedPost(
            sourceUrl = sourceUrl,
            title = title,
            uploader = uploader,
            durationSeconds = durationSec,
            thumbnailUrl = thumb ?: photos.firstOrNull(),
            videoVariants = videos,
            multiVideoUrls = multiVideoUrls.distinct(),
            photoUrls = photos.distinct()
        )
    }

    fun toVideoPreview(post: TwitterExtractedPost): VideoPreview {
        if (post.multiVideoUrls.isNotEmpty()) {
            return VideoPreview(
                url = post.sourceUrl,
                title = post.title,
                uploader = post.uploader,
                durationSeconds = 0L,
                thumbnailUrl = post.thumbnailUrl,
                options = listOf(
                    QualityOption(
                        id = "x_multi_video",
                        label = "${post.multiVideoUrls.size} Videos · HD",
                        height = null,
                        ext = "mp4",
                        formatSelector = "",
                        estimatedBytes = null,
                        isAudioOnly = false
                    )
                ),
                platform = MediaPlatform.TWITTER_X,
                photoUrls = post.multiVideoUrls
            )
        }

        if (post.videoVariants.isNotEmpty()) {
            val options = mutableListOf<QualityOption>()
            val seenLabels = HashSet<String>()
            post.videoVariants.forEachIndexed { idx, v ->
                val label = if (v.height > 0) "${v.height}p MP4" else if (idx == 0) "HD MP4" else "Variant ${idx + 1}"
                if (seenLabels.add(label)) {
                    options += QualityOption(
                        id = "x_v_$idx",
                        label = label,
                        height = v.height.takeIf { it > 0 },
                        ext = "mp4",
                        formatSelector = v.url,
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
                formatSelector = post.videoVariants.first().url,
                estimatedBytes = null,
                isAudioOnly = true
            )
            return VideoPreview(
                url = post.sourceUrl,
                title = post.title,
                uploader = post.uploader,
                durationSeconds = post.durationSeconds,
                thumbnailUrl = post.thumbnailUrl,
                options = options,
                platform = MediaPlatform.TWITTER_X,
                photoUrls = emptyList()
            )
        }

        return VideoPreview(
            url = post.sourceUrl,
            title = post.title,
            uploader = post.uploader,
            durationSeconds = 0L,
            thumbnailUrl = post.thumbnailUrl ?: post.photoUrls.firstOrNull(),
            options = listOf(
                QualityOption(
                    id = "x_photos",
                    label = if (post.photoUrls.size > 1) "${post.photoUrls.size} Photos · HD" else "Photo · HD",
                    height = null,
                    ext = "jpg",
                    formatSelector = "",
                    estimatedBytes = null,
                    isAudioOnly = false
                )
            ),
            platform = MediaPlatform.TWITTER_X,
            photoUrls = post.photoUrls
        )
    }

    fun fetchTweet(rawUrl: String): TwitterExtractedPost? {
        val resolvedUrl = resolveIfShortLink(rawUrl.trim())
        val info = extractTweetInfo(resolvedUrl) ?: return null

        val fxBody = httpGetJson("https://api.fxtwitter.com/i/status/${info.tweetId}")
        if (fxBody != null) {
            parseFxTwitterJson(fxBody, rawUrl, info.mediaIndex)?.let { return it }
        }

        val vxBody = httpGetJson("https://api.vxtwitter.com/i/status/${info.tweetId}")
        if (vxBody != null) {
            parseVxTwitterJson(vxBody, rawUrl, info.mediaIndex)?.let { return it }
        }
        return null
    }

    private fun resolveIfShortLink(urlStr: String): String {
        val host = runCatching { URI(urlStr).host?.lowercase(Locale.US) }.getOrNull() ?: return urlStr
        if (host != "t.co") return urlStr
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "HEAD"
                setRequestProperty("User-Agent", FALLBACK_UA)
            }
            try {
                conn.responseCode
                conn.url?.toString() ?: urlStr
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(urlStr)
    }

    private fun httpGetJson(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = 10000
            requestMethod = "GET"
            setRequestProperty("User-Agent", FALLBACK_UA)
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
