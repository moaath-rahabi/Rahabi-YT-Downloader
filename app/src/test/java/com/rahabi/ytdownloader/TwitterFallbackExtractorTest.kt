package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.TwitterFallbackExtractor
import com.rahabi.ytdownloader.model.MediaPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TwitterFallbackExtractorTest {

    @Test
    fun extractTweetInfo_supportsXTwitterAndVideoIndex() {
        val info1 = TwitterFallbackExtractor.extractTweetInfo(
            "https://x.com/NajatAlMeev4kr/status/2137300138364383406/video/1"
        )
        assertNotNull(info1)
        assertEquals("2137300138364383406", info1!!.tweetId)
        assertEquals("NajatAlMeev4kr", info1.screenName)
        assertEquals(1, info1.mediaIndex)

        val info2 = TwitterFallbackExtractor.extractTweetInfo(
            "https://vxtwitter.com/i/status/1845442658397868128/video/2"
        )
        assertNotNull(info2)
        assertEquals("1845442658397868128", info2!!.tweetId)
        assertNull(info2.screenName)
        assertEquals(2, info2.mediaIndex)

        assertNull(TwitterFallbackExtractor.extractTweetInfo("https://example.com/not-a-tweet"))
    }

    @Test
    fun parseFxTwitterJson_picksHighestBitrateVariantsAndAudioOption() {
        val fxJson = """
            {
              "code": 200,
              "message": "OK",
              "tweet": {
                "text": "Awesome clip\nExtra text",
                "author": {"screen_name": "demo_user"},
                "media": {
                  "videos": [
                    {
                      "url": "https://video.twimg.com/ext_tw_video/1/pu/vid/avc1/1280x720/hi.mp4",
                      "width": 1280,
                      "height": 720,
                      "duration_ms": 15400,
                      "thumbnail_url": "https://pbs.twimg.com/thumb.jpg",
                      "variants": [
                        {"bitrate": 0, "content_type": "application/x-mpegURL", "url": "https://video.twimg.com/playlist.m3u8"},
                        {"bitrate": 832000, "content_type": "video/mp4", "url": "https://video.twimg.com/ext_tw_video/1/pu/vid/avc1/640x360/lo.mp4"},
                        {"bitrate": 2176000, "content_type": "video/mp4", "url": "https://video.twimg.com/ext_tw_video/1/pu/vid/avc1/1280x720/hi.mp4"}
                      ]
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val post = TwitterFallbackExtractor.parseFxTwitterJson(
            fxJson,
            "https://x.com/demo_user/status/123456/video/1",
            mediaIndex = 1
        )
        assertNotNull(post)
        assertEquals("@demo_user", post!!.uploader)
        assertEquals("Awesome clip", post.title)
        assertEquals(15L, post.durationSeconds)
        assertEquals(2, post.videoVariants.size)
        assertEquals("https://video.twimg.com/ext_tw_video/1/pu/vid/avc1/1280x720/hi.mp4", post.videoVariants[0].url)
        assertEquals(720, post.videoVariants[0].height)
        assertEquals(360, post.videoVariants[1].height)

        val preview = TwitterFallbackExtractor.toVideoPreview(post)
        assertEquals(MediaPlatform.TWITTER_X, preview.platform)
        assertFalse(preview.isPhotoPost)
        assertEquals("720p MP4", preview.options[0].label)
        assertEquals("360p MP4", preview.options[1].label)
        assertTrue(preview.options[2].isAudioOnly)
    }

    @Test
    fun parseVxTwitterJson_handlesVideoAndPhotos() {
        val vxJson = """
            {
              "text": "Sample vx post",
              "user_screen_name": "vx_user",
              "media_extended": [
                {
                  "type": "video",
                  "url": "https://video.twimg.com/vx_demo.mp4",
                  "thumbnail_url": "https://pbs.twimg.com/vx_thumb.jpg",
                  "duration_millis": 9200,
                  "size": {"width": 720, "height": 1280}
                }
              ]
            }
        """.trimIndent()

        val post = TwitterFallbackExtractor.parseVxTwitterJson(vxJson, "https://x.com/vx_user/status/999")
        assertNotNull(post)
        assertEquals("@vx_user", post!!.uploader)
        assertEquals(9L, post.durationSeconds)
        assertEquals(1, post.videoVariants.size)
        assertEquals("https://video.twimg.com/vx_demo.mp4", post.videoVariants[0].url)
    }
}
