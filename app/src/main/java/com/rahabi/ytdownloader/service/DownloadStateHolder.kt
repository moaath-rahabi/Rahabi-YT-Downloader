package com.rahabi.ytdownloader.service

import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.TaskStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object DownloadStateHolder {

    private const val MAX_LOG_LINES = 150

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _completedHistory = MutableSharedFlow<HistoryEntry>(extraBufferCapacity = 32)
    val completedHistory: SharedFlow<HistoryEntry> = _completedHistory.asSharedFlow()

    fun hydrateTasks(saved: List<DownloadTask>) {
        if (_tasks.value.isEmpty() && saved.isNotEmpty()) {
            _tasks.value = saved
        }
    }

    fun enqueueTask(task: DownloadTask) {
        _tasks.update { current -> listOf(task) + current }
    }

    fun updateTask(taskId: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { current ->
            current.map { item -> if (item.id == taskId) transform(item) else item }
        }
    }

    fun removeTask(taskId: String) {
        _tasks.update { current -> current.filterNot { it.id == taskId } }
    }

    fun nextQueuedTask(): DownloadTask? =
        _tasks.value.lastOrNull { it.status == TaskStatus.QUEUED }

    fun appendLog(line: String) {
        val cleaned = line.trim()
        if (cleaned.isEmpty()) return
        _logs.update { current ->
            if (current.lastOrNull() == cleaned) current else (current + cleaned).takeLast(MAX_LOG_LINES)
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    suspend fun emitHistory(entry: HistoryEntry) {
        _completedHistory.emit(entry)
    }
}
