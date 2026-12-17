package com.rahabi.ytdownloader.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.VideoPreview
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class SavedMediaResult(
    val fileName: String,
    val title: String,
    val uri: Uri,
    val mimeType: String
)

object YtDlpEngine {

    private val initMutex = Mutex()
    private val initialized = AtomicBoolean(false)
    private val urlRegex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val sizeRegex = Regex("""of\s+([~0-9.]+\s*[KMG]i?B)""", RegexOption.IGNORE_CASE)
    private val speedRegex = Regex("""at\s+([0-9.]+\s*[KMG]i?B/s)""", RegexOption.IGNORE_CASE)

    private val standardHeights = listOf(2160, 1440, 1080, 720, 480, 360, 240)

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
        return match.value.trimEnd('.', ',', ';', ')', ']')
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

    fun parseVideoMetadataJson(jsonStr: String, sourceUrl: String): VideoPreview {
        val root = JSONObject(jsonStr)
        val title = root.optString("title").ifBlank { "Untitled Video" }
        val uploader = root.optString("uploader")
            .ifBlank { root.optString("channel") }
            .ifBlank { root.optString("playlist_uploader") }
        val duration = root.optLong("duration", 0L)
        val thumbnail = root.optString("thumbnail").takeIf { it.isNotBlank() }

        val formats = root.optJSONArray("formats")
        var bestAudioBytes: Long? = null
        var bestAudioAbr = 0.0

        val bestVideoByHeight = mutableMapOf<Int, Pair<Long?, Boolean>>() // height -> (bytes, isVideoOnly)

        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val vcodec = f.optString("vcodec", "none")
                val acodec = f.optString("acodec", "none")
                val ext = f.optString("ext", "")
                val exactSize = f.optLong("filesize", -1L).takeIf { it > 0L }
                val approxSize = f.optLong("filesize_approx", -1L).takeIf { it > 0L }
                val tbr = f.optDouble("tbr", 0.0)
                val abr = f.optDouble("abr", 0.0)
                val estimatedFromBitrate = if (duration > 0L && tbr > 0.0) {
                    ((tbr * 1000.0 / 8.0) * duration).toLong()
                } else null

                val bytes = exactSize ?: approxSize ?: estimatedFromBitrate

                if (vcodec == "none" && acodec != "none") {
                    val audioBytes = exactSize ?: approxSize ?: if (duration > 0L && abr > 0.0) {
                        ((abr * 1000.0 / 8.0) * duration).toLong()
                    } else null
                    val score = if (ext == "m4a") abr + 20.0 else abr
                    if (score >= bestAudioAbr) {
                        bestAudioAbr = score
                        bestAudioBytes = audioBytes ?: bestAudioBytes
                    }
                    continue
                }

                if (vcodec != "none") {
                    val h = f.optInt("height", 0)
                    if (h <= 0) continue
                    val normalizedHeight = standardHeights.firstOrNull { kotlin.math.abs(it - h) <= 40 } ?: h
                    val isVideoOnly = acodec == "none"
                    val current = bestVideoByHeight[normalizedHeight]
                    val candidateBytes = bytes
                    // Prefer entries with known byte size and mp4 container
                    val replace = current == null ||
                        (current.first == null && candidateBytes != null) ||
                        (ext == "mp4" && candidateBytes != null && (current.first == null || candidateBytes > 0L))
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
            val selector = "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=$h]+bestaudio/best[height<=$h]"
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
                formatSelector = "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080]/best",
                estimatedBytes = null,
                isAudioOnly = false
            )
            options += QualityOption(
                id = "video_720",
                label = "720p MP4",
                height = 720,
                ext = "mp4",
                formatSelector = "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720]/best",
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
            options = options
        )
    }

