package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.AppUpdater
import com.rahabi.ytdownloader.engine.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun isRemoteNewer_comparesSemVerAndPrereleaseCorrectly() {
        assertTrue(AppUpdater.isRemoteNewer("1.2.1", "v1.3.0"))
        assertTrue(AppUpdater.isRemoteNewer("1.2.1", "1.2.2"))
        assertTrue(AppUpdater.isRemoteNewer("1.2.1-beta", "v1.2.1"))
        assertFalse(AppUpdater.isRemoteNewer("1.3.0", "v1.3.0"))
        assertFalse(AppUpdater.isRemoteNewer("1.3.0", "v1.2.1"))
        assertFalse(AppUpdater.isRemoteNewer("1.3.0", "v1.3.0-beta"))
    }

    @Test
    fun selectBestApkAsset_matchesDeviceAbiAndFallsBackToUniversal() {
        val assets = listOf(
            ReleaseAsset("Rahabi-YT-Downloader-v1.3.0-armeabi-v7a.apk", "https://example.com/v7a.apk", 60L),
            ReleaseAsset("Rahabi-YT-Downloader-v1.3.0-arm64.apk", "https://example.com/arm64.apk", 70L),
            ReleaseAsset("Rahabi-YT-Downloader-v1.3.0-universal.apk", "https://example.com/uni.apk", 200L)
        )
        assertEquals(
            "Rahabi-YT-Downloader-v1.3.0-arm64.apk",
            AppUpdater.selectBestApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))?.name
        )
        assertEquals(
            "Rahabi-YT-Downloader-v1.3.0-universal.apk",
            AppUpdater.selectBestApkAsset(assets, listOf("x86_64"))?.name
        )
    }

    @Test
    fun parseLatestReleaseJson_extractsVersionNotesAndBestApk() {
        val json = """
            {
              "tag_name": "v1.4.0",
              "html_url": "https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/tag/v1.4.0",
              "body": "- Added Auto Updater\n- Added About Screen",
              "assets": [
                {
                  "name": "Rahabi-YT-Downloader-v1.4.0-arm64.apk",
                  "size": 72000000,
                  "browser_download_url": "https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/download/v1.4.0/Rahabi-YT-Downloader-v1.4.0-arm64.apk"
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdater.parseLatestReleaseJson(json, listOf("arm64-v8a"))
        assertNotNull(info)
        assertEquals("1.4.0", info?.versionName)
        assertEquals("v1.4.0", info?.tagName)
        assertEquals(72000000L, info?.apkSizeBytes)
        assertTrue(info?.releaseNotes?.contains("Auto Updater") == true)
    }

    @Test
    fun parseContentRangeTotal_extractsTotalBytesForResumableDownloads() {
        assertEquals(67054228L, AppUpdater.parseContentRangeTotal("bytes 1048576-67054227/67054228"))
        assertEquals(123456L, AppUpdater.parseContentRangeTotal("BYTES 0-100/123456"))
        assertEquals(null, AppUpdater.parseContentRangeTotal("bytes 0-100/*"))
        assertEquals(null, AppUpdater.parseContentRangeTotal(null))
        assertEquals(null, AppUpdater.parseContentRangeTotal("invalid"))
    }
}
