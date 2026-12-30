package com.rahabi.ytdownloader.data

import android.content.Context
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.FilenameTemplate
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.SpeedLimitOption
import com.rahabi.ytdownloader.model.SubtitleLanguageMode
import com.rahabi.ytdownloader.model.TaskStatus
import com.rahabi.ytdownloader.model.ThemeMode
import com.rahabi.ytdownloader.model.WhatsAppSource
import com.rahabi.ytdownloader.model.YtDlpChannel
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val mode = prefs.getString(KEY_MODE, DownloadMode.SINGLE_VIDEO.name)
            ?.let { runCatching { DownloadMode.valueOf(it) }.getOrNull() }
            ?: DownloadMode.SINGLE_VIDEO
        val quality = prefs.getString(KEY_QUALITY, QualityPreset.COMPATIBLE_1080.name)
            ?.let { runCatching { QualityPreset.valueOf(it) }.getOrNull() }
            ?: QualityPreset.COMPATIBLE_1080
        val bitrate = prefs.getString(KEY_AUDIO_BITRATE, AudioBitrate.KBPS_320.name)
            ?.let { runCatching { AudioBitrate.valueOf(it) }.getOrNull() }
            ?: AudioBitrate.KBPS_320
        val audioFormat = prefs.getString(KEY_AUDIO_FORMAT, AudioFormat.MP3.name)
            ?.let { runCatching { AudioFormat.valueOf(it) }.getOrNull() }
            ?: AudioFormat.MP3
        val lang = prefs.getString(KEY_LANG, AppLanguage.AR.name)
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.AR
        val subs = prefs.getBoolean(KEY_SUBTITLES, false)
        val subtitleLang = prefs.getString(KEY_SUBTITLE_LANG, SubtitleLanguageMode.AR_EN.name)
            ?.let { runCatching { SubtitleLanguageMode.valueOf(it) }.getOrNull() }
            ?: SubtitleLanguageMode.AR_EN
        val dark = prefs.getBoolean(KEY_DARK_THEME, true)
        val themeMode = prefs.getString(KEY_THEME_MODE_V2, null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val useCookies = prefs.getBoolean(KEY_USE_COOKIES, true)
        val channel = prefs.getString(KEY_YTDLP_CHANNEL, YtDlpChannel.NIGHTLY.name)
            ?.let { runCatching { YtDlpChannel.valueOf(it) }.getOrNull() }
            ?: YtDlpChannel.NIGHTLY
        val autoUpdateEngine = prefs.getBoolean(KEY_AUTO_UPDATE_ENGINE, true)
        val autoCheckAppUpdates = prefs.getBoolean(KEY_AUTO_CHECK_APP_UPDATES, true)
        val wifiOnly = prefs.getBoolean(KEY_WIFI_ONLY, false)
        val clipboardAuto = prefs.getBoolean(KEY_CLIPBOARD_AUTO, true)
        val sponsorBlock = prefs.getBoolean(KEY_SPONSOR_BLOCK, false)
        val speedLimit = prefs.getString(KEY_SPEED_LIMIT, SpeedLimitOption.UNLIMITED.name)
            ?.let { runCatching { SpeedLimitOption.valueOf(it) }.getOrNull() }
            ?: SpeedLimitOption.UNLIMITED
        val filenameTemplate = prefs.getString(KEY_FILENAME_TEMPLATE, FilenameTemplate.TITLE.name)
            ?.let { runCatching { FilenameTemplate.valueOf(it) }.getOrNull() }
            ?: FilenameTemplate.TITLE
        val autoRetry = prefs.getBoolean(KEY_AUTO_RETRY_RECONNECT, true)
        val customSaveUri = prefs.getString(KEY_CUSTOM_SAVE_TREE_URI, null)?.takeIf { it.isNotBlank() }
        val waAutoSave = prefs.getBoolean(KEY_WA_AUTO_SAVE, false)
        return AppSettings(
            defaultMode = mode,
            defaultQuality = quality,
            audioBitrate = bitrate,
            audioFormat = audioFormat,
            includeSubtitles = subs,
            subtitleLangMode = subtitleLang,
            language = lang,
            darkTheme = themeMode != ThemeMode.LIGHT,
            themeMode = themeMode,
            useCookies = useCookies,
            ytDlpChannel = channel,
            autoUpdateEngine = autoUpdateEngine,
            autoCheckAppUpdates = autoCheckAppUpdates,
            wifiOnlyDownloads = wifiOnly,
            clipboardAutoDetect = clipboardAuto,
            sponsorBlockEnabled = sponsorBlock,
            speedLimit = speedLimit,
            filenameTemplate = filenameTemplate,
            autoRetryOnReconnect = autoRetry,
            customSaveTreeUri = customSaveUri,
            waAutoSaveStatuses = waAutoSave
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.defaultMode.name)
            .putString(KEY_QUALITY, settings.defaultQuality.name)
            .putString(KEY_AUDIO_BITRATE, settings.audioBitrate.name)
            .putString(KEY_AUDIO_FORMAT, settings.audioFormat.name)
            .putBoolean(KEY_SUBTITLES, settings.includeSubtitles)
            .putString(KEY_SUBTITLE_LANG, settings.subtitleLangMode.name)
            .putString(KEY_LANG, settings.language.name)
            .putBoolean(KEY_DARK_THEME, settings.themeMode != ThemeMode.LIGHT)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_THEME_MODE_V2, settings.themeMode.name)
            .putBoolean(KEY_USE_COOKIES, settings.useCookies)
            .putString(KEY_YTDLP_CHANNEL, settings.ytDlpChannel.name)
            .putBoolean(KEY_AUTO_UPDATE_ENGINE, settings.autoUpdateEngine)
            .putBoolean(KEY_AUTO_CHECK_APP_UPDATES, settings.autoCheckAppUpdates)
            .putBoolean(KEY_WIFI_ONLY, settings.wifiOnlyDownloads)
            .putBoolean(KEY_CLIPBOARD_AUTO, settings.clipboardAutoDetect)
            .putBoolean(KEY_SPONSOR_BLOCK, settings.sponsorBlockEnabled)
            .putString(KEY_SPEED_LIMIT, settings.speedLimit.name)
            .putString(KEY_FILENAME_TEMPLATE, settings.filenameTemplate.name)
            .putBoolean(KEY_AUTO_RETRY_RECONNECT, settings.autoRetryOnReconnect)
            .apply {
                if (settings.customSaveTreeUri.isNullOrBlank()) remove(KEY_CUSTOM_SAVE_TREE_URI)
                else putString(KEY_CUSTOM_SAVE_TREE_URI, settings.customSaveTreeUri)
            }
            .putBoolean(KEY_WA_AUTO_SAVE, settings.waAutoSaveStatuses)
            .apply()
    }

    fun isUseCookiesEnabled(): Boolean = prefs.getBoolean(KEY_USE_COOKIES, true)

    fun loadYtDlpChannel(): YtDlpChannel =
        prefs.getString(KEY_YTDLP_CHANNEL, YtDlpChannel.NIGHTLY.name)
            ?.let { runCatching { YtDlpChannel.valueOf(it) }.getOrNull() }
            ?: YtDlpChannel.NIGHTLY

    fun isWifiOnlyEnabled(): Boolean = prefs.getBoolean(KEY_WIFI_ONLY, false)

    fun isAutoUpdateEngineEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_UPDATE_ENGINE, true)

    fun isAutoCheckAppUpdatesEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK_APP_UPDATES, true)

    fun isSponsorBlockEnabled(): Boolean = prefs.getBoolean(KEY_SPONSOR_BLOCK, false)

    fun isAutoRetryOnReconnectEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_RETRY_RECONNECT, true)

    fun loadSpeedLimit(): SpeedLimitOption =
        prefs.getString(KEY_SPEED_LIMIT, SpeedLimitOption.UNLIMITED.name)
            ?.let { runCatching { SpeedLimitOption.valueOf(it) }.getOrNull() }
            ?: SpeedLimitOption.UNLIMITED

    fun loadFilenameTemplate(): FilenameTemplate =
        prefs.getString(KEY_FILENAME_TEMPLATE, FilenameTemplate.TITLE.name)
            ?.let { runCatching { FilenameTemplate.valueOf(it) }.getOrNull() }
            ?: FilenameTemplate.TITLE

    fun loadCustomSaveTreeUri(): String? =
        prefs.getString(KEY_CUSTOM_SAVE_TREE_URI, null)?.takeIf { it.isNotBlank() }

    fun saveCustomSaveTreeUri(uriString: String?) {
        prefs.edit().apply {
            if (uriString.isNullOrBlank()) remove(KEY_CUSTOM_SAVE_TREE_URI)
            else putString(KEY_CUSTOM_SAVE_TREE_URI, uriString)
        }.apply()
    }

    fun saveAccountUserAgent(platform: SocialAccountPlatform, userAgent: String?) {
        prefs.edit().apply {
            if (userAgent.isNullOrBlank()) {
                remove("${KEY_ACCOUNT_UA_PREFIX}${platform.id}")
            } else {
                putString("${KEY_ACCOUNT_UA_PREFIX}${platform.id}", userAgent.trim())
            }
        }.apply()
    }

    fun loadAccountUserAgent(platform: SocialAccountPlatform): String? =
        prefs.getString("${KEY_ACCOUNT_UA_PREFIX}${platform.id}", null)?.takeIf { it.isNotBlank() }

    fun saveAccountLinked(
        platform: SocialAccountPlatform,
        cookieCount: Int,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        prefs.edit()
            .putInt("${KEY_ACCOUNT_COUNT_PREFIX}${platform.id}", cookieCount)
            .putLong("${KEY_ACCOUNT_TIME_PREFIX}${platform.id}", timestampMs)
            .apply()
    }

    fun clearAccountLinked(platform: SocialAccountPlatform) {
        prefs.edit()
            .remove("${KEY_ACCOUNT_COUNT_PREFIX}${platform.id}")
            .remove("${KEY_ACCOUNT_TIME_PREFIX}${platform.id}")
            .remove("${KEY_ACCOUNT_UA_PREFIX}${platform.id}")
            .apply()
    }

    fun loadAccountLinkedAt(platform: SocialAccountPlatform): Long =
        prefs.getLong("${KEY_ACCOUNT_TIME_PREFIX}${platform.id}", 0L)

    fun loadAccountCookieCount(platform: SocialAccountPlatform): Int =
        prefs.getInt("${KEY_ACCOUNT_COUNT_PREFIX}${platform.id}", 0)

    fun loadLastUpdateCheckMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)

    fun saveLastUpdateCheckMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, timestampMs).apply()
    }

    fun loadLastEngineUpdateMs(): Long = prefs.getLong(KEY_LAST_ENGINE_UPDATE_MS, 0L)

    fun saveLastEngineUpdateMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_ENGINE_UPDATE_MS, timestampMs).apply()
    }

    fun loadWhatsAppTreeUri(source: WhatsAppSource): String? =
        prefs.getString("${KEY_WA_TREE_URI_PREFIX}${source.id}", null)?.takeIf { it.isNotBlank() }

    fun saveWhatsAppTreeUri(source: WhatsAppSource, uriString: String?) {
        prefs.edit().apply {
            if (uriString.isNullOrBlank()) {
                remove("${KEY_WA_TREE_URI_PREFIX}${source.id}")
            } else {
                putString("${KEY_WA_TREE_URI_PREFIX}${source.id}", uriString)
            }
        }.apply()
    }

    fun loadSavedStatusIds(): Set<String> {
        val raw = prefs.getString(KEY_WA_SAVED_IDS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun markStatusSaved(statusId: String) {
        if (statusId.isBlank()) return
        synchronized(waSavedLock) {
            val raw = prefs.getString(KEY_WA_SAVED_IDS, null)
            val ordered = mutableListOf<String>()
            if (raw != null) {
                runCatching {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i)
                        if (v.isNotBlank() && v != statusId) ordered.add(v)
                    }
                }
            }
            ordered.add(0, statusId)
            val out = JSONArray()
            ordered.take(MAX_WA_SAVED_IDS).forEach { out.put(it) }
            prefs.edit().putString(KEY_WA_SAVED_IDS, out.toString()).apply()
        }
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val mode = runCatching { DownloadMode.valueOf(o.getString("mode")) }
                        .getOrDefault(DownloadMode.SINGLE_VIDEO)
                    add(
                        HistoryEntry(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            fileName = o.getString("fileName"),
                            uriString = o.getString("uriString"),
                            mimeType = o.getString("mimeType"),
                            mode = mode,
                            timestampMillis = o.getLong("timestampMillis"),
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            qualityLabel = o.optString("qualityLabel", ""),
                            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                            durationSeconds = o.optLong("durationSeconds", 0L),
                            sourceUrl = o.optString("sourceUrl").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun prependHistory(entry: HistoryEntry) {
        synchronized(historyLock) {
            val current = loadHistory()
            if (current.any { it.id == entry.id }) return
            saveHistory(listOf(entry) + current)
        }
    }

    fun saveHistory(entries: List<HistoryEntry>) {
        synchronized(historyLock) {
            val arr = JSONArray()
            entries.take(MAX_HISTORY_ITEMS).forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("title", entry.title)
                        put("fileName", entry.fileName)
                        put("uriString", entry.uriString)
                        put("mimeType", entry.mimeType)
                        put("mode", entry.mode.name)
                        put("timestampMillis", entry.timestampMillis)
                        put("thumbnailUrl", entry.thumbnailUrl ?: "")
                        put("qualityLabel", entry.qualityLabel)
                        put("fileSizeBytes", entry.fileSizeBytes)
                        put("durationSeconds", entry.durationSeconds)
                        put("sourceUrl", entry.sourceUrl ?: "")
                    }
                )
            }
            prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
        }
    }

    fun loadPendingTasks(): List<DownloadTask> {
        val raw = prefs.getString(KEY_TASKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val mode = runCatching { DownloadMode.valueOf(o.getString("mode")) }
                        .getOrDefault(DownloadMode.SINGLE_VIDEO)
                    val quality = runCatching { QualityPreset.valueOf(o.getString("quality")) }
                        .getOrDefault(QualityPreset.COMPATIBLE_1080)
                    val rawStatus = runCatching { TaskStatus.valueOf(o.getString("status")) }
                        .getOrDefault(TaskStatus.PAUSED)
                    // If app was killed mid-download, restore safely as PAUSED so user can resume.
                    val restoredStatus = when (rawStatus) {
                        TaskStatus.PREPARING, TaskStatus.DOWNLOADING, TaskStatus.SAVING -> TaskStatus.PAUSED
                        else -> rawStatus
                    }
                    val bitrate = o.optString("audioBitrate", AudioBitrate.KBPS_320.name)
                        .let { runCatching { AudioBitrate.valueOf(it) }.getOrNull() }
                        ?: AudioBitrate.KBPS_320
                    val est = o.optLong("estimatedBytes", -1L).takeIf { it > 0L }
                    val platform = o.optString("platform", MediaPlatform.OTHER.name)
                        .let { runCatching { MediaPlatform.valueOf(it) }.getOrNull() }
                        ?: MediaPlatform.OTHER
                    val directUrls = buildList {
                        val directArr = o.optJSONArray("directMediaUrls")
                        if (directArr != null) {
                            for (j in 0 until directArr.length()) {
                                val u = directArr.optString(j)
                                if (u.isNotBlank()) add(u)
                            }
                        }
                    }
                    add(
                        DownloadTask(
                            id = o.getString("id"),
                            url = o.getString("url"),
                            title = o.getString("title"),
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            mode = mode,
                            quality = quality,
                            customFormatSelector = o.optString("customFormatSelector").takeIf { it.isNotBlank() },
                            qualityLabel = o.optString("qualityLabel", ""),
                            audioBitrate = bitrate,
                            durationSeconds = o.optLong("durationSeconds", 0L),
                            platform = platform,
                            includeSubtitles = o.optBoolean("includeSubtitles", false),
                            estimatedBytes = est,
                            playlistTitle = o.optString("playlistTitle").takeIf { it.isNotBlank() },
                            playlistIndex = o.optInt("playlistIndex", 0),
                            playlistTotal = o.optInt("playlistTotal", 0),
                            status = restoredStatus,
                            progress = o.optDouble("progress", 0.0).toFloat(),
                            speedText = "",
                            sizeText = o.optString("sizeText", ""),
                            etaSeconds = -1L,
                            currentLine = o.optString("currentLine", ""),
                            errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
                            savedFileName = o.optString("savedFileName").takeIf { it.isNotBlank() },
                            savedUriString = o.optString("savedUriString").takeIf { it.isNotBlank() },
                            savedMimeType = o.optString("savedMimeType").takeIf { it.isNotBlank() },
                            directMediaUrls = directUrls,
                            customFileName = o.optString("customFileName").takeIf { it.isNotBlank() },
                            clipStartSeconds = o.optLong("clipStartSeconds", -1L).takeIf { it >= 0L },
                            clipEndSeconds = o.optLong("clipEndSeconds", -1L).takeIf { it >= 0L },
                            audioFormat = o.optString("audioFormat", AudioFormat.MP3.name)
                                .let { runCatching { AudioFormat.valueOf(it) }.getOrNull() } ?: AudioFormat.MP3,
                            splitByChapters = o.optBoolean("splitByChapters", false),
                            subtitlesOnly = o.optBoolean("subtitlesOnly", false),
                            subtitleLangMode = o.optString("subtitleLangMode", SubtitleLanguageMode.AR_EN.name)
                                .let { runCatching { SubtitleLanguageMode.valueOf(it) }.getOrNull() } ?: SubtitleLanguageMode.AR_EN,
                            autoRetryCount = o.optInt("autoRetryCount", 0),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePendingTasks(tasks: List<DownloadTask>) {
        val arr = JSONArray()
        tasks.take(MAX_QUEUE_ITEMS).forEach { task ->
            arr.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("url", task.url)
                    put("title", task.title)
                    put("thumbnailUrl", task.thumbnailUrl ?: "")
                    put("mode", task.mode.name)
                    put("quality", task.quality.name)
                    put("customFormatSelector", task.customFormatSelector ?: "")
                    put("qualityLabel", task.qualityLabel)
                    put("audioBitrate", task.audioBitrate.name)
                    put("durationSeconds", task.durationSeconds)
                    put("platform", task.platform.name)
                    put("includeSubtitles", task.includeSubtitles)
                    put("estimatedBytes", task.estimatedBytes ?: -1L)
                    put("playlistTitle", task.playlistTitle ?: "")
                    put("playlistIndex", task.playlistIndex)
                    put("playlistTotal", task.playlistTotal)
                    put("status", task.status.name)
                    put("progress", task.progress.toDouble())
                    put("sizeText", task.sizeText)
                    put("currentLine", task.currentLine)
                    put("errorMessage", task.errorMessage ?: "")
                    put("savedFileName", task.savedFileName ?: "")
                    put("savedUriString", task.savedUriString ?: "")
                    put("savedMimeType", task.savedMimeType ?: "")
                    if (task.directMediaUrls.isNotEmpty()) {
                        put("directMediaUrls", JSONArray(task.directMediaUrls))
                    }
                    put("customFileName", task.customFileName ?: "")
                    put("clipStartSeconds", task.clipStartSeconds ?: -1L)
                    put("clipEndSeconds", task.clipEndSeconds ?: -1L)
                    put("audioFormat", task.audioFormat.name)
                    put("splitByChapters", task.splitByChapters)
                    put("subtitlesOnly", task.subtitlesOnly)
                    put("subtitleLangMode", task.subtitleLangMode.name)
                    put("autoRetryCount", task.autoRetryCount)
                    put("createdAt", task.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "rahabi_yt_prefs"
        private const val KEY_MODE = "default_mode"
        private const val KEY_QUALITY = "default_quality"
        private const val KEY_AUDIO_BITRATE = "audio_bitrate"
        private const val KEY_AUDIO_FORMAT = "audio_format"
        private const val KEY_SUBTITLES = "include_subtitles"
        private const val KEY_SUBTITLE_LANG = "subtitle_lang_mode"
        private const val KEY_LANG = "app_language"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_MODE_V2 = "theme_mode_v2"
        private const val KEY_USE_COOKIES = "use_social_cookies"
        private const val KEY_YTDLP_CHANNEL = "ytdlp_update_channel"
        private const val KEY_AUTO_UPDATE_ENGINE = "auto_update_engine"
        private const val KEY_AUTO_CHECK_APP_UPDATES = "auto_check_app_updates"
        private const val KEY_WIFI_ONLY = "wifi_only_downloads"
        private const val KEY_CLIPBOARD_AUTO = "clipboard_auto_detect"
        private const val KEY_SPONSOR_BLOCK = "sponsor_block_enabled"
        private const val KEY_SPEED_LIMIT = "speed_limit_option"
        private const val KEY_FILENAME_TEMPLATE = "filename_template"
        private const val KEY_AUTO_RETRY_RECONNECT = "auto_retry_on_reconnect"
        private const val KEY_CUSTOM_SAVE_TREE_URI = "custom_save_tree_uri"
        private const val KEY_WA_AUTO_SAVE = "wa_auto_save_statuses"
        private const val KEY_ACCOUNT_COUNT_PREFIX = "linked_cookie_count_"
        private const val KEY_ACCOUNT_TIME_PREFIX = "linked_cookie_time_"
        private const val KEY_ACCOUNT_UA_PREFIX = "linked_account_ua_"
        private const val KEY_HISTORY = "download_history"
        private const val KEY_TASKS = "download_queue_tasks"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_app_update_check_ms"
        private const val KEY_LAST_ENGINE_UPDATE_MS = "last_ytdlp_engine_update_ms"
        private const val KEY_WA_TREE_URI_PREFIX = "wa_tree_uri_"
        private const val KEY_WA_SAVED_IDS = "wa_saved_status_ids"
        private const val MAX_HISTORY_ITEMS = 200
        private const val MAX_QUEUE_ITEMS = 200
        private const val MAX_WA_SAVED_IDS = 500
        private val historyLock = Any()
        private val waSavedLock = Any()
    }
}