    suspend fun fetchVideoMetadata(context: Context, rawUrl: String): VideoPreview = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val processId = "meta_${UUID.randomUUID()}"
        val request = YoutubeDLRequest(rawUrl).apply {
            addOption("--dump-single-json")
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--skip-download")
        }
        val response = YoutubeDL.getInstance().execute(request, processId, null)
        val jsonLine = response.out.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("{") }
            ?: throw IllegalStateException("Could not parse video details")
        parseVideoMetadataJson(jsonLine, rawUrl)
    }

    fun buildRequestArgs(
        outputTemplate: String,
        mode: DownloadMode,
        quality: QualityPreset,
        includeSubtitles: Boolean,
        customFormatSelector: String? = null
    ): List<Pair<String, String?>> {
        val args = mutableListOf<Pair<String, String?>>(
            "--no-mtime" to null,
            "--newline" to null,
            "--continue" to null,
            "--part" to null,
            "-o" to outputTemplate
        )

        if (mode == DownloadMode.AUDIO_MP3) {
            args += "--no-playlist" to null
            args += "-x" to null
            args += "--audio-format" to "mp3"
            args += "--audio-quality" to "0"
            args += "--embed-thumbnail" to null
            args += "--add-metadata" to null
            return args
        }

        if (mode == DownloadMode.SINGLE_VIDEO) {
            args += "--no-playlist" to null
        } else {
            args += "--yes-playlist" to null
        }

        if (!customFormatSelector.isNullOrBlank()) {
            args += "-f" to customFormatSelector
            args += "--merge-output-format" to "mp4"
        } else {
            when (quality) {
                QualityPreset.COMPATIBLE_1080 -> {
                    args += "-f" to "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080][ext=mp4]/best"
                }
                QualityPreset.BEST -> {
                    args += "-f" to "bestvideo+bestaudio/best"
                    args += "--merge-output-format" to "mp4"
                }
                QualityPreset.DATA_SAVER_720 -> {
                    args += "-f" to "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720][ext=mp4]/best"
                }
            }
        }

        if (includeSubtitles) {
            args += "--write-subs" to null
            args += "--write-auto-subs" to null
            args += "--sub-langs" to "ar,en"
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

    suspend fun downloadTask(
        context: Context,
        task: DownloadTask,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit
    ): List<SavedMediaResult> = withContext(Dispatchers.IO) {
        ensureInitialized(context)

        val stagingDir = taskStagingDir(context, task.id).apply { mkdirs() }
        val outputTemplate = "${stagingDir.absolutePath}/%(title).120B.%(ext)s"

        val request = YoutubeDLRequest(task.url)
        buildRequestArgs(
            outputTemplate = outputTemplate,
            mode = task.mode,
            quality = task.quality,
            includeSubtitles = task.includeSubtitles,
            customFormatSelector = task.customFormatSelector
        ).forEach { (flag, value) ->
            if (value == null) request.addOption(flag) else request.addOption(flag, value)
        }

        YoutubeDL.getInstance().execute(request, task.id) { progress, etaInSeconds, line ->
            onProgress(progress, etaInSeconds, line ?: "")
        }

        val files = stagingDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") && !it.name.endsWith(".temp") }
            ?.sortedBy { it.lastModified() }
            .orEmpty()

        val saved = files.map { file ->
            publishToPublicDownloads(context, file)
        }
        // Only remove staging directory once files are safely published; paused/failed tasks keep .part files.
        if (saved.isNotEmpty()) {
            stagingDir.deleteRecursively()
        }
        saved
    }

    fun cancel(processId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(processId)
        }
    }

    suspend fun updateEngine(context: Context): YoutubeDL.UpdateStatus? = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        YoutubeDL.getInstance().updateYoutubeDL(context.applicationContext, YoutubeDL.UpdateChannel.STABLE)
    }

    private fun publishToPublicDownloads(context: Context, sourceFile: File): SavedMediaResult {
        val ext = sourceFile.extension.lowercase()
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "mp3" -> "audio/mpeg"
                "m4a" -> "audio/mp4"
                "webm" -> "video/webm"
                else -> "video/mp4"
            }

        val cleanName = sourceFile.name
        val title = sourceFile.nameWithoutExtension

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/RahabiYT"
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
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
                mimeType = mimeType
            )
        } else {
            @Suppress("DEPRECATION")
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "RahabiYT"
            ).apply { mkdirs() }
            val destFile = File(targetDir, cleanName)
            sourceFile.copyTo(destFile, overwrite = true)
            return SavedMediaResult(
                fileName = cleanName,
                title = title,
                uri = Uri.fromFile(destFile),
                mimeType = mimeType
            )
        }
    }
}
