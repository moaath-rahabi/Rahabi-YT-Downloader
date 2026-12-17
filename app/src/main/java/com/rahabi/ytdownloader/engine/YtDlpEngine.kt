package com.rahabi.ytdownloader.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.QualityPreset
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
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

    fun buildRequestArgs(
        outputTemplate: String,
        mode: DownloadMode,
        quality: QualityPreset,
        includeSubtitles: Boolean
    ): List<Pair<String, String?>> {
        val args = mutableListOf<Pair<String, String?>>(
            "--no-mtime" to null,
            "--newline" to null,
            "-o" to outputTemplate
        )

        if (mode == DownloadMode.AUDIO_MP3) {
            args += "--no-playlist" to null
            args += "-x" to null
            args += "--audio-format" to "mp3"
            args += "--audio-quality" to "0"
            return args
        }

        if (mode == DownloadMode.SINGLE_VIDEO) {
            args += "--no-playlist" to null
        } else {
            args += "--yes-playlist" to null
        }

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

        if (includeSubtitles) {
            args += "--write-subs" to null
            args += "--write-auto-subs" to null
            args += "--sub-langs" to "ar,en"
            args += "--embed-subs" to null
        }

        return args
    }

    suspend fun download(
        context: Context,
        rawUrl: String,
        mode: DownloadMode,
        quality: QualityPreset,
        includeSubtitles: Boolean,
        processId: String,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit
    ): List<SavedMediaResult> = withContext(Dispatchers.IO) {
        ensureInitialized(context)

        val runId = UUID.randomUUID().toString()
        val stagingDir = File(context.cacheDir, "rahabi_staging/$runId").apply { mkdirs() }
        val outputTemplate = "${stagingDir.absolutePath}/%(title).120B.%(ext)s"

        try {
            val request = YoutubeDLRequest(rawUrl)
            buildRequestArgs(
                outputTemplate = outputTemplate,
                mode = mode,
                quality = quality,
                includeSubtitles = includeSubtitles
            ).forEach { (flag, value) ->
                if (value == null) request.addOption(flag) else request.addOption(flag, value)
            }

            YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
                onProgress(progress, etaInSeconds, line ?: "")
            }

            val files = stagingDir.listFiles()
                ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.sortedBy { it.lastModified() }
                .orEmpty()

            files.map { file ->
                publishToPublicDownloads(context, file)
            }
        } finally {
            stagingDir.deleteRecursively()
        }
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
