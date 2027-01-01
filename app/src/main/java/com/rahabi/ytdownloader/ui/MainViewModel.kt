package com.rahabi.ytdownloader.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rahabi.ytdownloader.BuildConfig
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.engine.AppUpdater
import com.rahabi.ytdownloader.engine.BackupManager
import com.rahabi.ytdownloader.engine.CookieStore
import com.rahabi.ytdownloader.engine.LocalMediaProcessor
import com.rahabi.ytdownloader.engine.LocalToolAction
import com.rahabi.ytdownloader.engine.WhatsAppStatusStore
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.FilenameTemplate
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.LinkedAccountStatus
import com.rahabi.ytdownloader.model.PlaylistEntryItem
import com.rahabi.ytdownloader.model.PlaylistSummary
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.SpeedLimitOption
import com.rahabi.ytdownloader.model.SubtitleLanguageMode
import com.rahabi.ytdownloader.model.TaskStatus
import com.rahabi.ytdownloader.model.ThemeMode
import com.rahabi.ytdownloader.model.VideoPreview
import com.rahabi.ytdownloader.model.WhatsAppSource
import com.rahabi.ytdownloader.model.WhatsAppStatusFilter
import com.rahabi.ytdownloader.model.WhatsAppStatusItem
import com.rahabi.ytdownloader.model.YtDlpChannel
import com.rahabi.ytdownloader.service.AppUpdateUiState
import com.rahabi.ytdownloader.service.DownloadService
import com.rahabi.ytdownloader.service.DownloadStateHolder
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class DuplicateMatch(
    val inQueue: Boolean,
    val historyEntry: HistoryEntry?
)

