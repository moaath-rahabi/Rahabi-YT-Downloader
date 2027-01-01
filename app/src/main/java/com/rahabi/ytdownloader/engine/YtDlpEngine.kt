package com.rahabi.ytdownloader.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.PlaylistEntryItem
import com.rahabi.ytdownloader.model.PlaylistSummary
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.SubtitleLanguageMode
import com.rahabi.ytdownloader.model.VideoPreview
import com.rahabi.ytdownloader.model.YtDlpChannel
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class SavedMediaResult(
    val fileName: String,
    val title: String,
    val uri: Uri,
    val mimeType: String,
    val fileSizeBytes: Long = 0L
)

object YtDlpEngine {

    private val initMutex = Mutex()
    private val engineUpdateMutex = Mutex()
    private val initialized = AtomicBoolean(false)
    private val urlRegex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val youtubeVideoIdRegex = Regex(
        """(?:youtube\.com/(?:watch\?(?:[^#]*&)?v=|shorts/|embed/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})""",
        RegexOption.IGNORE_CASE
    )
    private val sizeRegex = Regex("""of\s+([~0-9.]+\s*[KMG]i?B)""", RegexOption.IGNORE_CASE)
    private val speedRegex = Regex("""at\s+([0-9.]+\s*[KMG]i?B/s)""", RegexOption.IGNORE_CASE)
    private val playlistItemRegex = Regex("""Downloading item (\d+) of (\d+)""", RegexOption.IGNORE_CASE)
    private val intermediateFormatRegex = Regex("""\.f\d+\.[a-z0-9]+$""", RegexOption.IGNORE_CASE)
    private val publishableMediaExts = setOf(
        "mp4", "mkv", "webm", "mp3", "m4a", "opus", "flac", "ogg",
        "mov", "flv", "jpg", "jpeg", "png", "webp", "srt", "vtt"
    )

