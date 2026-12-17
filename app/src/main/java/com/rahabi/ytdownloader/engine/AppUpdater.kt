package com.rahabi.ytdownloader.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

object AppUpdater {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/moaath-rahabi/Rahabi-YT-Downloader/releases/latest"

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun isRemoteNewer(currentVersion: String, remoteTag: String): Boolean {
        val currentClean = normalizeVersion(currentVersion)
        val remoteClean = normalizeVersion(remoteTag)
        if (remoteClean.isBlank() || currentClean == remoteClean) return false

        val (curCore, curHasPre) = splitCoreAndPrerelease(currentClean)
        val (remCore, remHasPre) = splitCoreAndPrerelease(remoteClean)

        val curParts = curCore.split('.').map { it.toIntOrNull() ?: 0 }
        val remParts = remCore.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(curParts.size, remParts.size)

        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val r = remParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }

        return curHasPre && !remHasPre
    }

    private fun splitCoreAndPrerelease(version: String): Pair<String, Boolean> {
        val dashIdx = version.indexOf('-')
        return if (dashIdx >= 0) {
            version.substring(0, dashIdx) to true
        } else {
            version to false
        }
    }

    fun selectBestApkAsset(assets: List<ReleaseAsset>, supportedAbis: List<String>): ReleaseAsset? {
        val apkAssets = assets.filter { it.name.lowercase(Locale.US).endsWith(".apk") }
        if (apkAssets.isEmpty()) return null

        for (abi in supportedAbis) {
            val lowerAbi = abi.lowercase(Locale.US)
            val matched = when {
                lowerAbi == "arm64-v8a" || lowerAbi.contains("arm64") ->
                    apkAssets.firstOrNull { it.name.lowercase(Locale.US).contains("arm64") }
                lowerAbi == "armeabi-v7a" || lowerAbi.contains("armeabi") || lowerAbi.contains("armv7") ->
                    apkAssets.firstOrNull {
                        val n = it.name.lowercase(Locale.US)
                        n.contains("armeabi") || n.contains("armv7")
                    }
                lowerAbi == "x86_64" ->
                    apkAssets.firstOrNull { it.name.lowercase(Locale.US).contains("x86_64") }
                lowerAbi == "x86" ->
                    apkAssets.firstOrNull {
                        val n = it.name.lowercase(Locale.US)
                        n.contains("x86") && !n.contains("x86_64")
                    }
                else -> null
            }
            if (matched != null) return matched
        }

        return apkAssets.firstOrNull { it.name.lowercase(Locale.US).contains("universal") }
            ?: apkAssets.firstOrNull()
    }

    fun parseLatestReleaseJson(jsonStr: String, supportedAbis: List<String>): AppUpdateInfo? {
        val root = JSONObject(jsonStr)
        val tagName = root.optString("tag_name").trim()
        if (tagName.isBlank()) return null

        val assetsArray = root.optJSONArray("assets") ?: return null
        val assets = buildList {
            for (i in 0 until assetsArray.length()) {
                val obj = assetsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val url = obj.optString("browser_download_url").trim()
                val size = obj.optLong("size", 0L).coerceAtLeast(0L)
                if (name.isNotBlank() && url.isNotBlank()) {
                    add(ReleaseAsset(name = name, downloadUrl = url, sizeBytes = size))
                }
            }
        }

        val bestApk = selectBestApkAsset(assets, supportedAbis) ?: return null
        return AppUpdateInfo(
            versionName = normalizeVersion(tagName),
            tagName = tagName,
            releaseNotes = root.optString("body", "").trim(),
            apkDownloadUrl = bestApk.downloadUrl,
            apkFileName = bestApk.name,
            apkSizeBytes = bestApk.sizeBytes,
            htmlUrl = root.optString("html_url", "https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/latest")
        )
    }

    suspend fun fetchLatestRelease(
        supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList()
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "RahabiYTDownloader")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseLatestReleaseJson(body, supportedAbis)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadUpdateApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

        val tempFile = File(updatesDir, "update-${update.versionName}.apk.tmp")
        val finalFile = File(updatesDir, "update-${update.versionName}.apk")

        var currentUrl = update.apkDownloadUrl
        var conn: HttpURLConnection? = null
        try {
            var hops = 0
            while (hops < 5) {
                val candidate = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15000
                    readTimeout = 30000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "RahabiYTDownloader")
                }
                val code = candidate.responseCode
                if (code in setOf(301, 302, 303, 307, 308)) {
                    val location = candidate.getHeaderField("Location")
                    candidate.disconnect()
                    if (location.isNullOrBlank()) {
                        throw IllegalStateException("Redirect missing Location header")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    hops++
                    continue
                }
                conn = candidate
                break
            }

            val activeConn = conn ?: throw IllegalStateException("Too many redirects while downloading APK")
            val status = activeConn.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Download failed with HTTP $status")
            }

            val contentLength = activeConn.contentLengthLong.takeIf { it > 0L } ?: update.apkSizeBytes
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastNotifyMs = 0L

            activeConn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastNotifyMs >= 150L) {
                            lastNotifyMs = now
                            onProgress(downloaded, contentLength)
                        }
                    }
                    output.flush()
                }
            }

            onProgress(downloaded, contentLength)
            if (tempFile.length() <= 1_000_000L) {
                tempFile.delete()
                throw IllegalStateException("Downloaded APK appears incomplete (${tempFile.length()} bytes)")
            }
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            finalFile
        } catch (t: Throwable) {
            runCatching { tempFile.delete() }
            throw t
        } finally {
            conn?.disconnect()
        }
    }

    fun cleanupOldUpdates(context: Context) {
        runCatching {
            File(context.cacheDir, "updates").deleteRecursively()
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun createInstallPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
