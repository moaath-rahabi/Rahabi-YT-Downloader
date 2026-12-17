package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.QualityPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtDlpEngineTest {

    @Test
    fun extractFirstUrl_extractsCleanUrlFromYouTubeShareText() {
        val raw = "Check out this video! https://youtu.be/dQw4w9WgXcQ?si=abc123."
        assertEquals("https://youtu.be/dQw4w9WgXcQ?si=abc123", YtDlpEngine.extractFirstUrl(raw))
    }

    @Test
    fun extractFirstUrl_returnsNullWhenMissingUrl() {
        assertNull(YtDlpEngine.extractFirstUrl("Just plain text without links"))
    }

    @Test
    fun buildRequestArgs_singleVideoCompatible1080_withSubtitles() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = true
        )
        assertTrue(args.any { it.first == "--no-playlist" })
        assertTrue(args.any { it.first == "-f" && (it.second?.contains("height<=1080") == true) })
        assertTrue(args.any { it.first == "--embed-subs" })
        assertTrue(args.any { it.first == "--sub-langs" && it.second == "ar,en" })
    }

    @Test
    fun buildRequestArgs_playlistBestQuality() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.PLAYLIST,
            quality = QualityPreset.BEST,
            includeSubtitles = false
        )
        assertTrue(args.any { it.first == "--yes-playlist" })
        assertTrue(args.any { it.first == "--merge-output-format" && it.second == "mp4" })
        assertTrue(args.none { it.first == "--embed-subs" })
    }

    @Test
    fun buildRequestArgs_audioMp3_ignoresVideoOptions() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.AUDIO_MP3,
            quality = QualityPreset.BEST,
            includeSubtitles = true
        )
        assertTrue(args.any { it.first == "-x" })
        assertTrue(args.any { it.first == "--audio-format" && it.second == "mp3" })
        assertTrue(args.none { it.first == "--embed-subs" })
    }
}
