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

enum class AudioFormat(val ytDlpArg: String, val ext: String, val label: String) {
    MP3("mp3", "mp3", "MP3"),
    M4A("m4a", "m4a", "M4A"),
    OPUS("opus", "opus", "Opus"),
    FLAC("flac", "flac", "FLAC")
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class SubtitleLanguageMode(val ytDlpLangs: String) {
    AR_EN("ar,en"),
    AR("ar"),
    EN("en"),
    ALL("all")
}

enum class SpeedLimitOption(val ytDlpArg: String?, val label: String) {
    UNLIMITED(null, "∞"),
    MB_1("1M", "1 MB/s"),
    MB_2("2M", "2 MB/s"),
    MB_5("5M", "5 MB/s"),
    MB_10("10M", "10 MB/s")
}

enum class FilenameTemplate(val ytDlpTemplate: String) {
    TITLE("%(title).120B"),
    UPLOADER_TITLE("%(uploader).40B - %(title).80B"),
    TITLE_QUALITY("%(title).95B [%(resolution)s]"),
    DATE_TITLE("%(upload_date)s_%(title).95B")
}

enum class YtDlpChannel {
    NIGHTLY,
    STABLE
}

enum class LibrarySortOrder {
    NEWEST,
    LARGEST,
    NAME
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
    DAILYMOTION("Dailymotion", 0xFF0066DC),
    THREADS("Threads", 0xFFE2E8F0),
    OTHER("Web Video", 0xFF00E699)
}

enum class SocialAccountPlatform(
    val id: String,
    val mediaPlatform: MediaPlatform,
    val displayName: String,
    val loginUrl: String,
    val cookieQueryUrls: List<String>,
    val netscapeDomains: List<String>,
    val requiredAuthCookies: Set<String>,
    val anyAuthCookies: Set<String>
) {
    INSTAGRAM(
        id = "instagram",
        mediaPlatform = MediaPlatform.INSTAGRAM,
        displayName = "Instagram",
        loginUrl = "https://www.instagram.com/accounts/login/",
        cookieQueryUrls = listOf(
            "https://www.instagram.com",
            "https://instagram.com",
            "https://i.instagram.com"
        ),
        netscapeDomains = listOf(".instagram.com", "i.instagram.com", "www.instagram.com"),
        requiredAuthCookies = setOf("sessionid"),
        anyAuthCookies = emptySet()
    ),
    FACEBOOK(
        id = "facebook",
        mediaPlatform = MediaPlatform.FACEBOOK,
        displayName = "Facebook",
        loginUrl = "https://m.facebook.com/login/",
        cookieQueryUrls = listOf(
            "https://m.facebook.com",
            "https://www.facebook.com",
            "https://facebook.com",
            "https://mbasic.facebook.com"
        ),
        netscapeDomains = listOf(".facebook.com"),
        requiredAuthCookies = setOf("c_user", "xs"),
        anyAuthCookies = emptySet()
    ),
    TWITTER_X(
        id = "twitter_x",
        mediaPlatform = MediaPlatform.TWITTER_X,
        displayName = "X / Twitter",
        loginUrl = "https://x.com/i/flow/login",
        cookieQueryUrls = listOf(
            "https://x.com",
            "https://twitter.com",
            "https://mobile.x.com",
            "https://api.x.com"
        ),
        netscapeDomains = listOf(".x.com", ".twitter.com"),
        requiredAuthCookies = setOf("auth_token", "ct0"),
        anyAuthCookies = emptySet()
    ),
    THREADS(
        id = "threads",
        mediaPlatform = MediaPlatform.THREADS,
        displayName = "Threads",
        loginUrl = "https://www.threads.com/login",
        cookieQueryUrls = listOf(
            "https://www.threads.com",
            "https://threads.com",
            "https://www.threads.net",
            "https://threads.net"
        ),
        netscapeDomains = listOf(".threads.com", ".threads.net", "www.threads.com"),
        requiredAuthCookies = setOf("sessionid"),
        anyAuthCookies = emptySet()
    ),
    TIKTOK(
        id = "tiktok",
        mediaPlatform = MediaPlatform.TIKTOK,
        displayName = "TikTok",
        loginUrl = "https://www.tiktok.com/login",
        cookieQueryUrls = listOf(
            "https://www.tiktok.com",
            "https://m.tiktok.com",
            "https://tiktok.com"
        ),
        netscapeDomains = listOf(".tiktok.com"),
        requiredAuthCookies = emptySet(),
        anyAuthCookies = setOf("sessionid", "sid_tt", "uid_tt")
    )
}

data class LinkedAccountStatus(
    val platform: SocialAccountPlatform,
    val isConnected: Boolean,
    val cookieCount: Int = 0,
    val linkedAtMs: Long = 0L
)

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
    val platform: MediaPlatform = MediaPlatform.OTHER,
    val photoUrls: List<String> = emptyList()
) {
    val isPhotoPost: Boolean
        get() = photoUrls.isNotEmpty()
}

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
    val directMediaUrls: List<String> = emptyList(),
    val customFileName: String? = null,
    val clipStartSeconds: Long? = null,
    val clipEndSeconds: Long? = null,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val splitByChapters: Boolean = false,
    val subtitlesOnly: Boolean = false,
    val subtitleLangMode: SubtitleLanguageMode = SubtitleLanguageMode.AR_EN,
    val autoRetryCount: Int = 0,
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
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val includeSubtitles: Boolean = false,
    val subtitleLangMode: SubtitleLanguageMode = SubtitleLanguageMode.AR_EN,
    val language: AppLanguage = AppLanguage.AR,
    val darkTheme: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useCookies: Boolean = true,
    val ytDlpChannel: YtDlpChannel = YtDlpChannel.NIGHTLY,
    val autoUpdateEngine: Boolean = true,
    val autoCheckAppUpdates: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val clipboardAutoDetect: Boolean = true,
    val sponsorBlockEnabled: Boolean = false,
    val speedLimit: SpeedLimitOption = SpeedLimitOption.UNLIMITED,
    val filenameTemplate: FilenameTemplate = FilenameTemplate.TITLE,
    val autoRetryOnReconnect: Boolean = true,
    val customSaveTreeUri: String? = null,
    val waAutoSaveStatuses: Boolean = false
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
    val durationSeconds: Long = 0L,
    val sourceUrl: String? = null
)

enum class WhatsAppSource(
    val id: String,
    val packageName: String,
    val mediaRelativePath: String,
    val legacyRelativePath: String
) {
    WHATSAPP(
        id = "whatsapp",
        packageName = "com.whatsapp",
        mediaRelativePath = "Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
        legacyRelativePath = "WhatsApp/Media/.Statuses"
    ),
    WHATSAPP_BUSINESS(
        id = "whatsapp_business",
        packageName = "com.whatsapp.w4b",
        mediaRelativePath = "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses",
        legacyRelativePath = "WhatsApp Business/Media/.Statuses"
    )
}

enum class WhatsAppStatusFilter {
    ALL,
    IMAGES,
    VIDEOS
}

data class WhatsAppStatusItem(
    val id: String,
    val source: WhatsAppSource,
    val fileName: String,
    val uriString: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val isSaved: Boolean = false
)
