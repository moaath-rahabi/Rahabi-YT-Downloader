package com.rahabi.ytdownloader.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class LocalToolAction {
    EXTRACT_AUDIO,
    COMPRESS_720P,
    COMPRESS_480P
}

/**
 * Reuses the bundled libffmpeg.so binary from youtubedl-android (zero extra APK bytes)
 * to extract audio or compress local videos picked by the user.
 */
object LocalMediaProcessor {

    fun buildFfmpegCommand(
        inputPath: String,
        outputPath: String,
        action: LocalToolAction,
        audioFormat: AudioFormat = AudioFormat.MP3,
        audioBitrate: AudioBitrate = AudioBitrate.KBPS_192,
        startSec: Long? = null,
        endSec: Long? = null
    ): List<String> = buildList {
        add("-y")
        if (startSec != null && startSec > 0L) {
            add("-ss")
            add(YtDlpEngine.formatTimecode(startSec))
        }
        add("-i")
        add(inputPath)
        if (endSec != null && endSec > (startSec ?: 0L)) {
            add("-t")
            add(YtDlpEngine.formatTimecode(endSec - (startSec ?: 0L)))
        }
        when (action) {
            LocalToolAction.EXTRACT_AUDIO -> {
                add("-vn")
                when (audioFormat) {
                    AudioFormat.MP3 -> {
                        add("-c:a"); add("libmp3lame")
                        add("-b:a"); add("${audioBitrate.kbps}k")
                    }
                    AudioFormat.M4A -> {
                        add("-c:a"); add("aac")
                        add("-b:a"); add("${audioBitrate.kbps}k")
                    }
                    AudioFormat.OPUS -> {
                        add("-c:a"); add("libopus")
                        add("-b:a"); add("${audioBitrate.kbps.coerceAtMost(192)}k")
                    }
                    AudioFormat.FLAC -> {
                        add("-c:a"); add("flac")
                    }
                }
            }
            LocalToolAction.COMPRESS_720P -> {
                add("-vf"); add("scale='min(1280,iw)':-2")
                add("-c:v"); add("libx264")
                add("-preset"); add("veryfast")
                add("-crf"); add("28")
                add("-c:a"); add("aac")
                add("-b:a"); add("128k")
                add("-movflags"); add("+faststart")
            }
            LocalToolAction.COMPRESS_480P -> {
                add("-vf"); add("scale='min(854,iw)':-2")
                add("-c:v"); add("libx264")
                add("-preset"); add("veryfast")
                add("-crf"); add("30")
                add("-c:a"); add("aac")
                add("-b:a"); add("96k")
                add("-movflags"); add("+faststart")
            }
        }
        add(outputPath)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        val fromCursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
        }.getOrNull()
        return fromCursor?.takeIf { it.isNotBlank() } ?: "local_media_${System.currentTimeMillis()}.mp4"
    }

    suspend fun processLocalUri(
        context: Context,
        sourceUri: Uri,
        action: LocalToolAction,
        audioFormat: AudioFormat = AudioFormat.MP3,
        audioBitrate: AudioBitrate = AudioBitrate.KBPS_192,
        startSec: Long? = null,
        endSec: Long? = null,
        customName: String? = null
    ): SavedMediaResult = withContext(Dispatchers.IO) {
        YtDlpEngine.ensureInitialized(context)

        val ffmpegBin = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
        if (!ffmpegBin.exists()) {
            throw IllegalStateException("Bundled FFmpeg binary not found")
        }

        val packagesRoot = File(context.noBackupFilesDir, "youtubedl-android/packages")
        val ldLibPath = listOf(
            File(packagesRoot, "python/usr/lib").absolutePath,
            File(packagesRoot, "ffmpeg/usr/lib").absolutePath,
            context.applicationInfo.nativeLibraryDir
        ).joinToString(":")

        val workDir = File(context.cacheDir, "local_tools").apply { mkdirs() }
        val originalName = queryDisplayName(context, sourceUri)
        val inputExt = originalName.substringAfterLast('.', "mp4").lowercase().ifBlank { "mp4" }
        val baseTitle = YtDlpEngine.sanitizeCustomFileName(customName)
            ?: YtDlpEngine.sanitizeCustomFileName(originalName.substringBeforeLast('.'))
            ?: "Rahabi_Media"
        val safeBase = baseTitle.replace(Regex("""[^\p{L}\p{N}_\- ]"""), "").trim().replace(Regex("""\s+"""), "_").take(45).ifBlank { "Rahabi_Media" }
        val stamp = System.currentTimeMillis() % 100000L

        val inputFile = File(workDir, "in_${stamp}.$inputExt")
        val outputExt = if (action == LocalToolAction.EXTRACT_AUDIO) audioFormat.ext else "mp4"
        val suffix = when (action) {
            LocalToolAction.EXTRACT_AUDIO -> "_audio"
            LocalToolAction.COMPRESS_720P -> "_720p"
            LocalToolAction.COMPRESS_480P -> "_480p"
        }
        val outputFile = File(workDir, "${safeBase}${suffix}_${stamp}.$outputExt")

        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(inputFile).use { out ->
                    input.copyTo(out)
                    out.flush()
                }
            } ?: throw IllegalStateException("Could not read selected file")

            val cmd = mutableListOf(ffmpegBin.absolutePath).apply {
                addAll(
                    buildFfmpegCommand(
                        inputPath = inputFile.absolutePath,
                        outputPath = outputFile.absolutePath,
                        action = action,
                        audioFormat = audioFormat,
                        audioBitrate = audioBitrate,
                        startSec = startSec,
                        endSec = endSec
                    )
                )
            }

            val pb = ProcessBuilder(cmd).redirectErrorStream(true)
            pb.environment()["LD_LIBRARY_PATH"] = ldLibPath
            val process = pb.start()
            val outputLog = process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()
            if (exitCode != 0 || !outputFile.exists() || outputFile.length() == 0L) {
                val tail = outputLog.lineSequence().toList().takeLast(4).joinToString(" | ")
                throw IllegalStateException("FFmpeg failed (code $exitCode): $tail")
            }

            YtDlpEngine.publishFile(context, outputFile)
        } finally {
            runCatching { inputFile.delete() }
            runCatching { outputFile.delete() }
        }
    }
}
