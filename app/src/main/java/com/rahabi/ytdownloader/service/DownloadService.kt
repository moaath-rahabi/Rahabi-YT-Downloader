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
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.TaskStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: SettingsRepository

    private var queueJob: Job? = null
    @Volatile
    private var currentTaskId: String? = null
    @Volatile
    private var pauseRequestedTaskId: String? = null
    @Volatile
    private var cancelRequestedTaskId: String? = null

    private var lastNotifUpdateMs = 0L

    override fun onCreate() {
        super.onCreate()
        repo = SettingsRepository(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PROCESS_QUEUE -> ensureQueueProcessing()

            ACTION_PAUSE_TASK -> {
                val id = intent.getStringExtra(EXTRA_TASK_ID) ?: currentTaskId
                if (id != null) {
                    if (id == currentTaskId) {
                        pauseRequestedTaskId = id
                        YtDlpEngine.cancel(id)
                    }
                    DownloadStateHolder.updateTask(id) {
                        it.copy(
                            status = TaskStatus.PAUSED,
                            speedText = "",
                            etaSeconds = -1L,
                            currentLine = "Paused (${it.progress.toInt()}%)"
                        )
                    }
                    persistQueue()
                }
            }

            ACTION_CANCEL_TASK -> {
                val id = intent.getStringExtra(EXTRA_TASK_ID) ?: currentTaskId
                if (id != null) {
                    if (id == currentTaskId) {
                        cancelRequestedTaskId = id
                        YtDlpEngine.cancel(id)
                    }
                    YtDlpEngine.cleanupTaskFiles(applicationContext, id)
                    DownloadStateHolder.removeTask(id)
                    persistQueue()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureQueueProcessing() {
        if (queueJob?.isActive == true) return

        val initialNotif = buildProgressNotification(
            taskId = "",
            title = getString(R.string.app_name),
            contentText = "Preparing download queue...",
            progressPct = 0,
            indeterminate = true
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_PROGRESS_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_PROGRESS_ID, initialNotif)
        }

        val notificationManager = getSystemService(NotificationManager::class.java)

        queueJob = serviceScope.launch {
            try {
                while (true) {
                    val nextTask = DownloadStateHolder.nextQueuedTask() ?: break
                    runSingleTask(nextTask, notificationManager)
                }
            } finally {
                currentTaskId = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private suspend fun runSingleTask(
        task: DownloadTask,
        notificationManager: NotificationManager?
    ) {
        currentTaskId = task.id
        pauseRequestedTaskId = null
        cancelRequestedTaskId = null

        DownloadStateHolder.updateTask(task.id) {
            it.copy(status = TaskStatus.PREPARING, errorMessage = null, currentLine = "Preparing: ${it.title}")
        }
        DownloadStateHolder.appendLog("Starting: ${task.title} (${task.url})")
        persistQueue()

        try {
            val savedItems = YtDlpEngine.downloadTask(
                context = applicationContext,
                task = task
            ) { progress, eta, line ->
                val (sizeText, speedText) = YtDlpEngine.parseProgressMetrics(line)
                DownloadStateHolder.updateTask(task.id) { current ->
                    if (current.status == TaskStatus.PAUSED || current.status == TaskStatus.CANCELLED) {
                        current
                    } else {
                        current.copy(
                            status = TaskStatus.DOWNLOADING,
                            progress = if (progress >= 0f) progress.coerceIn(0f, 100f) else current.progress,
                            etaSeconds = eta,
                            sizeText = sizeText.ifEmpty { current.sizeText },
                            speedText = speedText.ifEmpty { current.speedText },
                            currentLine = line.trim().ifEmpty { current.currentLine }
                        )
                    }
                }
                DownloadStateHolder.appendLog(line)

                val now = System.currentTimeMillis()
                if (now - lastNotifUpdateMs >= 500L) {
                    lastNotifUpdateMs = now
                    val pct = progress.toInt().coerceIn(0, 100)
                    val parts = buildList {
                        add("$pct%")
                        if (speedText.isNotEmpty()) add(speedText)
                        if (eta > 0) add("ETA ${eta}s")
                    }
                    notificationManager?.notify(
                        NOTIF_PROGRESS_ID,
                        buildProgressNotification(
                            taskId = task.id,
                            title = task.title,
                            contentText = parts.joinToString(" · "),
                            progressPct = pct,
                            indeterminate = progress <= 0f
                        )
                    )
                }
            }

            if (pauseRequestedTaskId == task.id) {
                DownloadStateHolder.updateTask(task.id) {
                    it.copy(status = TaskStatus.PAUSED, speedText = "", etaSeconds = -1L)
                }
                DownloadStateHolder.appendLog("Paused: ${task.title}")
                persistQueue()
                return
            }

            if (cancelRequestedTaskId == task.id) {
                YtDlpEngine.cleanupTaskFiles(applicationContext, task.id)
                DownloadStateHolder.removeTask(task.id)
                persistQueue()
                return
            }

            if (savedItems.isEmpty()) {
                DownloadStateHolder.updateTask(task.id) {
                    it.copy(status = TaskStatus.FAILED, errorMessage = "No output file produced")
                }
                persistQueue()
                notifyResult(notificationManager, "Download failed", task.title)
                return
            }

            DownloadStateHolder.updateTask(task.id) {
                it.copy(status = TaskStatus.SAVING, progress = 100f, speedText = "")
            }

            savedItems.forEach { item ->
                DownloadStateHolder.emitHistory(
                    HistoryEntry(
                        id = UUID.randomUUID().toString(),
                        title = item.title,
                        fileName = item.fileName,
                        uriString = item.uri.toString(),
                        mimeType = item.mimeType,
                        mode = task.mode,
                        timestampMillis = System.currentTimeMillis(),
                        thumbnailUrl = task.thumbnailUrl,
                        qualityLabel = task.qualityLabel
                    )
                )
            }

            val finalName = savedItems.last().fileName
            DownloadStateHolder.updateTask(task.id) {
                it.copy(
                    status = TaskStatus.COMPLETED,
                    progress = 100f,
                    etaSeconds = 0L,
                    speedText = "",
                    savedFileName = finalName,
                    currentLine = "Saved to Downloads/RahabiYT: $finalName"
                )
            }
            DownloadStateHolder.appendLog("Completed: $finalName")
            persistQueue()
            notifyResult(notificationManager, "Download complete", finalName)
        } catch (_: CancellationException) {
            if (pauseRequestedTaskId == task.id) {
                DownloadStateHolder.updateTask(task.id) {
                    it.copy(status = TaskStatus.PAUSED, speedText = "", etaSeconds = -1L)
                }
            } else if (cancelRequestedTaskId == task.id) {
                YtDlpEngine.cleanupTaskFiles(applicationContext, task.id)
                DownloadStateHolder.removeTask(task.id)
            }
            persistQueue()
        } catch (t: Throwable) {
            when {
                pauseRequestedTaskId == task.id -> {
                    DownloadStateHolder.updateTask(task.id) {
                        it.copy(status = TaskStatus.PAUSED, speedText = "", etaSeconds = -1L)
                    }
                    DownloadStateHolder.appendLog("Paused (resumable): ${task.title}")
                }
                cancelRequestedTaskId == task.id -> {
                    YtDlpEngine.cleanupTaskFiles(applicationContext, task.id)
                    DownloadStateHolder.removeTask(task.id)
                }
                else -> {
                    val msg = t.message ?: "Download failed"
                    DownloadStateHolder.updateTask(task.id) {
                        it.copy(
                            status = TaskStatus.FAILED,
                            speedText = "",
                            errorMessage = msg,
                            currentLine = msg
                        )
                    }
                    DownloadStateHolder.appendLog("ERROR: $msg")
                    notifyResult(notificationManager, "Download failed", "${task.title}: $msg")
                }
            }
            persistQueue()
        } finally {
            currentTaskId = null
        }
    }

    private fun persistQueue() {
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
    }

    private fun buildProgressNotification(
        taskId: String,
        title: String,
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

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DownloadService::class.java).apply {
                action = ACTION_PAUSE_TASK
                if (taskId.isNotEmpty()) putExtra(EXTRA_TASK_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, DownloadService::class.java).apply {
                action = ACTION_CANCEL_TASK
                if (taskId.isNotEmpty()) putExtra(EXTRA_TASK_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, RahabiYtApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setProgress(100, progressPct, indeterminate)
            .addAction(android.R.drawable.ic_media_pause, "Pause", pauseIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
            .build()
    }

    private fun notifyResult(manager: NotificationManager?, title: String, text: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            3,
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
        manager?.notify(NOTIF_RESULT_ID + (System.currentTimeMillis() % 100).toInt(), notif)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PROCESS_QUEUE = "com.rahabi.ytdownloader.action.PROCESS_QUEUE"
        const val ACTION_PAUSE_TASK = "com.rahabi.ytdownloader.action.PAUSE_TASK"
        const val ACTION_CANCEL_TASK = "com.rahabi.ytdownloader.action.CANCEL_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"

        private const val NOTIF_PROGRESS_ID = 1001
        private const val NOTIF_RESULT_ID = 1002

        fun processQueue(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PROCESS_QUEUE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pauseTask(context: Context, taskId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PAUSE_TASK
                putExtra(EXTRA_TASK_ID, taskId)
            }
            context.startService(intent)
        }

        fun cancelTask(context: Context, taskId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL_TASK
                putExtra(EXTRA_TASK_ID, taskId)
            }
            context.startService(intent)
        }
    }
}
