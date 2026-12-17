package com.rahabi.ytdownloader.data

import android.content.Context
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.QualityPreset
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
        val lang = prefs.getString(KEY_LANG, AppLanguage.AR.name)
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.AR
        val subs = prefs.getBoolean(KEY_SUBTITLES, false)
        val dark = prefs.getBoolean(KEY_DARK_THEME, true)
        return AppSettings(
            defaultMode = mode,
            defaultQuality = quality,
            includeSubtitles = subs,
            language = lang,
            darkTheme = dark
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.defaultMode.name)
            .putString(KEY_QUALITY, settings.defaultQuality.name)
            .putBoolean(KEY_SUBTITLES, settings.includeSubtitles)
            .putString(KEY_LANG, settings.language.name)
            .putBoolean(KEY_DARK_THEME, settings.darkTheme)
            .apply()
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
                            timestampMillis = o.getLong("timestampMillis")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(entries: List<HistoryEntry>) {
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
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "rahabi_yt_prefs"
        private const val KEY_MODE = "default_mode"
        private const val KEY_QUALITY = "default_quality"
        private const val KEY_SUBTITLES = "include_subtitles"
        private const val KEY_LANG = "app_language"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_HISTORY = "download_history"
        private const val MAX_HISTORY_ITEMS = 50
    }
}
