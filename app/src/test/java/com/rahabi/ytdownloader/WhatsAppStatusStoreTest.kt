package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.WhatsAppStatusStore
import com.rahabi.ytdownloader.model.WhatsAppSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppStatusStoreTest {

    @Test
    fun isSupportedStatusFile_filtersHiddenAndTempFiles() {
        assertFalse(WhatsAppStatusStore.isSupportedStatusFile(".nomedia", null))
        assertFalse(WhatsAppStatusStore.isSupportedStatusFile(".hidden.jpg", "image/jpeg"))
        assertFalse(WhatsAppStatusStore.isSupportedStatusFile("clip.mp4.tmp", "video/mp4"))
        assertFalse(WhatsAppStatusStore.isSupportedStatusFile("clip.mp4.part", "video/mp4"))
        assertFalse(WhatsAppStatusStore.isSupportedStatusFile("", "image/jpeg"))
        assertFalse(WhatsAppStatusStore.isSupportedStatusFile("notes.txt", "text/plain"))
    }

    @Test
    fun isSupportedStatusFile_acceptsImagesAndVideos() {
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("IMG_001.jpg", null))
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("photo.WEBP", null))
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("status.png", null))
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("clip.mp4", null))
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("story.3gp", null))
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("unknown", "image/jpeg"))
        assertTrue(WhatsAppStatusStore.isSupportedStatusFile("unknown", "video/mp4"))
    }

    @Test
    fun isVideoStatus_detectsCorrectly() {
        assertTrue(WhatsAppStatusStore.isVideoStatus("story.mp4", null))
        assertTrue(WhatsAppStatusStore.isVideoStatus("story.MKV", "application/octet-stream"))
        assertTrue(WhatsAppStatusStore.isVideoStatus("story", "video/mp4"))
        assertFalse(WhatsAppStatusStore.isVideoStatus("photo.jpg", null))
        assertFalse(WhatsAppStatusStore.isVideoStatus("photo.webp", "image/webp"))
    }

    @Test
    fun inferMimeType_fallsBackByExtension() {
        assertEquals("image/jpeg", WhatsAppStatusStore.inferMimeType("a.jpg", null))
        assertEquals("image/jpeg", WhatsAppStatusStore.inferMimeType("a.jpeg", "application/octet-stream"))
        assertEquals("image/png", WhatsAppStatusStore.inferMimeType("a.png", null))
        assertEquals("video/mp4", WhatsAppStatusStore.inferMimeType("a.mp4", null))
        assertEquals("image/webp", WhatsAppStatusStore.inferMimeType("a", "image/webp"))
    }

    @Test
    fun buildInitialDocumentId_matchesWhatsAppAndBusiness() {
        assertEquals(
            "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
            WhatsAppStatusStore.buildInitialDocumentId(WhatsAppSource.WHATSAPP)
        )
        assertEquals(
            "primary:Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses",
            WhatsAppStatusStore.buildInitialDocumentId(WhatsAppSource.WHATSAPP_BUSINESS)
        )
    }

    @Test
    fun buildSaveDisplayName_prefixesAndSanitizes() {
        assertEquals("WA_abc123.mp4", WhatsAppStatusStore.buildSaveDisplayName(WhatsAppSource.WHATSAPP, "abc123.mp4"))
        assertEquals("WA_abc123.mp4", WhatsAppStatusStore.buildSaveDisplayName(WhatsAppSource.WHATSAPP, "WA_abc123.mp4"))
        assertEquals(
            "WAB_a_b_c.jpg",
            WhatsAppStatusStore.buildSaveDisplayName(WhatsAppSource.WHATSAPP_BUSINESS, "a:b/c.jpg")
        )
    }
}
