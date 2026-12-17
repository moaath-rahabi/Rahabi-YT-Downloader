package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.VideoPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun isYouTubeUrl_matchesYouTubeHostsAndRejectsOthers() {
        assertTrue(YtDlpEngine.isYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(YtDlpEngine.isYouTubeUrl("https://m.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(YtDlpEngine.isYouTubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(YtDlpEngine.isYouTubeUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(YtDlpEngine.isYouTubeUrl("https://vimeo.com/123456"))
        assertFalse(YtDlpEngine.isYouTubeUrl("https://example.com/video.mp4"))
    }

    @Test
    fun parseOEmbedJson_extractsTitleAuthorAndThumbnail() {
        val json = """
            {
              "title": "Fast Preview Title",
              "author_name": "Moaath Rahabi",
              "thumbnail_url": "https://i.ytimg.com/vi/abc/hqdefault.jpg"
            }
        """.trimIndent()
        val preview = YtDlpEngine.parseOEmbedJson(json, "https://youtu.be/abc")
        assertEquals("https://youtu.be/abc", preview.url)
        assertEquals("Fast Preview Title", preview.title)
        assertEquals("Moaath Rahabi", preview.uploader)
        assertEquals("https://i.ytimg.com/vi/abc/hqdefault.jpg", preview.thumbnailUrl)
        assertEquals(0L, preview.durationSeconds)
        assertTrue(preview.options.isEmpty())
    }

    @Test
    fun buildMetadataRequestArgs_addsFastPlayerClientForYouTubeOnly() {
        val ytArgs = YtDlpEngine.buildMetadataRequestArgs(isYouTube = true)
        assertTrue(ytArgs.any { it.first == "--extractor-args" && it.second == "youtube:player_client=android_vr,android,web" })
        assertTrue(ytArgs.any { it.first == "--no-write-subs" })
        assertTrue(ytArgs.any { it.first == "--socket-timeout" && it.second == "15" })

        val otherArgs = YtDlpEngine.buildMetadataRequestArgs(isYouTube = false)
        assertFalse(otherArgs.any { it.first == "--extractor-args" })
        assertTrue(otherArgs.any { it.first == "--no-write-subs" })
        assertTrue(otherArgs.any { it.first == "--socket-timeout" && it.second == "15" })
    }

    @Test
    fun previewCache_storesAndEvictsAfter20Entries() {
        YtDlpEngine.clearPreviewCache()
        for (i in 0..20) {
            val url = "https://youtu.be/video_$i"
            YtDlpEngine.cachePreview(
                url,
                VideoPreview(
                    url = url,
                    title = "Title $i",
                    uploader = "Channel",
                    durationSeconds = 60L,
                    thumbnailUrl = null,
                    options = emptyList()
                )
            )
        }
        assertNull(YtDlpEngine.getCachedPreview("https://youtu.be/video_0"))
        assertNotNull(YtDlpEngine.getCachedPreview("https://youtu.be/video_20"))
        YtDlpEngine.clearPreviewCache()
    }

    @Test
    fun isPurePlaylistUrl_and_hasPlaylistParam_detectPlaylistLinks() {
        assertTrue(YtDlpEngine.isPurePlaylistUrl("https://www.youtube.com/playlist?list=PL123"))
        assertTrue(YtDlpEngine.hasPlaylistParam("https://www.youtube.com/playlist?list=PL123"))

        assertFalse(YtDlpEngine.isPurePlaylistUrl("https://www.youtube.com/watch?v=abc&list=PL123"))
        assertTrue(YtDlpEngine.hasPlaylistParam("https://www.youtube.com/watch?v=abc&list=PL123"))

        assertFalse(YtDlpEngine.isPurePlaylistUrl("https://youtu.be/abc"))
        assertFalse(YtDlpEngine.hasPlaylistParam("https://youtu.be/abc"))
    }

    @Test
    fun parsePlaylistJson_extractsEntriesAndSkipsDeletedPrivate() {
        val samplePlaylist = """
            {
              "title": "Kotlin Masterclass",
              "entries": [
                {"id": "dQw4w9WgXcQ", "title": "Lesson 1", "url": "dQw4w9WgXcQ"},
                {"id": "del12345678", "title": "[Deleted video]", "url": "del12345678"},
                {"id": "prv12345678", "title": "[Private video]", "url": "prv12345678"},
                {"id": "full9876543", "title": "Lesson 2", "url": "https://www.youtube.com/watch?v=full9876543", "thumbnails": [{"url": "https://i.ytimg.com/vi/full9876543/maxresdefault.jpg"}]}
              ]
            }
        """.trimIndent()

        val summary = YtDlpEngine.parsePlaylistJson(samplePlaylist, "https://www.youtube.com/playlist?list=PL123")
        assertEquals("Kotlin Masterclass", summary.title)
        assertEquals(2, summary.entries.size)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", summary.entries[0].url)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", summary.entries[0].thumbnailUrl)
        assertEquals("https://www.youtube.com/watch?v=full9876543", summary.entries[1].url)
        assertEquals("https://i.ytimg.com/vi/full9876543/maxresdefault.jpg", summary.entries[1].thumbnailUrl)
    }

    @Test
    fun parsePlaylistItemProgress_parsesCurrentAndTotal() {
        val parsed = YtDlpEngine.parsePlaylistItemProgress("[download] Downloading item 3 of 12")
        assertEquals(3 to 12, parsed)
        assertNull(YtDlpEngine.parsePlaylistItemProgress("[download]  45.2% of ~42.50MiB"))
    }

    @Test
    fun buildRequestArgs_playlistMode_includesIgnoreErrorsAndArchive() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.PLAYLIST,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = false,
            archiveFilePath = "/tmp/downloaded_archive.txt"
        )
        assertTrue(args.any { it.first == "--yes-playlist" })
        assertTrue(args.any { it.first == "--ignore-errors" })
        assertTrue(args.any { it.first == "--download-archive" && it.second == "/tmp/downloaded_archive.txt" })
    }

    @Test
    fun buildRequestArgs_ultra4kAndAudioBitrate_applyExpectedFlags() {
        val args4k = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.ULTRA_4K,
            includeSubtitles = false
        )
        assertTrue(args4k.any { it.first == "-f" && (it.second?.contains("2160") == true) })
        assertTrue(args4k.any { it.first == "--merge-output-format" && it.second == "mp4" })

        val argsMp3 = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.AUDIO_MP3,
            quality = QualityPreset.BEST,
            includeSubtitles = false,
            audioBitrate = AudioBitrate.KBPS_192
        )
        assertTrue(argsMp3.any { it.first == "--audio-quality" && it.second == "192K" })
    }
}