data class WhatsAppStatusUiState(
    val selectedSource: WhatsAppSource = WhatsAppSource.WHATSAPP,
    val filter: WhatsAppStatusFilter = WhatsAppStatusFilter.ALL,
    val hasPermission: Boolean = false,
    val isLoading: Boolean = false,
    val items: List<WhatsAppStatusItem> = emptyList(),
    val savingIds: Set<String> = emptySet(),
    val isSavingAll: Boolean = false,
    val selectedIds: Set<String> = emptySet()
) {
    val visibleItems: List<WhatsAppStatusItem>
        get() = when (filter) {
            WhatsAppStatusFilter.ALL -> items
            WhatsAppStatusFilter.IMAGES -> items.filterNot { it.isVideo }
            WhatsAppStatusFilter.VIDEOS -> items.filter { it.isVideo }
        }

    val isSelectionMode: Boolean
        get() = selectedIds.isNotEmpty()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SettingsRepository(application)

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _settings = MutableStateFlow(repo.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _history = MutableStateFlow(repo.loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _urlError = MutableStateFlow<String?>(null)
    val urlError: StateFlow<String?> = _urlError.asStateFlow()

    private val _customFileNameInput = MutableStateFlow("")
    val customFileNameInput: StateFlow<String> = _customFileNameInput.asStateFlow()

    private val _clipStartInput = MutableStateFlow("")
    val clipStartInput: StateFlow<String> = _clipStartInput.asStateFlow()

    private val _clipEndInput = MutableStateFlow("")
    val clipEndInput: StateFlow<String> = _clipEndInput.asStateFlow()

    private val _duplicateMatch = MutableStateFlow<DuplicateMatch?>(null)
    val duplicateMatch: StateFlow<DuplicateMatch?> = _duplicateMatch.asStateFlow()

    private val _isSavingThumbnail = MutableStateFlow(false)
    val isSavingThumbnail: StateFlow<Boolean> = _isSavingThumbnail.asStateFlow()

    private val _splitByChapters = MutableStateFlow(false)
    val splitByChapters: StateFlow<Boolean> = _splitByChapters.asStateFlow()

    private val _subtitlesOnly = MutableStateFlow(false)
    val subtitlesOnly: StateFlow<Boolean> = _subtitlesOnly.asStateFlow()

    private val _isProcessingLocalTool = MutableStateFlow(false)
    val isProcessingLocalTool: StateFlow<Boolean> = _isProcessingLocalTool.asStateFlow()

    private val _localToolMessage = MutableStateFlow<String?>(null)
    val localToolMessage: StateFlow<String?> = _localToolMessage.asStateFlow()

    private val _preview = MutableStateFlow<VideoPreview?>(null)
    val preview: StateFlow<VideoPreview?> = _preview.asStateFlow()

    private val _selectedOptionId = MutableStateFlow<String?>(null)
    val selectedOptionId: StateFlow<String?> = _selectedOptionId.asStateFlow()

    private val _isLoadingPreview = MutableStateFlow(false)
    val isLoadingPreview: StateFlow<Boolean> = _isLoadingPreview.asStateFlow()

    private val _isLoadingSizes = MutableStateFlow(false)
    val isLoadingSizes: StateFlow<Boolean> = _isLoadingSizes.asStateFlow()

    private val _isExpandingPlaylist = MutableStateFlow(false)
    val isExpandingPlaylist: StateFlow<Boolean> = _isExpandingPlaylist.asStateFlow()

    private val _playlistEntries = MutableStateFlow<List<PlaylistEntryItem>>(emptyList())
    val playlistEntries: StateFlow<List<PlaylistEntryItem>> = _playlistEntries.asStateFlow()

    private val _selectedPlaylistIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPlaylistIds: StateFlow<Set<String>> = _selectedPlaylistIds.asStateFlow()

    private val _previewError = MutableStateFlow<String?>(null)
    val previewError: StateFlow<String?> = _previewError.asStateFlow()

    val isUpdatingEngine: StateFlow<Boolean> = DownloadStateHolder.isUpdatingEngine
    val updateState: StateFlow<AppUpdateUiState> = DownloadStateHolder.appUpdateState

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _linkedAccounts = MutableStateFlow(CookieStore.getLinkedStatuses(application))
    val linkedAccounts: StateFlow<List<LinkedAccountStatus>> = _linkedAccounts.asStateFlow()

    private val _whatsAppState = MutableStateFlow(
        WhatsAppStatusUiState(
            hasPermission = WhatsAppStatusStore.hasValidPermission(
                application,
                WhatsAppSource.WHATSAPP,
                repo
            )
        )
    )
    val whatsAppState: StateFlow<WhatsAppStatusUiState> = _whatsAppState.asStateFlow()

    val tasks: StateFlow<List<DownloadTask>> = DownloadStateHolder.tasks
    val logs: StateFlow<List<String>> = DownloadStateHolder.logs

    private var previewJob: Job? = null

    init {
        DownloadStateHolder.hydrateTasks(repo.loadPendingTasks())
        AppUpdater.cleanupInstalledUpdates(getApplication(), BuildConfig.VERSION_NAME)
        refreshCacheSize()

        viewModelScope.launch {
            DownloadStateHolder.engineUpdateEvents.collect { event ->
                val strings = stringsFor(_settings.value.language)
                if (event.errorMessage != null) {
                    if (!event.silent) {
                        _bannerMessage.value = "${strings.engineUpdateFailed} (${event.errorMessage})"
                    }
                } else {
                    val msg = when (event.status) {
                        YoutubeDL.UpdateStatus.DONE -> strings.engineUpdated
                        YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE, null -> strings.engineUpToDate
                    }
                    if (event.status == YoutubeDL.UpdateStatus.DONE) {
                        YtDlpEngine.clearPreviewCache()
                        _bannerMessage.value = msg
                    } else if (!event.silent) {
                        _bannerMessage.value = msg
                    }
                    if (event.retryPreviewOnSuccess && _urlInput.value.isNotBlank()) {
                        fetchPreview()
                    }
                }
            }
        }

        viewModelScope.launch {
            runCatching { YtDlpEngine.ensureInitialized(getApplication()) }
                .onSuccess {
                    if (_settings.value.autoUpdateEngine) {
                        val twentyFourHoursMs = 24L * 60L * 60L * 1000L
                        if (System.currentTimeMillis() - repo.loadLastEngineUpdateMs() >= twentyFourHoursMs) {
                            updateYtDlp(silent = true)
                        }
                    }
                }
        }
        viewModelScope.launch {
            DownloadStateHolder.completedHistory.collect { newItem ->
                _history.update { current ->
                    if (current.any { it.id == newItem.id }) current else listOf(newItem) + current
                }
            }
        }
        if (_settings.value.autoCheckAppUpdates) {
            val twelveHoursMs = 12L * 60L * 60L * 1000L
            if (System.currentTimeMillis() - repo.loadLastUpdateCheckMs() >= twelveHoursMs) {
                checkForAppUpdate(manual = false)
            }
        }
    }

    fun onUrlChange(value: String) {
        _urlInput.value = value
        _urlError.value = null
        val allUrls = YtDlpEngine.extractAllUrls(value)
        val extracted = allUrls.firstOrNull()
        if (allUrls.size == 1 && extracted != null && YtDlpEngine.isPurePlaylistUrl(extracted) &&
            _settings.value.defaultMode != DownloadMode.PLAYLIST
        ) {
            updateSettings { it.copy(defaultMode = DownloadMode.PLAYLIST) }
        }
        if (_preview.value != null && (allUrls.size != 1 || extracted != _preview.value?.url)) {
            previewJob?.cancel()
            _preview.value = null
            _selectedOptionId.value = null
            _playlistEntries.value = emptyList()
            _selectedPlaylistIds.value = emptySet()
            _previewError.value = null
            _isLoadingPreview.value = false
            _isLoadingSizes.value = false
            _customFileNameInput.value = ""
            _clipStartInput.value = ""
            _clipEndInput.value = ""
        }
        refreshDuplicateMatch(value)
    }

    fun onCustomFileNameChange(value: String) {
        _customFileNameInput.value = value
    }

    fun onClipStartChange(value: String) {
        _clipStartInput.value = value
        _urlError.value = null
    }

    fun onClipEndChange(value: String) {
        _clipEndInput.value = value
        _urlError.value = null
    }

    private fun refreshDuplicateMatch(rawInput: String) {
        val allUrls = YtDlpEngine.extractAllUrls(rawInput)
        if (allUrls.size != 1) {
            _duplicateMatch.value = null
            return
        }
        val target = normalizeUrlForCompare(allUrls.first())
        val inQueue = DownloadStateHolder.tasks.value.any {
            it.status != TaskStatus.CANCELLED && normalizeUrlForCompare(it.url) == target
        }
        val histEntry = _history.value.firstOrNull { entry ->
            !entry.sourceUrl.isNullOrBlank() && normalizeUrlForCompare(entry.sourceUrl) == target
        }
        _duplicateMatch.value = if (inQueue || histEntry != null) {
            DuplicateMatch(inQueue = inQueue, historyEntry = histEntry)
        } else {
            null
        }
    }

    private fun normalizeUrlForCompare(raw: String): String =
        raw.trim().trimEnd('/').lowercase()

    fun applySharedText(rawText: String?) {
        if (rawText.isNullOrBlank()) return
        val allUrls = YtDlpEngine.extractAllUrls(rawText)
        if (allUrls.size > 1) {
            _urlInput.value = allUrls.joinToString("\n")
            _urlError.value = null
            _preview.value = null
            _duplicateMatch.value = null
            return
        }
        val extracted = allUrls.firstOrNull() ?: rawText.trim()
        _urlInput.value = extracted
        _urlError.value = null
        _customFileNameInput.value = ""
        _clipStartInput.value = ""
        _clipEndInput.value = ""
        if (YtDlpEngine.isPurePlaylistUrl(extracted) &&
            _settings.value.defaultMode != DownloadMode.PLAYLIST
        ) {
            updateSettings { it.copy(defaultMode = DownloadMode.PLAYLIST) }
        }
        refreshDuplicateMatch(extracted)
        fetchPreview()
    }

    fun fetchPreview() {
        val strings = stringsFor(_settings.value.language)
        val extracted = YtDlpEngine.extractFirstUrl(_urlInput.value)
        if (extracted == null) {
            _urlError.value = strings.invalidUrl
            return
        }

        previewJob?.cancel()
        _previewError.value = null

        val isPlaylistTarget = YtDlpEngine.isPurePlaylistUrl(extracted) ||
            (_settings.value.defaultMode == DownloadMode.PLAYLIST && YtDlpEngine.hasPlaylistParam(extracted))

        if (isPlaylistTarget) {
            _preview.value = null
            _selectedOptionId.value = null
            _playlistEntries.value = emptyList()
            _selectedPlaylistIds.value = emptySet()
            _isLoadingPreview.value = true
            _isLoadingSizes.value = false

            previewJob = viewModelScope.launch {
                runCatching {
                    YtDlpEngine.fetchPlaylistEntries(getApplication(), extracted)
                }.onSuccess { pl ->
                    _playlistEntries.value = pl.entries
                    _selectedPlaylistIds.value = pl.entries.map { it.id }.toSet()
                    _preview.value = VideoPreview(
                        url = extracted,
                        title = pl.title,
                        uploader = "${pl.entries.size} ${strings.videosCountLabel}",
                        durationSeconds = 0L,
                        thumbnailUrl = pl.entries.firstOrNull()?.thumbnailUrl,
                        options = emptyList(),
                        playlistItemCount = pl.entries.size
                    )
                    _previewError.value = null
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _previewError.value = err.localizedMessage ?: "Failed to fetch playlist info"
                }
                _isLoadingPreview.value = false
                _isLoadingSizes.value = false
            }
            return
        }

        YtDlpEngine.getCachedPreview(extracted)?.let { cached ->
            _preview.value = cached
            _selectedOptionId.value = pickDefaultOption(cached, _settings.value)?.id
            _isLoadingPreview.value = false
            _isLoadingSizes.value = false
            return
        }

        _preview.value = null
        _selectedOptionId.value = null
        _isLoadingPreview.value = true
        _isLoadingSizes.value = true

        previewJob = viewModelScope.launch {
            var fullLoaded = false
            val quickJob = launch {
                val quick = YtDlpEngine.fetchQuickOEmbedPreview(extracted)
                if (quick != null && !fullLoaded) {
                    _preview.value = quick
                    _isLoadingPreview.value = false
                }
            }

            runCatching {
                YtDlpEngine.fetchVideoMetadata(getApplication(), extracted)
            }.onSuccess { info ->
                fullLoaded = true
                quickJob.cancel()
                _preview.value = info
                _selectedOptionId.value = pickDefaultOption(info, _settings.value)?.id
                _previewError.value = null
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val rawErr = err.localizedMessage ?: err.message ?: "Failed to fetch info"
                val platform = YtDlpEngine.detectPlatform(extracted)
                val isArabic = _settings.value.language == AppLanguage.AR
                _previewError.value = if (YtDlpEngine.isNoVideoPostError(rawErr)) {
                    strings.noVideoPhotoPostHint
                } else {
                    YtDlpEngine.formatFriendlyError(rawErr, platform, isArabic)
                }
            }
            _isLoadingPreview.value = false
            _isLoadingSizes.value = false
        }
    }

    fun selectQualityOption(option: QualityOption) {
        _selectedOptionId.value = option.id
        if (option.isAudioOnly) {
            setMode(DownloadMode.AUDIO_MP3)
        } else if (_settings.value.defaultMode == DownloadMode.AUDIO_MP3) {
            setMode(DownloadMode.SINGLE_VIDEO)
        }
    }

    fun setMode(mode: DownloadMode) {
        updateSettings { it.copy(defaultMode = mode) }
        val info = _preview.value ?: return
        if (mode == DownloadMode.AUDIO_MP3) {
            _selectedOptionId.value = info.options.firstOrNull { it.isAudioOnly }?.id
        } else if (_selectedOptionId.value == "audio_mp3" || _selectedOptionId.value == null) {
            _selectedOptionId.value = pickDefaultOption(info, _settings.value)?.id
        }
    }

    fun setQuality(quality: QualityPreset) {
        updateSettings { it.copy(defaultQuality = quality) }
        val info = _preview.value ?: return
        if (_settings.value.defaultMode != DownloadMode.AUDIO_MP3 && info.options.isNotEmpty()) {
            _selectedOptionId.value = pickDefaultOption(info, _settings.value)?.id
        }
    }

    fun setAudioBitrate(bitrate: AudioBitrate) {
        updateSettings { it.copy(audioBitrate = bitrate) }
    }

    fun togglePlaylistEntry(entryId: String) {
        _selectedPlaylistIds.update { current ->
            if (entryId in current) current - entryId else current + entryId
        }
    }

    fun selectAllPlaylistEntries() {
        _selectedPlaylistIds.value = _playlistEntries.value.map { it.id }.toSet()
    }

    fun deselectAllPlaylistEntries() {
        _selectedPlaylistIds.value = emptySet()
    }

    fun setIncludeSubtitles(enabled: Boolean) {
        updateSettings { it.copy(includeSubtitles = enabled) }
    }

    fun toggleLanguage() {
        updateSettings {
            it.copy(language = if (it.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR)
        }
    }

    fun toggleTheme(currentlyDark: Boolean = _settings.value.darkTheme) {
        updateSettings {
            val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
            it.copy(darkTheme = nextMode != ThemeMode.LIGHT, themeMode = nextMode)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(darkTheme = mode != ThemeMode.LIGHT, themeMode = mode) }
    }

    fun setAudioFormat(format: AudioFormat) {
        updateSettings { it.copy(audioFormat = format) }
    }

    fun setSubtitleLangMode(mode: SubtitleLanguageMode) {
        updateSettings { it.copy(subtitleLangMode = mode) }
    }

    fun setSpeedLimit(limit: SpeedLimitOption) {
        updateSettings { it.copy(speedLimit = limit) }
    }

    fun setFilenameTemplate(template: FilenameTemplate) {
        updateSettings { it.copy(filenameTemplate = template) }
    }

    fun setAutoRetryOnReconnect(enabled: Boolean) {
        updateSettings { it.copy(autoRetryOnReconnect = enabled) }
    }

    fun setWaAutoSaveStatuses(enabled: Boolean) {
        updateSettings { it.copy(waAutoSaveStatuses = enabled) }
    }

    fun setSplitByChapters(enabled: Boolean) {
        _splitByChapters.value = enabled
        if (enabled) _subtitlesOnly.value = false
    }

    fun setSubtitlesOnly(enabled: Boolean) {
        _subtitlesOnly.value = enabled
        if (enabled) _splitByChapters.value = false
    }

    fun setCustomSaveFolder(treeUri: Uri?) {
        val strings = stringsFor(_settings.value.language)
        if (treeUri == null) return
        val app = getApplication<Application>()
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            app.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        updateSettings { it.copy(customSaveTreeUri = treeUri.toString()) }
        _bannerMessage.value = strings.customFolderSetToast
    }

    fun clearCustomSaveFolder() {
        val strings = stringsFor(_settings.value.language)
        updateSettings { it.copy(customSaveTreeUri = null) }
        _bannerMessage.value = strings.customFolderResetToast
    }

    fun exportBackup(destinationUri: Uri?) {
        if (destinationUri == null) return
        val strings = stringsFor(_settings.value.language)
        val app = getApplication<Application>()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = BackupManager.serialize(_settings.value, _history.value)
                    app.contentResolver.openOutputStream(destinationUri, "wt")?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Could not open output stream")
                }
            }
            _bannerMessage.value = if (result.isSuccess) {
                strings.backupExportedToast
            } else {
                "${strings.backupFailedToast} (${result.exceptionOrNull()?.localizedMessage ?: "error"})"
            }
        }
    }

    fun importBackup(sourceUri: Uri?) {
        if (sourceUri == null) return
        val strings = stringsFor(_settings.value.language)
        val app = getApplication<Application>()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = app.contentResolver.openInputStream(sourceUri)?.use { inp ->
                        inp.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("Could not read file")
                    BackupManager.deserialize(text, _settings.value)
                }
            }
            result.onSuccess { payload ->
                updateSettings { payload.settings }
                if (payload.history.isNotEmpty()) {
                    _history.value = payload.history
                    repo.saveHistory(payload.history)
                }
                _bannerMessage.value = strings.backupImportedToast
            }.onFailure { err ->
                _bannerMessage.value = "${strings.backupFailedToast} (${err.localizedMessage ?: "error"})"
            }
        }
    }

    fun clearLocalToolMessage() {
        _localToolMessage.value = null
    }

    fun runLocalMediaTool(
        sourceUri: Uri,
        action: LocalToolAction,
        audioFormat: AudioFormat,
        audioBitrate: AudioBitrate,
        startSec: Long?,
        endSec: Long?,
        customName: String?,
        onDone: () -> Unit = {}
    ) {
        if (_isProcessingLocalTool.value) return
        val strings = stringsFor(_settings.value.language)
        _isProcessingLocalTool.value = true
        _localToolMessage.value = strings.localToolsProcessing
        viewModelScope.launch {
            val res = runCatching {
                LocalMediaProcessor.processLocalUri(
                    context = getApplication(),
                    sourceUri = sourceUri,
                    action = action,
                    audioFormat = audioFormat,
                    audioBitrate = audioBitrate,
                    startSec = startSec,
                    endSec = endSec,
                    customName = customName
                )
            }
            _isProcessingLocalTool.value = false
            res.onSuccess { saved ->
                val entry = HistoryEntry(
                    id = UUID.randomUUID().toString(),
                    title = saved.title,
                    fileName = saved.fileName,
                    uriString = saved.uri.toString(),
                    mimeType = saved.mimeType,
                    mode = if (action == LocalToolAction.EXTRACT_AUDIO) DownloadMode.AUDIO_MP3 else DownloadMode.SINGLE_VIDEO,
                    timestampMillis = System.currentTimeMillis(),
                    qualityLabel = when (action) {
                        LocalToolAction.EXTRACT_AUDIO -> "${audioFormat.label} · ${audioBitrate.label}"
                        LocalToolAction.COMPRESS_720P -> "720p"
                        LocalToolAction.COMPRESS_480P -> "480p"
                    },
                    fileSizeBytes = saved.fileSizeBytes
                )
                repo.prependHistory(entry)
                _history.update { current ->
                    if (current.any { it.id == entry.id }) current else listOf(entry) + current
                }
                _localToolMessage.value = null
                _bannerMessage.value = "${strings.localToolsDoneToast} (${saved.fileName})"
                onDone()
            }.onFailure { err ->
                val msg = "${strings.localToolsFailedToast} (${err.localizedMessage ?: "error"})"
                _localToolMessage.value = msg
                _bannerMessage.value = msg
            }
        }
    }

    fun setUseCookies(enabled: Boolean) {
        updateSettings { it.copy(useCookies = enabled) }
        YtDlpEngine.clearPreviewCache()
    }

    fun setYtDlpChannel(channel: YtDlpChannel) {
        updateSettings { it.copy(ytDlpChannel = channel) }
    }

    fun setAutoUpdateEngine(enabled: Boolean) {
        updateSettings { it.copy(autoUpdateEngine = enabled) }
    }

    fun setAutoCheckAppUpdates(enabled: Boolean) {
        updateSettings { it.copy(autoCheckAppUpdates = enabled) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        updateSettings { it.copy(wifiOnlyDownloads = enabled) }
    }

    fun setClipboardAutoDetect(enabled: Boolean) {
        updateSettings { it.copy(clipboardAutoDetect = enabled) }
    }

    fun setSponsorBlockEnabled(enabled: Boolean) {
        updateSettings { it.copy(sponsorBlockEnabled = enabled) }
    }

    fun showBannerMessage(message: String) {
        _bannerMessage.value = message
    }

    fun savePreviewThumbnail() {
        val currentPreview = _preview.value ?: return
        val thumbUrl = currentPreview.thumbnailUrl?.takeIf { it.isNotBlank() } ?: return
        if (_isSavingThumbnail.value) return
        val strings = stringsFor(_settings.value.language)
        _isSavingThumbnail.value = true
        viewModelScope.launch {
            val result = runCatching {
                YtDlpEngine.downloadThumbnailToGallery(
                    context = getApplication(),
                    thumbnailUrl = thumbUrl,
                    title = YtDlpEngine.sanitizeCustomFileName(_customFileNameInput.value) ?: currentPreview.title
                )
            }
            result.onSuccess { saved ->
                val entry = HistoryEntry(
                    id = UUID.randomUUID().toString(),
                    title = saved.title,
                    fileName = saved.fileName,
                    uriString = saved.uri.toString(),
                    mimeType = saved.mimeType,
                    mode = DownloadMode.SINGLE_VIDEO,
                    timestampMillis = System.currentTimeMillis(),
                    thumbnailUrl = thumbUrl,
                    qualityLabel = strings.saveThumbnailBtn,
                    fileSizeBytes = saved.fileSizeBytes,
                    durationSeconds = 0L,
                    sourceUrl = currentPreview.url
                )
                repo.prependHistory(entry)
                _history.update { current ->
                    if (current.any { it.id == entry.id }) current else listOf(entry) + current
                }
                _bannerMessage.value = strings.thumbnailSavedToast
            }.onFailure { err ->
                _bannerMessage.value = "${strings.thumbnailSaveFailedToast} (${err.localizedMessage ?: "error"})"
            }
            _isSavingThumbnail.value = false
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            _cacheSizeBytes.value = YtDlpEngine.calculateCacheSizeBytes(getApplication())
        }
    }

    fun clearAppCache() {
        val strings = stringsFor(_settings.value.language)
        val activeTaskIds = DownloadStateHolder.tasks.value
            .filter { it.isRunning || it.status == TaskStatus.QUEUED || it.status == TaskStatus.PAUSED }
            .map { it.id }
            .toSet()
        viewModelScope.launch(Dispatchers.IO) {
            val freed = YtDlpEngine.clearCachesAndTempFiles(getApplication(), activeTaskIds)
            val remaining = YtDlpEngine.calculateCacheSizeBytes(getApplication())
            _cacheSizeBytes.value = remaining
            val freedStr = YtDlpEngine.formatBytes(freed)
            _bannerMessage.value = if (freedStr.isNotEmpty()) {
                "${strings.cacheClearedToast} ($freedStr)"
            } else {
                strings.cacheClearedToast
            }
        }
    }

    fun savePlatformCookies(platform: SocialAccountPlatform, userAgent: String? = null): Boolean {
        val strings = stringsFor(_settings.value.language)
        val result = CookieStore.saveCookiesFromWebView(getApplication(), platform, userAgent)
        if (!result.success) {
            _bannerMessage.value = strings.accountNoCookiesFound
            return false
        }
        _linkedAccounts.value = CookieStore.getLinkedStatuses(getApplication())
        YtDlpEngine.clearPreviewCache()
        _bannerMessage.value = "${platform.displayName}: ${strings.accountConnectedToast}"

        val extracted = YtDlpEngine.extractFirstUrl(_urlInput.value)
        if (extracted != null &&
            YtDlpEngine.detectPlatform(extracted) == platform.mediaPlatform &&
            _previewError.value != null
        ) {
            fetchPreview()
        }
        return true
    }

    fun disconnectPlatform(platform: SocialAccountPlatform) {
        val strings = stringsFor(_settings.value.language)
        CookieStore.disconnectPlatform(getApplication(), platform)
        _linkedAccounts.value = CookieStore.getLinkedStatuses(getApplication())
        YtDlpEngine.clearPreviewCache()
        _bannerMessage.value = "${platform.displayName}: ${strings.accountDisconnectedToast}"
    }

    fun enqueueDownload(onEnqueued: () -> Unit = {}) {
        val strings = stringsFor(_settings.value.language)
        val allUrls = YtDlpEngine.extractAllUrls(_urlInput.value)
        if (allUrls.isEmpty()) {
            _urlError.value = strings.invalidUrl
            return
        }

        val currentSettings = _settings.value
        val subsOnlyNow = _subtitlesOnly.value
        val splitChaptersNow = _splitByChapters.value && !subsOnlyNow
        val fallbackLabel = when {
            subsOnlyNow -> "SRT"
            currentSettings.defaultMode == DownloadMode.AUDIO_MP3 -> "${currentSettings.audioFormat.label} · ${currentSettings.audioBitrate.label}"
            currentSettings.defaultQuality == QualityPreset.ULTRA_4K -> "4K"
            currentSettings.defaultQuality == QualityPreset.COMPATIBLE_1080 -> "1080p"
            currentSettings.defaultQuality == QualityPreset.BEST -> "Best"
            else -> "720p"
        }

        // Batch multi-link mode (one URL per line)
        if (allUrls.size > 1) {
            val batchTasks = allUrls.map { link ->
                DownloadTask(
                    id = "task_${UUID.randomUUID()}",
                    url = link,
                    title = link,
                    thumbnailUrl = YtDlpEngine.quickThumbnailUrlFor(link),
                    mode = currentSettings.defaultMode,
                    quality = currentSettings.defaultQuality,
                    qualityLabel = fallbackLabel,
                    audioBitrate = currentSettings.audioBitrate,
                    audioFormat = currentSettings.audioFormat,
                    platform = YtDlpEngine.detectPlatform(link),
                    includeSubtitles = currentSettings.includeSubtitles || subsOnlyNow,
                    subtitlesOnly = subsOnlyNow,
                    subtitleLangMode = currentSettings.subtitleLangMode,
                    splitByChapters = splitChaptersNow,
                    status = TaskStatus.QUEUED,
                    currentLine = strings.statusQueued
                )
            }
            DownloadStateHolder.enqueueTasks(batchTasks)
            repo.savePendingTasks(DownloadStateHolder.tasks.value)
            DownloadService.processQueue(getApplication())
            _splitByChapters.value = false
            _subtitlesOnly.value = false
            _bannerMessage.value = "${strings.batchAddedToastPrefix} ${allUrls.size}"
            refreshDuplicateMatch(_urlInput.value)
            onEnqueued()
            return
        }

        val extracted = allUrls.first()
        val rawStart = _clipStartInput.value.trim()
        val rawEnd = _clipEndInput.value.trim()
        val startSec = if (rawStart.isNotEmpty()) {
            YtDlpEngine.parseTimecodeToSeconds(rawStart) ?: run {
                _urlError.value = strings.invalidClipRangeError
                return
            }
        } else null
        val endSec = if (rawEnd.isNotEmpty()) {
            YtDlpEngine.parseTimecodeToSeconds(rawEnd) ?: run {
                _urlError.value = strings.invalidClipRangeError
                return
            }
        } else null
        if ((endSec != null && startSec != null && endSec <= startSec) ||
            (endSec != null && startSec == null && endSec <= 0L)
        ) {
            _urlError.value = strings.invalidClipRangeError
            return
        }

        val customName = YtDlpEngine.sanitizeCustomFileName(_customFileNameInput.value)
        val clipBadge = if (startSec != null || endSec != null) {
            val s = YtDlpEngine.formatDuration(startSec ?: 0L).ifEmpty { "00:00" }
            val e = endSec?.let { YtDlpEngine.formatDuration(it) } ?: "end"
            " · $s–$e"
        } else ""

        val currentPreview = _preview.value?.takeIf { it.url == extracted }
        val chosenOption = currentPreview?.options?.firstOrNull { it.id == _selectedOptionId.value }

        if (currentPreview?.isPhotoPost == true) {
            val photoCount = currentPreview.photoUrls.size
            val photoTask = DownloadTask(
                id = "task_${UUID.randomUUID()}",
                url = extracted,
                title = customName ?: currentPreview.title,
                thumbnailUrl = currentPreview.thumbnailUrl ?: currentPreview.photoUrls.firstOrNull(),
                mode = DownloadMode.SINGLE_VIDEO,
                quality = currentSettings.defaultQuality,
                qualityLabel = chosenOption?.label ?: "$photoCount ${strings.photosCountLabel}",
                audioBitrate = currentSettings.audioBitrate,
                durationSeconds = 0L,
                platform = currentPreview.platform,
                includeSubtitles = false,
                directMediaUrls = currentPreview.photoUrls,
                customFileName = customName,
                status = TaskStatus.QUEUED,
                currentLine = strings.statusQueued
            )
            DownloadStateHolder.enqueueTask(photoTask)
            repo.savePendingTasks(DownloadStateHolder.tasks.value)
            DownloadService.processQueue(getApplication())
            _customFileNameInput.value = ""
            _clipStartInput.value = ""
            _clipEndInput.value = ""
            refreshDuplicateMatch(_urlInput.value)
            _bannerMessage.value = strings.addedToQueue
            onEnqueued()
            return
        }

        val effectiveMode = if (chosenOption?.isAudioOnly == true) {
            DownloadMode.AUDIO_MP3
        } else {
            currentSettings.defaultMode
        }

        val effectiveFallbackLabel = when {
            subsOnlyNow -> "SRT"
            effectiveMode == DownloadMode.AUDIO_MP3 -> "${currentSettings.audioFormat.label} · ${currentSettings.audioBitrate.label}"
            currentSettings.defaultQuality == QualityPreset.ULTRA_4K -> "4K"
            currentSettings.defaultQuality == QualityPreset.COMPATIBLE_1080 -> "1080p"
            currentSettings.defaultQuality == QualityPreset.BEST -> "Best"
            else -> "720p"
        }

        if (effectiveMode == DownloadMode.PLAYLIST) {
            if (_isExpandingPlaylist.value) return
            val cachedPl = YtDlpEngine.getCachedPlaylist(extracted)
            if (cachedPl != null && cachedPl.entries.isNotEmpty()) {
                enqueuePlaylistSummary(cachedPl, currentSettings, effectiveFallbackLabel, strings)
                onEnqueued()
                return
            }

            _isExpandingPlaylist.value = true
            viewModelScope.launch {
                try {
                    val summary = runCatching {
                        YtDlpEngine.fetchPlaylistEntries(getApplication(), extracted)
                    }.getOrNull()

                    if (summary != null && summary.entries.isNotEmpty()) {
                        enqueuePlaylistSummary(summary, currentSettings, effectiveFallbackLabel, strings)
                    } else {
                        val fallbackTask = DownloadTask(
                            id = "task_${UUID.randomUUID()}",
                            url = extracted,
                            title = customName ?: currentPreview?.title ?: extracted,
                            thumbnailUrl = currentPreview?.thumbnailUrl ?: YtDlpEngine.quickThumbnailUrlFor(extracted),
                            mode = DownloadMode.PLAYLIST,
                            quality = currentSettings.defaultQuality,
                            customFormatSelector = chosenOption?.takeUnless { it.isAudioOnly }?.formatSelector,
                            qualityLabel = (chosenOption?.label ?: effectiveFallbackLabel),
                            audioBitrate = currentSettings.audioBitrate,
                            durationSeconds = currentPreview?.durationSeconds ?: 0L,
                            platform = YtDlpEngine.detectPlatform(extracted),
                            includeSubtitles = currentSettings.includeSubtitles,
                            estimatedBytes = chosenOption?.estimatedBytes,
                            status = TaskStatus.QUEUED,
                            currentLine = strings.statusQueued
                        )
                        DownloadStateHolder.enqueueTask(fallbackTask)
                        repo.savePendingTasks(DownloadStateHolder.tasks.value)
                        DownloadService.processQueue(getApplication())
                        _bannerMessage.value = strings.addedToQueue
                    }
                    refreshDuplicateMatch(_urlInput.value)
                    onEnqueued()
                } finally {
                    _isExpandingPlaylist.value = false
                }
            }
            return
        }

        val directOptionUrl = chosenOption?.formatSelector?.takeIf {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        }
        val task = DownloadTask(
            id = "task_${UUID.randomUUID()}",
            url = extracted,
            title = customName ?: currentPreview?.title ?: extracted,
            thumbnailUrl = currentPreview?.thumbnailUrl ?: YtDlpEngine.quickThumbnailUrlFor(extracted),
            mode = effectiveMode,
            quality = currentSettings.defaultQuality,
            customFormatSelector = if (directOptionUrl != null) null else chosenOption?.takeUnless { it.isAudioOnly }?.formatSelector,
            qualityLabel = (if (subsOnlyNow) "SRT" else (chosenOption?.label ?: effectiveFallbackLabel)) + clipBadge,
            audioBitrate = currentSettings.audioBitrate,
            audioFormat = currentSettings.audioFormat,
            durationSeconds = currentPreview?.durationSeconds ?: 0L,
            platform = YtDlpEngine.detectPlatform(extracted),
            includeSubtitles = currentSettings.includeSubtitles || subsOnlyNow,
            subtitlesOnly = subsOnlyNow,
            subtitleLangMode = currentSettings.subtitleLangMode,
            splitByChapters = splitChaptersNow,
            estimatedBytes = chosenOption?.estimatedBytes,
            directMediaUrls = if (directOptionUrl != null) listOf(directOptionUrl) else emptyList(),
            customFileName = customName,
            clipStartSeconds = startSec,
            clipEndSeconds = endSec,
            status = TaskStatus.QUEUED,
            currentLine = strings.statusQueued
        )

        DownloadStateHolder.enqueueTask(task)
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
        DownloadService.processQueue(getApplication())
        _customFileNameInput.value = ""
        _clipStartInput.value = ""
        _clipEndInput.value = ""
        _splitByChapters.value = false
        _subtitlesOnly.value = false
        refreshDuplicateMatch(_urlInput.value)
        _bannerMessage.value = strings.addedToQueue
        onEnqueued()
    }

    private fun enqueuePlaylistSummary(
        summary: PlaylistSummary,
        currentSettings: AppSettings,
        fallbackLabel: String,
        strings: AppStrings
    ) {
        val selectedIds = _selectedPlaylistIds.value
        val filteredEntries = if (_playlistEntries.value.isNotEmpty() && selectedIds.isNotEmpty()) {
            val matching = summary.entries.filter { it.id in selectedIds }
            if (matching.isNotEmpty()) matching else summary.entries
        } else {
            summary.entries
        }
        val total = filteredEntries.size
        val tasksToAdd = filteredEntries.mapIndexed { idx, entry ->
            DownloadTask(
                id = "task_${UUID.randomUUID()}",
                url = entry.url,
                title = entry.title,
                thumbnailUrl = entry.thumbnailUrl,
                mode = DownloadMode.SINGLE_VIDEO,
                quality = currentSettings.defaultQuality,
                qualityLabel = fallbackLabel,
                audioBitrate = currentSettings.audioBitrate,
                platform = YtDlpEngine.detectPlatform(entry.url),
                includeSubtitles = currentSettings.includeSubtitles,
                playlistTitle = summary.title,
                playlistIndex = idx + 1,
                playlistTotal = total,
                status = TaskStatus.QUEUED,
                currentLine = strings.statusQueued
            )
        }
        DownloadStateHolder.enqueueTasks(tasksToAdd)
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
        DownloadService.processQueue(getApplication())
        _bannerMessage.value = "${strings.playlistAddedPrefix}: ${summary.title} ($total ${strings.videosCountLabel})"
    }

    fun pauseAllTasks() {
        DownloadService.pauseAll(getApplication())
    }

    fun resumeRemainingTasks() {
        val strings = stringsFor(_settings.value.language)
        DownloadStateHolder.updateAllTasks { task ->
            if (task.status == TaskStatus.PAUSED || task.status == TaskStatus.FAILED) {
                task.copy(
                    status = TaskStatus.QUEUED,
                    errorMessage = null,
                    currentLine = strings.statusQueued
                )
            } else {
                task
            }
        }
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
        DownloadService.processQueue(getApplication())
    }

    fun pauseTask(taskId: String) {
        DownloadService.pauseTask(getApplication(), taskId)
    }

    fun resumeTask(taskId: String) {
        val strings = stringsFor(_settings.value.language)
        DownloadStateHolder.updateTask(taskId) {
            it.copy(status = TaskStatus.QUEUED, errorMessage = null, currentLine = strings.statusQueued)
        }
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
        DownloadService.processQueue(getApplication())
    }

    fun cancelTask(taskId: String) {
        removeQueueTask(taskId)
    }

    fun removeQueueTask(taskId: String) {
        val task = DownloadStateHolder.tasks.value.firstOrNull { it.id == taskId }
        if (task?.isRunning == true) {
            DownloadService.cancelTask(getApplication(), taskId)
        } else {
            YtDlpEngine.cleanupTaskFiles(getApplication(), taskId)
            DownloadStateHolder.removeTask(taskId)
            repo.savePendingTasks(DownloadStateHolder.tasks.value)
        }
        refreshDuplicateMatch(_urlInput.value)
    }

    fun clearAllQueueTasks() {
        val snapshot = DownloadStateHolder.tasks.value
        val running = snapshot.filter { it.isRunning }
        if (running.isNotEmpty()) {
            DownloadService.pauseAll(getApplication())
            running.forEach { DownloadService.cancelTask(getApplication(), it.id) }
        }
        snapshot.forEach { task ->
            YtDlpEngine.cleanupTaskFiles(getApplication(), task.id)
            DownloadStateHolder.removeTask(task.id)
        }
        repo.savePendingTasks(emptyList())
        refreshDuplicateMatch(_urlInput.value)
    }

    fun clearCompletedTasks() {
        val remaining = DownloadStateHolder.tasks.value.filterNot {
            it.status == TaskStatus.COMPLETED || it.status == TaskStatus.CANCELLED
        }
        DownloadStateHolder.tasks.value.filter {
            it.status == TaskStatus.COMPLETED || it.status == TaskStatus.CANCELLED
        }.forEach { DownloadStateHolder.removeTask(it.id) }
        repo.savePendingTasks(remaining)
        refreshDuplicateMatch(_urlInput.value)
    }

    fun clearLogs() {
        DownloadStateHolder.clearLogs()
    }

    fun removeHistoryItem(id: String) {
        _history.update { current ->
            val updated = current.filterNot { it.id == id }
            repo.saveHistory(updated)
            updated
        }
        refreshDuplicateMatch(_urlInput.value)
    }

    fun clearAllHistory() {
        _history.value = emptyList()
        repo.saveHistory(emptyList())
        refreshDuplicateMatch(_urlInput.value)
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun updateYtDlp(silent: Boolean = false, retryPreviewOnSuccess: Boolean = false) {
        if (isUpdatingEngine.value) return
        val strings = stringsFor(_settings.value.language)
        if (!silent) {
            _bannerMessage.value = strings.updatingEngine
        }
        DownloadService.startEngineUpdate(
            context = getApplication(),
            silent = silent,
            retryPreview = retryPreviewOnSuccess
        )
    }

    fun checkForAppUpdate(manual: Boolean = true) {
        val current = updateState.value
        if (current.isChecking || current.isDownloading) return
        val strings = stringsFor(_settings.value.language)
        DownloadStateHolder.updateAppUpdateState {
            it.copy(
                isChecking = true,
                statusMessage = null,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            runCatching {
                AppUpdater.fetchLatestRelease()
            }.onSuccess { latest ->
                repo.saveLastUpdateCheckMs(System.currentTimeMillis())
                if (latest != null && AppUpdater.isRemoteNewer(BuildConfig.VERSION_NAME, latest.tagName)) {
                    val cachedApk = AppUpdater.findDownloadedApk(getApplication(), latest.versionName)
                    val pendingBytes = if (cachedApk == null) {
                        AppUpdater.findPendingTempBytes(getApplication(), latest.versionName)
                    } else 0L
                    val total = latest.apkSizeBytes.coerceAtLeast(0L)
                    val pct = when {
                        cachedApk != null -> 1f
                        total > 0L && pendingBytes > 0L -> (pendingBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        else -> 0f
                    }
                    DownloadStateHolder.updateAppUpdateState {
                        it.copy(
                            isChecking = false,
                            availableUpdate = latest,
                            isDownloading = false,
                            isPaused = cachedApk == null && pendingBytes > 0L,
                            dialogDismissed = false,
                            downloadedApkFile = cachedApk,
                            downloadProgress = pct,
                            downloadedBytes = cachedApk?.length() ?: pendingBytes,
                            totalBytes = cachedApk?.length() ?: total,
                            needsInstallPermission = cachedApk != null && !AppUpdater.canInstallPackages(getApplication()),
                            statusMessage = null,
                            errorMessage = null
                        )
                    }
                } else {
                    DownloadStateHolder.updateAppUpdateState {
                        it.copy(
                            isChecking = false,
                            availableUpdate = null,
                            isPaused = false,
                            dialogDismissed = false,
                            statusMessage = if (manual) strings.appUpToDate else null
                        )
                    }
                    if (manual) {
                        _bannerMessage.value = strings.appUpToDate
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                DownloadStateHolder.updateAppUpdateState {
                    it.copy(
                        isChecking = false,
                        errorMessage = if (manual) strings.appUpdateCheckFailed else null
                    )
                }
                if (manual) {
                    _bannerMessage.value = strings.appUpdateCheckFailed
                }
            }
        }
    }

    fun startAppUpdateDownload() {
        val current = updateState.value
        if (current.availableUpdate == null || current.isDownloading) return
        DownloadStateHolder.updateAppUpdateState { it.copy(dialogDismissed = false, errorMessage = null) }
        DownloadService.startAppUpdateDownload(getApplication())
    }

    fun pauseAppUpdateDownload() {
        DownloadService.pauseAppUpdateDownload(getApplication())
    }

    fun cancelAppUpdateDownload() {
        DownloadService.cancelAppUpdateDownload(getApplication())
    }

    fun minimizeUpdateDialog() {
        DownloadStateHolder.updateAppUpdateState { it.copy(dialogDismissed = true) }
    }

    fun reopenUpdateDialog() {
        if (updateState.value.availableUpdate != null) {
            DownloadStateHolder.updateAppUpdateState { it.copy(dialogDismissed = false) }
        }
    }

    fun refreshInstallPermissionState() {
        if (updateState.value.downloadedApkFile != null) {
            val canInstall = AppUpdater.canInstallPackages(getApplication())
            DownloadStateHolder.updateAppUpdateState { it.copy(needsInstallPermission = !canInstall) }
        }
    }

    fun dismissUpdateDialog() {
        val current = updateState.value
        if (current.isDownloading || current.isPaused || current.downloadedApkFile != null) {
            minimizeUpdateDialog()
            return
        }
        DownloadStateHolder.updateAppUpdateState {
            it.copy(
                availableUpdate = null,
                isDownloading = false,
                isPaused = false,
                dialogDismissed = false,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                downloadedApkFile = null,
                needsInstallPermission = false,
                errorMessage = null
            )
        }
    }

    // ------------------------------------------------------------------
    // WhatsApp & WhatsApp Business Status Saver
    // ------------------------------------------------------------------

    fun selectWhatsAppSource(source: WhatsAppSource) {
        if (_whatsAppState.value.selectedSource == source) return
        val hasPerm = WhatsAppStatusStore.hasValidPermission(getApplication(), source, repo)
        _whatsAppState.update {
            it.copy(
                selectedSource = source,
                hasPermission = hasPerm,
                items = emptyList(),
                isLoading = hasPerm
            )
        }
        if (hasPerm) {
            refreshWhatsAppStatuses()
        }
    }

    fun setWhatsAppFilter(filter: WhatsAppStatusFilter) {
        _whatsAppState.update { it.copy(filter = filter) }
    }

    fun onWhatsAppFolderPicked(source: WhatsAppSource, treeUri: Uri?) {
        if (treeUri == null) return
        val strings = stringsFor(_settings.value.language)
        val ok = WhatsAppStatusStore.persistTreePermission(getApplication(), source, treeUri, repo)
        if (!ok) {
            _bannerMessage.value = strings.waFolderErrorToast
            return
        }
        _whatsAppState.update {
            it.copy(
                selectedSource = source,
                hasPermission = true
            )
        }
        _bannerMessage.value = strings.waFolderConnectedToast
        refreshWhatsAppStatuses()
    }

    fun refreshWhatsAppStatuses() {
        val source = _whatsAppState.value.selectedSource
        val hasPerm = WhatsAppStatusStore.hasValidPermission(getApplication(), source, repo)
        if (!hasPerm) {
            _whatsAppState.update {
                it.copy(hasPermission = false, isLoading = false, items = emptyList())
            }
            return
        }
        _whatsAppState.update { it.copy(hasPermission = true, isLoading = true) }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    WhatsAppStatusStore.loadStatuses(getApplication(), source, repo)
                }.getOrDefault(emptyList())
            }
            if (_whatsAppState.value.selectedSource == source) {
                _whatsAppState.update { it.copy(isLoading = false, items = loaded) }
                if (_settings.value.waAutoSaveStatuses) {
                    val unsaved = loaded.filterNot { it.isSaved }
                    if (unsaved.isNotEmpty()) {
                        autoSaveWhatsAppStatuses(unsaved)
                    }
                }
            }
        }
    }

    private fun autoSaveWhatsAppStatuses(items: List<WhatsAppStatusItem>) {
        val strings = stringsFor(_settings.value.language)
        viewModelScope.launch {
            var count = 0
            val savedIds = mutableSetOf<String>()
            val newEntries = mutableListOf<HistoryEntry>()
            withContext(Dispatchers.IO) {
                items.forEach { item ->
                    runCatching {
                        WhatsAppStatusStore.saveStatusToDevice(getApplication(), item, repo)
                    }.onSuccess { entry ->
                        count++
                        savedIds.add(item.id)
                        newEntries.add(entry)
                    }
                }
            }
            if (count > 0) {
                _history.update { current ->
                    val existing = current.map { it.id }.toSet()
                    newEntries.filterNot { it.id in existing }.reversed() + current
                }
                _whatsAppState.update { st ->
                    st.copy(items = st.items.map { if (it.id in savedIds) it.copy(isSaved = true) else it })
                }
                _bannerMessage.value = "${strings.waAutoSavedToastPrefix} $count"
            }
        }
    }

    fun saveWhatsAppStatus(item: WhatsAppStatusItem) {
        if (item.id in _whatsAppState.value.savingIds) return
        val strings = stringsFor(_settings.value.language)
        _whatsAppState.update { it.copy(savingIds = it.savingIds + item.id) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { WhatsAppStatusStore.saveStatusToDevice(getApplication(), item, repo) }
            }
            result.onSuccess { entry ->
                _history.update { current ->
                    if (current.any { it.id == entry.id }) current else listOf(entry) + current
                }
                _whatsAppState.update { st ->
                    st.copy(
                        savingIds = st.savingIds - item.id,
                        items = st.items.map { if (it.id == item.id) it.copy(isSaved = true) else it }
                    )
                }
                _bannerMessage.value = strings.waSavedToast
            }.onFailure { err ->
                _whatsAppState.update { st -> st.copy(savingIds = st.savingIds - item.id) }
                _bannerMessage.value = "${strings.waSaveFailedToast} (${err.localizedMessage ?: "error"})"
            }
        }
    }

    fun saveAllVisibleWhatsAppStatuses() {
        val currentState = _whatsAppState.value
        if (currentState.isSavingAll) return
        val pending = currentState.visibleItems.filterNot { it.isSaved }
        if (pending.isEmpty()) return
        val strings = stringsFor(_settings.value.language)
        _whatsAppState.update {
            it.copy(isSavingAll = true, savingIds = it.savingIds + pending.map { p -> p.id })
        }
        viewModelScope.launch {
            var savedCount = 0
            val savedNow = mutableSetOf<String>()
            val newEntries = mutableListOf<HistoryEntry>()
            withContext(Dispatchers.IO) {
                pending.forEach { item ->
                    runCatching {
                        WhatsAppStatusStore.saveStatusToDevice(getApplication(), item, repo)
                    }.onSuccess { entry ->
                        savedCount++
                        savedNow.add(item.id)
                        newEntries.add(entry)
                    }
                }
            }
            if (newEntries.isNotEmpty()) {
                _history.update { current ->
                    val existingIds = current.map { it.id }.toSet()
                    newEntries.filterNot { it.id in existingIds }.reversed() + current
                }
            }
            _whatsAppState.update { st ->
                st.copy(
                    isSavingAll = false,
                    savingIds = st.savingIds - pending.map { it.id }.toSet(),
                    items = st.items.map { if (it.id in savedNow) it.copy(isSaved = true) else it }
                )
            }
            _bannerMessage.value = if (savedCount > 0) {
                "${strings.waSaveAllToastPrefix} $savedCount"
            } else {
                strings.waSaveFailedToast
            }
        }
    }

    fun toggleWhatsAppSelection(itemId: String) {
        _whatsAppState.update { st ->
            val next = if (itemId in st.selectedIds) st.selectedIds - itemId else st.selectedIds + itemId
            st.copy(selectedIds = next)
        }
    }

    fun selectAllVisibleWhatsApp() {
        _whatsAppState.update { st ->
            val visibleIds = st.visibleItems.map { it.id }.toSet()
            val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in st.selectedIds }
            st.copy(selectedIds = if (allSelected) emptySet() else visibleIds)
        }
    }

    fun clearWhatsAppSelection() {
        _whatsAppState.update { it.copy(selectedIds = emptySet()) }
    }

    fun saveSelectedWhatsAppStatuses() {
        val currentState = _whatsAppState.value
        if (currentState.isSavingAll) return
        val selectedItems = currentState.items.filter { it.id in currentState.selectedIds && !it.isSaved }
        if (selectedItems.isEmpty()) {
            clearWhatsAppSelection()
            return
        }
        val strings = stringsFor(_settings.value.language)
        _whatsAppState.update {
            it.copy(isSavingAll = true, savingIds = it.savingIds + selectedItems.map { s -> s.id })
        }
        viewModelScope.launch {
            var savedCount = 0
            val savedNow = mutableSetOf<String>()
            val newEntries = mutableListOf<HistoryEntry>()
            withContext(Dispatchers.IO) {
                selectedItems.forEach { item ->
                    runCatching {
                        WhatsAppStatusStore.saveStatusToDevice(getApplication(), item, repo)
                    }.onSuccess { entry ->
                        savedCount++
                        savedNow.add(item.id)
                        newEntries.add(entry)
                    }
                }
            }
            if (newEntries.isNotEmpty()) {
                _history.update { current ->
                    val existingIds = current.map { it.id }.toSet()
                    newEntries.filterNot { it.id in existingIds }.reversed() + current
                }
            }
            _whatsAppState.update { st ->
                st.copy(
                    isSavingAll = false,
                    savingIds = st.savingIds - selectedItems.map { it.id }.toSet(),
                    selectedIds = emptySet(),
                    items = st.items.map { if (it.id in savedNow) it.copy(isSaved = true) else it }
                )
            }
            _bannerMessage.value = if (savedCount > 0) {
                "${strings.waSaveAllToastPrefix} $savedCount"
            } else {
                strings.waSaveFailedToast
            }
        }
    }

    private fun pickDefaultOption(info: VideoPreview, settings: AppSettings): QualityOption? {
        if (settings.defaultMode == DownloadMode.AUDIO_MP3) {
            return info.options.firstOrNull { it.isAudioOnly }
        }
        val videoOpts = info.options.filterNot { it.isAudioOnly }
        return when (settings.defaultQuality) {
            QualityPreset.ULTRA_4K -> videoOpts.firstOrNull { (it.height ?: 9999) <= 2160 } ?: videoOpts.firstOrNull()
            QualityPreset.BEST -> videoOpts.firstOrNull()
            QualityPreset.COMPATIBLE_1080 -> videoOpts.firstOrNull { (it.height ?: 9999) <= 1080 } ?: videoOpts.firstOrNull()
            QualityPreset.DATA_SAVER_720 -> videoOpts.firstOrNull { (it.height ?: 9999) <= 720 } ?: videoOpts.firstOrNull()
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update { old ->
            val updated = transform(old)
            repo.saveSettings(updated)
            updated
        }
    }
}
