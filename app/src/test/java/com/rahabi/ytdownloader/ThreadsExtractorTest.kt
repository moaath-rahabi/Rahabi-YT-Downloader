package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.ThreadsExtractor
import com.rahabi.ytdownloader.model.MediaPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadsExtractorTest {

    @Test
    fun urlHelpers_detectShareAndExtractShortcodeAndNormalize() {
        assertTrue(ThreadsExtractor.isShareUrl("https://www.threads.com/share/HiAJGjtgp"))
        assertTrue(ThreadsExtractor.isShareUrl("https://threads.net/share/AbC123"))
        assertFalse(ThreadsExtractor.isShareUrl("https://www.threads.com/@zuck/post/DhBo9uzkuuy"))

        assertEquals(
            "DhBo9uzkuuy",
            ThreadsExtractor.extractShortcode("https://www.threads.com/@zuck/post/DhBo9uzkuuy?xmt=abc")
        )
        assertEquals(
            "DdIuxrpjq1y",
            ThreadsExtractor.extractShortcode("https://www.threads.net/@aliin_in/t/DdIuxrpjq1y")
        )
        assertNull(ThreadsExtractor.extractShortcode("https://www.threads.com/share/HiAJGjtgp"))

        assertEquals(
            "https://www.threads.com/@zuck/post/DhBo9uzkuuy",
            ThreadsExtractor.normalizeCanonicalUrl("https://www.threads.net/@zuck/post/DhBo9uzkuuy/?xmt=123&slof=1")
        )
    }

    @Test
    fun parsePostFromHtml_extractsVideoVariantsAndBuildsPreviewWithMp3Option() {
        val sampleHtml = """
            <html><head></head><body>
            <script type="application/json" data-sjs>
            {
              "require": [[
                "Post",
                {
                  "thread": {
                    "code": "DhBo9uzkuuy",
                    "user": {"username": "zuck"},
                    "caption": {"text": "Introducing Muse Video 2\nSecond line"},
                    "image_versions2": {
                      "candidates": [
                        {"url": "https://cdn.example.com/thumb_sm.jpg", "width": 320, "height": 240},
                        {"url": "https://cdn.example.com/thumb_hd.jpg", "width": 960, "height": 720}
                      ]
                    },
                    "video_versions": [
                      {"url": "https://cdn.example.com/video_480.mp4", "width": 640, "height": 480},
                      {"url": "https://cdn.example.com/video_720.mp4", "width": 960, "height": 720}
                    ]
                  }
                }
              ]]
            }
            </script>
            </body></html>
        """.trimIndent()

        val post = ThreadsExtractor.parsePostFromHtml(
            html = sampleHtml,
            sourceUrl = "https://www.threads.com/share/xyz",
            canonicalUrl = "https://www.threads.com/@zuck/post/DhBo9uzkuuy",
            expectedShortcode = "DhBo9uzkuuy"
        )
        assertNotNull(post)
        assertEquals("@zuck", post!!.uploader)
        assertEquals("Introducing Muse Video 2", post.title)
        assertEquals("https://cdn.example.com/thumb_hd.jpg", post.thumbnailUrl)
        assertEquals(2, post.videoVariants.size)
        assertEquals("https://cdn.example.com/video_720.mp4", post.videoVariants.first().url)

        val preview = ThreadsExtractor.toVideoPreview(post)
        assertEquals(MediaPlatform.THREADS, preview.platform)
        assertFalse(preview.isPhotoPost)
        assertEquals(3, preview.options.size)
        assertEquals("720p MP4", preview.options[0].label)
        assertEquals("https://cdn.example.com/video_720.mp4", preview.options[0].formatSelector)
        assertTrue(preview.options.last().isAudioOnly)
        assertEquals("https://cdn.example.com/video_720.mp4", preview.options.last().formatSelector)
    }

    @Test
    fun parsePostFromHtml_extractsMixedCarouselAndPhotoOnlyPosts() {
        val carouselHtml = """
            <script type="application/json">
            {
              "post": {
                "code": "CAR12345",
                "user": {"username": "creator"},
                "caption": {"text": "Slides"},
                "carousel_media": [
                  {
                    "image_versions2": {"candidates": [{"url": "https://cdn.example.com/s1.jpg", "width": 1080, "height": 1080}]}
                  },
                  {
                    "video_versions": [{"url": "https://cdn.example.com/s2.mp4", "width": 720, "height": 1280}],
                    "image_versions2": {"candidates": [{"url": "https://cdn.example.com/s2.jpg", "width": 720, "height": 1280}]}
                  }
                ]
              }
            }
            </script>
        """.trimIndent()

        val post = ThreadsExtractor.parsePostFromHtml(
            html = carouselHtml,
            sourceUrl = "https://www.threads.com/@creator/post/CAR12345",
            canonicalUrl = "https://www.threads.com/@creator/post/CAR12345",
            expectedShortcode = "CAR12345"
        )
        assertNotNull(post)
        assertEquals(listOf("https://cdn.example.com/s1.jpg", "https://cdn.example.com/s2.mp4"), post!!.carouselMediaUrls)
        val preview = ThreadsExtractor.toVideoPreview(post)
        assertTrue(preview.isPhotoPost)
        assertEquals(2, preview.photoUrls.size)
    }

    @Test
    fun isAudienceRestrictedHtml_detectsRestrictedThreadsPage() {
        assertTrue(
            ThreadsExtractor.isAudienceRestrictedHtml(
                "<div>This content isn't available to everyone</div>"
            )
        )
        assertTrue(
            ThreadsExtractor.isAudienceRestrictedHtml(
                "<meta name=\"robots\" content=\"noindex,noimageindex\" />"
            )
        )
        assertFalse(ThreadsExtractor.isAudienceRestrictedHtml("<html><body>Public post</body></html>"))
    }
}
