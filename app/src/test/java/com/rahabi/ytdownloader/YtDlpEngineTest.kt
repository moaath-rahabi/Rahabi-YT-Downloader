package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.VideoPreview
import com.rahabi.ytdownloader.service.DownloadService
import com.rahabi.ytdownloader.service.MiniPlayerState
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

    @Test
    fun detectPlatform_identifiesAllMajorSocialMediaPlatforms() {
        assertEquals(MediaPlatform.YOUTUBE, YtDlpEngine.detectPlatform("https://youtu.be/abc"))
        assertEquals(MediaPlatform.FACEBOOK, YtDlpEngine.detectPlatform("https://fb.watch/xyz123/"))
        assertEquals(MediaPlatform.FACEBOOK, YtDlpEngine.detectPlatform("https://www.facebook.com/reel/12345"))
        assertEquals(MediaPlatform.INSTAGRAM, YtDlpEngine.detectPlatform("https://www.instagram.com/reel/Cxyz123/"))
        assertEquals(MediaPlatform.TIKTOK, YtDlpEngine.detectPlatform("https://vm.tiktok.com/ZM12345/"))
        assertEquals(MediaPlatform.TWITTER_X, YtDlpEngine.detectPlatform("https://x.com/user/status/123456"))
        assertEquals(MediaPlatform.REDDIT, YtDlpEngine.detectPlatform("https://www.reddit.com/r/kotlin/comments/123/demo/"))
        assertEquals(MediaPlatform.VIMEO, YtDlpEngine.detectPlatform("https://vimeo.com/1234567"))
        assertEquals(MediaPlatform.SOUNDCLOUD, YtDlpEngine.detectPlatform("https://soundcloud.com/artist/track"))
        assertEquals(MediaPlatform.DAILYMOTION, YtDlpEngine.detectPlatform("https://www.dailymotion.com/video/x8abcde"))
        assertEquals(MediaPlatform.DAILYMOTION, YtDlpEngine.detectPlatform("https://dai.ly/x8abcde"))
        assertEquals(MediaPlatform.OTHER, YtDlpEngine.detectPlatform("https://example.com/clip.mp4"))
    }

    @Test
    fun extractFirstUrl_cleansMixedSocialShareText() {
        val raw = "شاهد هذا المقطع الرائع: https://www.instagram.com/reel/Cxyz123/?igsh=abc»،"
        assertEquals(
            "https://www.instagram.com/reel/Cxyz123/?igsh=abc",
            YtDlpEngine.extractFirstUrl(raw)
        )
    }

    @Test
    fun parseVideoMetadataJson_handlesMergedSocialFormatsWithoutExplicitVcodec() {
        val socialJson = """
            {
              "title": "Social Clip",
              "uploader": "Creator",
              "duration": 30,
              "formats": [
                {"format_id": "sd", "ext": "mp4", "height": 480, "filesize": 4000000},
                {"format_id": "hd", "ext": "mp4", "height": 720, "filesize": 8500000}
              ]
            }
        """.trimIndent()

        val preview = YtDlpEngine.parseVideoMetadataJson(socialJson, "https://www.facebook.com/reel/123")
        assertEquals(MediaPlatform.FACEBOOK, preview.platform)
        val hdOpt = preview.options.firstOrNull { it.height == 720 }
        assertNotNull(hdOpt)
        assertEquals(8_500_000L, hdOpt?.estimatedBytes)
    }

    @Test
    fun buildRequestArgs_videoPresetsIncludeSafeMp4Fallback() {
        val args1080 = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = false
        )
        val formatArg = args1080.firstOrNull { it.first == "-f" }?.second ?: ""
        assertTrue(formatArg.endsWith("/best"))
        assertTrue(args1080.any { it.first == "--merge-output-format" && it.second == "mp4" })
        assertTrue(args1080.any { it.first == "--retries" && it.second == "3" })
    }

    @Test
    fun requestArgsBuilders_includeCookiesFlagOnlyWhenProvided() {
        val cookiePath = "/data/user/0/com.rahabi.ytdownloader/no_backup/cookies/cookies_instagram.txt"

        val metaWithout = YtDlpEngine.buildMetadataRequestArgs(isYouTube = false)
        assertFalse(metaWithout.any { it.first == "--cookies" })

        val metaWith = YtDlpEngine.buildMetadataRequestArgs(isYouTube = false, cookiesFilePath = cookiePath)
        assertTrue(metaWith.any { it.first == "--cookies" && it.second == cookiePath })

        val plWithout = YtDlpEngine.buildPlaylistFlatRequestArgs()
        assertFalse(plWithout.any { it.first == "--cookies" })

        val plWith = YtDlpEngine.buildPlaylistFlatRequestArgs(cookiesFilePath = cookiePath)
        assertTrue(plWith.any { it.first == "--cookies" && it.second == cookiePath })

        val dlWithout = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = false
        )
        assertFalse(dlWithout.any { it.first == "--cookies" })

        val dlWith = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = false,
            cookiesFilePath = cookiePath
        )
        assertTrue(dlWith.any { it.first == "--cookies" && it.second == cookiePath })
    }

    @Test
    fun isAuthRequiredError_detectsLoginAndSessionErrorsOnly() {
        val exactIgError = "ERROR: [Instagram] Dgx9zyoxvpr: Failed to parse JSON (caused by JSONDecodeError(\"Expecting value in '<!DOCTYPE ': line 1 column 1 (char 0)\")); please report this issue on https://github.com/yt-dlp/yt-dlp/issues?q= , filling out the appropriate issue template. Confirm you are on the latest version using yt-dlp -U"

        assertTrue(YtDlpEngine.isAuthRequiredError("ERROR: [Instagram] XYZ: Login required to access this content"))
        assertTrue(YtDlpEngine.isAuthRequiredError("Use --cookies-from-browser or --cookies for the authentication"))
        assertTrue(YtDlpEngine.isAuthRequiredError("This video is Private. Sign in to confirm your age."))
        assertTrue(YtDlpEngine.isAuthRequiredError("Instagram API is not granting access: rate-limit reached or login required"))
        assertTrue(YtDlpEngine.isAuthRequiredError("HTTP Error 403: Forbidden"))
        assertTrue(YtDlpEngine.isAuthRequiredError(exactIgError))

        assertTrue(YtDlpEngine.isEngineUpdateRecommendedError(exactIgError))
        assertTrue(YtDlpEngine.isEngineUpdateRecommendedError("ERROR: Unable to extract video url; please update yt-dlp -U"))
        assertFalse(YtDlpEngine.isEngineUpdateRecommendedError("Unable to resolve host www.youtube.com"))

        assertFalse(YtDlpEngine.isAuthRequiredError(null))
        assertFalse(YtDlpEngine.isAuthRequiredError("Unable to resolve host www.youtube.com: No address associated"))
        assertFalse(YtDlpEngine.isAuthRequiredError("Socket timed out after 15 seconds"))
    }

    @Test
    fun requestArgsBuilders_supportCustomExtractorArgsAndUserAgent() {
        val ua = "Mozilla/5.0 (Linux; Android 15) Chrome/131.0 Mobile Safari/537.36"
        val metaArgs = YtDlpEngine.buildMetadataRequestArgs(
            isYouTube = false,
            cookiesFilePath = "/tmp/ig.txt",
            extractorArgs = "instagram:app_id=ios",
            userAgent = ua
        )
        assertTrue(metaArgs.any { it.first == "--extractor-args" && it.second == "instagram:app_id=ios" })
        assertTrue(metaArgs.any { it.first == "--user-agent" && it.second == ua })

        val dlArgs = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/%(title)s.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = false,
            cookiesFilePath = "/tmp/ig.txt",
            extractorArgs = "youtube:player_client=tv_embedded",
            userAgent = ua
        )
        assertTrue(dlArgs.any { it.first == "--extractor-args" && it.second == "youtube:player_client=tv_embedded" })
        assertTrue(dlArgs.any { it.first == "--user-agent" && it.second == ua })
    }

    @Test
    fun isNoVideoPostError_identifiesInstagramPhotoOnlyError() {
        assertTrue(YtDlpEngine.isNoVideoPostError("ERROR: [Instagram] DhVq1j6IrIg: There is no video in this post"))
        assertFalse(YtDlpEngine.isNoVideoPostError("ERROR: [Instagram] Login required"))
    }

    @Test
    fun parseVideoMetadataJson_extractsInstagramSinglePhotoAndCarouselFromIgnoreNoFormatsJson() {
        val singlePhotoYtDlpJson = """
            {
              "id": "DhVq1j6IrIg",
              "title": "Video by photographer",
              "description": "Cairo skyline at sunset\n#egypt",
              "channel": "photographer",
              "formats": [],
              "thumbnails": [
                {"url": "https://scontent.cdninstagram.com/v/small.jpg", "width": 640, "height": 640},
                {"url": "https://scontent.cdninstagram.com/v/full.jpg", "width": 1440, "height": 1800}
              ]
            }
        """.trimIndent()

        val preview = YtDlpEngine.parseVideoMetadataJson(
            singlePhotoYtDlpJson,
            "https://www.instagram.com/p/DhVq1j6IrIg/"
        )
        assertTrue(preview.isPhotoPost)
        assertEquals("Cairo skyline at sunset", preview.title)
        assertEquals(listOf("https://scontent.cdninstagram.com/v/full.jpg"), preview.photoUrls)
        assertEquals("Photo · HD", preview.options.first().label)

        val carouselYtDlpJson = """
            {
              "_type": "playlist",
              "title": "Post by gallery_creator",
              "channel": "gallery_creator",
              "entries": [
                {
                  "id": "slide1",
                  "formats": [],
                  "thumbnails": [
                    {"url": "https://scontent.cdninstagram.com/v/s1_low.jpg", "width": 480, "height": 480},
                    {"url": "https://scontent.cdninstagram.com/v/s1_hd.jpg", "width": 1080, "height": 1350}
                  ]
                },
                {
                  "id": "slide2",
                  "formats": [
                    {"url": "https://scontent.cdninstagram.com/v/s2.mp4", "ext": "mp4", "vcodec": "h264", "width": 1080, "height": 1920}
                  ],
                  "thumbnails": [
                    {"url": "https://scontent.cdninstagram.com/v/s2_thumb.jpg", "width": 1080, "height": 1920}
                  ]
                }
              ]
            }
        """.trimIndent()

        val carouselPreview = YtDlpEngine.parseVideoMetadataJson(
            carouselYtDlpJson,
            "https://www.instagram.com/p/CarouselTest/"
        )
        assertTrue(carouselPreview.isPhotoPost)
        assertEquals(
            listOf(
                "https://scontent.cdninstagram.com/v/s1_hd.jpg",
                "https://scontent.cdninstagram.com/v/s2.mp4"
            ),
            carouselPreview.photoUrls
        )
        assertEquals("1 Photos + 1 Clips", carouselPreview.options.first().label)
    }

    @Test
    fun buildMetadataRequestArgs_addsIgnoreNoFormatsFlagOnlyWhenRequested() {
        val withFlag = YtDlpEngine.buildMetadataRequestArgs(isYouTube = false, ignoreNoFormatsError = true)
        assertTrue(withFlag.any { it.first == "--ignore-no-formats-error" })
        val withoutFlag = YtDlpEngine.buildMetadataRequestArgs(isYouTube = false)
        assertFalse(withoutFlag.any { it.first == "--ignore-no-formats-error" })
    }

    @Test
    fun extractAllUrls_parsesMultipleDedupesAndTrimsPunctuation() {
        val raw = """
            Check these:
            https://youtu.be/abc123,
            https://www.instagram.com/reel/XYZ789/?igsh=1
            Duplicate: https://youtu.be/abc123.
            شاهد أيضاً https://x.com/user/status/42»،
        """.trimIndent()
        val urls = YtDlpEngine.extractAllUrls(raw)
        assertEquals(
            listOf(
                "https://youtu.be/abc123",
                "https://www.instagram.com/reel/XYZ789/?igsh=1",
                "https://x.com/user/status/42"
            ),
            urls
        )
        assertTrue(YtDlpEngine.extractAllUrls("no links here").isEmpty())
    }

    @Test
    fun parseTimecodeAndDownloadSection_handleValidAndInvalidInputs() {
        assertEquals(90L, YtDlpEngine.parseTimecodeToSeconds("90"))
        assertEquals(90L, YtDlpEngine.parseTimecodeToSeconds("01:30"))
        assertEquals(3725L, YtDlpEngine.parseTimecodeToSeconds("1:02:05"))
        assertNull(YtDlpEngine.parseTimecodeToSeconds(""))
        assertNull(YtDlpEngine.parseTimecodeToSeconds("01:60"))
        assertNull(YtDlpEngine.parseTimecodeToSeconds("abc"))
        assertNull(YtDlpEngine.parseTimecodeToSeconds("-5"))

        assertEquals("*00:00:30-00:01:00", YtDlpEngine.buildDownloadSectionArg(30L, 60L))
        assertEquals("*00:00:45-inf", YtDlpEngine.buildDownloadSectionArg(45L, null))
        assertEquals("*00:00:00-00:00:30", YtDlpEngine.buildDownloadSectionArg(null, 30L))
        assertNull(YtDlpEngine.buildDownloadSectionArg(null, null))
        assertNull(YtDlpEngine.buildDownloadSectionArg(60L, 30L))
        assertNull(YtDlpEngine.buildDownloadSectionArg(60L, 60L))
    }

    @Test
    fun sanitizeCustomFileName_cleansIllegalCharsAndWhitespace() {
        assertEquals("My Video 2026", YtDlpEngine.sanitizeCustomFileName("  My:Video/2026*?  "))
        assertNull(YtDlpEngine.sanitizeCustomFileName("   "))
        assertNull(YtDlpEngine.sanitizeCustomFileName(null))
        assertNull(YtDlpEngine.sanitizeCustomFileName("///:***"))
    }

    @Test
    fun buildRequestArgs_supportsDownloadSectionsAndSponsorBlock() {
        val args = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/clip.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = false,
            downloadSection = "*00:00:30-00:01:00",
            sponsorBlock = true
        )
        assertTrue(args.any { it.first == "--download-sections" && it.second == "*00:00:30-00:01:00" })
        assertTrue(args.any { it.first == "--force-keyframes-at-cuts" })
        assertTrue(args.any { it.first == "--sponsorblock-remove" && it.second == "sponsor,selfpromo,interaction" })
    }

    @Test
    fun buildRequestArgs_v190_audioFormatSpeedLimitChaptersAndSubsOnly() {
        val flacArgs = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/track.%(ext)s",
            mode = DownloadMode.AUDIO_MP3,
            quality = QualityPreset.BEST,
            includeSubtitles = false,
            audioFormat = AudioFormat.FLAC,
            speedLimitArg = "2M"
        )
        assertTrue(flacArgs.any { it.first == "--audio-format" && it.second == "flac" })
        assertTrue(flacArgs.any { it.first == "--limit-rate" && it.second == "2M" })

        val chapterArgs = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/vid.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = true,
            splitByChapters = true,
            subtitleLangs = "ar"
        )
        assertTrue(chapterArgs.any { it.first == "--split-chapters" })
        assertTrue(chapterArgs.any { it.first == "--sub-langs" && it.second == "ar" })

        val subsOnlyArgs = YtDlpEngine.buildRequestArgs(
            outputTemplate = "/tmp/sub.%(ext)s",
            mode = DownloadMode.SINGLE_VIDEO,
            quality = QualityPreset.COMPATIBLE_1080,
            includeSubtitles = true,
            subtitlesOnly = true,
            subtitleLangs = "en"
        )
        assertTrue(subsOnlyArgs.any { it.first == "--skip-download" })
        assertTrue(subsOnlyArgs.any { it.first == "--convert-subs" && it.second == "srt" })
        assertTrue(subsOnlyArgs.any { it.first == "--sub-langs" && it.second == "en" })
    }

    @Test
    fun isNetworkRetryableError_matchesTransientNetworkFailuresOnly() {
        assertTrue(DownloadService.isNetworkRetryableError("Unable to resolve host www.youtube.com"))
        assertTrue(DownloadService.isNetworkRetryableError("Socket timed out after 15 seconds"))
        assertTrue(DownloadService.isNetworkRetryableError("Connection reset by peer"))
        assertFalse(DownloadService.isNetworkRetryableError("Private video. Sign in required."))
        assertFalse(DownloadService.isNetworkRetryableError(null))
    }

    @Test
    fun miniPlayerState_computesPreviousAndNextCorrectly() {
        val t1 = HistoryEntry("1", "A", "a.mp3", "content://a", "audio/mpeg", DownloadMode.AUDIO_MP3, 1L)
        val t2 = HistoryEntry("2", "B", "b.mp3", "content://b", "audio/mpeg", DownloadMode.AUDIO_MP3, 2L)
        val t3 = HistoryEntry("3", "C", "c.mp3", "content://c", "audio/mpeg", DownloadMode.AUDIO_MP3, 3L)
        val list = listOf(t1, t2, t3)

        val first = MiniPlayerState(currentItem = t1, playlist = list, currentIndex = 0)
        assertFalse(first.hasPrevious)
        assertTrue(first.hasNext)

        val middle = MiniPlayerState(currentItem = t2, playlist = list, currentIndex = 1)
        assertTrue(middle.hasPrevious)
        assertTrue(middle.hasNext)

        val last = MiniPlayerState(currentItem = t3, playlist = list, currentIndex = 2)
        assertTrue(last.hasPrevious)
        assertFalse(last.hasNext)

        val empty = MiniPlayerState()
        assertFalse(empty.hasPrevious)
        assertFalse(empty.hasNext)
    }

    @Test
    fun detectPlatform_recognizesThreadsAndXFallbackHosts() {
        assertEquals(MediaPlatform.THREADS, YtDlpEngine.detectPlatform("https://www.threads.com/share/HiAJGjtgp"))
        assertEquals(MediaPlatform.THREADS, YtDlpEngine.detectPlatform("https://www.threads.net/@zuck/post/DhBo9uzkuuy"))
        assertEquals(MediaPlatform.TWITTER_X, YtDlpEngine.detectPlatform("https://fxtwitter.com/user/status/123"))
        assertEquals(MediaPlatform.TWITTER_X, YtDlpEngine.detectPlatform("https://vxtwitter.com/user/status/123"))
        assertEquals(MediaPlatform.TWITTER_X, YtDlpEngine.detectPlatform("https://fixupx.com/user/status/123"))
    }

    @Test
    fun isAuthRequiredError_and_formatFriendlyError_handleXAndThreads() {
        assertTrue(YtDlpEngine.isAuthRequiredError("ERROR: [twitter] 2137300138364383406: Bounced"))
        assertTrue(YtDlpEngine.isAuthRequiredError("TweetUnavailable: reason Bounced"))
        assertTrue(YtDlpEngine.isAuthRequiredError("Threads login required — this post is restricted to certain audiences."))
        assertTrue(YtDlpEngine.isAuthRequiredError("This content isn't available to everyone"))

        val xAr = YtDlpEngine.formatFriendlyError("ERROR: [twitter] 123: Bounced", MediaPlatform.TWITTER_X, isArabic = true)
        assertTrue(xAr.contains("X"))
        assertTrue(YtDlpEngine.isAuthRequiredError(xAr))

        val xEn = YtDlpEngine.formatFriendlyError("ERROR: [twitter] 123: Bounced", MediaPlatform.TWITTER_X, isArabic = false)
        assertTrue(xEn.contains("X"))
        assertTrue(YtDlpEngine.isAuthRequiredError(xEn))

        val thAr = YtDlpEngine.formatFriendlyError("Threads login required — restricted", MediaPlatform.THREADS, isArabic = true)
        assertTrue(thAr.contains("Threads"))
        assertTrue(YtDlpEngine.isAuthRequiredError(thAr))

        val genClean = YtDlpEngine.formatFriendlyError(
            "WARNING: [generic] Falling back on generic information extractor\nERROR: Unsupported URL: https://example.com",
            MediaPlatform.OTHER,
            isArabic = false
        )
        assertEquals("ERROR: Unsupported URL: https://example.com", genClean)
    }

    @Test
    fun extractYouTubeVideoId_and_quickThumbnailUrlFor_parseAllFormats() {
        assertEquals("dQw4w9WgXcQ", YtDlpEngine.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL123"))
        assertEquals("dQw4w9WgXcQ", YtDlpEngine.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc"))
        assertEquals("dQw4w9WgXcQ", YtDlpEngine.extractYouTubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", YtDlpEngine.extractYouTubeVideoId("https://www.youtube.com/live/dQw4w9WgXcQ?feature=share"))
        assertEquals("dQw4w9WgXcQ", YtDlpEngine.extractYouTubeVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertNull(YtDlpEngine.extractYouTubeVideoId("https://www.instagram.com/reel/Cxyz123/"))
        assertNull(YtDlpEngine.extractYouTubeVideoId("https://www.youtube.com/playlist?list=PL123"))

        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            YtDlpEngine.quickThumbnailUrlFor("https://youtu.be/dQw4w9WgXcQ")
        )
        assertNull(YtDlpEngine.quickThumbnailUrlFor("https://x.com/user/status/123"))
    }

    @Test
    fun isRawUrlPlaceholderTitle_detectsRawUrlsAndPreservesRealTitles() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&feature=shared"
        assertTrue(YtDlpEngine.isRawUrlPlaceholderTitle("", url))
        assertTrue(YtDlpEngine.isRawUrlPlaceholderTitle(url, url))
        assertTrue(YtDlpEngine.isRawUrlPlaceholderTitle(url.substringAfter("://").take(64), url))
        assertTrue(YtDlpEngine.isRawUrlPlaceholderTitle("https://youtu.be/dQw4w9WgXcQ", url))
        assertTrue(YtDlpEngine.isRawUrlPlaceholderTitle("http://example.com/v", url))
        assertFalse(YtDlpEngine.isRawUrlPlaceholderTitle("Demo Coding Session", url))
    }
}
