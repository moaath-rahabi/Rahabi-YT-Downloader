package com.rahabi.ytdownloader.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.rahabi.ytdownloader.MainActivity
import com.rahabi.ytdownloader.R
import com.rahabi.ytdownloader.RahabiYtApp
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.engine.AppUpdateInfo
import com.rahabi.ytdownloader.engine.AppUpdater
import com.rahabi.ytdownloader.engine.SavedMediaResult
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.DownloadMode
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
import java.io.File
import java.util.Locale
import java.util.UUID

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: SettingsRepository

    private var queueJob: Job? = null
    private var appUpdateJob: Job? = null
    private var engineUpdateJob: Job? = null

    private val lockSync = Any()
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var isForegroundActive = false

    @Volatile
    private var queueRunning = false
    @Volatile
    private var appUpdateRunning = false
    @Volatile
    private var engineUpdateRunning = false

    @Volatile
    private var currentTaskId: String? = null
    @Volatile
    private var pauseRequestedTaskId: String? = null
    @Volatile
    private var cancelRequestedTaskId: String? = null

    @Volatile
    private var appUpdatePauseRequested = false
    @Volatile
    private var appUpdateCancelRequested = false

    private var lastNotifUpdateMs = 0L
    private var lastAppUpdateNotifMs = 0L
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        repo = SettingsRepository(applicationContext)
        registerNetworkRetryCallback()
    }

    private fun registerNetworkRetryCallback() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                serviceScope.launch {
                    handleNetworkReconnected()
                }
            }
        }
        networkCallback = callback
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
        }
    }

    private fun unregisterNetworkRetryCallback() {
        val cb = networkCallback ?: return
        networkCallback = null
        runCatching {
            getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb)
        }
    }

    private fun handleNetworkReconnected() {
        if (!repo.isAutoRetryOnReconnectEnabled()) return
        if (isBlockedByWifiOnly()) return
        var retriedCount = 0
        DownloadStateHolder.updateAllTasks { task ->
            val canRetryFailed = task.status == TaskStatus.FAILED &&
                task.autoRetryCount < MAX_AUTO_RETRIES &&
                isNetworkRetryableError(task.errorMessage)
            val canResumeWifiWait = task.status == TaskStatus.PAUSED &&
                task.errorMessage?.contains("Wi-Fi Only", ignoreCase = true) == true
            if (canRetryFailed) {
                retriedCount++
                task.copy(
                    status = TaskStatus.QUEUED,
                    autoRetryCount = task.autoRetryCount + 1,
                    errorMessage = null,
                    currentLine = "Auto-retrying (${task.autoRetryCount + 1}/$MAX_AUTO_RETRIES)..."
                )
            } else if (canResumeWifiWait) {
                retriedCount++
                task.copy(
                    status = TaskStatus.QUEUED,
                    errorMessage = null,
                    currentLine = "Resuming on Wi-Fi..."
                )
            } else {
                task
            }
        }
        if (retriedCount > 0) {
            DownloadStateHolder.appendLog("Network restored — auto-retrying $retriedCount task(s)")
            persistQueue()
            ensureQueueProcessing()
        }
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

            ACTION_PAUSE_ALL -> {
                val activeId = currentTaskId
                if (activeId != null) {
                    pauseRequestedTaskId = activeId
                    YtDlpEngine.cancel(activeId)
                }
                DownloadStateHolder.updateAllTasks { task ->
                    if (task.status == TaskStatus.QUEUED || task.isRunning) {
                        task.copy(
                            status = TaskStatus.PAUSED,
                            speedText = "",
                            etaSeconds = -1L,
                            currentLine = "Paused (${task.progress.toInt()}%)"
                        )
                    } else {
                        task
                    }
                }
                persistQueue()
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

            ACTION_DOWNLOAD_APP_UPDATE -> startAppUpdateDownload()

            ACTION_PAUSE_APP_UPDATE -> pauseAppUpdateDownload()

            ACTION_CANCEL_APP_UPDATE -> cancelAppUpdateDownload()

            ACTION_UPDATE_ENGINE -> {
                val silent = intent.getBooleanExtra(EXTRA_SILENT, false)
                val retryPreview = intent.getBooleanExtra(EXTRA_RETRY_PREVIEW, false)
                startEngineUpdate(silent = silent, retryPreview = retryPreview)
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureForegroundNotification(notification: Notification) {
        synchronized(lockSync) {
            if (!isForegroundActive) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIF_PROGRESS_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIF_PROGRESS_ID, notification)
                }
                isForegroundActive = true
            } else {
                getSystemService(NotificationManager::class.java)?.notify(NOTIF_PROGRESS_ID, notification)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun acquireBackgroundLocks() {
        synchronized(lockSync) {
            runCatching {
                if (wakeLock == null) {
                    val pm = getSystemService(PowerManager::class.java)
                    wakeLock = pm?.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK,
                        "RahabiDownloader::BackgroundWork"
                    )?.apply { setReferenceCounted(false) }
                }
                if (wakeLock?.isHeld == false) {
                    wakeLock?.acquire(60L * 60L * 1000L)
                }
            }
            runCatching {
                if (wifiLock == null) {
                    val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    } else {
                        WifiManager.WIFI_MODE_FULL_HIGH_PERF
                    }
                    wifiLock = wm?.createWifiLock(mode, "RahabiDownloader::WifiLock")
                        ?.apply { setReferenceCounted(false) }
                }
                if (wifiLock?.isHeld == false) {
                    wifiLock?.acquire()
                }
            }
        }
    }

    private fun releaseBackgroundLocks() {
        synchronized(lockSync) {
            runCatching {
                if (wakeLock?.isHeld == true) wakeLock?.release()
            }
            runCatching {
                if (wifiLock?.isHeld == true) wifiLock?.release()
            }
        }
    }

    private fun onWorkerFinished() {
        synchronized(lockSync) {
            if (queueRunning || appUpdateRunning || engineUpdateRunning) {
                return
            }
            releaseBackgroundLocks()
            if (isForegroundActive) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                isForegroundActive = false
            }
            stopSelf()
        }
    }

    private fun isBlockedByWifiOnly(): Boolean {
        if (!repo.isWifiOnlyEnabled()) return false
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            val onUnmetered = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            !onUnmetered
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.type != ConnectivityManager.TYPE_WIFI
        }
    }

    // ------------------------------------------------------------------
    // Media Download Queue
    // ------------------------------------------------------------------

    private fun ensureQueueProcessing() {
        val initialNotif = buildProgressNotification(
            taskId = "",
            title = getString(R.string.app_name),
            contentText = "Preparing download queue...",
            progressPct = 0,
            indeterminate = true
        )
        ensureForegroundNotification(initialNotif)
        if (queueRunning && queueJob?.isActive == true) return

        queueRunning = true
        acquireBackgroundLocks()
        val notificationManager = getSystemService(NotificationManager::class.java)

        queueJob = serviceScope.launch {
            try {
                while (true) {
                    val nextTask = DownloadStateHolder.nextQueuedTask() ?: break
                    runSingleTask(nextTask, notificationManager)
                }
            } finally {
                currentTaskId = null
                queueRunning = false
                onWorkerFinished()
            }
        }
    }

    private suspend fun runSingleTask(
        task: DownloadTask,
        notificationManager: NotificationManager?
    ) {
        if (isBlockedByWifiOnly()) {
            val wifiMsg = "Paused: Wi-Fi Only mode is enabled"
            DownloadStateHolder.updateTask(task.id) {
                it.copy(
                    status = TaskStatus.PAUSED,
                    speedText = "",
                    etaSeconds = -1L,
                    errorMessage = wifiMsg,
                    currentLine = wifiMsg
                )
            }
            DownloadStateHolder.appendLog("$wifiMsg (${task.title})")
            persistQueue()
            return
        }

        currentTaskId = task.id
        pauseRequestedTaskId = null
        cancelRequestedTaskId = null

        DownloadStateHolder.updateTask(task.id) {
            it.copy(status = TaskStatus.PREPARING, errorMessage = null, currentLine = "Preparing: ${it.title}")
        }
        DownloadStateHolder.appendLog("Starting: ${task.title} (${task.url})")
        persistQueue()

        val savedCount = java.util.concurrent.atomic.AtomicInteger(0)
        val metaBackfillJob: Job? = if (
            task.thumbnailUrl.isNullOrBlank() ||
            YtDlpEngine.isRawUrlPlaceholderTitle(task.title, task.url)
        ) {
            serviceScope.launch {
                val quick = runCatching { YtDlpEngine.fetchQuickOEmbedPreview(task.url) }.getOrNull()
                    ?: return@launch
                DownloadStateHolder.updateTask(task.id) { current ->
                    val nextThumb = current.thumbnailUrl?.takeIf { it.isNotBlank() }
                        ?: quick.thumbnailUrl?.takeIf { it.isNotBlank() }
                    val nextTitle = if (
                        YtDlpEngine.isRawUrlPlaceholderTitle(current.title, current.url) &&
                        quick.title.isNotBlank()
                    ) {
                        quick.title
                    } else {
                        current.title
                    }
                    current.copy(title = nextTitle, thumbnailUrl = nextThumb)
                }
                persistQueue()
            }
        } else {
            null
        }

        try {
            val savedItems = YtDlpEngine.downloadTask(
                context = applicationContext,
                task = task,
                onFileSaved = { item ->
                    val count = savedCount.incrementAndGet()
                    val latestTask = DownloadStateHolder.tasks.value.firstOrNull { it.id == task.id } ?: task
                    recordSavedItem(latestTask, item)
                    if (task.mode == DownloadMode.PLAYLIST || task.directMediaUrls.size > 1) {
                        DownloadStateHolder.appendLog("Saved item #$count: ${item.fileName}")
                    }
                },
                onMetadataResolved = { resolvedTitle, resolvedThumb ->
                    DownloadStateHolder.updateTask(task.id) { current ->
                        val nextThumb = current.thumbnailUrl?.takeIf { it.isNotBlank() }
                            ?: resolvedThumb?.takeIf { it.isNotBlank() }
                        val nextTitle = if (
                            YtDlpEngine.isRawUrlPlaceholderTitle(current.title, current.url) &&
                            !resolvedTitle.isNullOrBlank()
                        ) {
                            resolvedTitle
                        } else {
                            current.title
                        }
                        current.copy(title = nextTitle, thumbnailUrl = nextThumb)
                    }
                    persistQueue()
                }
            ) { progress, eta, line ->
                val (sizeText, speedText) = YtDlpEngine.parseProgressMetrics(line)
                val plProgress = if (task.mode == DownloadMode.PLAYLIST) {
                    YtDlpEngine.parsePlaylistItemProgress(line)
                } else null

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
                            playlistIndex = plProgress?.first ?: current.playlistIndex,
                            playlistTotal = plProgress?.second ?: current.playlistTotal,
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
                        plProgress?.let { add("${it.first}/${it.second}") }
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
                val partialCount = savedCount.get()
                DownloadStateHolder.updateTask(task.id) {
                    it.copy(
                        status = TaskStatus.PAUSED,
                        speedText = "",
                        etaSeconds = -1L,
                        currentLine = if (partialCount > 0) "Paused ($partialCount saved in Library)" else it.currentLine
                    )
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

            val lastSaved = savedItems.last()
            val folderLabel = if (lastSaved.mimeType.startsWith("image/")) {
                "Pictures/RahabiDownloader"
            } else {
                "Downloads/RahabiDownloader"
            }
            val savedSummary = if (savedItems.size > 1) {
                "Saved ${savedItems.size} items to $folderLabel"
            } else {
                "Saved to $folderLabel: ${lastSaved.fileName}"
            }

            DownloadStateHolder.updateTask(task.id) {
                it.copy(
                    title = if (YtDlpEngine.isRawUrlPlaceholderTitle(it.title, it.url) && lastSaved.title.isNotBlank()) {
                        lastSaved.title
                    } else {
                        it.title
                    },
                    thumbnailUrl = it.thumbnailUrl?.takeIf { u -> u.isNotBlank() }
                        ?: YtDlpEngine.quickThumbnailUrlFor(it.url),
                    status = TaskStatus.COMPLETED,
                    progress = 100f,
                    etaSeconds = 0L,
                    speedText = "",
                    savedFileName = lastSaved.fileName,
                    savedUriString = lastSaved.uri.toString(),
                    savedMimeType = lastSaved.mimeType,
                    currentLine = savedSummary
                )
            }
            DownloadStateHolder.appendLog("Completed: $savedSummary")
            persistQueue()
            notifyResult(
                manager = notificationManager,
                title = "Download complete",
                text = if (savedItems.size > 1) "${savedItems.size} items saved" else lastSaved.fileName,
                savedItem = lastSaved
            )
        } catch (_: CancellationException) {
            if (pauseRequestedTaskId == task.id) {
                val partialCount = savedCount.get()
                DownloadStateHolder.updateTask(task.id) {
                    it.copy(
                        status = TaskStatus.PAUSED,
                        speedText = "",
                        etaSeconds = -1L,
                        currentLine = if (partialCount > 0) "Paused ($partialCount saved in Library)" else it.currentLine
                    )
                }
            } else if (cancelRequestedTaskId == task.id) {
                YtDlpEngine.cleanupTaskFiles(applicationContext, task.id)
                DownloadStateHolder.removeTask(task.id)
            }
            persistQueue()
        } catch (t: Throwable) {
            val partialCount = savedCount.get()
            when {
                pauseRequestedTaskId == task.id -> {
                    DownloadStateHolder.updateTask(task.id) {
                        it.copy(
                            status = TaskStatus.PAUSED,
                            speedText = "",
                            etaSeconds = -1L,
                            currentLine = if (partialCount > 0) "Paused ($partialCount saved in Library)" else it.currentLine
                        )
                    }
                    DownloadStateHolder.appendLog("Paused (resumable): ${task.title}")
                }
                cancelRequestedTaskId == task.id -> {
                    YtDlpEngine.cleanupTaskFiles(applicationContext, task.id)
                    DownloadStateHolder.removeTask(task.id)
                }
                else -> {
                    val isArabic = repo.loadSettings().language == com.rahabi.ytdownloader.model.AppLanguage.AR
                    val rawMsg = t.message ?: "Download failed"
                    val msg = YtDlpEngine.formatFriendlyError(rawMsg, task.platform, isArabic)
                    val displayMsg = if (partialCount > 0) "$msg ($partialCount saved in Library)" else msg
                    val willAutoRetry = repo.isAutoRetryOnReconnectEnabled() &&
                        task.autoRetryCount < MAX_AUTO_RETRIES &&
                        isNetworkRetryableError(rawMsg)
                    val retryNote = if (willAutoRetry) " · Will auto-retry on reconnect" else ""
                    DownloadStateHolder.updateTask(task.id) {
                        it.copy(
                            status = TaskStatus.FAILED,
                            speedText = "",
                            errorMessage = displayMsg,
                            currentLine = "$displayMsg$retryNote"
                        )
                    }
                    DownloadStateHolder.appendLog("ERROR: $displayMsg$retryNote")
                    notifyResult(notificationManager, "Download failed", "${task.title}: $displayMsg")
                }
            }
            persistQueue()
        } finally {
            metaBackfillJob?.cancel()
            currentTaskId = null
        }
    }

    // ------------------------------------------------------------------
    // Background Resumable App APK Update
    // ------------------------------------------------------------------

    private fun startAppUpdateDownload() {
        val update = DownloadStateHolder.appUpdateState.value.availableUpdate
        val initialNotif = buildAppUpdateNotification(
            versionName = update?.versionName ?: "",
            contentText = "Preparing app update...",
            progressPct = 0,
            indeterminate = true
        )
        ensureForegroundNotification(initialNotif)

        if (update == null) {
            onWorkerFinished()
            return
        }
        if (appUpdateRunning && appUpdateJob?.isActive == true) return

        if (isBlockedByWifiOnly()) {
            DownloadStateHolder.updateAppUpdateState {
                it.copy(
                    isDownloading = false,
                    isPaused = true,
                    errorMessage = "Wi-Fi Only mode is enabled. Connect to Wi-Fi or disable Wi-Fi Only in Settings."
                )
            }
            onWorkerFinished()
            return
        }

        appUpdatePauseRequested = false
        appUpdateCancelRequested = false
        appUpdateRunning = true
        acquireBackgroundLocks()

        val existingTempBytes = AppUpdater.findPendingTempBytes(applicationContext, update.versionName)
        val initialTotal = update.apkSizeBytes.coerceAtLeast(0L)
        val initialProgress = if (initialTotal > 0L) {
            (existingTempBytes.toFloat() / initialTotal.toFloat()).coerceIn(0f, 1f)
        } else 0f

        DownloadStateHolder.updateAppUpdateState {
            it.copy(
                isDownloading = true,
                isPaused = false,
                downloadProgress = initialProgress,
                downloadedBytes = existingTempBytes,
                totalBytes = initialTotal,
                downloadedApkFile = null,
                needsInstallPermission = false,
                errorMessage = null
            )
        }

        val notificationManager = getSystemService(NotificationManager::class.java)

        appUpdateJob = serviceScope.launch {
            try {
                val apkFile = AppUpdater.downloadUpdateApk(applicationContext, update) { downloaded, total ->
                    val fraction = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    DownloadStateHolder.updateAppUpdateState {
                        it.copy(
                            isDownloading = true,
                            isPaused = false,
                            downloadProgress = fraction,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastAppUpdateNotifMs >= 500L) {
                        lastAppUpdateNotifMs = now
                        val pct = (fraction * 100f).toInt().coerceIn(0, 100)
                        val detail = buildString {
                            append("$pct%")
                            if (total > 0L) {
                                append(" · ${formatSizeShort(downloaded)} / ${formatSizeShort(total)}")
                            } else if (downloaded > 0L) {
                                append(" · ${formatSizeShort(downloaded)}")
                            }
                        }
                        notificationManager?.notify(
                            if (queueRunning) NOTIF_APP_UPDATE_ID else NOTIF_PROGRESS_ID,
                            buildAppUpdateNotification(
                                versionName = update.versionName,
                                contentText = detail,
                                progressPct = pct,
                                indeterminate = total <= 0L
                            )
                        )
                    }
                }

                if (appUpdateCancelRequested) {
                    AppUpdater.clearPendingTempApk(applicationContext, update.versionName)
                    runCatching { apkFile.delete() }
                    return@launch
                }

                val canInstall = AppUpdater.canInstallPackages(applicationContext)
                DownloadStateHolder.updateAppUpdateState {
                    it.copy(
                        isDownloading = false,
                        isPaused = false,
                        downloadProgress = 1f,
                        downloadedBytes = apkFile.length(),
                        totalBytes = apkFile.length(),
                        downloadedApkFile = apkFile,
                        needsInstallPermission = !canInstall,
                        errorMessage = null
                    )
                }
                notificationManager?.cancel(NOTIF_APP_UPDATE_ID)
                notifyUpdateReady(notificationManager, update, apkFile)
            } catch (_: CancellationException) {
                when {
                    appUpdateCancelRequested -> {
                        AppUpdater.clearPendingTempApk(applicationContext, update.versionName)
                        DownloadStateHolder.updateAppUpdateState {
                            it.copy(
                                isDownloading = false,
                                isPaused = false,
                                downloadProgress = 0f,
                                downloadedBytes = 0L,
                                downloadedApkFile = null,
                                errorMessage = null
                            )
                        }
                    }
                    appUpdatePauseRequested -> {
                        DownloadStateHolder.updateAppUpdateState {
                            it.copy(
                                isDownloading = false,
                                isPaused = true,
                                errorMessage = null
                            )
                        }
                    }
                }
                notificationManager?.cancel(NOTIF_APP_UPDATE_ID)
            } catch (t: Throwable) {
                DownloadStateHolder.updateAppUpdateState {
                    it.copy(
                        isDownloading = false,
                        isPaused = true,
                        errorMessage = t.message ?: "Update download interrupted"
                    )
                }
                notificationManager?.cancel(NOTIF_APP_UPDATE_ID)
            } finally {
                appUpdateRunning = false
                onWorkerFinished()
            }
        }
    }

    private fun pauseAppUpdateDownload() {
        appUpdatePauseRequested = true
        appUpdateJob?.cancel()
        DownloadStateHolder.updateAppUpdateState {
            it.copy(isDownloading = false, isPaused = true, errorMessage = null)
        }
        getSystemService(NotificationManager::class.java)?.cancel(NOTIF_APP_UPDATE_ID)
    }

    private fun cancelAppUpdateDownload() {
        val version = DownloadStateHolder.appUpdateState.value.availableUpdate?.versionName
        appUpdateCancelRequested = true
        appUpdateJob?.cancel()
        if (!version.isNullOrBlank()) {
            AppUpdater.clearPendingTempApk(applicationContext, version)
        }
        DownloadStateHolder.updateAppUpdateState {
            it.copy(
                isDownloading = false,
                isPaused = false,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                downloadedApkFile = null,
                errorMessage = null
            )
        }
        getSystemService(NotificationManager::class.java)?.cancel(NOTIF_APP_UPDATE_ID)
    }

    // ------------------------------------------------------------------
    // Background yt-dlp Engine Update
    // ------------------------------------------------------------------

    private fun startEngineUpdate(silent: Boolean, retryPreview: Boolean) {
        val notif = buildEngineUpdateNotification()
        ensureForegroundNotification(notif)

        if (engineUpdateRunning && engineUpdateJob?.isActive == true) return

        if (isBlockedByWifiOnly()) {
            if (!silent) {
                DownloadStateHolder.tryEmitEngineUpdateEvent(
                    EngineUpdateEvent(
                        status = null,
                        errorMessage = "Wi-Fi Only mode is enabled. Connect to Wi-Fi or disable Wi-Fi Only in Settings.",
                        silent = false,
                        retryPreviewOnSuccess = false
                    )
                )
            }
            onWorkerFinished()
            return
        }

        engineUpdateRunning = true
        DownloadStateHolder.setUpdatingEngine(true)
        acquireBackgroundLocks()

        val channel = repo.loadYtDlpChannel()
        engineUpdateJob = serviceScope.launch {
            try {
                val status = YtDlpEngine.updateEngine(applicationContext, channel)
                repo.saveLastEngineUpdateMs(System.currentTimeMillis())
                DownloadStateHolder.appendLog("yt-dlp engine update ($channel): $status")
                DownloadStateHolder.tryEmitEngineUpdateEvent(
                    EngineUpdateEvent(
                        status = status,
                        errorMessage = null,
                        silent = silent,
                        retryPreviewOnSuccess = retryPreview
                    )
                )
            } catch (t: Throwable) {
                DownloadStateHolder.appendLog("yt-dlp engine update failed: ${t.message}")
                DownloadStateHolder.tryEmitEngineUpdateEvent(
                    EngineUpdateEvent(
                        status = null,
                        errorMessage = t.message ?: "Engine update failed",
                        silent = silent,
                        retryPreviewOnSuccess = false
                    )
                )
            } finally {
                DownloadStateHolder.setUpdatingEngine(false)
                engineUpdateRunning = false
                onWorkerFinished()
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers & Notifications
    // ------------------------------------------------------------------

    private fun recordSavedItem(task: DownloadTask, item: SavedMediaResult) {
        val entry = HistoryEntry(
            id = UUID.randomUUID().toString(),
            title = item.title,
            fileName = item.fileName,
            uriString = item.uri.toString(),
            mimeType = item.mimeType,
            mode = task.mode,
            timestampMillis = System.currentTimeMillis(),
            thumbnailUrl = task.thumbnailUrl?.takeIf { it.isNotBlank() }
                ?: YtDlpEngine.quickThumbnailUrlFor(task.url),
            qualityLabel = task.qualityLabel,
            fileSizeBytes = item.fileSizeBytes,
            durationSeconds = task.durationSeconds,
            sourceUrl = task.url
        )
        repo.prependHistory(entry)
        DownloadStateHolder.tryEmitHistory(entry)
    }

    private fun persistQueue() {
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
    }

    private fun formatSizeShort(bytes: Long): String {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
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

    private fun buildAppUpdateNotification(
        versionName: String,
        contentText: String,
        progressPct: Int,
        indeterminate: Boolean
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_UPDATE_DIALOG, true)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, DownloadService::class.java).apply {
                action = ACTION_PAUSE_APP_UPDATE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            12,
            Intent(this, DownloadService::class.java).apply {
                action = ACTION_CANCEL_APP_UPDATE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (versionName.isNotBlank()) {
            "Downloading Update v$versionName"
        } else {
            "Downloading App Update"
        }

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

    private fun buildEngineUpdateNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            14,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, RahabiYtApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Updating download engine in background...")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setProgress(100, 0, true)
            .build()
    }

    private fun notifyUpdateReady(
        manager: NotificationManager?,
        update: AppUpdateInfo,
        apkFile: File
    ) {
        val openIntent = PendingIntent.getActivity(
            this,
            15,
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_UPDATE_DIALOG, true)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, RahabiYtApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Update v${update.versionName} Ready")
            .setContentText("Tap to install (${formatSizeShort(apkFile.length())})")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        manager?.notify(NOTIF_UPDATE_READY_ID, notif)
    }

    private fun notifyResult(
        manager: NotificationManager?,
        title: String,
        text: String,
        savedItem: SavedMediaResult? = null
    ) {
        val notifId = NOTIF_RESULT_ID + (System.currentTimeMillis() % 1000).toInt()
        val openAppIntent = PendingIntent.getActivity(
            this,
            3,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, RahabiYtApp.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)

        if (savedItem != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(savedItem.uri, savedItem.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openMediaPi = PendingIntent.getActivity(
                this,
                2000 + notifId,
                viewIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val shareIntent = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = savedItem.mimeType
                    putExtra(Intent.EXTRA_STREAM, savedItem.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                savedItem.title
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val shareMediaPi = PendingIntent.getActivity(
                this,
                3000 + notifId,
                shareIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_play, "Open", openMediaPi)
            builder.addAction(android.R.drawable.ic_menu_share, "Share", shareMediaPi)
        }

        manager?.notify(notifId, builder.build())
    }

    override fun onDestroy() {
        unregisterNetworkRetryCallback()
        releaseBackgroundLocks()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val MAX_AUTO_RETRIES = 3

        fun isNetworkRetryableError(message: String?): Boolean {
            val lower = message?.lowercase(Locale.US) ?: return false
            val keywords = listOf(
                "unable to resolve host",
                "timed out",
                "timeout",
                "connection reset",
                "connection aborted",
                "network is unreachable",
                "ssl",
                "eof",
                "incomplete read",
                "temporary failure",
                "no address associated",
                "failed to connect",
                "socketexception"
            )
            return keywords.any { lower.contains(it) }
        }
        const val ACTION_PROCESS_QUEUE = "com.rahabi.ytdownloader.action.PROCESS_QUEUE"
        const val ACTION_PAUSE_TASK = "com.rahabi.ytdownloader.action.PAUSE_TASK"
        const val ACTION_PAUSE_ALL = "com.rahabi.ytdownloader.action.PAUSE_ALL"
        const val ACTION_CANCEL_TASK = "com.rahabi.ytdownloader.action.CANCEL_TASK"
        const val ACTION_DOWNLOAD_APP_UPDATE = "com.rahabi.ytdownloader.action.DOWNLOAD_APP_UPDATE"
        const val ACTION_PAUSE_APP_UPDATE = "com.rahabi.ytdownloader.action.PAUSE_APP_UPDATE"
        const val ACTION_CANCEL_APP_UPDATE = "com.rahabi.ytdownloader.action.CANCEL_APP_UPDATE"
        const val ACTION_UPDATE_ENGINE = "com.rahabi.ytdownloader.action.UPDATE_ENGINE"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_SILENT = "extra_silent"
        const val EXTRA_RETRY_PREVIEW = "extra_retry_preview"
        const val EXTRA_OPEN_UPDATE_DIALOG = "extra_open_update_dialog"

        private const val NOTIF_PROGRESS_ID = 1001
        private const val NOTIF_RESULT_ID = 1002
        private const val NOTIF_APP_UPDATE_ID = 1003
        private const val NOTIF_UPDATE_READY_ID = 1004

        private fun startForegroundCompat(context: Context, intent: Intent) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun processQueue(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PROCESS_QUEUE
            }
            startForegroundCompat(context, intent)
        }

        fun pauseTask(context: Context, taskId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PAUSE_TASK
                putExtra(EXTRA_TASK_ID, taskId)
            }
            context.startService(intent)
        }

        fun pauseAll(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PAUSE_ALL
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

        fun startAppUpdateDownload(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_DOWNLOAD_APP_UPDATE
            }
            startForegroundCompat(context, intent)
        }

        fun pauseAppUpdateDownload(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PAUSE_APP_UPDATE
            }
            context.startService(intent)
        }

        fun cancelAppUpdateDownload(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL_APP_UPDATE
            }
            context.startService(intent)
        }

        fun startEngineUpdate(context: Context, silent: Boolean = false, retryPreview: Boolean = false) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_UPDATE_ENGINE
                putExtra(EXTRA_SILENT, silent)
                putExtra(EXTRA_RETRY_PREVIEW, retryPreview)
            }
            startForegroundCompat(context, intent)
        }
    }
}
