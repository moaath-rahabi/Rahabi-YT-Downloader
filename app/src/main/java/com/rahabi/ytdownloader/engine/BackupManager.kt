package com.rahabi.ytdownloader.engine

import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.FilenameTemplate
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.SpeedLimitOption
import com.rahabi.ytdownloader.model.SubtitleLanguageMode
import com.rahabi.ytdownloader.model.ThemeMode
import com.rahabi.ytdownloader.model.YtDlpChannel
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val settings: AppSettings,
    val history: List<HistoryEntry>
)

/**
 * Exports and imports app settings and library history as portable JSON.
 * Sensitive session cookies are intentionally NEVER included in backups.
 */
object BackupManager {

    private const val BACKUP_VERSION = 1

    fun serialize(settings: AppSettings, history: List<HistoryEntry>): String {
        val root = JSONObject().apply {
            put("app", "RahabiDownloader")
            put("backupVersion", BACKUP_VERSION)
            put("exportedAtMs", System.currentTimeMillis())
            put(
                "settings",
                JSONObject().apply {
                    put("defaultMode", settings.defaultMode.name)
                    put("defaultQuality", settings.defaultQuality.name)
                    put("audioBitrate", settings.audioBitrate.name)
                    put("audioFormat", settings.audioFormat.name)
                    put("includeSubtitles", settings.includeSubtitles)
                    put("subtitleLangMode", settings.subtitleLangMode.name)
                    put("language", settings.language.name)
                    put("themeMode", settings.themeMode.name)
                    put("useCookies", settings.useCookies)
                    put("ytDlpChannel", settings.ytDlpChannel.name)
                    put("autoUpdateEngine", settings.autoUpdateEngine)
                    put("autoCheckAppUpdates", settings.autoCheckAppUpdates)
                    put("wifiOnlyDownloads", settings.wifiOnlyDownloads)
                    put("clipboardAutoDetect", settings.clipboardAutoDetect)
                    put("sponsorBlockEnabled", settings.sponsorBlockEnabled)
                    put("speedLimit", settings.speedLimit.name)
                    put("filenameTemplate", settings.filenameTemplate.name)
                    put("autoRetryOnReconnect", settings.autoRetryOnReconnect)
                    put("waAutoSaveStatuses", settings.waAutoSaveStatuses)
                }
            )
            val histArr = JSONArray()
            history.forEach { e ->
                histArr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("fileName", e.fileName)
                        put("uriString", e.uriString)
                        put("mimeType", e.mimeType)
                        put("mode", e.mode.name)
                        put("timestampMillis", e.timestampMillis)
                        put("thumbnailUrl", e.thumbnailUrl ?: "")
                        put("qualityLabel", e.qualityLabel)
                        put("fileSizeBytes", e.fileSizeBytes)
                        put("durationSeconds", e.durationSeconds)
                        put("sourceUrl", e.sourceUrl ?: "")
                    }
                )
            }
            put("history", histArr)
        }
        return root.toString(2)
    }

    fun deserialize(jsonStr: String, fallbackSettings: AppSettings): BackupPayload {
        val root = JSONObject(jsonStr.trim())
        val sObj = root.optJSONObject("settings")
        val restoredSettings = if (sObj != null) {
            val themeMode = sObj.optString("themeMode", fallbackSettings.themeMode.name)
                .let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: fallbackSettings.themeMode
            fallbackSettings.copy(
                defaultMode = sObj.optString("defaultMode", fallbackSettings.defaultMode.name)
                    .let { runCatching { DownloadMode.valueOf(it) }.getOrNull() } ?: fallbackSettings.defaultMode,
                defaultQuality = sObj.optString("defaultQuality", fallbackSettings.defaultQuality.name)
                    .let { runCatching { QualityPreset.valueOf(it) }.getOrNull() } ?: fallbackSettings.defaultQuality,
                audioBitrate = sObj.optString("audioBitrate", fallbackSettings.audioBitrate.name)
                    .let { runCatching { AudioBitrate.valueOf(it) }.getOrNull() } ?: fallbackSettings.audioBitrate,
                audioFormat = sObj.optString("audioFormat", fallbackSettings.audioFormat.name)
                    .let { runCatching { AudioFormat.valueOf(it) }.getOrNull() } ?: fallbackSettings.audioFormat,
                includeSubtitles = sObj.optBoolean("includeSubtitles", fallbackSettings.includeSubtitles),
                subtitleLangMode = sObj.optString("subtitleLangMode", fallbackSettings.subtitleLangMode.name)
                    .let { runCatching { SubtitleLanguageMode.valueOf(it) }.getOrNull() } ?: fallbackSettings.subtitleLangMode,
                language = sObj.optString("language", fallbackSettings.language.name)
                    .let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: fallbackSettings.language,
                darkTheme = themeMode != ThemeMode.LIGHT,
                themeMode = themeMode,
                useCookies = sObj.optBoolean("useCookies", fallbackSettings.useCookies),
                ytDlpChannel = sObj.optString("ytDlpChannel", fallbackSettings.ytDlpChannel.name)
                    .let { runCatching { YtDlpChannel.valueOf(it) }.getOrNull() } ?: fallbackSettings.ytDlpChannel,
                autoUpdateEngine = sObj.optBoolean("autoUpdateEngine", fallbackSettings.autoUpdateEngine),
                autoCheckAppUpdates = sObj.optBoolean("autoCheckAppUpdates", fallbackSettings.autoCheckAppUpdates),
                wifiOnlyDownloads = sObj.optBoolean("wifiOnlyDownloads", fallbackSettings.wifiOnlyDownloads),
                clipboardAutoDetect = sObj.optBoolean("clipboardAutoDetect", fallbackSettings.clipboardAutoDetect),
                sponsorBlockEnabled = sObj.optBoolean("sponsorBlockEnabled", fallbackSettings.sponsorBlockEnabled),
                speedLimit = sObj.optString("speedLimit", fallbackSettings.speedLimit.name)
                    .let { runCatching { SpeedLimitOption.valueOf(it) }.getOrNull() } ?: fallbackSettings.speedLimit,
                filenameTemplate = sObj.optString("filenameTemplate", fallbackSettings.filenameTemplate.name)
                    .let { runCatching { FilenameTemplate.valueOf(it) }.getOrNull() } ?: fallbackSettings.filenameTemplate,
                autoRetryOnReconnect = sObj.optBoolean("autoRetryOnReconnect", fallbackSettings.autoRetryOnReconnect),
                waAutoSaveStatuses = sObj.optBoolean("waAutoSaveStatuses", fallbackSettings.waAutoSaveStatuses)
            )
        } else {
            fallbackSettings
        }

        val histArr = root.optJSONArray("history")
        val restoredHistory = buildList {
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val o = histArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = o.optString("title").takeIf { it.isNotBlank() } ?: continue
                    val uriStr = o.optString("uriString").takeIf { it.isNotBlank() } ?: continue
                    val mode = o.optString("mode", DownloadMode.SINGLE_VIDEO.name)
                        .let { runCatching { DownloadMode.valueOf(it) }.getOrNull() } ?: DownloadMode.SINGLE_VIDEO
                    add(
                        HistoryEntry(
                            id = id,
                            title = title,
                            fileName = o.optString("fileName", title),
                            uriString = uriStr,
                            mimeType = o.optString("mimeType", "video/mp4"),
                            mode = mode,
                            timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            qualityLabel = o.optString("qualityLabel", ""),
                            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                            durationSeconds = o.optLong("durationSeconds", 0L),
                            sourceUrl = o.optString("sourceUrl").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }
        return BackupPayload(settings = restoredSettings, history = restoredHistory)
    }
}
