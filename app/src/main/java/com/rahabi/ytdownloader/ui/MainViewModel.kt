package com.rahabi.ytdownloader.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.TaskStatus
import com.rahabi.ytdownloader.model.VideoPreview
import com.rahabi.ytdownloader.service.DownloadService
import com.rahabi.ytdownloader.service.DownloadStateHolder
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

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

    private val _preview = MutableStateFlow<VideoPreview?>(null)
    val preview: StateFlow<VideoPreview?> = _preview.asStateFlow()

    private val _selectedOptionId = MutableStateFlow<String?>(null)
    val selectedOptionId: StateFlow<String?> = _selectedOptionId.asStateFlow()

    private val _isLoadingPreview = MutableStateFlow(false)
    val isLoadingPreview: StateFlow<Boolean> = _isLoadingPreview.asStateFlow()

    private val _previewError = MutableStateFlow<String?>(null)
    val previewError: StateFlow<String?> = _previewError.asStateFlow()

    private val _isUpdatingEngine = MutableStateFlow(false)
    val isUpdatingEngine: StateFlow<Boolean> = _isUpdatingEngine.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    val tasks: StateFlow<List<DownloadTask>> = DownloadStateHolder.tasks
    val logs: StateFlow<List<String>> = DownloadStateHolder.logs

    private var previewJob: Job? = null

    init {
        DownloadStateHolder.hydrateTasks(repo.loadPendingTasks())
        viewModelScope.launch {
            DownloadStateHolder.completedHistory.collect { newItem ->
                _history.update { current ->
                    val updated = listOf(newItem) + current
                    repo.saveHistory(updated)
                    updated
                }
            }
        }
    }

    fun onUrlChange(value: String) {
        _urlInput.value = value
        _urlError.value = null
        if (_preview.value != null && YtDlpEngine.extractFirstUrl(value) != _preview.value?.url) {
            _preview.value = null
            _selectedOptionId.value = null
            _previewError.value = null
        }
    }

    fun applySharedText(rawText: String?) {
        if (rawText.isNullOrBlank()) return
        val extracted = YtDlpEngine.extractFirstUrl(rawText) ?: rawText.trim()
        _urlInput.value = extracted
        _urlError.value = null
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
        _isLoadingPreview.value = true
        _previewError.value = null

        previewJob = viewModelScope.launch {
            runCatching {
                YtDlpEngine.fetchVideoMetadata(getApplication(), extracted)
            }.onSuccess { info ->
                _preview.value = info
                val defaultOpt = pickDefaultOption(info, _settings.value)
                _selectedOptionId.value = defaultOpt?.id
            }.onFailure { err ->
                _previewError.value = err.localizedMessage ?: "Failed to fetch info"
            }
            _isLoadingPreview.value = false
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
    }

    fun setIncludeSubtitles(enabled: Boolean) {
        updateSettings { it.copy(includeSubtitles = enabled) }
    }

    fun toggleLanguage() {
        updateSettings {
            it.copy(language = if (it.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR)
        }
    }

    fun toggleTheme() {
        updateSettings { it.copy(darkTheme = !it.darkTheme) }
    }

    fun enqueueDownload(): Boolean {
        val strings = stringsFor(_settings.value.language)
        val extracted = YtDlpEngine.extractFirstUrl(_urlInput.value)
        if (extracted == null) {
            _urlError.value = strings.invalidUrl
            return false
        }

        val currentSettings = _settings.value
        val currentPreview = _preview.value?.takeIf { it.url == extracted }
        val chosenOption = currentPreview?.options?.firstOrNull { it.id == _selectedOptionId.value }

        val effectiveMode = if (chosenOption?.isAudioOnly == true) {
            DownloadMode.AUDIO_MP3
        } else {
            currentSettings.defaultMode
        }

        val fallbackLabel = when {
            effectiveMode == DownloadMode.AUDIO_MP3 -> "MP3"
            currentSettings.defaultQuality == QualityPreset.COMPATIBLE_1080 -> "1080p"
            currentSettings.defaultQuality == QualityPreset.BEST -> "Best"
            else -> "720p"
        }

        val task = DownloadTask(
            id = "task_${UUID.randomUUID()}",
            url = extracted,
            title = currentPreview?.title ?: extracted,
            thumbnailUrl = currentPreview?.thumbnailUrl,
            mode = effectiveMode,
            quality = currentSettings.defaultQuality,
            customFormatSelector = chosenOption?.takeUnless { it.isAudioOnly }?.formatSelector,
            qualityLabel = chosenOption?.label ?: fallbackLabel,
            includeSubtitles = currentSettings.includeSubtitles,
            estimatedBytes = chosenOption?.estimatedBytes,
            status = TaskStatus.QUEUED,
            currentLine = strings.statusQueued
        )

        DownloadStateHolder.enqueueTask(task)
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
        DownloadService.processQueue(getApplication())
        _bannerMessage.value = strings.addedToQueue
        return true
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
        DownloadService.cancelTask(getApplication(), taskId)
    }

    fun clearCompletedTasks() {
        val remaining = DownloadStateHolder.tasks.value.filterNot {
            it.status == TaskStatus.COMPLETED || it.status == TaskStatus.CANCELLED
        }
        DownloadStateHolder.tasks.value.filter {
            it.status == TaskStatus.COMPLETED || it.status == TaskStatus.CANCELLED
        }.forEach { DownloadStateHolder.removeTask(it.id) }
        repo.savePendingTasks(remaining)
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
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun updateYtDlp() {
        if (_isUpdatingEngine.value) return
        val strings = stringsFor(_settings.value.language)
        _isUpdatingEngine.value = true
        _bannerMessage.value = strings.updatingEngine

        viewModelScope.launch {
            runCatching {
                YtDlpEngine.updateEngine(getApplication())
            }.onSuccess { status ->
                val msg = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> strings.engineUpdated
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> strings.engineUpToDate
                    null -> strings.engineUpToDate
                }
                _bannerMessage.value = msg
                DownloadStateHolder.appendLog(msg)
            }.onFailure { err ->
                val msg = "${strings.engineUpdateFailed} (${err.localizedMessage ?: "error"})"
                _bannerMessage.value = msg
                DownloadStateHolder.appendLog(msg)
            }
            _isUpdatingEngine.value = false
        }
    }

    private fun pickDefaultOption(info: VideoPreview, settings: AppSettings): QualityOption? {
        if (settings.defaultMode == DownloadMode.AUDIO_MP3) {
            return info.options.firstOrNull { it.isAudioOnly }
        }
        val videoOpts = info.options.filterNot { it.isAudioOnly }
        return when (settings.defaultQuality) {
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