    private const val MAX_PREVIEW_CACHE_SIZE = 20
    private val previewCache = object : LinkedHashMap<String, VideoPreview>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VideoPreview>?): Boolean =
            size > MAX_PREVIEW_CACHE_SIZE
    }

    private const val MAX_PLAYLIST_CACHE_SIZE = 10
    private val playlistCache = object : LinkedHashMap<String, PlaylistSummary>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PlaylistSummary>?): Boolean =
            size > MAX_PLAYLIST_CACHE_SIZE
    }

    private val standardHeights = listOf(2160, 1440, 1080, 720, 480, 360, 240)

    fun getCachedPreview(rawUrl: String): VideoPreview? = synchronized(previewCache) {
        previewCache[rawUrl.trim()]
    }

    fun cachePreview(rawUrl: String, preview: VideoPreview) {
        synchronized(previewCache) {
            previewCache[rawUrl.trim()] = preview
        }
    }

    fun clearPreviewCache() {
        synchronized(previewCache) {
            previewCache.clear()
        }
    }

    fun getCachedPlaylist(rawUrl: String): PlaylistSummary? = synchronized(playlistCache) {
        playlistCache[rawUrl.trim()]
    }

    fun cachePlaylist(rawUrl: String, summary: PlaylistSummary) {
        synchronized(playlistCache) {
            playlistCache[rawUrl.trim()] = summary
        }
    }

    fun clearPlaylistCache() {
        synchronized(playlistCache) {
            playlistCache.clear()
        }
    }

    fun detectPlatform(rawUrl: String): MediaPlatform {
        val host = runCatching { URI(rawUrl.trim()).host?.lowercase(Locale.US) }.getOrNull() ?: return MediaPlatform.OTHER
        return when {
            host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com") -> MediaPlatform.YOUTUBE
            host == "facebook.com" || host.endsWith(".facebook.com") ||
                host == "fb.watch" || host.endsWith(".fb.watch") ||
                host == "fb.com" || host.endsWith(".fb.com") -> MediaPlatform.FACEBOOK
            host == "instagram.com" || host.endsWith(".instagram.com") ||
                host == "instagr.am" || host.endsWith(".instagr.am") -> MediaPlatform.INSTAGRAM
            host == "tiktok.com" || host.endsWith(".tiktok.com") -> MediaPlatform.TIKTOK
            host == "x.com" || host.endsWith(".x.com") ||
                host == "twitter.com" || host.endsWith(".twitter.com") ||
                host == "fxtwitter.com" || host.endsWith(".fxtwitter.com") ||
                host == "vxtwitter.com" || host.endsWith(".vxtwitter.com") ||
                host == "fixupx.com" || host.endsWith(".fixupx.com") ||
                host == "fixvx.com" || host.endsWith(".fixvx.com") ||
                host == "t.co" -> MediaPlatform.TWITTER_X
            host == "threads.com" || host.endsWith(".threads.com") ||
                host == "threads.net" || host.endsWith(".threads.net") -> MediaPlatform.THREADS
            host == "reddit.com" || host.endsWith(".reddit.com") ||
                host == "redd.it" || host == "v.redd.it" -> MediaPlatform.REDDIT
            host == "vimeo.com" || host.endsWith(".vimeo.com") -> MediaPlatform.VIMEO
            host == "soundcloud.com" || host.endsWith(".soundcloud.com") -> MediaPlatform.SOUNDCLOUD
            host == "dailymotion.com" || host.endsWith(".dailymotion.com") ||
                host == "dai.ly" -> MediaPlatform.DAILYMOTION
            else -> MediaPlatform.OTHER
        }
    }

    fun isSupportedSocialUrl(rawUrl: String): Boolean = detectPlatform(rawUrl) != MediaPlatform.OTHER

    fun isYouTubeUrl(rawUrl: String): Boolean = detectPlatform(rawUrl) == MediaPlatform.YOUTUBE

    fun isPurePlaylistUrl(rawUrl: String): Boolean {
        if (!isYouTubeUrl(rawUrl)) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val path = uri.path.orEmpty().lowercase(Locale.US)
        val query = uri.rawQuery.orEmpty().lowercase(Locale.US)
        return path.contains("/playlist") && query.contains("list=")
    }

    fun hasPlaylistParam(rawUrl: String): Boolean {
        val query = runCatching { URI(rawUrl.trim()).rawQuery.orEmpty().lowercase(Locale.US) }.getOrNull() ?: return false
        return query.contains("list=")
    }

    fun parsePlaylistItemProgress(line: String): Pair<Int, Int>? {
        val match = playlistItemRegex.find(line) ?: return null
        val current = match.groupValues.getOrNull(1)?.toIntOrNull() ?: return null
        val total = match.groupValues.getOrNull(2)?.toIntOrNull() ?: return null
        return current to total
    }

    suspend fun ensureInitialized(context: Context) {
        if (initialized.get()) return
        initMutex.withLock {
            if (initialized.get()) return
            withContext(Dispatchers.IO) {
                val appCtx = context.applicationContext
                YoutubeDL.getInstance().init(appCtx)
                FFmpeg.getInstance().init(appCtx)
                initialized.set(true)
            }
        }
    }

    fun extractFirstUrl(text: String): String? {
        val match = urlRegex.find(text.trim()) ?: return null
        return match.value.trimEnd('.', ',', ';', ')', ']', '،', '؛', '»', '"', '\'')
    }

    fun extractAllUrls(rawText: String): List<String> =
        urlRegex.findAll(rawText.trim())
            .map { it.value.trimEnd('.', ',', ';', ')', ']', '،', '؛', '»', '"', '\'') }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

    fun extractYouTubeVideoId(rawUrl: String): String? =
        youtubeVideoIdRegex.find(rawUrl.trim())?.groupValues?.getOrNull(1)?.takeIf { it.length == 11 }

    fun quickThumbnailUrlFor(rawUrl: String): String? =
        extractYouTubeVideoId(rawUrl)?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

    fun isRawUrlPlaceholderTitle(title: String, url: String): Boolean {
        val trimmedTitle = title.trim()
        val trimmedUrl = url.trim()
        if (trimmedTitle.isEmpty()) return true
        if (trimmedTitle.equals(trimmedUrl, ignoreCase = true)) return true
        val stripped = trimmedUrl.substringAfter("://").take(64)
        if (stripped.isNotEmpty() && trimmedTitle.equals(stripped, ignoreCase = true)) return true
        return trimmedTitle.startsWith("http://", ignoreCase = true) ||
            trimmedTitle.startsWith("https://", ignoreCase = true)
    }

    fun parseTimecodeToSeconds(raw: String?): Long? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val parts = clean.split(':')
        if (parts.size > 3 || parts.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
        val nums = parts.map { it.toLongOrNull() ?: return null }
        if (nums.any { it < 0L }) return null
        return when (nums.size) {
            1 -> nums[0]
            2 -> {
                val (m, s) = nums
                if (s >= 60L) return null
                m * 60L + s
            }
            3 -> {
                val (h, m, s) = nums
                if (m >= 60L || s >= 60L) return null
                h * 3600L + m * 60L + s
            }
            else -> null
        }
    }

    fun formatTimecode(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600L
        val m = (safe % 3600L) / 60L
        val s = safe % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun buildDownloadSectionArg(startSec: Long?, endSec: Long?): String? {
        if (startSec == null && endSec == null) return null
        if (startSec != null && startSec < 0L) return null
        if (endSec != null && endSec <= 0L) return null
        if (startSec != null && endSec != null && endSec <= startSec) return null
        val startStr = formatTimecode(startSec ?: 0L)
        val endStr = endSec?.let(::formatTimecode) ?: "inf"
        return "*$startStr-$endStr"
    }

    fun sanitizeCustomFileName(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .replace(Regex("""[\\/:*?"<>|\r\n\t]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(80)
            .trimEnd('.')
        return cleaned.takeIf { it.isNotBlank() }
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ""
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return ""
        val h = seconds / 3600L
        val m = (seconds % 3600L) / 60L
        val s = seconds % 60L
        return if (h > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun parseProgressMetrics(line: String): Pair<String, String> {
        val size = sizeRegex.find(line)?.groupValues?.getOrNull(1)?.replace(" ", "") ?: ""
        val speed = speedRegex.find(line)?.groupValues?.getOrNull(1)?.replace(" ", "") ?: ""
        return size to speed
    }

    private fun pickBestThumbnailUrlFromJson(obj: JSONObject): String? {
        val thumbs = obj.optJSONArray("thumbnails")
        if (thumbs != null && thumbs.length() > 0) {
            var bestUrl: String? = null
            var bestArea = -1L
            for (i in 0 until thumbs.length()) {
                val t = thumbs.optJSONObject(i) ?: continue
                val u = t.optString("url").trim()
                if (!u.startsWith("http", ignoreCase = true)) continue
                if (u.contains("static.cdninstagram.com") || u.contains("rsrc.php")) continue
                val w = t.optLong("width", 0L).coerceAtLeast(0L)
                val h = t.optLong("height", 0L).coerceAtLeast(0L)
                val area = if (w > 0L && h > 0L) w * h else 0L
                // On equal/unknown dimensions prefer later entries (yt-dlp orders thumbnails ascending)
                if (bestUrl == null || area >= bestArea) {
                    bestArea = area
                    bestUrl = u
                }
            }
            if (bestUrl != null) return bestUrl
        }
        return obj.optString("thumbnail").trim()
            .takeIf { it.startsWith("http", ignoreCase = true) && !it.contains("static.cdninstagram.com") && !it.contains("rsrc.php") }
    }

    private fun pickBestDirectVideoUrlFromJson(obj: JSONObject): String? {
        val formats = obj.optJSONArray("formats")
        if (formats != null && formats.length() > 0) {
            var bestUrl: String? = null
            var bestScore = -1L
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val u = f.optString("url").trim()
                if (!u.startsWith("http", ignoreCase = true)) continue
                val proto = f.optString("protocol").lowercase(Locale.US)
                if (proto.contains("m3u8") || proto.contains("dash")) continue
                val vcodec = f.optString("vcodec").lowercase(Locale.US)
                if (vcodec == "none") continue
                val w = f.optLong("width", 0L).coerceAtLeast(0L)
                val h = f.optLong("height", 0L).coerceAtLeast(0L)
                val isMp4Bonus = if (f.optString("ext").equals("mp4", ignoreCase = true)) 1_000_000_000L else 0L
                val score = isMp4Bonus + (if (w > 0L && h > 0L) w * h else h * 1000L)
                if (bestUrl == null || score >= bestScore) {
                    bestScore = score
                    bestUrl = u
                }
            }
            if (bestUrl != null) return bestUrl
        }
        return obj.optString("url").trim()
            .takeIf { it.startsWith("http", ignoreCase = true) && it.contains(".mp4", ignoreCase = true) }
    }

    fun parseVideoMetadataJson(jsonStr: String, sourceUrl: String): VideoPreview {
        val root = JSONObject(jsonStr)
        val platform = detectPlatform(sourceUrl)
        val rawTitle = root.optString("title").trim()
        val descriptionFirstLine = root.optString("description")
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(90)
            .orEmpty()
        val title = when {
            rawTitle.isNotBlank() && !rawTitle.startsWith("Video by ", ignoreCase = true) -> rawTitle
            descriptionFirstLine.isNotBlank() -> descriptionFirstLine
            rawTitle.isNotBlank() -> rawTitle
            else -> "Untitled Video"
        }
        val uploader = root.optString("uploader")
            .ifBlank { root.optString("channel") }
            .ifBlank { root.optString("playlist_uploader") }
        val duration = root.optLong("duration", 0L)
        val thumbnail = pickBestThumbnailUrlFromJson(root)
            ?: root.optString("thumbnail").takeIf { it.isNotBlank() }

        // Handle multi-slide Instagram carousels returned as _type=playlist via -J --ignore-no-formats-error
        val entriesJson = root.optJSONArray("entries")
        if (root.optString("_type").equals("playlist", ignoreCase = true) &&
            entriesJson != null && entriesJson.length() > 0 &&
            platform == MediaPlatform.INSTAGRAM
        ) {
            val slideUrls = mutableListOf<String>()
            var photoCount = 0
            var videoCount = 0
            var firstThumb = thumbnail
            for (i in 0 until entriesJson.length()) {
                val entry = entriesJson.optJSONObject(i) ?: continue
                val vidUrl = pickBestDirectVideoUrlFromJson(entry)
                val imgUrl = pickBestThumbnailUrlFromJson(entry)
                if (firstThumb == null && imgUrl != null) firstThumb = imgUrl
                if (vidUrl != null) {
                    slideUrls += vidUrl
                    videoCount++
                } else if (imgUrl != null) {
                    slideUrls += imgUrl
                    photoCount++
                }
            }
            val uniqueSlides = slideUrls.distinct()
            if (uniqueSlides.isNotEmpty()) {
                val label = when {
                    videoCount == 0 && uniqueSlides.size > 1 -> "${uniqueSlides.size} Photos · HD"
                    videoCount == 0 -> "Photo · HD"
                    photoCount == 0 && uniqueSlides.size > 1 -> "${uniqueSlides.size} Clips · HD"
                    photoCount == 0 -> "Video · HD"
                    else -> "$photoCount Photos + $videoCount Clips"
                }
                return VideoPreview(
                    url = sourceUrl,
                    title = title,
                    uploader = uploader,
                    durationSeconds = 0L,
                    thumbnailUrl = firstThumb ?: uniqueSlides.firstOrNull(),
                    options = listOf(
                        QualityOption(
                            id = "ig_carousel",
                            label = label,
                            height = null,
                            ext = if (videoCount == 0) "jpg" else "mp4",
                            formatSelector = "",
                            estimatedBytes = null,
                            isAudioOnly = false
                        )
                    ),
                    platform = platform,
                    photoUrls = uniqueSlides
                )
            }
        }

        val formats = root.optJSONArray("formats")

        // Photo-only Instagram post returned by yt-dlp with --ignore-no-formats-error (empty formats, valid thumbnails)
        if ((formats == null || formats.length() == 0) && platform == MediaPlatform.INSTAGRAM) {
            val bestPhoto = pickBestThumbnailUrlFromJson(root)
            if (bestPhoto != null) {
                return VideoPreview(
                    url = sourceUrl,
                    title = title,
                    uploader = uploader,
                    durationSeconds = 0L,
                    thumbnailUrl = bestPhoto,
                    options = listOf(
                        QualityOption(
                            id = "ig_photos",
                            label = "Photo · HD",
                            height = null,
                            ext = "jpg",
                            formatSelector = "",
                            estimatedBytes = null,
                            isAudioOnly = false
                        )
                    ),
                    platform = platform,
                    photoUrls = listOf(bestPhoto)
                )
            }
        }
        var bestAudioBytes: Long? = null
        var bestAudioAbr = 0.0

        val bestVideoByHeight = mutableMapOf<Int, Pair<Long?, Boolean>>() // height -> (bytes, isVideoOnly)

        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val rawVcodec = f.optString("vcodec", "").trim()
                val rawAcodec = f.optString("acodec", "").trim()
                val ext = f.optString("ext", "")
                val extLower = ext.lowercase(Locale.US)
                val exactSize = f.optLong("filesize", -1L).takeIf { it > 0L }
                val approxSize = f.optLong("filesize_approx", -1L).takeIf { it > 0L }
                val tbr = f.optDouble("tbr", 0.0)
                val abr = f.optDouble("abr", 0.0)
                val estimatedFromBitrate = if (duration > 0L && tbr > 0.0) {
                    ((tbr * 1000.0 / 8.0) * duration).toLong()
                } else null

                val bytes = exactSize ?: approxSize ?: estimatedFromBitrate

                if (rawVcodec == "none" && rawAcodec.isNotEmpty() && rawAcodec != "none") {
                    val audioBytes = exactSize ?: approxSize ?: if (duration > 0L && abr > 0.0) {
                        ((abr * 1000.0 / 8.0) * duration).toLong()
                    } else null
                    val score = if (extLower == "m4a") abr + 20.0 else abr
                    if (score >= bestAudioAbr) {
                        bestAudioAbr = score
                        bestAudioBytes = audioBytes ?: bestAudioBytes
                    }
                    continue
                }

                val h = f.optInt("height", 0)
                val isVideoEntry = (rawVcodec.isNotEmpty() && rawVcodec != "none") ||
                    (rawVcodec.isEmpty() && extLower in setOf("mp4", "webm", "mov") && h > 0)

                if (isVideoEntry) {
                    if (h <= 0) continue
                    val normalizedHeight = standardHeights.firstOrNull { kotlin.math.abs(it - h) <= 40 } ?: h
                    val isVideoOnly = rawAcodec == "none"
                    val current = bestVideoByHeight[normalizedHeight]
                    val candidateBytes = bytes
                    // Prefer entries with known byte size and mp4 container
                    val replace = current == null ||
                        (current.first == null && candidateBytes != null) ||
                        (extLower == "mp4" && candidateBytes != null && (current.first == null || candidateBytes > 0L))
                    if (replace) {
                        bestVideoByHeight[normalizedHeight] = candidateBytes to isVideoOnly
                    }
                }
            }
        }

        val options = mutableListOf<QualityOption>()
        val sortedHeights = bestVideoByHeight.keys.sortedDescending()
        for (h in sortedHeights) {
            val (videoBytes, isVideoOnly) = bestVideoByHeight[h] ?: continue
            val totalBytes = when {
                videoBytes == null -> null
                isVideoOnly -> videoBytes + (bestAudioBytes ?: 0L)
                else -> videoBytes
            }
            val selector = "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=$h]+bestaudio/best[height<=$h][ext=mp4]/best[height<=$h]/best"
            options += QualityOption(
                id = "video_$h",
                label = "${h}p MP4",
                height = h,
                ext = "mp4",
                formatSelector = selector,
                estimatedBytes = totalBytes,
                isAudioOnly = false
            )
        }

        if (options.isEmpty()) {
            options += QualityOption(
                id = "video_1080",
                label = "1080p MP4",
                height = 1080,
                ext = "mp4",
                formatSelector = "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080][ext=mp4]/best[height<=1080]/best",
                estimatedBytes = null,
                isAudioOnly = false
            )
            options += QualityOption(
                id = "video_720",
                label = "720p MP4",
                height = 720,
                ext = "mp4",
                formatSelector = "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720][ext=mp4]/best[height<=720]/best",
                estimatedBytes = null,
                isAudioOnly = false
            )
        }

        options += QualityOption(
            id = "audio_mp3",
            label = "Audio MP3",
            height = null,
            ext = "mp3",
            formatSelector = "bestaudio/best",
            estimatedBytes = bestAudioBytes,
            isAudioOnly = true
        )

        return VideoPreview(
            url = sourceUrl,
            title = title,
            uploader = uploader,
            durationSeconds = duration,
            thumbnailUrl = thumbnail,
            options = options,
            platform = detectPlatform(sourceUrl)
        )
    }

    fun parseOEmbedJson(jsonStr: String, sourceUrl: String): VideoPreview {
        val root = JSONObject(jsonStr)
        val title = root.optString("title").ifBlank { "Untitled Video" }
        val uploader = root.optString("author_name")
        val thumbnail = root.optString("thumbnail_url").takeIf { it.isNotBlank() }
        return VideoPreview(
            url = sourceUrl,
            title = title,
            uploader = uploader,
            durationSeconds = 0L,
            thumbnailUrl = thumbnail,
            options = emptyList(),
            platform = detectPlatform(sourceUrl)
        )
    }

    fun buildMetadataRequestArgs(
        isYouTube: Boolean,
        cookiesFilePath: String? = null,
        extractorArgs: String? = null,
        userAgent: String? = null,
        ignoreNoFormatsError: Boolean = false
    ): List<Pair<String, String?>> {
        val args = mutableListOf<Pair<String, String?>>(
            "--dump-single-json" to null,
            "--no-playlist" to null,
            "--no-warnings" to null,
            "--skip-download" to null,
            "--no-write-subs" to null,
            "--socket-timeout" to "15"
        )
        if (ignoreNoFormatsError) {
            args += "--ignore-no-formats-error" to null
        }
        val effectiveExtractorArgs = extractorArgs
            ?: if (isYouTube) "youtube:player_client=android_vr,android,web" else null
        if (!effectiveExtractorArgs.isNullOrBlank()) {
            args += "--extractor-args" to effectiveExtractorArgs
        }
        if (!userAgent.isNullOrBlank()) {
            args += "--user-agent" to userAgent
        }
        if (!cookiesFilePath.isNullOrBlank()) {
            args += "--cookies" to cookiesFilePath
        }
        return args
    }

    fun isNoVideoPostError(errorMessage: String?): Boolean {
        val msg = errorMessage?.lowercase(Locale.US) ?: return false
        return msg.contains("there is no video in this post") ||
            msg.contains("no video formats found")
    }

    fun isAuthRequiredError(errorMessage: String?): Boolean {
        val msg = errorMessage?.lowercase(Locale.US) ?: return false
        return msg.contains("login required") ||
            msg.contains("login_required") ||
            msg.contains("challenge_required") ||
            msg.contains("checkpoint") ||
            msg.contains("sign in") ||
            msg.contains("cookies") ||
            msg.contains("private") ||
            msg.contains("registered users") ||
            msg.contains("rate-limit reached") ||
            msg.contains("empty media response") ||
            msg.contains("confirm your age") ||
            msg.contains("not available to anonymous") ||
            msg.contains("only available for registered") ||
            msg.contains("requested content is not available") ||
            msg.contains("expecting value in '<!doctype") ||
            msg.contains("http error 401") ||
            msg.contains("http error 403") ||
            msg.contains("bounced") ||
            msg.contains("tweetunavailable") ||
            msg.contains("nsfw") ||
            msg.contains("age-restricted") ||
            msg.contains("protected") ||
            msg.contains("could not authenticate") ||
            msg.contains("threads login required") ||
            msg.contains("isn't available to everyone") ||
            msg.contains("restricted to certain audiences")
    }

    fun formatFriendlyError(rawMessage: String?, platform: MediaPlatform, isArabic: Boolean): String {
        val raw = rawMessage?.trim().orEmpty()
        val low = raw.lowercase(Locale.US)

        if (platform == MediaPlatform.TWITTER_X &&
            (low.contains("bounced") || low.contains("tweetunavailable") ||
                low.contains("suspended") || low.contains("protected") ||
                low.contains("nsfw") || low.contains("could not authenticate"))
        ) {
            return if (isArabic) {
                "تعذّر الوصول لهذا المنشور على X (تم تقييده أو حذفه أو يتطلب تسجيل دخول). اربط حساب X من الإعدادات إذا كان يتطلب حساباً. (X Bounced / login required)"
            } else {
                "X restricted, removed, or bounced this post for anonymous access. Try connecting your X account in Settings if it requires login. (Bounced / login required)"
            }
        }

        if (platform == MediaPlatform.THREADS &&
            (low.contains("threads login required") ||
                low.contains("isn't available to everyone") ||
                low.contains("restricted to certain audiences"))
        ) {
            return if (isArabic) {
                "هذا المنشور على Threads مقيّد لفئة معينة من الجمهور ويتطلب تسجيل الدخول. اربط حساب Threads من الإعدادات ثم أعد المحاولة. (Threads login required)"
            } else {
                "Threads login required — this post is restricted to certain audiences. Connect your Threads account in Settings and try again."
            }
        }

        if (platform == MediaPlatform.THREADS &&
            (low.contains("unsupported url") || low.contains("falling back on generic"))
        ) {
            return if (isArabic) {
                "تعذّر استخراج الوسائط من رابط Threads هذا (تأكد أنه منشور عام أو اربط حساب Threads من الإعدادات)."
            } else {
                "Could not extract media from this Threads link (ensure it is public or connect Threads in Settings)."
            }
        }

        if (low.contains("warning: [generic] falling back")) {
            val cleaned = raw.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.startsWith("ERROR:", ignoreCase = true) }
                ?: raw
            return cleaned
        }

        return raw.ifBlank {
            if (isArabic) "فشل التحميل" else "Download failed"
        }
    }

    fun isEngineUpdateRecommendedError(errorMessage: String?): Boolean {
        val msg = errorMessage?.lowercase(Locale.US) ?: return false
        return msg.contains("yt-dlp -u") ||
            msg.contains("failed to parse json") ||
            msg.contains("jsondecodeerror") ||
            msg.contains("expecting value in '<!doctype") ||
            msg.contains("unable to extract")
    }

    suspend fun fetchQuickOEmbedPreview(rawUrl: String): VideoPreview? = withContext(Dispatchers.IO) {
        val platform = detectPlatform(rawUrl)
        val encoded = runCatching { URLEncoder.encode(rawUrl.trim(), "UTF-8") }.getOrNull() ?: return@withContext null
        val oEmbedEndpoint = when (platform) {
            MediaPlatform.YOUTUBE -> "https://www.youtube.com/oembed?url=$encoded&format=json"
            MediaPlatform.TIKTOK -> "https://www.tiktok.com/oembed?url=$encoded"
            MediaPlatform.VIMEO -> "https://vimeo.com/api/oembed.json?url=$encoded"
            else -> return@withContext null
        }
        runCatching {
            val endpoint = URL(oEmbedEndpoint)
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 3000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseOEmbedJson(body, rawUrl)
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun executeMetadataRequest(
        rawUrl: String,
        isYouTube: Boolean,
        cookiesFilePath: String? = null,
        extractorArgs: String? = null,
        userAgent: String? = null,
        ignoreNoFormatsError: Boolean = false
    ): VideoPreview {
        val processId = "meta_${UUID.randomUUID()}"
        val request = YoutubeDLRequest(rawUrl).apply {
            buildMetadataRequestArgs(
                isYouTube = isYouTube,
                cookiesFilePath = cookiesFilePath,
                extractorArgs = extractorArgs,
                userAgent = userAgent,
                ignoreNoFormatsError = ignoreNoFormatsError
            ).forEach { (flag, value) ->
                if (value == null) addOption(flag) else addOption(flag, value)
            }
        }
        val response = try {
            YoutubeDL.getInstance().execute(request, processId, null)
        } catch (ce: CancellationException) {
            cancel(processId)
            throw ce
        }
        val jsonLine = response.out.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("{") }
            ?: throw IllegalStateException("Could not parse video details")
        return parseVideoMetadataJson(jsonLine, rawUrl)
    }

    private fun executeMetadataWithClientFallback(
        rawUrl: String,
        platform: MediaPlatform,
        cookiesFilePath: String?,
        userAgent: String?
    ): VideoPreview {
        if (platform == MediaPlatform.YOUTUBE) {
            val ytClients = listOf(
                "youtube:player_client=android_vr,android,web",
                "youtube:player_client=tv_embedded",
                "youtube:player_client=mediaconnect",
                null
            )
            var lastErr: Throwable? = null
            for (clientArgs in ytClients) {
                try {
                    return executeMetadataRequest(
                        rawUrl = rawUrl,
                        isYouTube = clientArgs != null,
                        cookiesFilePath = cookiesFilePath,
                        extractorArgs = clientArgs,
                        userAgent = userAgent
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    lastErr = t
                }
            }
            throw (lastErr ?: IllegalStateException("Failed to fetch YouTube video details"))
        }

        if (platform == MediaPlatform.INSTAGRAM) {
            if (cookiesFilePath != null) {
                // Pass --ignore-no-formats-error so yt-dlp also returns full-res photo & carousel metadata.
                try {
                    return executeMetadataRequest(
                        rawUrl = rawUrl,
                        isYouTube = false,
                        cookiesFilePath = cookiesFilePath,
                        extractorArgs = "instagram:app_id=ios",
                        userAgent = userAgent,
                        ignoreNoFormatsError = true
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (iosErr: Throwable) {
                    if (isNoVideoPostError(iosErr.message)) throw iosErr
                    return executeMetadataRequest(
                        rawUrl = rawUrl,
                        isYouTube = false,
                        cookiesFilePath = cookiesFilePath,
                        extractorArgs = null,
                        userAgent = userAgent,
                        ignoreNoFormatsError = true
                    )
                }
            }
            return executeMetadataRequest(
                rawUrl = rawUrl,
                isYouTube = false,
                cookiesFilePath = null,
                extractorArgs = null,
                userAgent = null,
                ignoreNoFormatsError = true
            )
        }

        return executeMetadataRequest(
            rawUrl = rawUrl,
            isYouTube = false,
            cookiesFilePath = cookiesFilePath,
            extractorArgs = null,
            userAgent = userAgent
        )
    }

    suspend fun fetchVideoMetadata(context: Context, rawUrl: String): VideoPreview = withContext(Dispatchers.IO) {
        getCachedPreview(rawUrl)?.let { return@withContext it }
        val platform = detectPlatform(rawUrl)

        // Short-circuit Threads directly to our pure-Kotlin extractor (yt-dlp has no built-in Threads extractor).
        if (platform == MediaPlatform.THREADS) {
            val threadsPost = ThreadsExtractor.fetchThreadsPost(context, rawUrl)
            val preview = ThreadsExtractor.toVideoPreview(threadsPost)
            cachePreview(rawUrl, preview)
            return@withContext preview
        }

        ensureInitialized(context)
        val cookiesPath = CookieStore.getActiveCookiesFilePath(context, platform)
        val userAgent = CookieStore.getActiveUserAgent(context, platform)
        val result = try {
            executeMetadataWithClientFallback(
                rawUrl = rawUrl,
                platform = platform,
                cookiesFilePath = cookiesPath,
                userAgent = userAgent
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (primaryErr: Throwable) {
            var finalErr: Throwable = primaryErr
            var recovered: VideoPreview? = null

            if (cookiesPath != null && !isNoVideoPostError(primaryErr.message)) {
                try {
                    recovered = executeMetadataWithClientFallback(
                        rawUrl = rawUrl,
                        platform = platform,
                        cookiesFilePath = null,
                        userAgent = null
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (retryErr: Throwable) {
                    val retryMsg = retryErr.message?.lowercase(Locale.US).orEmpty()
                    if (isNoVideoPostError(retryMsg) ||
                        retryMsg.contains("login") ||
                        retryMsg.contains("private") ||
                        retryMsg.contains("unavailable") ||
                        retryMsg.contains("not found")
                    ) {
                        finalErr = retryErr
                    }
                }
            }

            // For Instagram photo/carousel posts (or fallback when yt-dlp returns HTML/no-video),
            // resolve media directly via InstagramPhotoExtractor.
            if (recovered == null && platform == MediaPlatform.INSTAGRAM) {
                val igPost = runCatching {
                    InstagramPhotoExtractor.fetchInstagramPost(context, rawUrl)
                }.getOrNull()
                if (igPost != null) {
                    recovered = InstagramPhotoExtractor.toVideoPreview(igPost)
                }
            }

            // For X / Twitter: try syndication API first, then FxTwitter / VxTwitter fallback.
            if (recovered == null && platform == MediaPlatform.TWITTER_X) {
                recovered = runCatching {
                    executeMetadataRequest(
                        rawUrl = rawUrl,
                        isYouTube = false,
                        cookiesFilePath = cookiesPath,
                        extractorArgs = "twitter:api=syndication",
                        userAgent = userAgent
                    )
                }.getOrNull() ?: runCatching {
                    TwitterFallbackExtractor.fetchTweet(rawUrl)?.let { TwitterFallbackExtractor.toVideoPreview(it) }
                }.getOrNull()
            }

            recovered ?: throw finalErr
        }
        cachePreview(rawUrl, result)
        result
    }

    fun parsePlaylistJson(jsonStr: String, sourceUrl: String): PlaylistSummary {
        val root = JSONObject(jsonStr)
        val title = root.optString("title").ifBlank { "YouTube Playlist" }
        val entriesJson = root.optJSONArray("entries")
        val items = mutableListOf<PlaylistEntryItem>()

        if (entriesJson != null) {
            for (i in 0 until entriesJson.length()) {
                val entry = entriesJson.optJSONObject(i) ?: continue
                val rawTitle = entry.optString("title").trim()
                if (rawTitle.equals("[Deleted video]", ignoreCase = true) ||
                    rawTitle.equals("[Private video]", ignoreCase = true)
                ) {
                    continue
                }
                val id = entry.optString("id").trim()
                val rawEntryUrl = entry.optString("url").trim()
                val entryUrl = when {
                    rawEntryUrl.startsWith("http", ignoreCase = true) -> rawEntryUrl
                    id.isNotBlank() -> "https://www.youtube.com/watch?v=$id"
                    else -> continue
                }

                var thumb = entry.optString("thumbnail").takeIf { it.isNotBlank() }
                if (thumb == null) {
                    val thumbs = entry.optJSONArray("thumbnails")
                    if (thumbs != null) {
                        for (tIdx in thumbs.length() - 1 downTo 0) {
                            val tUrl = thumbs.optJSONObject(tIdx)?.optString("url")?.takeIf { it.isNotBlank() }
                            if (tUrl != null) {
                                thumb = tUrl
                                break
                            }
                        }
                    }
                }
                if (thumb == null && id.length == 11) {
                    thumb = "https://i.ytimg.com/vi/$id/hqdefault.jpg"
                }

                items += PlaylistEntryItem(
                    id = id.ifBlank { entryUrl },
                    url = entryUrl,
                    title = rawTitle.ifBlank { "Video ${items.size + 1}" },
                    thumbnailUrl = thumb
                )
            }
        }

        return PlaylistSummary(title = title, entries = items)
    }

    fun buildPlaylistFlatRequestArgs(cookiesFilePath: String? = null): List<Pair<String, String?>> {
        val args = mutableListOf<Pair<String, String?>>(
            "--flat-playlist" to null,
            "--dump-single-json" to null,
            "--no-warnings" to null,
            "--skip-download" to null,
            "--socket-timeout" to "15"
        )
        if (!cookiesFilePath.isNullOrBlank()) {
            args += "--cookies" to cookiesFilePath
        }
        return args
    }

    suspend fun fetchPlaylistEntries(context: Context, rawUrl: String): PlaylistSummary = withContext(Dispatchers.IO) {
        getCachedPlaylist(rawUrl)?.let { return@withContext it }
        ensureInitialized(context)
        val cookiesPath = CookieStore.getActiveCookiesFilePath(context, detectPlatform(rawUrl))
        val processId = "pl_${UUID.randomUUID()}"
        val request = YoutubeDLRequest(rawUrl).apply {
            buildPlaylistFlatRequestArgs(cookiesPath).forEach { (flag, value) ->
                if (value == null) addOption(flag) else addOption(flag, value)
            }
        }
        val response = try {
            YoutubeDL.getInstance().execute(request, processId, null)
        } catch (ce: CancellationException) {
            cancel(processId)
            throw ce
        }
        val jsonLine = response.out.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("{") }
            ?: throw IllegalStateException("Could not parse playlist details")
        val parsed = parsePlaylistJson(jsonLine, rawUrl)
        if (parsed.entries.isNotEmpty()) {
            cachePlaylist(rawUrl, parsed)
        }
        parsed
    }

    fun buildRequestArgs(
        outputTemplate: String,
        mode: DownloadMode,
        quality: QualityPreset,
        includeSubtitles: Boolean,
        customFormatSelector: String? = null,
        archiveFilePath: String? = null,
        audioBitrate: AudioBitrate = AudioBitrate.KBPS_320,
        cookiesFilePath: String? = null,
        extractorArgs: String? = null,
        userAgent: String? = null,
        downloadSection: String? = null,
        sponsorBlock: Boolean = false,
        audioFormat: AudioFormat = AudioFormat.MP3,
        speedLimitArg: String? = null,
        splitByChapters: Boolean = false,
        subtitlesOnly: Boolean = false,
        subtitleLangs: String = "ar,en"
    ): List<Pair<String, String?>> {
        val args = mutableListOf<Pair<String, String?>>(
            "--no-mtime" to null,
            "--newline" to null,
            "--continue" to null,
            "--part" to null,
            "--socket-timeout" to "20",
            "--retries" to "3",
            "-o" to outputTemplate
        )

        if (!extractorArgs.isNullOrBlank()) {
            args += "--extractor-args" to extractorArgs
        }
        if (!userAgent.isNullOrBlank()) {
            args += "--user-agent" to userAgent
        }
        if (!cookiesFilePath.isNullOrBlank()) {
            args += "--cookies" to cookiesFilePath
        }
        if (!speedLimitArg.isNullOrBlank()) {
            args += "--limit-rate" to speedLimitArg
        }
        if (!downloadSection.isNullOrBlank()) {
            args += "--download-sections" to downloadSection
            args += "--force-keyframes-at-cuts" to null
        }
        if (sponsorBlock && !subtitlesOnly) {
            args += "--sponsorblock-remove" to "sponsor,selfpromo,interaction"
        }
        if (splitByChapters && !subtitlesOnly) {
            args += "--split-chapters" to null
        }

        if (subtitlesOnly) {
            args += "--no-playlist" to null
            args += "--skip-download" to null
            args += "--write-subs" to null
            args += "--write-auto-subs" to null
            args += "--sub-langs" to subtitleLangs.ifBlank { "ar,en" }
            args += "--convert-subs" to "srt"
            return args
        }

        if (mode == DownloadMode.AUDIO_MP3) {
            args += "--no-playlist" to null
            args += "-x" to null
            args += "--audio-format" to audioFormat.ytDlpArg
            if (audioFormat != AudioFormat.FLAC) {
                args += "--audio-quality" to audioBitrate.ytDlpArg
            }
            if (audioFormat == AudioFormat.MP3 || audioFormat == AudioFormat.M4A || audioFormat == AudioFormat.FLAC) {
                args += "--embed-thumbnail" to null
            }
            args += "--add-metadata" to null
            return args
        }

        if (mode == DownloadMode.SINGLE_VIDEO) {
            args += "--no-playlist" to null
        } else {
            args += "--yes-playlist" to null
            args += "--ignore-errors" to null
            if (!archiveFilePath.isNullOrBlank()) {
                args += "--download-archive" to archiveFilePath
            }
        }

        if (!customFormatSelector.isNullOrBlank()) {
            args += "-f" to customFormatSelector
            args += "--merge-output-format" to "mp4"
        } else {
            when (quality) {
                QualityPreset.ULTRA_4K -> {
                    args += "-f" to "bestvideo[height<=2160][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=2160]+bestaudio/best[height<=2160][ext=mp4]/best[ext=mp4]/best"
                    args += "--merge-output-format" to "mp4"
                }
                QualityPreset.COMPATIBLE_1080 -> {
                    args += "-f" to "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080][ext=mp4]/best[ext=mp4]/best"
                    args += "--merge-output-format" to "mp4"
                }
                QualityPreset.BEST -> {
                    args += "-f" to "bestvideo+bestaudio/best[ext=mp4]/best"
                    args += "--merge-output-format" to "mp4"
                }
                QualityPreset.DATA_SAVER_720 -> {
                    args += "-f" to "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720][ext=mp4]/best[ext=mp4]/best"
                    args += "--merge-output-format" to "mp4"
                }
            }
        }

        if (includeSubtitles) {
            args += "--write-subs" to null
            args += "--write-auto-subs" to null
            args += "--sub-langs" to subtitleLangs.ifBlank { "ar,en" }
            args += "--embed-subs" to null
        }

        return args
    }

    fun taskStagingDir(context: Context, taskId: String): File =
        File(context.filesDir, "active_downloads/$taskId")

    fun cleanupTaskFiles(context: Context, taskId: String) {
        runCatching {
            taskStagingDir(context, taskId).deleteRecursively()
        }
    }

    private fun publishFinishedStagingFiles(
        stagingDir: File,
        context: Context,
        publishedNames: MutableSet<String>,
        savedList: MutableList<SavedMediaResult>,
        onFileSaved: ((SavedMediaResult) -> Unit)?
    ) {
        val readyFiles = stagingDir.listFiles()
            ?.filter { file ->
                val name = file.name
                file.isFile &&
                    !name.endsWith(".part") &&
                    !name.endsWith(".ytdl") &&
                    !name.endsWith(".temp") &&
                    !intermediateFormatRegex.containsMatchIn(name) &&
                    file.extension.lowercase(Locale.US) in publishableMediaExts &&
                    synchronized(publishedNames) { name !in publishedNames }
            }
            ?.sortedBy { it.lastModified() }
            .orEmpty()

        for (file in readyFiles) {
            val alreadyPublished = synchronized(publishedNames) { !publishedNames.add(file.name) }
            if (alreadyPublished) continue
            val result = publishToPublicDownloads(context, file)
            synchronized(savedList) {
                savedList += result
            }
            onFileSaved?.invoke(result)
            runCatching { file.delete() }
        }
    }

    private fun executeDownloadAttempt(
        context: Context,
        task: DownloadTask,
        stagingDir: File,
        outputTemplate: String,
        archivePath: String?,
        cookiesFilePath: String?,
        extractorArgs: String?,
        userAgent: String?,
        publishedNames: MutableSet<String>,
        savedList: MutableList<SavedMediaResult>,
        onFileSaved: ((SavedMediaResult) -> Unit)?,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit
    ) {
        val request = YoutubeDLRequest(task.url)
        val repo = SettingsRepository(context)
        val sectionArg = buildDownloadSectionArg(task.clipStartSeconds, task.clipEndSeconds)
        val useSponsorBlock = detectPlatform(task.url) == MediaPlatform.YOUTUBE &&
            repo.isSponsorBlockEnabled()
        val speedLimitArg = repo.loadSpeedLimit().ytDlpArg
        buildRequestArgs(
            outputTemplate = outputTemplate,
            mode = task.mode,
            quality = task.quality,
            includeSubtitles = task.includeSubtitles,
            customFormatSelector = task.customFormatSelector,
            archiveFilePath = archivePath,
            audioBitrate = task.audioBitrate,
            cookiesFilePath = cookiesFilePath,
            extractorArgs = extractorArgs,
            userAgent = userAgent,
            downloadSection = sectionArg,
            sponsorBlock = useSponsorBlock,
            audioFormat = task.audioFormat,
            speedLimitArg = speedLimitArg,
            splitByChapters = task.splitByChapters,
            subtitlesOnly = task.subtitlesOnly,
            subtitleLangs = task.subtitleLangMode.ytDlpLangs
        ).forEach { (flag, value) ->
            if (value == null) request.addOption(flag) else request.addOption(flag, value)
        }

        try {
            YoutubeDL.getInstance().execute(request, task.id) { progress, etaInSeconds, line ->
                val safeLine = line ?: ""
                if (task.mode == DownloadMode.PLAYLIST &&
                    parsePlaylistItemProgress(safeLine)?.first?.let { it > 1 } == true
                ) {
                    runCatching {
                        publishFinishedStagingFiles(stagingDir, context, publishedNames, savedList, onFileSaved)
                    }
                }
                onProgress(progress, etaInSeconds, safeLine)
            }
        } finally {
            runCatching {
                publishFinishedStagingFiles(stagingDir, context, publishedNames, savedList, onFileSaved)
            }
        }
    }

    private suspend fun downloadDirectMediaTask(
        context: Context,
        task: DownloadTask,
        stagingDir: File,
        onFileSaved: ((SavedMediaResult) -> Unit)?,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit
    ): List<SavedMediaResult> {
        val urls = task.directMediaUrls
        val savedList = mutableListOf<SavedMediaResult>()
        val userAgent = CookieStore.getActiveUserAgent(context, task.platform)
            ?: "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val cookieHeader = when (task.platform) {
            MediaPlatform.INSTAGRAM -> CookieStore.readSavedCookiesMap(context, SocialAccountPlatform.INSTAGRAM)
                .entries.joinToString("; ") { "${it.key}=${it.value}" }
            MediaPlatform.THREADS -> CookieStore.readSavedCookiesMap(context, SocialAccountPlatform.THREADS)
                .entries.joinToString("; ") { "${it.key}=${it.value}" }
            else -> ""
        }

        val defaultFallbackName = when (task.platform) {
            MediaPlatform.THREADS -> "Threads_Media"
            MediaPlatform.TWITTER_X -> "X_Media"
            else -> "Instagram_Media"
        }
        val rawBase = sanitizeCustomFileName(task.customFileName) ?: task.title
        val safeBase = rawBase
            .replace(Regex("""[^\p{L}\p{N}_\- ]"""), "")
            .trim()
            .replace(Regex("""\s+"""), "_")
            .take(45)
            .ifBlank { defaultFallbackName }
        val stamp = System.currentTimeMillis() % 100000L

        urls.forEachIndexed { idx, mediaUrl ->
            currentCoroutineContext().ensureActive()
            val itemLabel = "${idx + 1}/${urls.size}"
            onProgress(
                (idx.toFloat() / urls.size.toFloat()) * 100f,
                -1L,
                "Downloading media $itemLabel..."
            )
            val conn = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
                requestMethod = "GET"
                setRequestProperty("User-Agent", userAgent)
                if (cookieHeader.isNotBlank()) setRequestProperty("Cookie", cookieHeader)
                when (task.platform) {
                    MediaPlatform.INSTAGRAM -> setRequestProperty("Referer", "https://www.instagram.com/")
                    MediaPlatform.THREADS -> setRequestProperty("Referer", "https://www.threads.com/")
                    MediaPlatform.TWITTER_X -> setRequestProperty("Referer", "https://x.com/")
                    else -> {}
                }
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode} while downloading item $itemLabel")
                }
                val ct = conn.contentType?.lowercase(Locale.US).orEmpty()
                val ext = when {
                    ct.contains("mp4") || mediaUrl.contains(".mp4", ignoreCase = true) -> "mp4"
                    ct.contains("webp") || mediaUrl.contains(".webp", ignoreCase = true) -> "webp"
                    ct.contains("png") || mediaUrl.contains(".png", ignoreCase = true) -> "png"
                    else -> "jpg"
                }
                val suffix = if (urls.size > 1) "_${idx + 1}" else ""
                val tempFile = File(stagingDir, "${safeBase}_${stamp}${suffix}.$ext")
                val totalLen = conn.contentLengthLong.coerceAtLeast(0L)
                var readTotal = 0L
                val buf = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { out ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n == -1) break
                            out.write(buf, 0, n)
                            readTotal += n
                            val itemFrac = if (totalLen > 0L) (readTotal.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f) else 0.5f
                            val overallPct = (((idx + itemFrac) / urls.size.toFloat()) * 100f).coerceIn(0f, 99f)
                            onProgress(overallPct, -1L, "Downloading media $itemLabel (${formatBytes(readTotal)})")
                        }
                        out.flush()
                    }
                }

                val saved = publishToPublicDownloads(context, tempFile)
                savedList += saved
                onFileSaved?.invoke(saved)
                runCatching { tempFile.delete() }
            } finally {
                conn.disconnect()
            }
        }
        onProgress(100f, 0L, "Saved ${savedList.size} file(s)")
        return savedList
    }

    suspend fun downloadTask(
        context: Context,
        task: DownloadTask,
        onFileSaved: ((SavedMediaResult) -> Unit)? = null,
        onMetadataResolved: ((title: String?, thumbnailUrl: String?) -> Unit)? = null,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit
    ): List<SavedMediaResult> = withContext(Dispatchers.IO) {
        val stagingDir = taskStagingDir(context, task.id).apply { mkdirs() }

        if (task.directMediaUrls.isNotEmpty()) {
            val needsFfmpegTransform = (task.mode == DownloadMode.AUDIO_MP3 ||
                task.clipStartSeconds != null ||
                task.clipEndSeconds != null) &&
                task.directMediaUrls.size == 1 &&
                task.directMediaUrls.first().contains(".mp4", ignoreCase = true)
            if (needsFfmpegTransform) {
                ensureInitialized(context)
                val cleanName = sanitizeCustomFileName(task.customFileName)
                val templatePattern = SettingsRepository(context).loadFilenameTemplate().ytDlpTemplate
                val outputTemplate = if (cleanName != null) {
                    "${stagingDir.absolutePath}/$cleanName.%(ext)s"
                } else {
                    "${stagingDir.absolutePath}/$templatePattern.%(ext)s"
                }
                val publishedNames = HashSet<String>()
                val savedList = mutableListOf<SavedMediaResult>()
                executeDownloadAttempt(
                    context = context,
                    task = task.copy(url = task.directMediaUrls.first(), customFormatSelector = null),
                    stagingDir = stagingDir,
                    outputTemplate = outputTemplate,
                    archivePath = null,
                    cookiesFilePath = null,
                    extractorArgs = null,
                    userAgent = null,
                    publishedNames = publishedNames,
                    savedList = savedList,
                    onFileSaved = onFileSaved,
                    onProgress = onProgress
                )
                if (savedList.isNotEmpty()) {
                    stagingDir.deleteRecursively()
                }
                return@withContext savedList.toList()
            }

            val saved = downloadDirectMediaTask(context, task, stagingDir, onFileSaved, onProgress)
            if (saved.isNotEmpty()) {
                stagingDir.deleteRecursively()
            }
            return@withContext saved
        }

        val platform = detectPlatform(task.url)

        // Direct Threads resolution (covers Quick Share, batch & unpreviewed queue tasks)
        if (platform == MediaPlatform.THREADS) {
            val threadsPost = ThreadsExtractor.fetchThreadsPost(context, task.url)
            val resolvedTitle = sanitizeCustomFileName(task.customFileName) ?: threadsPost.title
            onMetadataResolved?.invoke(resolvedTitle, threadsPost.thumbnailUrl)
            val singleVideoUrl = threadsPost.videoVariants.firstOrNull()?.url
            val directUrls = when {
                threadsPost.carouselMediaUrls.size > 1 -> threadsPost.carouselMediaUrls
                singleVideoUrl != null -> listOf(singleVideoUrl)
                threadsPost.carouselMediaUrls.isNotEmpty() -> threadsPost.carouselMediaUrls
                else -> threadsPost.photoUrls
            }
            if (directUrls.isEmpty()) {
                throw IllegalStateException("No downloadable video or photo found in this Threads post.")
            }
            val needsFfmpegTransform = (task.mode == DownloadMode.AUDIO_MP3 ||
                task.clipStartSeconds != null ||
                task.clipEndSeconds != null) &&
                directUrls.size == 1 &&
                directUrls.first().contains(".mp4", ignoreCase = true)
            if (needsFfmpegTransform) {
                ensureInitialized(context)
                val cleanName = sanitizeCustomFileName(task.customFileName)
                val templatePattern = SettingsRepository(context).loadFilenameTemplate().ytDlpTemplate
                val outputTemplate = if (cleanName != null) {
                    "${stagingDir.absolutePath}/$cleanName.%(ext)s"
                } else {
                    "${stagingDir.absolutePath}/$templatePattern.%(ext)s"
                }
                val publishedNames = HashSet<String>()
                val savedList = mutableListOf<SavedMediaResult>()
                executeDownloadAttempt(
                    context = context,
                    task = task.copy(url = directUrls.first(), title = resolvedTitle, customFormatSelector = null),
                    stagingDir = stagingDir,
                    outputTemplate = outputTemplate,
                    archivePath = null,
                    cookiesFilePath = null,
                    extractorArgs = null,
                    userAgent = null,
                    publishedNames = publishedNames,
                    savedList = savedList,
                    onFileSaved = onFileSaved,
                    onProgress = onProgress
                )
                if (savedList.isNotEmpty()) {
                    stagingDir.deleteRecursively()
                }
                return@withContext savedList.toList()
            }
            val saved = downloadDirectMediaTask(
                context = context,
                task = task.copy(title = resolvedTitle, platform = MediaPlatform.THREADS, directMediaUrls = directUrls),
                stagingDir = stagingDir,
                onFileSaved = onFileSaved,
                onProgress = onProgress
            )
            if (saved.isNotEmpty()) {
                stagingDir.deleteRecursively()
            }
            return@withContext saved
        }

        ensureInitialized(context)

        val cleanName = sanitizeCustomFileName(task.customFileName)
        val templatePattern = SettingsRepository(context).loadFilenameTemplate().ytDlpTemplate
        val outputTemplate = if (cleanName != null && task.mode != DownloadMode.PLAYLIST) {
            "${stagingDir.absolutePath}/$cleanName.%(ext)s"
        } else {
            "${stagingDir.absolutePath}/$templatePattern.%(ext)s"
        }
        val archivePath = if (task.mode == DownloadMode.PLAYLIST) {
            File(stagingDir, "downloaded_archive.txt").absolutePath
        } else {
            null
        }

        val cookiesPath = CookieStore.getActiveCookiesFilePath(context, platform)
        val userAgent = CookieStore.getActiveUserAgent(context, platform)
        val publishedNames = HashSet<String>()
        val savedList = mutableListOf<SavedMediaResult>()
        var executeSucceeded = false

        val attempts: List<Triple<String?, String?, String?>> = when (platform) {
            MediaPlatform.INSTAGRAM -> buildList {
                if (cookiesPath != null) {
                    add(Triple(cookiesPath, "instagram:app_id=ios", userAgent))
                    add(Triple(cookiesPath, null, userAgent))
                }
                add(Triple(null, null, null))
            }
            MediaPlatform.YOUTUBE -> buildList {
                add(Triple(cookiesPath, null, userAgent))
                add(Triple(cookiesPath, "youtube:player_client=tv_embedded", userAgent))
                add(Triple(cookiesPath, "youtube:player_client=mediaconnect", userAgent))
                add(Triple(cookiesPath, "youtube:player_client=android_vr", userAgent))
                if (cookiesPath != null) {
                    add(Triple(null, "youtube:player_client=tv_embedded", null))
                }
            }
            MediaPlatform.TWITTER_X -> buildList {
                add(Triple(cookiesPath, null, userAgent))
                if (cookiesPath != null) {
                    add(Triple(null, null, null))
                }
                add(Triple(cookiesPath, "twitter:api=syndication", userAgent))
                if (cookiesPath != null) {
                    add(Triple(null, "twitter:api=syndication", null))
                }
            }
            else -> buildList {
                add(Triple(cookiesPath, null, userAgent))
                if (cookiesPath != null) {
                    add(Triple(null, null, null))
                }
            }
        }

        var firstErr: Throwable? = null
        for ((attemptCookies, attemptExtArgs, attemptUa) in attempts) {
            try {
                executeDownloadAttempt(
                    context = context,
                    task = task,
                    stagingDir = stagingDir,
                    outputTemplate = outputTemplate,
                    archivePath = archivePath,
                    cookiesFilePath = attemptCookies,
                    extractorArgs = attemptExtArgs,
                    userAgent = attemptUa,
                    publishedNames = publishedNames,
                    savedList = savedList,
                    onFileSaved = onFileSaved,
                    onProgress = onProgress
                )
                executeSucceeded = true
                break
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                if (firstErr == null) firstErr = err
                if (savedList.isNotEmpty()) {
                    throw err
                }
                if (platform == MediaPlatform.INSTAGRAM && isNoVideoPostError(err.message)) {
                    firstErr = err
                    break
                }
            }
        }

        if (!executeSucceeded) {
            // Instagram photo/carousel fallback if user enqueued directly without previewing first
            if (platform == MediaPlatform.INSTAGRAM && savedList.isEmpty()) {
                val metaPreview = runCatching {
                    fetchVideoMetadata(context, task.url)
                }.getOrNull()
                val fallbackUrls = when {
                    metaPreview != null && metaPreview.photoUrls.isNotEmpty() -> metaPreview.photoUrls
                    else -> runCatching {
                        val igPost = InstagramPhotoExtractor.fetchInstagramPost(context, task.url)
                        igPost?.let { if (it.photoUrls.isNotEmpty()) it.photoUrls else it.videoUrls }
                    }.getOrNull().orEmpty()
                }
                if (fallbackUrls.isNotEmpty()) {
                    val resolvedTitle = metaPreview?.title?.takeIf { it.isNotBlank() } ?: task.title
                    onMetadataResolved?.invoke(
                        resolvedTitle,
                        metaPreview?.thumbnailUrl ?: fallbackUrls.firstOrNull()
                    )
                    val saved = downloadDirectMediaTask(
                        context = context,
                        task = task.copy(title = resolvedTitle, directMediaUrls = fallbackUrls),
                        stagingDir = stagingDir,
                        onFileSaved = onFileSaved,
                        onProgress = onProgress
                    )
                    if (saved.isNotEmpty()) {
                        stagingDir.deleteRecursively()
                        return@withContext saved
                    }
                }
            }

            // X / Twitter fallback via FxTwitter / VxTwitter APIs
            if (platform == MediaPlatform.TWITTER_X && savedList.isEmpty()) {
                val xPost = runCatching { TwitterFallbackExtractor.fetchTweet(task.url) }.getOrNull()
                if (xPost != null) {
                    val resolvedTitle = sanitizeCustomFileName(task.customFileName) ?: xPost.title
                    val directUrls = when {
                        xPost.multiVideoUrls.isNotEmpty() -> xPost.multiVideoUrls
                        xPost.videoVariants.isNotEmpty() -> listOf(xPost.videoVariants.first().url)
                        else -> xPost.photoUrls
                    }
                    if (directUrls.isNotEmpty()) {
                        onMetadataResolved?.invoke(resolvedTitle, xPost.thumbnailUrl)
                        val needsFfmpegTransform = (task.mode == DownloadMode.AUDIO_MP3 ||
                            task.clipStartSeconds != null ||
                            task.clipEndSeconds != null) &&
                            directUrls.size == 1 &&
                            directUrls.first().contains(".mp4", ignoreCase = true)
                        if (needsFfmpegTransform) {
                            executeDownloadAttempt(
                                context = context,
                                task = task.copy(url = directUrls.first(), title = resolvedTitle, customFormatSelector = null),
                                stagingDir = stagingDir,
                                outputTemplate = outputTemplate,
                                archivePath = null,
                                cookiesFilePath = null,
                                extractorArgs = null,
                                userAgent = null,
                                publishedNames = publishedNames,
                                savedList = savedList,
                                onFileSaved = onFileSaved,
                                onProgress = onProgress
                            )
                            if (savedList.isNotEmpty()) {
                                stagingDir.deleteRecursively()
                                return@withContext savedList.toList()
                            }
                        } else {
                            val saved = downloadDirectMediaTask(
                                context = context,
                                task = task.copy(title = resolvedTitle, platform = MediaPlatform.TWITTER_X, directMediaUrls = directUrls),
                                stagingDir = stagingDir,
                                onFileSaved = onFileSaved,
                                onProgress = onProgress
                            )
                            if (saved.isNotEmpty()) {
                                stagingDir.deleteRecursively()
                                return@withContext saved
                            }
                        }
                    }
                }
            }
            throw (firstErr ?: IllegalStateException("Download failed"))
        }

        // Only remove staging directory once download finished cleanly; paused/failed tasks keep .part & archive files.
        if (executeSucceeded && savedList.isNotEmpty()) {
            stagingDir.deleteRecursively()
        }
        synchronized(savedList) { savedList.toList() }
    }

    fun cancel(processId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(processId)
        }
    }

    suspend fun updateEngine(
        context: Context,
        channel: YtDlpChannel = YtDlpChannel.NIGHTLY
    ): YoutubeDL.UpdateStatus? = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        engineUpdateMutex.withLock {
            val ytChannel = when (channel) {
                YtDlpChannel.NIGHTLY -> YoutubeDL.UpdateChannel.NIGHTLY
                YtDlpChannel.STABLE -> YoutubeDL.UpdateChannel.STABLE
            }
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext,
                ytChannel
            )
            if (status == YoutubeDL.UpdateStatus.DONE) {
                clearPreviewCache()
            }
            status
        }
    }

    fun calculateCacheSizeBytes(context: Context): Long {
        fun dirSize(dir: File): Long {
            if (!dir.exists()) return 0L
            return dir.walkTopDown().filter { it.isFile }.sumOf { it.length().coerceAtLeast(0L) }
        }
        return dirSize(File(context.cacheDir, "updates")) +
            dirSize(File(context.cacheDir, "image_cache")) +
            dirSize(File(context.filesDir, "active_downloads"))
    }

    fun clearCachesAndTempFiles(context: Context, activeTaskIds: Set<String> = emptySet()): Long {
        val before = calculateCacheSizeBytes(context)
        clearPreviewCache()
        clearPlaylistCache()
        runCatching { File(context.cacheDir, "updates").deleteRecursively() }
        runCatching { File(context.cacheDir, "image_cache").deleteRecursively() }
        runCatching {
            val activeRoot = File(context.filesDir, "active_downloads")
            activeRoot.listFiles()?.forEach { child ->
                if (child.name !in activeTaskIds) {
                    child.deleteRecursively()
                }
            }
        }
        val after = calculateCacheSizeBytes(context)
        return (before - after).coerceAtLeast(0L)
    }

    suspend fun downloadThumbnailToGallery(
        context: Context,
        thumbnailUrl: String,
        title: String
    ): SavedMediaResult = withContext(Dispatchers.IO) {
        val safeBase = (sanitizeCustomFileName(title) ?: "Thumbnail")
            .replace(Regex("""[^\p{L}\p{N}_\- ]"""), "")
            .trim()
            .replace(Regex("""\s+"""), "_")
            .take(45)
            .ifBlank { "Thumbnail" }
        val stamp = System.currentTimeMillis() % 100000L
        val conn = (URL(thumbnailUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 12000
            readTimeout = 20000
            requestMethod = "GET"
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
        }
        val tempFile: File
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val ct = conn.contentType?.lowercase(Locale.US).orEmpty()
            val ext = when {
                ct.contains("png") || thumbnailUrl.contains(".png", ignoreCase = true) -> "png"
                ct.contains("webp") || thumbnailUrl.contains(".webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
            tempFile = File(context.cacheDir, "${safeBase}_thumb_${stamp}.$ext")
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { out ->
                    input.copyTo(out)
                    out.flush()
                }
            }
        } finally {
            conn.disconnect()
        }
        try {
            publishToPublicDownloads(context, tempFile)
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun publishFile(context: Context, sourceFile: File): SavedMediaResult =
        publishToPublicDownloads(context, sourceFile)

    private fun publishToPublicDownloads(context: Context, sourceFile: File): SavedMediaResult {
        val ext = sourceFile.extension.lowercase()
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "mp3" -> "audio/mpeg"
                "m4a" -> "audio/mp4"
                "opus" -> "audio/opus"
                "flac" -> "audio/flac"
                "ogg" -> "audio/ogg"
                "webm" -> "video/webm"
                "srt" -> "application/x-subrip"
                "vtt" -> "text/vtt"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "video/mp4"
            }

        val isImage = mimeType.startsWith("image/")
        val cleanName = sourceFile.name
        val title = sourceFile.nameWithoutExtension
        val fileSize = sourceFile.length().coerceAtLeast(0L)

        // If user configured a custom SAF folder (e.g., SD card), try saving there first.
        val customTreeStr = SettingsRepository(context).loadCustomSaveTreeUri()
        if (!customTreeStr.isNullOrBlank()) {
            val safSaved = runCatching {
                val treeUri = Uri.parse(customTreeStr)
                val parentDoc = DocumentFile.fromTreeUri(context, treeUri)
                if (parentDoc != null && parentDoc.canWrite()) {
                    val existing = parentDoc.findFile(cleanName)
                    val targetDoc = existing ?: parentDoc.createFile(mimeType, cleanName)
                    if (targetDoc != null) {
                        context.contentResolver.openOutputStream(targetDoc.uri)?.use { out ->
                            sourceFile.inputStream().use { input -> input.copyTo(out) }
                            out.flush()
                        } ?: return@runCatching null
                        SavedMediaResult(
                            fileName = targetDoc.name ?: cleanName,
                            title = title,
                            uri = targetDoc.uri,
                            mimeType = mimeType,
                            fileSizeBytes = fileSize
                        )
                    } else null
                } else null
            }.getOrNull()
            if (safSaved != null) return safSaved
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val targetCollection = if (isImage) {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            }
            val relPath = if (isImage) {
                "${Environment.DIRECTORY_PICTURES}/RahabiDownloader"
            } else {
                "${Environment.DIRECTORY_DOWNLOADS}/RahabiDownloader"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(targetCollection, values)
                ?: throw IllegalStateException("Failed to create MediaStore entry for $cleanName")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Cannot open output stream for $cleanName")

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }

            return SavedMediaResult(
                fileName = cleanName,
                title = title,
                uri = uri,
                mimeType = mimeType,
                fileSizeBytes = fileSize
            )
        } else {
            @Suppress("DEPRECATION")
            val basePublicDir = Environment.getExternalStoragePublicDirectory(
                if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS
            )
            val targetDir = File(basePublicDir, "RahabiDownloader").apply { mkdirs() }
            val destFile = File(targetDir, cleanName)
            sourceFile.copyTo(destFile, overwrite = true)
            return SavedMediaResult(
                fileName = cleanName,
                title = title,
                uri = Uri.fromFile(destFile),
                mimeType = mimeType,
                fileSizeBytes = fileSize
            )
        }
    }
}
