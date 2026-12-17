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

enum class DownloadStatus {
    IDLE,
    PREPARING,
    DOWNLOADING,
    SAVING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class AppSettings(
    val defaultMode: DownloadMode = DownloadMode.SINGLE_VIDEO,
    val defaultQuality: QualityPreset = QualityPreset.COMPATIBLE_1080,
    val includeSubtitles: Boolean = false,
    val language: AppLanguage = AppLanguage.AR,
    val darkTheme: Boolean = true
)

data class DownloadUiState(
    val status: DownloadStatus = DownloadStatus.IDLE,
    val progress: Float = 0f,
    val etaSeconds: Long = -1L,
    val currentLine: String = "",
    val logs: List<String> = emptyList(),
    val lastSavedFileName: String? = null,
    val errorMessage: String? = null
) {
    val isActive: Boolean
        get() = status == DownloadStatus.PREPARING ||
            status == DownloadStatus.DOWNLOADING ||
            status == DownloadStatus.SAVING
}

data class HistoryEntry(
    val id: String,
    val title: String,
    val fileName: String,
    val uriString: String,
    val mimeType: String,
    val mode: DownloadMode,
    val timestampMillis: Long
)
