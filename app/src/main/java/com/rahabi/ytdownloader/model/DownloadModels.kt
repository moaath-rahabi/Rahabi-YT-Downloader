package com.rahabi.ytdownloader.model

enum class DownloadMode {
    SINGLE_VIDEO,
    PLAYLIST,
    AUDIO_MP3
}

enum class QualityPreset {
    ULTRA_4K,
    COMPATIBLE_1080,
    BEST,
    DATA_SAVER_720
}

enum class AudioBitrate(val kbps: Int, val ytDlpArg: String, val label: String) {
    KBPS_320(320, "320K", "320kbps"),
    KBPS_192(192, "192K", "192kbps"),
    KBPS_128(128, "128K", "128kbps")
}

enum class MediaPlatform(val displayName: String, val colorHex: Long) {
    YOUTUBE("YouTube", 0xFFFF0033),
    FACEBOOK("Facebook", 0xFF1877F2),
    INSTAGRAM("Instagram", 0xFFE1306C),
    TIKTOK("TikTok", 0xFF00D4C8),
    TWITTER_X("X / Twitter", 0xFF94A3B8),
    REDDIT("Reddit", 0xFFFF4500),
    VIMEO("Vimeo", 0xFF1AB7EA),
    SOUNDCLOUD("SoundCloud", 0xFFFF5500),
    OTHER("Web Video", 0xFF00E699)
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
    val playlistItemCount: Int = 0,
    val platform: MediaPlatform = MediaPlatform.OTHER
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
    val audioBitrate: AudioBitrate = AudioBitrate.KBPS_320,
    val durationSeconds: Long = 0L,
    val platform: MediaPlatform = MediaPlatform.OTHER,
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
    val audioBitrate: AudioBitrate = AudioBitrate.KBPS_320,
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
    val qualityLabel: String = "",
    val fileSizeBytes: Long = 0L,
    val durationSeconds: Long = 0L
)
