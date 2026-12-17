package com.rahabi.ytdownloader.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.rahabi.ytdownloader.MainActivity
import com.rahabi.ytdownloader.R
import com.rahabi.ytdownloader.RahabiYtApp
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.QualityPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private var activeProcessId: String? = null
    private val cancelRequested = AtomicBoolean(false)
    private var lastNotifUpdateMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                cancelRequested.set(true)
                activeProcessId?.let { YtDlpEngine.cancel(it) }
                activeJob?.cancel()
                DownloadStateHolder.setCancelled("Download cancelled")
                stopForegroundCompat()
                stopSelf()
            }

            ACTION_START -> {
                val url = intent.getStringExtra(EXTRA_URL).orEmpty()
                val modeName = intent.getStringExtra(EXTRA_MODE) ?: DownloadMode.SINGLE_VIDEO.name
                val qualityName = intent.getStringExtra(EXTRA_QUALITY) ?: QualityPreset.COMPATIBLE_1080.name
                val subs = intent.getBooleanExtra(EXTRA_SUBTITLES, false)

                if (url.isBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                val mode = runCatching { DownloadMode.valueOf(modeName) }.getOrDefault(DownloadMode.SINGLE_VIDEO)
                val quality = runCatching { QualityPreset.valueOf(qualityName) }.getOrDefault(QualityPreset.COMPATIBLE_1080)

                startForegroundDownload(url, mode, quality, subs)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundDownload(
        url: String,
        mode: DownloadMode,
        quality: QualityPreset,
        includeSubtitles: Boolean
    ) {
        activeJob?.cancel()
        cancelRequested.set(false)
        val processId = "rahabi_${UUID.randomUUID()}"
        activeProcessId = processId

        DownloadStateHolder.setPreparing("Starting: $url")
        val initialNotif = buildProgressNotification("Preparing download...", 0, indeterminate = true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_PROGRESS_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_PROGRESS_ID, initialNotif)
        }

        val notificationManager = getSystemService(NotificationManager::class.java)

        activeJob = serviceScope.launch {
            try {
                val savedItems = YtDlpEngine.download(
                    context = applicationContext,
                    rawUrl = url,
                    mode = mode,
                    quality = quality,
                    includeSubtitles = includeSubtitles,
                    processId = processId
                ) { progress, eta, line ->
                    DownloadStateHolder.updateProgress(progress, eta, line)
                    val now = System.currentTimeMillis()
                    if (now - lastNotifUpdateMs >= 500L) {
                        lastNotifUpdateMs = now
                        val pct = progress.toInt().coerceIn(0, 100)
                        val msg = if (eta > 0) "$pct% · ETA ${eta}s" else "$pct%"
                        notificationManager?.notify(
                            NOTIF_PROGRESS_ID,
                            buildProgressNotification(msg, pct, indeterminate = progress <= 0f)
                        )
                    }
                }

                if (cancelRequested.get()) {
                    DownloadStateHolder.setCancelled("Download cancelled")
                    return@launch
                }

                if (savedItems.isEmpty()) {
                    DownloadStateHolder.setFailed("No output media file was produced.")
                    notifyResult(notificationManager, "Download failed", "No output file found")
                    return@launch
                }

                DownloadStateHolder.setSaving("Saving to Downloads/RahabiYT...")
                savedItems.forEach { item ->
                    DownloadStateHolder.emitHistory(
                        HistoryEntry(
                            id = UUID.randomUUID().toString(),
                            title = item.title,
                            fileName = item.fileName,
                            uriString = item.uri.toString(),
                            mimeType = item.mimeType,
                            mode = mode,
                            timestampMillis = System.currentTimeMillis()
                        )
                    )
                }

                val last = savedItems.last().fileName
                DownloadStateHolder.setCompleted(last, "Saved ${savedItems.size} file(s) to Downloads/RahabiYT")
                notifyResult(notificationManager, "Download complete", last)
            } catch (_: CancellationException) {
                DownloadStateHolder.setCancelled("Download cancelled")
            } catch (t: Throwable) {
                if (cancelRequested.get()) {
                    DownloadStateHolder.setCancelled("Download cancelled")
                } else {
                    val err = t.message ?: "Download failed"
                    DownloadStateHolder.setFailed(err)
                    notifyResult(notificationManager, "Download failed", err)
                }
            } finally {
                activeProcessId = null
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private fun buildProgressNotification(
        contentText: String,
        progressPct: Int,
        indeterminate: Boolean
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DownloadService::class.java).apply { action = ACTION_CANCEL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, RahabiYtApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setProgress(100, progressPct, indeterminate)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
            .build()
    }

    private fun notifyResult(manager: NotificationManager?, title: String, text: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, RahabiYtApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        manager?.notify(NOTIF_RESULT_ID, notif)
    }

    private fun stopForegroundCompat() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.rahabi.ytdownloader.action.START"
        const val ACTION_CANCEL = "com.rahabi.ytdownloader.action.CANCEL"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_QUALITY = "extra_quality"
        const val EXTRA_SUBTITLES = "extra_subtitles"

        private const val NOTIF_PROGRESS_ID = 1001
        private const val NOTIF_RESULT_ID = 1002

        fun start(
            context: Context,
            url: String,
            mode: DownloadMode,
            quality: QualityPreset,
            includeSubtitles: Boolean
        ) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_MODE, mode.name)
                putExtra(EXTRA_QUALITY, quality.name)
                putExtra(EXTRA_SUBTITLES, includeSubtitles)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun cancel(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }
    }
}
