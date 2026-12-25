package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.InstagramPhotoExtractor
import com.rahabi.ytdownloader.model.MediaPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramPhotoExtractorTest {

    @Test
    fun extractShortcode_parsesPostReelAndProfilePrefixedUrls() {
        assertEquals(
            "DhVq1j6IrIg",
            InstagramPhotoExtractor.extractShortcode("https://www.instagram.com/p/DhVq1j6IrIg/?lqvp=a")
        )
        assertEquals(
            "Cxyz123AbCd",
            InstagramPhotoExtractor.extractShortcode("https://instagram.com/someuser/reel/Cxyz123AbCd/")
        )
        assertNull(InstagramPhotoExtractor.extractShortcode("https://www.youtube.com/watch?v=abc"))
    }

    @Test
    fun shortcodeToMediaId_decodesRealInstagramShortcodeAccurately() {
        // Real shortcode from user's screenshot: https://www.instagram.com/p/DhVq1j6IrIg/
        val mediaId = InstagramPhotoExtractor.shortcodeToMediaId("DhVq1j6IrIg")
        assertNotNull(mediaId)
        assertTrue(mediaId!!.all { it.isDigit() })
        assertTrue(mediaId.length >= 18)
        // Base64 verify: 'B' -> 1, 'BA' -> 64
        assertEquals("1", InstagramPhotoExtractor.shortcodeToMediaId("B"))
        assertEquals("64", InstagramPhotoExtractor.shortcodeToMediaId("BA"))
    }

    @Test
    fun parseMediaInfoJson_extractsSinglePhotoAndCarouselFromMobileApi() {
        val singlePhotoJson = """
            {
              "items": [
                {
                  "user": { "username": "rahabi_dev" },
                  "caption": { "text": "Sunset Photo\nSecond line" },
                  "image_versions2": {
                    "candidates": [
                      { "width": 640, "height": 640, "url": "https://cdn.example.com/small.jpg" },
                      { "width": 1440, "height": 1800, "url": "https://cdn.example.com/full_hd.jpg" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val single = InstagramPhotoExtractor.parseMediaInfoJson(singlePhotoJson, "https://www.instagram.com/p/DhVq1j6IrIg/")
        assertNotNull(single)
        assertEquals("Sunset Photo", single?.title)
        assertEquals("@rahabi_dev", single?.uploader)
        assertEquals(listOf("https://cdn.example.com/full_hd.jpg"), single?.photoUrls)

        val preview = InstagramPhotoExtractor.toVideoPreview(single!!)
        assertEquals(MediaPlatform.INSTAGRAM, preview.platform)
        assertTrue(preview.isPhotoPost)
        assertEquals("Photo · HD", preview.options.first().label)

        val carouselJson = """
            {
              "items": [
                {
                  "user": { "username": "gallery_user" },
                  "caption": { "text": "Multi-slide carousel" },
                  "carousel_media": [
                    {
                      "image_versions2": {
                        "candidates": [
                          { "width": 1080, "height": 1350, "url": "https://cdn.example.com/slide1.jpg" }
                        ]
                      }
                    },
                    {
                      "image_versions2": {
                        "candidates": [
                          { "width": 1080, "height": 1350, "url": "https://cdn.example.com/slide2.jpg" }
                        ]
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val carousel = InstagramPhotoExtractor.parseMediaInfoJson(carouselJson, "https://www.instagram.com/p/Carousel123/")
        assertNotNull(carousel)
        assertEquals(2, carousel?.photoUrls?.size)
        assertEquals("2 Photos · HD", InstagramPhotoExtractor.toVideoPreview(carousel!!).options.first().label)
    }

    @Test
    fun parseOgImageFallback_decodesEntitiesAndIgnoresStaticAssets() {
        val validHtml = """
            <html><head>
              <meta property="og:title" content="Moaath on Instagram: &quot;Hello&quot;" />
              <meta property="og:image" content="https://scontent.cdninstagram.com/v/t51/photo.jpg?a=1&amp;b=2" />
            </head></html>
        """.trimIndent()
        val parsed = InstagramPhotoExtractor.parseOgImageFallback(validHtml, "https://www.instagram.com/p/Test123/")
        assertNotNull(parsed)
        assertEquals("https://scontent.cdninstagram.com/v/t51/photo.jpg?a=1&b=2", parsed?.photoUrls?.first())
        assertEquals("Moaath on Instagram: \"Hello\"", parsed?.title)

        val staticLogoHtml = """
            <html><head>
              <meta property="og:image" content="https://static.cdninstagram.com/rsrc.php/v3/logo.png" />
            </head></html>
        """.trimIndent()
        assertNull(InstagramPhotoExtractor.parseOgImageFallback(staticLogoHtml, "https://www.instagram.com/p/Test123/"))
    }
}
