package com.rahabi.ytdownloader

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.ui.AudioArtFetcher
import com.rahabi.ytdownloader.ui.AudioArtKeyer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

class RahabiYtApp : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        appScope.launch {
            runCatching { YtDlpEngine.ensureInitialized(this@RahabiYtApp) }
        }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val orig = chain.request()
                        val req = if (orig.header("User-Agent").isNullOrBlank()) {
                            orig.newBuilder()
                                .header("User-Agent", CHROME_MOBILE_UA)
                                .build()
                        } else {
                            orig
                        }
                        chain.proceed(req)
                    }
                    .build()
            }
            .components {
                add(AudioArtKeyer())
                add(AudioArtFetcher.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_DOWNLOADS,
                "Media Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background download progress and completion alerts"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_DOWNLOADS = "rahabi_downloads"
        private const val CHROME_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
