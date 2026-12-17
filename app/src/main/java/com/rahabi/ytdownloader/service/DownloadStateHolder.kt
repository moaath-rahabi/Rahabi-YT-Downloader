package com.rahabi.ytdownloader.service

import com.rahabi.ytdownloader.model.DownloadStatus
import com.rahabi.ytdownloader.model.DownloadUiState
import com.rahabi.ytdownloader.model.HistoryEntry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object DownloadStateHolder {

    private const val MAX_LOG_LINES = 120

    private val _state = MutableStateFlow(DownloadUiState())
    val state: StateFlow<DownloadUiState> = _state.asStateFlow()

    private val _completedHistory = MutableSharedFlow<HistoryEntry>(extraBufferCapacity = 32)
    val completedHistory: SharedFlow<HistoryEntry> = _completedHistory.asSharedFlow()

    fun setPreparing(logMessage: String) {
        _state.value = DownloadUiState(
            status = DownloadStatus.PREPARING,
            progress = 0f,
            etaSeconds = -1L,
            currentLine = logMessage,
            logs = listOf(logMessage)
        )
    }

    fun updateProgress(progress: Float, etaSeconds: Long, line: String) {
        _state.update { current ->
            val cleaned = line.trim()
            val updatedLogs = if (cleaned.isNotEmpty() && current.logs.lastOrNull() != cleaned) {
                (current.logs + cleaned).takeLast(MAX_LOG_LINES)
            } else {
                current.logs
            }
            val safeProgress = if (progress >= 0f) progress.coerceIn(0f, 100f) else current.progress
            current.copy(
                status = DownloadStatus.DOWNLOADING,
                progress = safeProgress,
                etaSeconds = etaSeconds,
                currentLine = cleaned.ifEmpty { current.currentLine },
                logs = updatedLogs
            )
        }
    }

    fun setSaving(logMessage: String) {
        _state.update { current ->
            current.copy(
                status = DownloadStatus.SAVING,
                progress = 100f,
                currentLine = logMessage,
                logs = (current.logs + logMessage).takeLast(MAX_LOG_LINES)
            )
        }
    }

    fun setCompleted(fileName: String, summaryLine: String) {
        _state.update { current ->
            current.copy(
                status = DownloadStatus.COMPLETED,
                progress = 100f,
                etaSeconds = 0L,
                lastSavedFileName = fileName,
                currentLine = summaryLine,
                logs = (current.logs + summaryLine).takeLast(MAX_LOG_LINES)
            )
        }
    }

    fun setFailed(message: String) {
        _state.update { current ->
            current.copy(
                status = DownloadStatus.FAILED,
                errorMessage = message,
                currentLine = message,
                logs = (current.logs + "ERROR: $message").takeLast(MAX_LOG_LINES)
            )
        }
    }

    fun setCancelled(message: String) {
        _state.update { current ->
            current.copy(
                status = DownloadStatus.CANCELLED,
                currentLine = message,
                logs = (current.logs + message).takeLast(MAX_LOG_LINES)
            )
        }
    }

    fun appendLog(line: String) {
        _state.update { current ->
            current.copy(logs = (current.logs + line).takeLast(MAX_LOG_LINES))
        }
    }

    fun clearLogs() {
        _state.update { current -> current.copy(logs = emptyList()) }
    }

    suspend fun emitHistory(entry: HistoryEntry) {
        _completedHistory.emit(entry)
    }
}
