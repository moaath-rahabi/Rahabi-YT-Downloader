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

    private val CONTENT_RANGE_TOTAL_REGEX =
        Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

    fun parseContentRangeTotal(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        val match = CONTENT_RANGE_TOTAL_REGEX.find(header.trim()) ?: return null
        return match.groupValues.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
    }

    fun findDownloadedApk(context: Context, versionName: String): File? {
        val clean = normalizeVersion(versionName)
        if (clean.isBlank()) return null
        val file = File(File(context.cacheDir, "updates"), "update-$clean.apk")
        return file.takeIf { it.exists() && it.length() > 1_000_000L }
    }

    fun findPendingTempBytes(context: Context, versionName: String): Long {
        val clean = normalizeVersion(versionName)
        if (clean.isBlank()) return 0L
        val tempFile = File(File(context.cacheDir, "updates"), "update-$clean.apk.tmp")
        return if (tempFile.exists()) tempFile.length().coerceAtLeast(0L) else 0L
    }

    fun clearPendingTempApk(context: Context, versionName: String) {
        val clean = normalizeVersion(versionName)
        if (clean.isBlank()) return
        runCatching {
            File(File(context.cacheDir, "updates"), "update-$clean.apk.tmp").delete()
        }
    }

    suspend fun downloadUpdateApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeVersion = normalizeVersion(update.versionName)
        val tempFile = File(updatesDir, "update-$safeVersion.apk.tmp")
        val finalFile = File(updatesDir, "update-$safeVersion.apk")

        // Delete cached files belonging to other versions, preserving this version's .apk / .tmp for resume.
        updatesDir.listFiles()?.forEach { file ->
            if (file.name != tempFile.name && file.name != finalFile.name) {
                runCatching { file.delete() }
            }
        }

        // Reuse already-downloaded APK if valid.
        if (finalFile.exists() && finalFile.length() > 1_000_000L &&
            (update.apkSizeBytes <= 0L || finalFile.length() >= update.apkSizeBytes)
        ) {
            onProgress(finalFile.length(), finalFile.length())
            return@withContext finalFile
        }

        var attempt = 0
        while (attempt < 2) {
            attempt++
            var existingBytes = if (tempFile.exists()) tempFile.length().coerceAtLeast(0L) else 0L
            if (update.apkSizeBytes > 0L && existingBytes > update.apkSizeBytes) {
                runCatching { tempFile.delete() }
                existingBytes = 0L
            }

            var currentUrl = update.apkDownloadUrl
            var conn: HttpURLConnection? = null
            try {
                var hops = 0
                while (hops < 6) {
                    currentCoroutineContext().ensureActive()
                    val candidate = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 20000
                        readTimeout = 45000
                        requestMethod = "GET"
                        setRequestProperty("User-Agent", "RahabiYTDownloader")
                        setRequestProperty("Accept-Encoding", "identity")
                        if (existingBytes > 0L) {
                            setRequestProperty("Range", "bytes=$existingBytes-")
                        }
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

                if (status == HttpURLConnection.HTTP_PARTIAL || status == HttpURLConnection.HTTP_OK) {
                    val isPartial = status == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
                    val startOffset = if (isPartial) existingBytes else 0L
                    val contentLengthHeader = activeConn.contentLengthLong.takeIf { it > 0L }
                    val totalBytes = if (isPartial) {
                        parseContentRangeTotal(activeConn.getHeaderField("Content-Range"))
                            ?: contentLengthHeader?.let { startOffset + it }
                            ?: update.apkSizeBytes
                    } else {
                        contentLengthHeader ?: update.apkSizeBytes
                    }

                    val buffer = ByteArray(32 * 1024)
                    var downloaded = startOffset
                    var lastNotifyMs = 0L
                    onProgress(downloaded, totalBytes)

                    activeConn.inputStream.use { input ->
                        FileOutputStream(tempFile, isPartial).use { output ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyMs >= 150L) {
                                    lastNotifyMs = now
                                    onProgress(downloaded, totalBytes)
                                }
                            }
                            output.flush()
                        }
                    }

                    onProgress(downloaded, totalBytes)
                    if (totalBytes > 0L && downloaded < totalBytes) {
                        throw IllegalStateException(
                            "Connection closed early ($downloaded / $totalBytes bytes). Tap Resume to continue."
                        )
                    }
                    if (tempFile.length() <= 1_000_000L) {
                        val badSize = tempFile.length()
                        runCatching { tempFile.delete() }
                        throw IllegalStateException("Downloaded APK appears incomplete ($badSize bytes)")
                    }
                    if (finalFile.exists()) {
                        runCatching { finalFile.delete() }
                    }
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        runCatching { tempFile.delete() }
                    }
                    return@withContext finalFile
                }

                if (status == 416 && existingBytes > 0L && attempt == 1) {
                    // Range invalid (e.g., server file changed or already complete). Reset and retry once.
                    runCatching { tempFile.delete() }
                    continue
                }

                throw IllegalStateException("Download failed with HTTP $status")
            } finally {
                conn?.disconnect()
            }
        }

        throw IllegalStateException("Failed to download update APK")
    }

    fun cleanupInstalledUpdates(context: Context, currentVersion: String) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates")
            if (!updatesDir.exists()) return
            updatesDir.listFiles()?.forEach { file ->
                val name = file.name
                val versionPart = when {
                    name.startsWith("update-") && name.endsWith(".apk.tmp") ->
                        name.removePrefix("update-").removeSuffix(".apk.tmp")
                    name.startsWith("update-") && name.endsWith(".apk") ->
                        name.removePrefix("update-").removeSuffix(".apk")
                    else -> null
                }
                if (versionPart.isNullOrBlank() || !isRemoteNewer(currentVersion, versionPart)) {
                    runCatching { file.delete() }
                }
            }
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
