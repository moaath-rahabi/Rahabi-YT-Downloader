package com.rahabi.ytdownloader.model

enum class DownloadMode {
    SINGLE_VIDEO,
    PLAYLIST,
    AUDIO_MP3
}

enum class QualityPreset {
    COMPATIBLE_1080,
    BEST,
    DATA_SAVER_720
}

enum class AppLanguage {
    EN,
    AR
}

enum class TaskStatus {
    QUEUED,
    PREPARING,
    DOWNLOADING,
    PAUSED,
    SAVING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class QualityOption(
    val id: String,
    val label: String,
    val height: Int?,
    val ext: String,
    val formatSelector: String,
    val estimatedBytes: Long?,
    val isAudioOnly: Boolean
)

data class PlaylistEntryItem(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?
)

data class PlaylistSummary(
    val title: String,
    val entries: List<PlaylistEntryItem>
)

data class VideoPreview(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val options: List<QualityOption>,
    val playlistItemCount: Int = 0
)

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val mode: DownloadMode,
    val quality: QualityPreset,
    val customFormatSelector: String? = null,
    val qualityLabel: String = "",
    val includeSubtitles: Boolean = false,
    val estimatedBytes: Long? = null,
    val playlistTitle: String? = null,
    val playlistIndex: Int = 0,
    val playlistTotal: Int = 0,
    val status: TaskStatus = TaskStatus.QUEUED,
    val progress: Float = 0f,
    val speedText: String = "",
    val sizeText: String = "",
    val etaSeconds: Long = -1L,
    val currentLine: String = "",
    val errorMessage: String? = null,
    val savedFileName: String? = null,
    val savedUriString: String? = null,
    val savedMimeType: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isRunning: Boolean
        get() = status == TaskStatus.PREPARING ||
            status == TaskStatus.DOWNLOADING ||
            status == TaskStatus.SAVING
}

data class AppSettings(
    val defaultMode: DownloadMode = DownloadMode.SINGLE_VIDEO,
    val defaultQuality: QualityPreset = QualityPreset.COMPATIBLE_1080,
    val includeSubtitles: Boolean = false,
    val language: AppLanguage = AppLanguage.AR,
    val darkTheme: Boolean = true
)

data class HistoryEntry(
    val id: String,
    val title: String,
    val fileName: String,
    val uriString: String,
    val mimeType: String,
    val mode: DownloadMode,
    val timestampMillis: Long,
    val thumbnailUrl: String? = null,
    val qualityLabel: String = ""
)
