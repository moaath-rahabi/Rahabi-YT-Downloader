package com.rahabi.ytdownloader.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadUiState
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.service.DownloadService
import com.rahabi.ytdownloader.service.DownloadStateHolder
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    private val _isUpdatingEngine = MutableStateFlow(false)
    val isUpdatingEngine: StateFlow<Boolean> = _isUpdatingEngine.asStateFlow()

    private val _engineBanner = MutableStateFlow<String?>(null)
    val engineBanner: StateFlow<String?> = _engineBanner.asStateFlow()

    val downloadState: StateFlow<DownloadUiState> = DownloadStateHolder.state

    init {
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
    }

    fun applySharedText(rawText: String?) {
        if (rawText.isNullOrBlank()) return
        val extracted = YtDlpEngine.extractFirstUrl(rawText) ?: rawText.trim()
        _urlInput.value = extracted
        _urlError.value = null
    }

    fun setMode(mode: DownloadMode) {
        updateSettings { it.copy(defaultMode = mode) }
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

    fun startDownload() {
        val strings = stringsFor(_settings.value.language)
        val extracted = YtDlpEngine.extractFirstUrl(_urlInput.value)
        if (extracted == null) {
            _urlError.value = strings.invalidUrl
            return
        }
        val current = _settings.value
        DownloadService.start(
            context = getApplication(),
            url = extracted,
            mode = current.defaultMode,
            quality = current.defaultQuality,
            includeSubtitles = current.includeSubtitles
        )
    }

    fun cancelDownload() {
        DownloadService.cancel(getApplication())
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

    fun dismissEngineBanner() {
        _engineBanner.value = null
    }

    fun updateYtDlp() {
        if (_isUpdatingEngine.value) return
        val strings = stringsFor(_settings.value.language)
        _isUpdatingEngine.value = true
        _engineBanner.value = strings.updatingEngine

        viewModelScope.launch {
            runCatching {
                YtDlpEngine.updateEngine(getApplication())
            }.onSuccess { status ->
                val msg = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> strings.engineUpdated
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> strings.engineUpToDate
                    null -> strings.engineUpToDate
                }
                _engineBanner.value = msg
                DownloadStateHolder.appendLog(msg)
            }.onFailure { err ->
                val msg = "${strings.engineUpdateFailed} (${err.localizedMessage ?: "error"})"
                _engineBanner.value = msg
                DownloadStateHolder.appendLog(msg)
            }
            _isUpdatingEngine.value = false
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
