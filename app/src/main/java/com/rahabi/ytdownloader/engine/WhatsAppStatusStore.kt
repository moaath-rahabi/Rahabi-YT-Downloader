package com.rahabi.ytdownloader.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.WhatsAppSource
import com.rahabi.ytdownloader.model.WhatsAppStatusItem
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object WhatsAppStatusStore {

    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val SAVE_SUBFOLDER = "RahabiStatus"

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "3gp", "webm")
    private val SUPPORTED_EXTENSIONS = IMAGE_EXTENSIONS + VIDEO_EXTENSIONS

    // ------------------------------------------------------------------
    // Pure JVM-testable helpers
    // ------------------------------------------------------------------

    fun isSupportedStatusFile(fileName: String, mimeType: String?): Boolean {
        val trimmed = fileName.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()
        if (lower.startsWith(".") || lower == ".nomedia" || lower.endsWith(".tmp") || lower.endsWith(".part")) {
            return false
        }
        val ext = lower.substringAfterLast('.', missingDelimiterValue = "")
        if (ext in SUPPORTED_EXTENSIONS) return true
        val mime = mimeType?.lowercase().orEmpty()
        return mime.startsWith("image/") || mime.startsWith("video/")
    }

    fun isVideoStatus(fileName: String, mimeType: String?): Boolean {
        val ext = fileName.trim().lowercase().substringAfterLast('.', missingDelimiterValue = "")
        if (ext in VIDEO_EXTENSIONS) return true
        if (ext in IMAGE_EXTENSIONS) return false
        return mimeType?.lowercase()?.startsWith("video/") == true
    }

    fun inferMimeType(fileName: String, existingMime: String?): String {
        val cleanExisting = existingMime?.trim()?.lowercase().orEmpty()
        if (cleanExisting.startsWith("image/") || cleanExisting.startsWith("video/")) {
            return cleanExisting
        }
        return when (fileName.trim().lowercase().substringAfterLast('.', missingDelimiterValue = "")) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "3gp" -> "video/3gpp"
            "webm" -> "video/webm"
            else -> if (isVideoStatus(fileName, existingMime)) "video/mp4" else "image/jpeg"
        }
    }

    fun buildInitialDocumentId(source: WhatsAppSource): String =
        "primary:${source.mediaRelativePath}"

    fun buildSaveDisplayName(source: WhatsAppSource, originalName: String): String {
        val prefix = if (source == WhatsAppSource.WHATSAPP) "WA_" else "WAB_"
        val clean = originalName.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "status_${System.currentTimeMillis()}.jpg" }
        return if (clean.startsWith(prefix, ignoreCase = true)) clean else "$prefix$clean"
    }

    // ------------------------------------------------------------------
    // Android SAF & Legacy Access
    // ------------------------------------------------------------------

    fun buildDeviceRootDocumentUri(): Uri =
        DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, "primary:")

    fun buildOpenDeviceFolderTreeIntent(): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, buildDeviceRootDocumentUri())
            }
        }

    fun buildOpenDocumentAtRootIntent(mimeTypes: Array<String>): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
            if (mimeTypes.size > 1) {
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, buildDeviceRootDocumentUri())
            }
        }

    fun buildOpenTreeIntent(source: WhatsAppSource): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val initialUri = DocumentsContract.buildDocumentUri(
                    EXTERNAL_STORAGE_AUTHORITY,
                    buildInitialDocumentId(source)
                )
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
            }
        }

    fun persistTreePermission(
        context: Context,
        source: WhatsAppSource,
        treeUri: Uri,
        repo: SettingsRepository
    ): Boolean {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        if (doc == null || !doc.canRead()) {
            return false
        }
        repo.saveWhatsAppTreeUri(source, treeUri.toString())
        return true
    }

    fun revokePermission(
        context: Context,
        source: WhatsAppSource,
        repo: SettingsRepository
    ) {
        val saved = repo.loadWhatsAppTreeUri(source)
        if (saved != null) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(saved),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        repo.saveWhatsAppTreeUri(source, null)
    }

    fun hasValidPermission(
        context: Context,
        source: WhatsAppSource,
        repo: SettingsRepository
    ): Boolean {
        val saved = repo.loadWhatsAppTreeUri(source)
        if (saved != null) {
            val savedUri = Uri.parse(saved)
            val isPersisted = context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == savedUri && perm.isReadPermission
            }
            if (isPersisted && DocumentFile.fromTreeUri(context, savedUri)?.canRead() == true) {
                return true
            }
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val legacyDir = legacyStatusesDir(source)
            if (legacyDir != null && legacyDir.isDirectory && legacyDir.canRead()) {
                return true
            }
        }
        return false
    }

    private fun legacyStatusesDir(source: WhatsAppSource): File? {
        val root = Environment.getExternalStorageDirectory() ?: return null
        val modern = File(root, source.mediaRelativePath)
        if (modern.isDirectory && modern.canRead()) return modern
        val legacy = File(root, source.legacyRelativePath)
        return if (legacy.isDirectory && legacy.canRead()) legacy else null
    }

    /**
     * If the user selects a parent folder (e.g., `Media`, `WhatsApp`, or `Android/media`)
     * because `.Statuses` is hidden in some OEM SAF pickers, traverse down automatically.
     */
    fun findStatusesFolder(root: DocumentFile, source: WhatsAppSource): DocumentFile {
        if (root.name.equals(".Statuses", ignoreCase = true)) return root
        val directChildren = runCatching { root.listFiles() }.getOrDefault(emptyArray())
        if (directChildren.any { it.isFile && isSupportedStatusFile(it.name.orEmpty(), it.type) }) {
            return root
        }

        val candidatePaths = listOf(
            listOf(".Statuses"),
            listOf("Media", ".Statuses"),
            listOf("WhatsApp", "Media", ".Statuses"),
            listOf("WhatsApp Business", "Media", ".Statuses"),
            listOf(source.packageName, "WhatsApp", "Media", ".Statuses"),
            listOf(source.packageName, "WhatsApp Business", "Media", ".Statuses")
        )
        for (segments in candidatePaths) {
            var current: DocumentFile? = root
            for (seg in segments) {
                current = current?.findFile(seg)
                if (current == null || !current.isDirectory) break
            }
            if (current != null && current.isDirectory && current.canRead()) {
                return current
            }
        }
        return root
    }

    fun loadStatuses(
        context: Context,
        source: WhatsAppSource,
        repo: SettingsRepository
    ): List<WhatsAppStatusItem> {
        val savedIds = repo.loadSavedStatusIds()
        val savedUriStr = repo.loadWhatsAppTreeUri(source)

        val rawItems: List<WhatsAppStatusItem> = if (savedUriStr != null) {
            val savedUri = Uri.parse(savedUriStr)
            val isPersisted = context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == savedUri && perm.isReadPermission
            }
            val root = if (isPersisted) DocumentFile.fromTreeUri(context, savedUri) else null
            if (root != null && root.canRead()) {
                val statusesDir = findStatusesFolder(root, source)
                statusesDir.listFiles()
                    .asSequence()
                    .filter { it.isFile }
                    .mapNotNull { file ->
                        val name = file.name ?: return@mapNotNull null
                        if (!isSupportedStatusFile(name, file.type)) return@mapNotNull null
                        val mime = inferMimeType(name, file.type)
                        val id = "${source.id}:$name"
                        WhatsAppStatusItem(
                            id = id,
                            source = source,
                            fileName = name,
                            uriString = file.uri.toString(),
                            mimeType = mime,
                            isVideo = isVideoStatus(name, mime),
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            isSaved = id in savedIds
                        )
                    }
                    .sortedByDescending { it.lastModifiedMs }
                    .toList()
            } else {
                emptyList()
            }
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val dir = legacyStatusesDir(source)
            dir?.listFiles()
                ?.asSequence()
                ?.filter { it.isFile && isSupportedStatusFile(it.name, null) }
                ?.map { file ->
                    val mime = inferMimeType(file.name, null)
                    val id = "${source.id}:${file.name}"
                    WhatsAppStatusItem(
                        id = id,
                        source = source,
                        fileName = file.name,
                        uriString = Uri.fromFile(file).toString(),
                        mimeType = mime,
                        isVideo = isVideoStatus(file.name, mime),
                        sizeBytes = file.length(),
                        lastModifiedMs = file.lastModified(),
                        isSaved = id in savedIds
                    )
                }
                ?.sortedByDescending { it.lastModifiedMs }
                ?.toList()
                ?: emptyList()
        } else {
            emptyList()
        }

        return rawItems
    }

    fun saveStatusToDevice(
        context: Context,
        item: WhatsAppStatusItem,
        repo: SettingsRepository
    ): HistoryEntry {
        val resolver = context.contentResolver
        val sourceUri = Uri.parse(item.uriString)
        val displayName = buildSaveDisplayName(item.source, item.fileName)
        val mime = inferMimeType(item.fileName, item.mimeType)
        val savedUri: Uri

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (item.isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val relPath = if (item.isVideo) {
                "${Environment.DIRECTORY_MOVIES}/$SAVE_SUBFOLDER"
            } else {
                "${Environment.DIRECTORY_PICTURES}/$SAVE_SUBFOLDER"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val targetUri = resolver.insert(collection, values)
                ?: throw IOException("Unable to create MediaStore entry for $displayName")
            try {
                resolver.openInputStream(sourceUri).use { input ->
                    if (input == null) throw IOException("Unable to open status stream")
                    resolver.openOutputStream(targetUri).use { output ->
                        if (output == null) throw IOException("Unable to open destination stream")
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(targetUri, doneValues, null, null)
                savedUri = targetUri
            } catch (e: Exception) {
                runCatching { resolver.delete(targetUri, null, null) }
                throw e
            }
        } else {
            val baseDir = if (item.isVideo) {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            } else {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            }
            val outDir = File(baseDir, SAVE_SUBFOLDER).apply { mkdirs() }
            val outFile = File(outDir, displayName)
            resolver.openInputStream(sourceUri).use { input ->
                if (input == null) throw IOException("Unable to open status stream")
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(outFile.absolutePath),
                arrayOf(mime),
                null
            )
            savedUri = Uri.fromFile(outFile)
        }

        repo.markStatusSaved(item.id)
        val badge = if (item.source == WhatsAppSource.WHATSAPP) "WA Status" else "WA Business"
        val entry = HistoryEntry(
            id = "wa_saved_${item.id}",
            title = displayName.substringBeforeLast('.'),
            fileName = displayName,
            uriString = savedUri.toString(),
            mimeType = mime,
            mode = DownloadMode.SINGLE_VIDEO,
            timestampMillis = System.currentTimeMillis(),
            thumbnailUrl = savedUri.toString(),
            qualityLabel = badge,
            fileSizeBytes = item.sizeBytes
        )
        repo.prependHistory(entry)
        return entry
    }
}
