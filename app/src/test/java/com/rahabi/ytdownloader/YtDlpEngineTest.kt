package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.QualityPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    fun formatHelpers_formatBytesAndDurationCleanly() {
        assertEquals("512 KB", YtDlpEngine.formatBytes(512L * 1024L))
        assertEquals("42.5 MB", YtDlpEngine.formatBytes((42.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", YtDlpEngine.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("03:45", YtDlpEngine.formatDuration(225L))
        assertEquals("1:02:05", YtDlpEngine.formatDuration(3725L))
    }

    @Test
    fun parseProgressMetrics_extractsSizeAndSpeed() {
        val line = "[download]  45.2% of ~42.50MiB at  3.45MiB/s ETA 00:07"
        val (size, speed) = YtDlpEngine.parseProgressMetrics(line)
        assertEquals("~42.50MiB", size)
        assertEquals("3.45MiB/s", speed)
    }

    @Test
    fun parseVideoMetadataJson_computesCombinedVideoAudioSizesAndMp3() {
        val sampleJson = """
            {
              "title": "Demo Coding Session",
              "uploader": "Moaath Rahabi",
              "duration": 180,
              "thumbnail": "https://i.ytimg.com/vi/abc/hqdefault.jpg",
              "formats": [
                {"format_id": "140", "ext": "m4a", "vcodec": "none", "acodec": "mp4a.40.2", "abr": 128, "filesize": 3000000},
                {"format_id": "136", "ext": "mp4", "vcodec": "avc1", "acodec": "none", "height": 720, "filesize": 15000000},
                {"format_id": "137", "ext": "mp4", "vcodec": "avc1", "acodec": "none", "height": 1080, "filesize": 35000000}
              ]
            }
        """.trimIndent()

        val preview = YtDlpEngine.parseVideoMetadataJson(sampleJson, "https://youtu.be/abc")
        assertEquals("Demo Coding Session", preview.title)
        assertEquals("Moaath Rahabi", preview.uploader)
        assertEquals(180L, preview.durationSeconds)
        assertNotNull(preview.thumbnailUrl)

        val opt1080 = preview.options.firstOrNull { it.height == 1080 }
        val opt720 = preview.options.firstOrNull { it.height == 720 }
        val optMp3 = preview.options.firstOrNull { it.isAudioOnly }

        assertNotNull(opt1080)
        assertEquals(38_000_000L, opt1080?.estimatedBytes)
        assertNotNull(opt720)
        assertEquals(18_000_000L, opt720?.estimatedBytes)
        assertNotNull(optMp3)
        assertEquals(3_000_000L, optMp3?.estimatedBytes)
    }

    @Test
    fun buildRequestArgs_includesContinuePartAndCustomFormat() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = true,
            customFormatSelector = "bestvideo[height<=720]+bestaudio"
        )
        assertTrue(args.any { it.first == "--continue" })
        assertTrue(args.any { it.first == "--part" })
        assertTrue(args.any { it.first == "-f" && it.second == "bestvideo[height<=720]+bestaudio" })
        assertTrue(args.any { it.first == "--embed-subs" })
    }

    @Test
    fun buildRequestArgs_audioMp3_embedsThumbnailAndMetadata() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.AUDIO_MP3,
            quality = QualityPreset.BEST,
            includeSubtitles = true
        )
        assertTrue(args.any { it.first == "--audio-format" && it.second == "mp3" })
        assertTrue(args.any { it.first == "--embed-thumbnail" })
        assertTrue(args.any { it.first == "--add-metadata" })
    }
}
