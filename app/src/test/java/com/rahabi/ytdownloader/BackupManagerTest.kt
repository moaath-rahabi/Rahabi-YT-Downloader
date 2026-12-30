package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.BackupManager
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    @Test
    fun serializeAndDeserialize_roundTripsSettingsAndHistoryWithoutCookies() {
        val settings = AppSettings(
            defaultMode = DownloadMode.AUDIO_MP3,
            defaultQuality = QualityPreset.ULTRA_4K,
            audioBitrate = AudioBitrate.KBPS_192,
            audioFormat = AudioFormat.FLAC,
            includeSubtitles = true,
            subtitleLangMode = SubtitleLanguageMode.AR,
            language = AppLanguage.EN,
            darkTheme = false,
            themeMode = ThemeMode.SYSTEM,
            useCookies = false,
            speedLimit = SpeedLimitOption.MB_5,
            filenameTemplate = FilenameTemplate.UPLOADER_TITLE,
            autoRetryOnReconnect = false,
            customSaveTreeUri = "content://com.android.externalstorage.documents/tree/primary%3AMusic",
            waAutoSaveStatuses = true
        )
        val history = listOf(
            HistoryEntry(
                id = "h1",
                title = "Sample Track",
                fileName = "Sample_Track.flac",
                uriString = "content://media/external/downloads/1",
                mimeType = "audio/flac",
                mode = DownloadMode.AUDIO_MP3,
                timestampMillis = 1700000000000L,
                qualityLabel = "FLAC",
                fileSizeBytes = 12_345_678L,
                durationSeconds = 215L,
                sourceUrl = "https://youtu.be/abc123"
            )
        )

        val json = BackupManager.serialize(settings, history)
        assertFalse(json.contains("sessionid"))
        assertFalse(json.contains("cookie_data"))
        assertFalse(json.contains("customSaveTreeUri"))

        val fallback = AppSettings()
        val restored = BackupManager.deserialize(json, fallback)
        assertEquals(DownloadMode.AUDIO_MP3, restored.settings.defaultMode)
        assertEquals(QualityPreset.ULTRA_4K, restored.settings.defaultQuality)
        assertEquals(AudioBitrate.KBPS_192, restored.settings.audioBitrate)
        assertEquals(AudioFormat.FLAC, restored.settings.audioFormat)
        assertEquals(SubtitleLanguageMode.AR, restored.settings.subtitleLangMode)
        assertEquals(AppLanguage.EN, restored.settings.language)
        assertEquals(ThemeMode.SYSTEM, restored.settings.themeMode)
        assertTrue(restored.settings.darkTheme)
        assertEquals(SpeedLimitOption.MB_5, restored.settings.speedLimit)
        assertEquals(FilenameTemplate.UPLOADER_TITLE, restored.settings.filenameTemplate)
        assertFalse(restored.settings.autoRetryOnReconnect)
        assertTrue(restored.settings.waAutoSaveStatuses)

        assertEquals(1, restored.history.size)
        assertEquals("h1", restored.history.first().id)
        assertEquals("Sample_Track.flac", restored.history.first().fileName)
        assertEquals(12_345_678L, restored.history.first().fileSizeBytes)
        assertEquals("https://youtu.be/abc123", restored.history.first().sourceUrl)
    }

    @Test
    fun appSettings_defaultsToSystemTheme() {
        assertEquals(ThemeMode.SYSTEM, AppSettings().themeMode)
    }
}
