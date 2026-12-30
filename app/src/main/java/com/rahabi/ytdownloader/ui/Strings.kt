package com.rahabi.ytdownloader.ui

import com.rahabi.ytdownloader.model.AppLanguage

/**
 * Implemented as an interface + singleton objects so we never hit Dalvik's
 * 255-argument constructor limit regardless of how many UI strings exist.
 */
interface AppStrings {
    val appTitle: String
    val langToggle: String
    val navDownload: String
    val navStatus: String
    val navQueue: String
    val navLibrary: String
    val urlLabel: String
    val urlPlaceholder: String
    val paste: String
    val fetchInfo: String
    val fetchingInfo: String
    val loadingSizes: String
    val clear: String
    val previewQualityTitle: String
    val sizeUnknown: String
    val modeTitle: String
    val modeSingle: String
    val modePlaylist: String
    val modeAudio: String
    val modeSingleShort: String
    val modePlaylistShort: String
    val modeAudioShort: String
    val qualityTitle: String
    val quality4k: String
    val qualityCompatible: String
    val qualityBest: String
    val quality720: String
    val audioBitrateTitle: String
    val subtitlesLabel: String
    val subtitlesHint: String
    val startDownload: String
    val addToQueue: String
    val addedToQueue: String
    val clipboardDetectedSuffix: String
    val supportedPlatformsHint: String
    val invalidUrl: String
    val pause: String
    val resume: String
    val retry: String
    val cancel: String
    val statusQueued: String
    val statusPreparing: String
    val statusDownloading: String
    val statusPaused: String
    val statusSaving: String
    val statusCompleted: String
    val statusFailed: String
    val statusCancelled: String
    val savedFolderHint: String
    val queueEmptyTitle: String
    val queueEmptyDesc: String
    val clearFinished: String
    val liveLogs: String
    val copyLogs: String
    val clearLogs: String
    val logsEmpty: String
    val updateEngine: String
    val updatingEngine: String
    val engineUpdated: String
    val engineUpToDate: String
    val engineUpdateFailed: String
    val historyEmptyTitle: String
    val historyEmptyDesc: String
    val openFile: String
    val shareFile: String
    val deleteItem: String
    val playlistBadge: String
    val videosCountLabel: String
    val loadingPlaylist: String
    val playlistAddedPrefix: String
    val queueFilterAll: String
    val queueFilterRemaining: String
    val queueFilterCompleted: String
    val queueSummaryDone: String
    val queueSummaryRemaining: String
    val queueSummaryFailed: String
    val pauseAll: String
    val resumeRemaining: String
    val selectPlaylistVideos: String
    val selectAll: String
    val deselectAll: String
    val doneLabel: String
    val selectedCountLabel: String
    val searchLibraryPlaceholder: String
    val libraryFilterAll: String
    val libraryFilterVideos: String
    val libraryFilterAudio: String
    val libraryFilterPhotos: String
    val downloadedBadge: String
    val openFolder: String
    val goToDownload: String
    val backToDownload: String
    val noSearchResults: String
    val aboutTitle: String
    val aboutTagline: String
    val updatesSectionTitle: String
    val checkAppUpdate: String
    val checkingAppUpdate: String
    val appUpToDate: String
    val appUpdateCheckFailed: String
    val updateAvailableTitle: String
    val whatsNewLabel: String
    val updateNow: String
    val later: String
    val downloadingUpdate: String
    val installNow: String
    val allowInstallPermission: String
    val installPermissionHint: String
    val cancelUpdate: String
    val continueInBackground: String
    val pauseUpdate: String
    val resumeUpdate: String
    val updatePausedLabel: String
    val updateDownloadingBgBanner: String
    val updatePausedBgBanner: String
    val updateReadyBgBanner: String
    val settingsSectionTitle: String
    val ytDlpChannelLabel: String
    val ytDlpChannelHint: String
    val channelNightly: String
    val channelStable: String
    val autoUpdateEngineLabel: String
    val autoUpdateEngineHint: String
    val autoCheckAppUpdateLabel: String
    val autoCheckAppUpdateHint: String
    val wifiOnlyLabel: String
    val wifiOnlyHint: String
    val clipboardAutoDetectLabel: String
    val clipboardAutoDetectHint: String
    val clearCacheLabel: String
    val clearCacheHint: String
    val clearCacheAction: String
    val cacheClearedToast: String
    val wifiOnlyBlockedMsg: String
    val noVideoPhotoPostHint: String
    val photoPostBadge: String
    val photosCountLabel: String
    val featuresSectionTitle: String
    val feat1Title: String
    val feat1Desc: String
    val feat2Title: String
    val feat2Desc: String
    val feat3Title: String
    val feat3Desc: String
    val feat4Title: String
    val feat4Desc: String
    val feat5Title: String
    val feat5Desc: String
    val feat6Title: String
    val feat6Desc: String
    val accountsSectionTitle: String
    val accountsSectionSubtitle: String
    val useCookiesLabel: String
    val useCookiesHint: String
    val accountConnected: String
    val accountNotConnected: String
    val connectAccount: String
    val reconnectAccount: String
    val disconnectAccount: String
    val accountConnectedToast: String
    val accountDisconnectedToast: String
    val accountNoCookiesFound: String
    val cookiesCountSuffix: String
    val loginScreenSubtitle: String
    val loginPrivacyNotice: String
    val loginSessionDetected: String
    val loginWaitingHint: String
    val saveConnection: String
    val refreshPage: String
    val linkedLocallyBadge: String
    val linkForStoriesChip: String
    val authErrorPromptTitle: String
    val authErrorConnectButton: String
    val authErrorReconnectButton: String
    val engineErrorPromptTitle: String
    val updateEngineAndRetryButton: String
    val developerSectionTitle: String
    val developerName: String
    val developerRole: String
    val developerBio: String
    val developerEduChip: String
    val developerCertChip: String
    val linksSectionTitle: String
    val linkPortfolio: String
    val linkPortfolioSub: String
    val linkToolsHub: String
    val linkToolsHubSub: String
    val linkGitHub: String
    val linkGitHubSub: String
    val linkAppRepo: String
    val linkAppRepoSub: String
    val linkEmail: String
    val linkEmailSub: String
    val shareApp: String
    val shareAppSub: String
    val shareAppMessage: String
    val waSourceNormal: String
    val waSourceBusiness: String
    val waFilterAll: String
    val waFilterImages: String
    val waFilterVideos: String
    val waSetupTitle: String
    val waSetupSubtitle: String
    val waStep1: String
    val waStep2: String
    val waStep3: String
    val waHiddenFolderHint: String
    val waGrantAccessBtn: String
    val waPrivacyFootnote: String
    val waEmptyTitle: String
    val waEmptySubtitle: String
    val waRefreshBtn: String
    val waChangeFolderBtn: String
    val waSavedBadge: String
    val waSaveBtn: String
    val waSaveAllBtn: String
    val waSavedToast: String
    val waSaveAllToastPrefix: String
    val waSaveFailedToast: String
    val waFolderConnectedToast: String
    val waFolderErrorToast: String
    val waPlayVideoBtn: String
    val waPhotoLabel: String
    val waVideoLabel: String
    val removeFromQueue: String
    val clearAllQueue: String
    val clearAllQueueConfirmTitle: String
    val clearAllQueueConfirmMsg: String
    val clearAllLibrary: String
    val clearAllLibraryConfirmTitle: String
    val clearAllLibraryConfirmMsg: String
    val confirmClearBtn: String
    val sortNewest: String
    val sortLargest: String
    val sortName: String
    val copyLink: String
    val linkCopiedToast: String
    val duplicateInQueueBanner: String
    val duplicateInLibraryBanner: String
    val openExistingBtn: String
    val batchLinksDetectedPrefix: String
    val batchLinksDetectedSuffix: String
    val addBatchToQueuePrefix: String
    val batchAddedToastPrefix: String
    val customizeOptionsToggle: String
    val customFilenameLabel: String
    val customFilenamePlaceholder: String
    val trimSectionLabel: String
    val clipStartLabel: String
    val clipEndLabel: String
    val clipHint: String
    val invalidClipRangeError: String
    val saveThumbnailBtn: String
    val thumbnailSavedToast: String
    val thumbnailSaveFailedToast: String
    val sponsorBlockLabel: String
    val sponsorBlockHint: String
    val waSelectedCountSuffix: String
    val waSaveSelectedBtn: String
    val waShareSelectedBtn: String
    val waRepostBtn: String
    val waLongPressHint: String
    val themeModeLabel: String
    val themeDark: String
    val themeLight: String
    val themeSystem: String
    val audioFormatTitle: String
    val subtitleLangLabel: String
    val subtitleLangAll: String
    val subtitlesOnlyLabel: String
    val splitChaptersLabel: String
    val speedLimitLabel: String
    val filenameTemplateLabel: String
    val tmplTitle: String
    val tmplUploaderTitle: String
    val tmplTitleQuality: String
    val tmplDateTitle: String
    val autoRetryLabel: String
    val autoRetryHint: String
    val customSaveFolderLabel: String
    val customSaveFolderDefault: String
    val customSaveFolderCustom: String
    val chooseFolderBtn: String
    val resetFolderBtn: String
    val customFolderSetToast: String
    val customFolderResetToast: String
    val backupSectionLabel: String
    val backupSectionHint: String
    val exportBackupBtn: String
    val importBackupBtn: String
    val backupExportedToast: String
    val backupImportedToast: String
    val backupFailedToast: String
    val waAutoSaveLabel: String
    val waAutoSaveHint: String
    val waAutoSavedToastPrefix: String
    val localToolsTitle: String
    val localToolsSubtitle: String
    val localToolsPickVideo: String
    val localToolsExtractAudio: String
    val localToolsCompress720: String
    val localToolsCompress480: String
    val localToolsRunBtn: String
    val localToolsProcessing: String
    val localToolsDoneToast: String
    val localToolsFailedToast: String
    val localToolsButtonLabel: String
    val openExternallyMenu: String
    val tabSettings: String
    val tabAccountsTools: String
    val tabAbout: String
    val groupGeneralTitle: String
    val groupDownloadsTitle: String
    val groupStorageTitle: String
    val groupUpdatesTitle: String
    val videoPlaybackError: String
}

object EnglishStrings : AppStrings {
    override val appTitle: String = "Rahabi Downloader"
    override val langToggle: String = "عربي"
    override val navDownload: String = "Download"
    override val navStatus: String = "Status"
    override val navQueue: String = "Queue"
    override val navLibrary: String = "Library"
    override val urlLabel: String = "Video or Playlist URL"
    override val urlPlaceholder: String = "YouTube, Facebook, Instagram, TikTok, X..."
    override val paste: String = "Paste"
    override val fetchInfo: String = "Fetch Info"
    override val fetchingInfo: String = "Fetching video info & sizes..."
    override val loadingSizes: String = "Loading resolutions & sizes..."
    override val clear: String = "Clear"
    override val previewQualityTitle: String = "Select Quality (Estimated Size)"
    override val sizeUnknown: String = "Size ~auto"
    override val modeTitle: String = "Download Mode"
    override val modeSingle: String = "Single Video"
    override val modePlaylist: String = "Playlist"
    override val modeAudio: String = "Audio MP3"
    override val modeSingleShort: String = "Video"
    override val modePlaylistShort: String = "Playlist"
    override val modeAudioShort: String = "MP3 Audio"
    override val qualityTitle: String = "Default Quality"
    override val quality4k: String = "4K"
    override val qualityCompatible: String = "1080p"
    override val qualityBest: String = "Best"
    override val quality720: String = "720p"
    override val audioBitrateTitle: String = "Audio Bitrate"
    override val subtitlesLabel: String = "Download & Embed Subtitles"
    override val subtitlesHint: String = "Arabic & English subtitles"
    override val startDownload: String = "Start Download"
    override val addToQueue: String = "Add to Queue"
    override val addedToQueue: String = "Added to download queue!"
    override val clipboardDetectedSuffix: String = "link in clipboard · Tap to paste"
    override val supportedPlatformsHint: String = "YouTube · Facebook · Instagram · TikTok · X · Dailymotion · Reddit"
    override val invalidUrl: String = "Please paste a valid http(s) video or playlist link."
    override val pause: String = "Pause"
    override val resume: String = "Resume"
    override val retry: String = "Retry"
    override val cancel: String = "Cancel"
    override val statusQueued: String = "Queued"
    override val statusPreparing: String = "Preparing..."
    override val statusDownloading: String = "Downloading"
    override val statusPaused: String = "Paused"
    override val statusSaving: String = "Saving..."
    override val statusCompleted: String = "Completed"
    override val statusFailed: String = "Failed"
    override val statusCancelled: String = "Cancelled"
    override val savedFolderHint: String = "Saved in Downloads/RahabiDownloader"
    override val queueEmptyTitle: String = "Queue is empty"
    override val queueEmptyDesc: String = "Add any video, playlist, or MP3 from the Download tab to manage, pause, and resume tasks here."
    override val clearFinished: String = "Clear Completed"
    override val liveLogs: String = "Live Console Logs"
    override val copyLogs: String = "Copy"
    override val clearLogs: String = "Clear"
    override val logsEmpty: String = "No console output yet."
    override val updateEngine: String = "Update Download Engine"
    override val updatingEngine: String = "Updating download engine..."
    override val engineUpdated: String = "Download engine updated to latest version."
    override val engineUpToDate: String = "Download engine is already up to date."
    override val engineUpdateFailed: String = "Failed to update download engine."
    override val historyEmptyTitle: String = "Library is empty"
    override val historyEmptyDesc: String = "Finished videos and MP3 tracks saved to Downloads/RahabiDownloader will appear here."
    override val openFile: String = "Open"
    override val shareFile: String = "Share"
    override val deleteItem: String = "Remove"
    override val playlistBadge: String = "Playlist"
    override val videosCountLabel: String = "videos"
    override val loadingPlaylist: String = "Loading playlist videos..."
    override val playlistAddedPrefix: String = "Added playlist"
    override val queueFilterAll: String = "All"
    override val queueFilterRemaining: String = "Remaining"
    override val queueFilterCompleted: String = "Completed"
    override val queueSummaryDone: String = "Done"
    override val queueSummaryRemaining: String = "Remaining"
    override val queueSummaryFailed: String = "Failed"
    override val pauseAll: String = "Pause All"
    override val resumeRemaining: String = "Resume Remaining"
    override val selectPlaylistVideos: String = "Select Playlist Videos"
    override val selectAll: String = "Select All"
    override val deselectAll: String = "Deselect All"
    override val doneLabel: String = "Done"
    override val selectedCountLabel: String = "selected"
    override val searchLibraryPlaceholder: String = "Search downloaded media..."
    override val libraryFilterAll: String = "All"
    override val libraryFilterVideos: String = "Videos"
    override val libraryFilterAudio: String = "Audio"
    override val libraryFilterPhotos: String = "Photos"
    override val downloadedBadge: String = "Downloaded"
    override val openFolder: String = "Open Folder"
    override val goToDownload: String = "Start Downloading"
    override val backToDownload: String = "Go to Download"
    override val noSearchResults: String = "No matching files found"
    override val aboutTitle: String = "Settings & About"
    override val aboutTagline: String = "Fast, open-source, ad-free downloader for YouTube, Facebook, Instagram, TikTok, X & more."
    override val updatesSectionTitle: String = "Updates"
    override val checkAppUpdate: String = "Check App Update"
    override val checkingAppUpdate: String = "Checking..."
    override val appUpToDate: String = "You are using the latest version!"
    override val appUpdateCheckFailed: String = "Could not check for app updates. Check your connection."
    override val updateAvailableTitle: String = "Update Available"
    override val whatsNewLabel: String = "What's New"
    override val updateNow: String = "Update Now"
    override val later: String = "Later"
    override val downloadingUpdate: String = "Downloading update..."
    override val installNow: String = "Install Now"
    override val allowInstallPermission: String = "Allow App Installs"
    override val installPermissionHint: String = "Android requires enabling \"Allow from this source\" once to install updates."
    override val cancelUpdate: String = "Cancel"
    override val continueInBackground: String = "Continue in Background"
    override val pauseUpdate: String = "Pause"
    override val resumeUpdate: String = "Resume Download"
    override val updatePausedLabel: String = "Update paused (resumable)"
    override val updateDownloadingBgBanner: String = "Downloading app update in background"
    override val updatePausedBgBanner: String = "App update paused · Tap to resume"
    override val updateReadyBgBanner: String = "App update ready · Tap to install"
    override val settingsSectionTitle: String = "App Settings & Controls"
    override val ytDlpChannelLabel: String = "Download Engine Channel"
    override val ytDlpChannelHint: String = "Fast channel gets Instagram & YouTube fixes sooner"
    override val channelNightly: String = "Fast (Recommended)"
    override val channelStable: String = "Stable"
    override val autoUpdateEngineLabel: String = "Auto-update Download Engine"
    override val autoUpdateEngineHint: String = "Keep platform extractors updated daily in background"
    override val autoCheckAppUpdateLabel: String = "Auto-check App Updates"
    override val autoCheckAppUpdateHint: String = "Check GitHub Releases for new app versions"
    override val wifiOnlyLabel: String = "Wi-Fi Only Downloads"
    override val wifiOnlyHint: String = "Pause media & updates when using mobile data"
    override val clipboardAutoDetectLabel: String = "Clipboard Auto-Detect"
    override val clipboardAutoDetectHint: String = "Suggest pasting supported links when opening the app"
    override val clearCacheLabel: String = "Clear Cache & Temp Files"
    override val clearCacheHint: String = "Remove temporary download chunks & update cache"
    override val clearCacheAction: String = "Clear"
    override val cacheClearedToast: String = "Cache & temporary files cleared"
    override val wifiOnlyBlockedMsg: String = "Wi-Fi Only mode is enabled. Connect to Wi-Fi or disable it in Settings."
    override val noVideoPhotoPostHint: String = "This Instagram post contains photos only (no video). Connect or reconnect your Instagram account locally to download photos."
    override val photoPostBadge: String = "Photo Post"
    override val photosCountLabel: String = "photos"
    override val featuresSectionTitle: String = "Key Features"
    override val feat1Title: String = "Multi-Platform HD & 4K Downloads"
    override val feat1Desc: String = "Download videos with resolution & size preview from YouTube, Facebook, Instagram, TikTok, X & Reddit."
    override val feat2Title: String = "MP3 Audio (320 / 192 / 128 kbps)"
    override val feat2Desc: String = "Clean audio extraction with embedded album cover artwork and track metadata."
    override val feat3Title: String = "Resumable & Selective Playlists"
    override val feat3Desc: String = "Pick specific videos, track Done/Remaining progress, and play completed videos immediately."
    override val feat4Title: String = "Background Queue with Pause & Resume"
    override val feat4Desc: String = "Pause all or individual tasks safely without losing downloaded progress."
    override val feat5Title: String = "Obsidian & Emerald Bilingual UI"
    override val feat5Desc: String = "Full Arabic RTL & English LTR interface with Dark/Light modes and Searchable Library."
    override val feat6Title: String = "Local Cookies for Stories & Private Videos"
    override val feat6Desc: String = "Link Instagram, Facebook, X & TikTok locally on-device with zero external servers."
    override val accountsSectionTitle: String = "Connected Accounts (Local Cookies)"
    override val accountsSectionSubtitle: String = "Optional local login to download Stories, Reels, and private videos. Cookies stay strictly on your phone."
    override val useCookiesLabel: String = "Use Saved Cookies in Downloads"
    override val useCookiesHint: String = "Attach local session cookies automatically"
    override val accountConnected: String = "Connected"
    override val accountNotConnected: String = "Not connected"
    override val connectAccount: String = "Connect"
    override val reconnectAccount: String = "Reconnect"
    override val disconnectAccount: String = "Disconnect"
    override val accountConnectedToast: String = "Account linked locally"
    override val accountDisconnectedToast: String = "Account unlinked & cookies cleared"
    override val accountNoCookiesFound: String = "Sign-in is not completed yet. Finish logging into your account, then tap Save Connection."
    override val cookiesCountSuffix: String = "cookies"
    override val loginScreenSubtitle: String = "Local Sign-In (On-Device Only)"
    override val loginPrivacyNotice: String = "Your credentials and cookies stay inside this device's private storage and are never sent to any external server."
    override val loginSessionDetected: String = "Active session detected · Ready to save"
    override val loginWaitingHint: String = "Sign in to your account above, then tap Save Connection"
    override val saveConnection: String = "Save Connection"
    override val refreshPage: String = "Refresh"
    override val linkedLocallyBadge: String = "Linked locally"
    override val linkForStoriesChip: String = "Link account for Stories / private"
    override val authErrorPromptTitle: String = "This content requires signing in locally or refreshing your session."
    override val authErrorConnectButton: String = "Connect Account & Retry"
    override val authErrorReconnectButton: String = "Reconnect Account & Retry"
    override val engineErrorPromptTitle: String = "This platform changed its response format or requires updating the download engine / refreshing your session."
    override val updateEngineAndRetryButton: String = "Update Download Engine & Retry"
    override val developerSectionTitle: String = "Developer & Work"
    override val developerName: String = "Moaath Rahabi"
    override val developerRole: String = "Senior Software Engineer · Data Gear (Cairo)"
    override val developerBio: String = "Full-Stack & FinTech engineer specializing in multi-tenant Anti-Money Laundering (AML), Anti-Fraud, and Trade Surveillance platforms (Java, Spring Boot, Angular, Oracle SQL), as well as open-source desktop & Android utilities."
    override val developerEduChip: String = "B.Sc. CS · Cairo University"
    override val developerCertChip: String = "IBM AI Analyst"
    override val linksSectionTitle: String = "Links & Contact"
    override val linkPortfolio: String = "Personal Portfolio"
    override val linkPortfolioSub: String = "moaath-rahabi.github.io"
    override val linkToolsHub: String = "Free Tools & Software Hub"
    override val linkToolsHubSub: String = "Browser utilities, desktop & Android apps"
    override val linkGitHub: String = "GitHub Profile"
    override val linkGitHubSub: String = "github.com/moaath-rahabi"
    override val linkAppRepo: String = "App Repository & Releases"
    override val linkAppRepoSub: String = "Source code & APK changelog"
    override val linkEmail: String = "Email Me"
    override val linkEmailSub: String = "mo2222ath@gmail.com"
    override val shareApp: String = "Share Rahabi Downloader"
    override val shareAppSub: String = "Send the app download link to friends"
    override val shareAppMessage: String = "Download Rahabi Downloader (Android — YouTube, Facebook, Instagram, TikTok, X, WhatsApp Status Saver, ad-free & open source): https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/latest"
    override val waSourceNormal: String = "WhatsApp"
    override val waSourceBusiness: String = "WA Business"
    override val waFilterAll: String = "All"
    override val waFilterImages: String = "Photos"
    override val waFilterVideos: String = "Videos"
    override val waSetupTitle: String = "Save WhatsApp Statuses Locally"
    override val waSetupSubtitle: String = "Grant one-time access to WhatsApp's .Statuses folder using Android's official folder picker — no root, no internet, zero ads."
    override val waStep1: String = "Open WhatsApp and view the photo or video statuses you want first."
    override val waStep2: String = "Tap Grant Folder Access below to open the .Statuses folder."
    override val waStep3: String = "Tap \"Use this folder\" once — viewed statuses appear here automatically."
    override val waHiddenFolderHint: String = "Tip: If .Statuses is hidden on Android 14–16, tap ⋮ → Show hidden files, or pick the parent Media / WhatsApp folder."
    override val waGrantAccessBtn: String = "Grant Folder Access"
    override val waPrivacyFootnote: String = "Uses Android Storage Access Framework (read-only). Saved statuses go straight to Pictures/RahabiStatus & Movies/RahabiStatus."
    override val waEmptyTitle: String = "No statuses found yet"
    override val waEmptySubtitle: String = "View a photo or video status in WhatsApp first, then pull or tap Refresh here. If needed, re-pick the .Statuses folder."
    override val waRefreshBtn: String = "Refresh"
    override val waChangeFolderBtn: String = "Folder"
    override val waSavedBadge: String = "Saved"
    override val waSaveBtn: String = "Save"
    override val waSaveAllBtn: String = "Save All"
    override val waSavedToast: String = "Status saved to Gallery!"
    override val waSaveAllToastPrefix: String = "Saved statuses:"
    override val waSaveFailedToast: String = "Could not save status."
    override val waFolderConnectedToast: String = "WhatsApp status folder connected!"
    override val waFolderErrorToast: String = "Could not read that folder. Please allow access to .Statuses."
    override val waPlayVideoBtn: String = "Play Video"
    override val waPhotoLabel: String = "Photo"
    override val waVideoLabel: String = "Video"
    override val removeFromQueue: String = "Remove from Queue"
    override val clearAllQueue: String = "Clear All"
    override val clearAllQueueConfirmTitle: String = "Clear entire Queue?"
    override val clearAllQueueConfirmMsg: String = "This removes all items from the Queue list inside the app only. Saved files on your phone will NOT be deleted."
    override val clearAllLibrary: String = "Clear All"
    override val clearAllLibraryConfirmTitle: String = "Clear Library list?"
    override val clearAllLibraryConfirmMsg: String = "This clears the in-app Library history only. Your downloaded files remain safely on your phone."
    override val confirmClearBtn: String = "Clear"
    override val sortNewest: String = "Newest"
    override val sortLargest: String = "Largest"
    override val sortName: String = "Name"
    override val copyLink: String = "Copy Link"
    override val linkCopiedToast: String = "Source link copied!"
    override val duplicateInQueueBanner: String = "This link is already in your Queue."
    override val duplicateInLibraryBanner: String = "Already downloaded in Library."
    override val openExistingBtn: String = "Open"
    override val batchLinksDetectedPrefix: String = "Batch mode:"
    override val batchLinksDetectedSuffix: String = "links detected"
    override val addBatchToQueuePrefix: String = "Add All to Queue"
    override val batchAddedToastPrefix: String = "Added links to queue:"
    override val customizeOptionsToggle: String = "Rename / Trim"
    override val customFilenameLabel: String = "Custom Filename (optional)"
    override val customFilenamePlaceholder: String = "Leave blank to use original title"
    override val trimSectionLabel: String = "Trim / Clip (optional)"
    override val clipStartLabel: String = "Start (e.g. 00:30)"
    override val clipEndLabel: String = "End (e.g. 01:00)"
    override val clipHint: String = "Format: SS, MM:SS, or HH:MM:SS. Leave blank for full video."
    override val invalidClipRangeError: String = "Invalid clip range. Use MM:SS or HH:MM:SS with End greater than Start."
    override val saveThumbnailBtn: String = "Save Cover"
    override val thumbnailSavedToast: String = "Cover image saved to Pictures/RahabiDownloader!"
    override val thumbnailSaveFailedToast: String = "Could not save cover image."
    override val sponsorBlockLabel: String = "Skip Sponsors (YouTube)"
    override val sponsorBlockHint: String = "Automatically cut sponsored & self-promo segments"
    override val waSelectedCountSuffix: String = "selected"
    override val waSaveSelectedBtn: String = "Save"
    override val waShareSelectedBtn: String = "Share"
    override val waRepostBtn: String = "Repost"
    override val waLongPressHint: String = "Long-press to multi-select"
    override val themeModeLabel: String = "Appearance Theme"
    override val themeDark: String = "Dark"
    override val themeLight: String = "Light"
    override val themeSystem: String = "System"
    override val audioFormatTitle: String = "Audio Format"
    override val subtitleLangLabel: String = "Subtitle Languages"
    override val subtitleLangAll: String = "All"
    override val subtitlesOnlyLabel: String = "Subs Only (.srt)"
    override val splitChaptersLabel: String = "Split Chapters"
    override val speedLimitLabel: String = "Download Speed Limit"
    override val filenameTemplateLabel: String = "Filename Template"
    override val tmplTitle: String = "Title"
    override val tmplUploaderTitle: String = "Channel - Title"
    override val tmplTitleQuality: String = "Title [Q]"
    override val tmplDateTitle: String = "Date_Title"
    override val autoRetryLabel: String = "Auto-Retry on Reconnect"
    override val autoRetryHint: String = "Automatically retry network failures (up to 3×) & Wi-Fi waits"
    override val customSaveFolderLabel: String = "Save Folder (SD Card / Custom)"
    override val customSaveFolderDefault: String = "Default: Downloads/RahabiDownloader"
    override val customSaveFolderCustom: String = "Custom folder selected"
    override val chooseFolderBtn: String = "Choose"
    override val resetFolderBtn: String = "Reset"
    override val customFolderSetToast: String = "Custom save folder updated!"
    override val customFolderResetToast: String = "Save folder reset to default."
    override val backupSectionLabel: String = "Backup & Restore (JSON)"
    override val backupSectionHint: String = "Export or import settings & library (cookies excluded)"
    override val exportBackupBtn: String = "Export"
    override val importBackupBtn: String = "Import"
    override val backupExportedToast: String = "Backup exported successfully!"
    override val backupImportedToast: String = "Backup restored successfully!"
    override val backupFailedToast: String = "Backup operation failed."
    override val waAutoSaveLabel: String = "Auto-Save Watched Statuses"
    override val waAutoSaveHint: String = "Automatically save new WhatsApp statuses when opened"
    override val waAutoSavedToastPrefix: String = "Auto-saved statuses:"
    override val localToolsTitle: String = "Local Video Tools"
    override val localToolsSubtitle: String = "Convert or compress any video on your device offline (built-in FFmpeg)."
    override val localToolsPickVideo: String = "Select Video from Phone"
    override val localToolsExtractAudio: String = "Extract Audio"
    override val localToolsCompress720: String = "Compress 720p"
    override val localToolsCompress480: String = "Compress 480p"
    override val localToolsRunBtn: String = "Start Processing"
    override val localToolsProcessing: String = "Processing locally..."
    override val localToolsDoneToast: String = "Saved to Library!"
    override val localToolsFailedToast: String = "Local processing failed."
    override val localToolsButtonLabel: String = "Video Tools"
    override val openExternallyMenu: String = "Open externally"
    override val tabSettings: String = "Settings"
    override val tabAccountsTools: String = "Accounts & Tools"
    override val tabAbout: String = "About"
    override val groupGeneralTitle: String = "Appearance & General"
    override val groupDownloadsTitle: String = "Downloads & Quality"
    override val groupStorageTitle: String = "Storage & Backup"
    override val groupUpdatesTitle: String = "Updates & Engine"
    override val videoPlaybackError: String = "Could not play this video format in-app."
}

object ArabicStrings : AppStrings {
    override val appTitle: String = "Rahabi Downloader"
    override val langToggle: String = "EN"
    override val navDownload: String = "التحميل"
    override val navStatus: String = "الحالات"
    override val navQueue: String = "الطابور"
    override val navLibrary: String = "المكتبة"
    override val urlLabel: String = "رابط الفيديو أو القائمة"
    override val urlPlaceholder: String = "يوتيوب، فيسبوك، إنستجرام، تيك توك، إكس..."
    override val paste: String = "لصق"
    override val fetchInfo: String = "جلب التفاصيل"
    override val fetchingInfo: String = "جاري جلب تفاصيل الفيديو والأحجام..."
    override val loadingSizes: String = "جاري حساب الدقات والأحجام..."
    override val clear: String = "مسح"
    override val previewQualityTitle: String = "اختر الدقة (مع الحجم التقريبي)"
    override val sizeUnknown: String = "حجم تلقائي"
    override val modeTitle: String = "وضع التحميل"
    override val modeSingle: String = "فيديو مفرد"
    override val modePlaylist: String = "قائمة تشغيل"
    override val modeAudio: String = "صوت MP3"
    override val modeSingleShort: String = "فيديو"
    override val modePlaylistShort: String = "قائمة تشغيل"
    override val modeAudioShort: String = "صوت MP3"
    override val qualityTitle: String = "الجودة الافتراضية"
    override val quality4k: String = "4K"
    override val qualityCompatible: String = "1080p"
    override val qualityBest: String = "أعلى جودة"
    override val quality720: String = "720p"
    override val audioBitrateTitle: String = "جودة الصوت"
    override val subtitlesLabel: String = "تحميل ودمج الترجمة"
    override val subtitlesHint: String = "العربية والإنجليزية"
    override val startDownload: String = "بدء التحميل"
    override val addToQueue: String = "إضافة للطابور"
    override val addedToQueue: String = "تمت الإضافة لقائمة التحميل!"
    override val clipboardDetectedSuffix: String = "في الحافظة · اضغط للصق"
    override val supportedPlatformsHint: String = "يوتيوب · فيسبوك · إنستجرام · تيك توك · إكس · دايلي موشن · ريديت"
    override val invalidUrl: String = "من فضلك أدخل رابط فيديو أو قائمة يبدأ بـ http أو https."
    override val pause: String = "إيقاف مؤقت"
    override val resume: String = "استئناف"
    override val retry: String = "إعادة"
    override val cancel: String = "إلغاء"
    override val statusQueued: String = "في الانتظار"
    override val statusPreparing: String = "جاري التجهيز..."
    override val statusDownloading: String = "جاري التحميل"
    override val statusPaused: String = "متوقف مؤقتاً"
    override val statusSaving: String = "جاري الحفظ..."
    override val statusCompleted: String = "مكتمل"
    override val statusFailed: String = "فشل"
    override val statusCancelled: String = "ملغي"
    override val savedFolderHint: String = "محفوظ في Downloads/RahabiDownloader"
    override val queueEmptyTitle: String = "قائمة الانتظار فارغة"
    override val queueEmptyDesc: String = "أضف أي فيديو أو قائمة أو ملف MP3 من تبويب التحميل للتحكم بالإيقاف والاستئناف من هنا."
    override val clearFinished: String = "مسح المكتمل"
    override val liveLogs: String = "سجل التشغيل المباشر"
    override val copyLogs: String = "نسخ"
    override val clearLogs: String = "مسح"
    override val logsEmpty: String = "لا توجد سجلات تشغيل بعد."
    override val updateEngine: String = "تحديث محرك التحميل"
    override val updatingEngine: String = "جاري تحديث محرك التحميل..."
    override val engineUpdated: String = "تم تحديث محرك التحميل لأحدث إصدار."
    override val engineUpToDate: String = "محرك التحميل محدّث بالفعل لأحدث إصدار."
    override val engineUpdateFailed: String = "تعذّر تحديث محرك التحميل، تأكد من الاتصال بالإنترنت."
    override val historyEmptyTitle: String = "المكتبة فارغة"
    override val historyEmptyDesc: String = "الفيديوهات والملفات الصوتية المحفوظة في Downloads/RahabiDownloader ستظهر هنا."
    override val openFile: String = "فتح"
    override val shareFile: String = "مشاركة"
    override val deleteItem: String = "إزالة"
    override val playlistBadge: String = "قائمة تشغيل"
    override val videosCountLabel: String = "فيديو"
    override val loadingPlaylist: String = "جاري جلب فيديوهات القائمة..."
    override val playlistAddedPrefix: String = "تمت إضافة القائمة"
    override val queueFilterAll: String = "الكل"
    override val queueFilterRemaining: String = "المتبقي"
    override val queueFilterCompleted: String = "المكتمل"
    override val queueSummaryDone: String = "تم"
    override val queueSummaryRemaining: String = "متبقي"
    override val queueSummaryFailed: String = "فشل"
    override val pauseAll: String = "إيقاف الكل"
    override val resumeRemaining: String = "استئناف المتبقي"
    override val selectPlaylistVideos: String = "اختر فيديوهات القائمة"
    override val selectAll: String = "تحديد الكل"
    override val deselectAll: String = "إلغاء التحديد"
    override val doneLabel: String = "تم"
    override val selectedCountLabel: String = "محدد"
    override val searchLibraryPlaceholder: String = "ابحث في ملفاتك المحملة..."
    override val libraryFilterAll: String = "الكل"
    override val libraryFilterVideos: String = "فيديو"
    override val libraryFilterAudio: String = "صوت"
    override val libraryFilterPhotos: String = "صور"
    override val downloadedBadge: String = "تم التحميل"
    override val openFolder: String = "فتح المجلد"
    override val goToDownload: String = "ابدأ أول تحميل"
    override val backToDownload: String = "الانتقال للتحميل"
    override val noSearchResults: String = "لا توجد ملفات مطابقة للبحث"
    override val aboutTitle: String = "الإعدادات وحول التطبيق"
    override val aboutTagline: String = "تطبيق أندرويد مجاني ومفتوح المصدر لتحميل الفيديوهات والصوتيات من يوتيوب، فيسبوك، إنستجرام، تيك توك وإكس بدون إعلانات."
    override val updatesSectionTitle: String = "التحديثات"
    override val checkAppUpdate: String = "فحص تحديث التطبيق"
    override val checkingAppUpdate: String = "جاري الفحص..."
    override val appUpToDate: String = "أنت تستخدم أحدث إصدار من التطبيق!"
    override val appUpdateCheckFailed: String = "تعذّر فحص تحديثات التطبيق، تأكد من الاتصال بالإنترنت."
    override val updateAvailableTitle: String = "يتوفر تحديث جديد"
    override val whatsNewLabel: String = "ما الجديد في هذا الإصدار"
    override val updateNow: String = "تحديث الآن"
    override val later: String = "لاحقاً"
    override val downloadingUpdate: String = "جاري تحميل التحديث..."
    override val installNow: String = "تثبيت الآن"
    override val allowInstallPermission: String = "السماح بتثبيت التحديث"
    override val installPermissionHint: String = "يتطلب أندرويد تفعيل خيار «السماح من هذا المصدر» مرة واحدة فقط لإتمام التثبيت."
    override val cancelUpdate: String = "إلغاء"
    override val continueInBackground: String = "متابعة في الخلفية"
    override val pauseUpdate: String = "إيقاف مؤقت"
    override val resumeUpdate: String = "استئناف التحميل"
    override val updatePausedLabel: String = "تم إيقاف التحديث مؤقتاً (قابل للاستئناف)"
    override val updateDownloadingBgBanner: String = "جاري تحميل تحديث التطبيق في الخلفية"
    override val updatePausedBgBanner: String = "تحديث التطبيق متوقف · اضغط للاستئناف"
    override val updateReadyBgBanner: String = "تحديث التطبيق جاهز · اضغط للتثبيت"
    override val settingsSectionTitle: String = "إعدادات والتحكم في التطبيق"
    override val ytDlpChannelLabel: String = "قناة تحديث محرك التحميل"
    override val ytDlpChannelHint: String = "القناة السريعة تحصل على إصلاحات إنستجرام ويوتيوب بشكل أسرع"
    override val channelNightly: String = "سريع (موصى به)"
    override val channelStable: String = "مستقر"
    override val autoUpdateEngineLabel: String = "التحديث التلقائي لمحرك التحميل"
    override val autoUpdateEngineHint: String = "تحديث محرك الاستخراج يومياً في الخلفية"
    override val autoCheckAppUpdateLabel: String = "فحص تحديثات التطبيق تلقائياً"
    override val autoCheckAppUpdateHint: String = "فحص إصدارات GitHub الجديدة تلقائياً"
    override val wifiOnlyLabel: String = "التحميل عبر Wi-Fi فقط"
    override val wifiOnlyHint: String = "إيقاف التحميل والتحديثات مؤقتاً عند استخدام بيانات الهاتف"
    override val clipboardAutoDetectLabel: String = "اكتشاف الروابط من الحافظة تلقائياً"
    override val clipboardAutoDetectHint: String = "اقتراح لصق الروابط المدعومة عند فتح التطبيق"
    override val clearCacheLabel: String = "مسح الكاش والملفات المؤقتة"
    override val clearCacheHint: String = "حذف الملفات المؤقتة ومخلفات التحديث"
    override val clearCacheAction: String = "مسح"
    override val cacheClearedToast: String = "تم مسح الكاش والملفات المؤقتة بنجاح"
    override val wifiOnlyBlockedMsg: String = "وضع Wi-Fi فقط مفعّل. اتصل بالواي فاي أو أوقف الخيار من الإعدادات."
    override val noVideoPhotoPostHint: String = "هذا المنشور على إنستجرام يحتوي على صور فقط بدون فيديو. اربط حساب إنستجرام محلياً أو أعد الربط لتحميل الصور."
    override val photoPostBadge: String = "منشور صور"
    override val photosCountLabel: String = "صور"
    override val featuresSectionTitle: String = "مميزات التطبيق"
    override val feat1Title: String = "دعم جميع منصات التواصل بجودات حتى 4K"
    override val feat1Desc: String = "تحميل الفيديوهات مع معاينة الدقة والحجم من يوتيوب، فيسبوك، إنستجرام، تيك توك، إكس، ريديت والمزيد."
    override val feat2Title: String = "استخراج صوت MP3 بجودات متعددة"
    override val feat2Desc: String = "دعم 320 / 192 / 128 kbps مع دمج صورة الغلاف وبيانات المقطع تلقائياً."
    override val feat3Title: String = "قوائم التشغيل الذكية والقابلة للاستئناف"
    override val feat3Desc: String = "اختيار فيديوهات محددة من القائمة، متابعة عدّاد تم/متبقي، وفتح المكتمل فوراً أثناء التحميل."
    override val feat4Title: String = "طابور في الخلفية وإيقاف واستئناف حقيقي"
    override val feat4Desc: String = "إيقاف كل المهام أو مهمة واحدة واستئناف الباقي دون فقدان ما تم تحميله."
    override val feat5Title: String = "تصميم ثنائي اللغة والوضع الليلي والفاتح"
    override val feat5Desc: String = "دعم كامل للعربية (RTL) والإنجليزية مع مكتبة وسائط سريعة البحث."
    override val feat6Title: String = "ربط الحسابات محلياً للستوري والفيديو الخاص"
    override val feat6Desc: String = "حفظ كوكيز Instagram وFacebook وX وTikTok على هاتفك فقط بدون أي سيرفر خارجي."
    override val accountsSectionTitle: String = "الحسابات المرتبطة (كوكيز محلية)"
    override val accountsSectionSubtitle: String = "تسجيل دخول اختياري على جهازك فقط لتحميل الستوري والريلز والفيديوهات الخاصة بأمان."
    override val useCookiesLabel: String = "استخدام الكوكيز المحفوظة في التحميل"
    override val useCookiesHint: String = "تضمين جلسة الحساب تلقائياً عند التوفر"
    override val accountConnected: String = "متصل محلياً"
    override val accountNotConnected: String = "غير مرتبط"
    override val connectAccount: String = "ربط"
    override val reconnectAccount: String = "إعادة الربط"
    override val disconnectAccount: String = "فصل"
    override val accountConnectedToast: String = "تم ربط الحساب محلياً بنجاح"
    override val accountDisconnectedToast: String = "تم فصل الحساب ومسح الكوكيز"
    override val accountNoCookiesFound: String = "لم يكتمل تسجيل الدخول بعد. أكمل الدخول لحسابك أولاً ثم اضغط حفظ الربط."
    override val cookiesCountSuffix: String = "كوكي"
    override val loginScreenSubtitle: String = "تسجيل دخول محلي على جهازك فقط"
    override val loginPrivacyNotice: String = "بيانات الدخول والكوكيز تُحفظ مشفرة داخل جهازك فقط ولا يتم إرسالها لأي خادم خارجي."
    override val loginSessionDetected: String = "تم اكتشاف جلسة دخول نشطة · جاهز للحفظ"
    override val loginWaitingHint: String = "سجّل الدخول لحسابك بالأعلى ثم اضغط حفظ الربط"
    override val saveConnection: String = "حفظ الربط"
    override val refreshPage: String = "تحديث"
    override val linkedLocallyBadge: String = "مرتبط محلياً"
    override val linkForStoriesChip: String = "اربط الحساب للستوري / الخاص"
    override val authErrorPromptTitle: String = "هذا المقطع يتطلب تسجيل الدخول محلياً أو تجديد جلسة الحساب."
    override val authErrorConnectButton: String = "ربط الحساب وإعادة المحاولة"
    override val authErrorReconnectButton: String = "تحديث الربط وإعادة المحاولة"
    override val engineErrorPromptTitle: String = "تغيّرت استجابة المنصة أو تحتاج لتحديث محرك التحميل أو تجديد جلسة الحساب."
    override val updateEngineAndRetryButton: String = "تحديث محرك التحميل وإعادة المحاولة"
    override val developerSectionTitle: String = "عن المطوّر والعمل"
    override val developerName: String = "معاذ الرحبي"
    override val developerRole: String = "مهندس برمجيات أول · Data Gear (القاهرة)"
    override val developerBio: String = "مهندس برمجيات متخصّص في تطوير الأنظمة المالية والمصرفية مثل مكافحة غسل الأموال (AML) وكشف الاحتيال ومراقبة التداول ببنية متعددة المستأجرين (Java, Spring Boot, Angular, Oracle SQL)، بالإضافة لتطوير تطبيقات مفتوحة المصدر للأندرويد وسطح المكتب."
    override val developerEduChip: String = "بكالوريوس حاسبات القاهرة"
    override val developerCertChip: String = "IBM AI Analyst"
    override val linksSectionTitle: String = "الروابط والتواصل"
    override val linkPortfolio: String = "الموقع الشخصي (Portfolio)"
    override val linkPortfolioSub: String = "moaath-rahabi.github.io"
    override val linkToolsHub: String = "مركز الأدوات والتطبيقات المجانية"
    override val linkToolsHubSub: String = "أدوات ويب وبرامج كمبيوتر وأندرويد مجانية"
    override val linkGitHub: String = "حساب GitHub"
    override val linkGitHubSub: String = "github.com/moaath-rahabi"
    override val linkAppRepo: String = "مستودع التطبيق والإصدارات"
    override val linkAppRepoSub: String = "الكود المصدري وسجل التحديثات"
    override val linkEmail: String = "التواصل عبر البريد الإلكتروني"
    override val linkEmailSub: String = "mo2222ath@gmail.com"
    override val shareApp: String = "مشاركة التطبيق"
    override val shareAppSub: String = "أرسل رابط تحميل التطبيق لأصدقائك"
    override val shareAppMessage: String = "حمّل تطبيق Rahabi Downloader للأندرويد (يوتيوب، فيسبوك، إنستجرام، تيك توك، إكس وحفظ حالات واتساب — مجاني وبدون إعلانات): https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/latest"
    override val waSourceNormal: String = "واتساب"
    override val waSourceBusiness: String = "واتساب الأعمال"
    override val waFilterAll: String = "الكل"
    override val waFilterImages: String = "صور"
    override val waFilterVideos: String = "فيديوهات"
    override val waSetupTitle: String = "احفظ حالات واتساب على جهازك بضغطة واحدة"
    override val waSetupSubtitle: String = "امنح صلاحية مرة واحدة فقط لمجلد حالات واتساب (.Statuses) عبر منتقي أندرويد الرسمي — بدون إنترنت وبدون إعلانات."
    override val waStep1: String = "افتح واتساب وشاهد الصور أو الفيديوهات التي تريد حفظها أولاً."
    override val waStep2: String = "اضغط «منح صلاحية المجلد» بالأسفل لفتح مجلد .Statuses."
    override val waStep3: String = "اضغط «استخدام هذا المجلد» مرة واحدة — وستظهر الحالات هنا تلقائياً."
    override val waHiddenFolderHint: String = "تلميح: إذا لم يظهر مجلد .Statuses في أندرويد 14–16، اضغط ⋮ بالأعلى ← إظهار الملفات المخفية، أو اختر مجلد Media / WhatsApp."
    override val waGrantAccessBtn: String = "منح صلاحية المجلد"
    override val waPrivacyFootnote: String = "نستخدم واجهة أندرويد الرسمية (للقراءة فقط). الحالات المحفوظة تُخزّن مباشرة في المعرض داخل RahabiStatus."
    override val waEmptyTitle: String = "لا توجد حالات ظاهرة حالياً"
    override val waEmptySubtitle: String = "شاهد أي حالة صورة أو فيديو داخل واتساب أولاً ثم اضغط تحديث هنا، أو أعد اختيار مجلد .Statuses."
    override val waRefreshBtn: String = "تحديث"
    override val waChangeFolderBtn: String = "المجلد"
    override val waSavedBadge: String = "محفوظة"
    override val waSaveBtn: String = "حفظ"
    override val waSaveAllBtn: String = "حفظ الكل"
    override val waSavedToast: String = "تم حفظ الحالة في معرض الصور!"
    override val waSaveAllToastPrefix: String = "تم حفظ الحالات:"
    override val waSaveFailedToast: String = "تعذّر حفظ الحالة."
    override val waFolderConnectedToast: String = "تم ربط مجلد حالات واتساب بنجاح!"
    override val waFolderErrorToast: String = "تعذّر قراءة هذا المجلد. يرجى السماح بالوصول إلى مجلد .Statuses."
    override val waPlayVideoBtn: String = "تشغيل الفيديو"
    override val waPhotoLabel: String = "صورة"
    override val waVideoLabel: String = "فيديو"
    override val removeFromQueue: String = "إزالة من الطابور"
    override val clearAllQueue: String = "مسح الكل"
    override val clearAllQueueConfirmTitle: String = "مسح الطابور بالكامل؟"
    override val clearAllQueueConfirmMsg: String = "سيتم حذف جميع العناصر من قائمة الطابور داخل التطبيق فقط. الملفات المحفوظة على هاتفك لن تُحذف."
    override val clearAllLibrary: String = "مسح الكل"
    override val clearAllLibraryConfirmTitle: String = "مسح سجل المكتبة؟"
    override val clearAllLibraryConfirmMsg: String = "سيتم مسح القائمة من داخل التطبيق فقط. ملفاتك المحمّلة ستبقى محفوظة بأمان على هاتفك."
    override val confirmClearBtn: String = "مسح"
    override val sortNewest: String = "الأحدث"
    override val sortLargest: String = "الأكبر حجماً"
    override val sortName: String = "الاسم"
    override val copyLink: String = "نسخ الرابط"
    override val linkCopiedToast: String = "تم نسخ رابط المصدر!"
    override val duplicateInQueueBanner: String = "هذا الرابط موجود بالفعل في الطابور."
    override val duplicateInLibraryBanner: String = "هذا الرابط محمّل بالفعل في المكتبة."
    override val openExistingBtn: String = "فتح"
    override val batchLinksDetectedPrefix: String = "تحميل متعدد:"
    override val batchLinksDetectedSuffix: String = "روابط مكتشفة"
    override val addBatchToQueuePrefix: String = "إضافة الكل للطابور"
    override val batchAddedToastPrefix: String = "تمت إضافة الروابط للطابور:"
    override val customizeOptionsToggle: String = "تعديل الاسم / قصّ المقطع"
    override val customFilenameLabel: String = "اسم الملف (اختياري)"
    override val customFilenamePlaceholder: String = "اتركه فارغاً لاستخدام العنوان الأصلي"
    override val trimSectionLabel: String = "قصّ وتحميل جزء محدد (اختياري)"
    override val clipStartLabel: String = "البداية (مثال 00:30)"
    override val clipEndLabel: String = "النهاية (مثال 01:00)"
    override val clipHint: String = "الصيغة: ثوانٍ أو MM:SS أو HH:MM:SS. اتركه فارغاً لتحميل الفيديو كاملاً."
    override val invalidClipRangeError: String = "وقت القص غير صحيح. استخدم MM:SS أو HH:MM:SS واجعل النهاية بعد البداية."
    override val saveThumbnailBtn: String = "حفظ الغلاف"
    override val thumbnailSavedToast: String = "تم حفظ صورة الغلاف في Pictures/RahabiDownloader!"
    override val thumbnailSaveFailedToast: String = "تعذّر حفظ صورة الغلاف."
    override val sponsorBlockLabel: String = "تخطي الإعلانات المدمجة (YouTube)"
    override val sponsorBlockHint: String = "حذف فقرات الرعاة والمقدمات الترويجية تلقائياً"
    override val waSelectedCountSuffix: String = "محدد"
    override val waSaveSelectedBtn: String = "حفظ"
    override val waShareSelectedBtn: String = "مشاركة"
    override val waRepostBtn: String = "إعادة نشر"
    override val waLongPressHint: String = "اضغط مطوّلاً للتحديد المتعدد"
    override val themeModeLabel: String = "مظهر التطبيق"
    override val themeDark: String = "داكن"
    override val themeLight: String = "فاتح"
    override val themeSystem: String = "النظام"
    override val audioFormatTitle: String = "صيغة الصوت"
    override val subtitleLangLabel: String = "لغة الترجمة"
    override val subtitleLangAll: String = "الكل"
    override val subtitlesOnlyLabel: String = "ترجمة فقط (.srt)"
    override val splitChaptersLabel: String = "تقسيم بالفصول"
    override val speedLimitLabel: String = "الحد الأقصى للسرعة"
    override val filenameTemplateLabel: String = "قالب تسمية الملفات"
    override val tmplTitle: String = "العنوان"
    override val tmplUploaderTitle: String = "القناة - العنوان"
    override val tmplTitleQuality: String = "العنوان [دقة]"
    override val tmplDateTitle: String = "التاريخ_العنوان"
    override val autoRetryLabel: String = "إعادة المحاولة تلقائياً عند عودة النت"
    override val autoRetryHint: String = "يعيد تحميل المهام التي فشلت بسبب الشبكة (حتى 3 مرات)"
    override val customSaveFolderLabel: String = "مجلد الحفظ المخصص (SD / مجلد)"
    override val customSaveFolderDefault: String = "الافتراضي: Downloads/RahabiDownloader"
    override val customSaveFolderCustom: String = "تم تحديد مجلد مخصص"
    override val chooseFolderBtn: String = "اختيار"
    override val resetFolderBtn: String = "افتراضي"
    override val customFolderSetToast: String = "تم تحديث مجلد الحفظ المخصص!"
    override val customFolderResetToast: String = "تم إعادة مجلد الحفظ للافتراضي."
    override val backupSectionLabel: String = "نسخ احتياطي واستعادة (JSON)"
    override val backupSectionHint: String = "تصدير أو استيراد الإعدادات والمكتبة (بدون الكوكيز)"
    override val exportBackupBtn: String = "تصدير"
    override val importBackupBtn: String = "استيراد"
    override val backupExportedToast: String = "تم تصدير النسخة الاحتياطية بنجاح!"
    override val backupImportedToast: String = "تمت استعادة النسخة الاحتياطية بنجاح!"
    override val backupFailedToast: String = "تعذّرت عملية النسخ الاحتياطي."
    override val waAutoSaveLabel: String = "الحفظ التلقائي لحالات واتساب"
    override val waAutoSaveHint: String = "حفظ الحالات الجديدة تلقائياً عند فتح تبويب الحالات"
    override val waAutoSavedToastPrefix: String = "تم الحفظ التلقائي للحالات:"
    override val localToolsTitle: String = "أدوات الفيديو المحلية"
    override val localToolsSubtitle: String = "حوّل أو اضغط أي فيديو على هاتفك بدون إنترنت عبر محرك FFmpeg المدمج."
    override val localToolsPickVideo: String = "اختر فيديو من الهاتف"
    override val localToolsExtractAudio: String = "استخراج صوت"
    override val localToolsCompress720: String = "ضغط 720p"
    override val localToolsCompress480: String = "ضغط 480p"
    override val localToolsRunBtn: String = "بدء المعالجة"
    override val localToolsProcessing: String = "جاري المعالجة محلياً..."
    override val localToolsDoneToast: String = "تم الحفظ في المكتبة!"
    override val localToolsFailedToast: String = "تعذّرت معالجة الفيديو."
    override val localToolsButtonLabel: String = "أدوات الفيديو"
    override val openExternallyMenu: String = "فتح بتطبيق خارجي"
    override val tabSettings: String = "الإعدادات"
    override val tabAccountsTools: String = "الحسابات والأدوات"
    override val tabAbout: String = "حول"
    override val groupGeneralTitle: String = "المظهر والسلوك"
    override val groupDownloadsTitle: String = "التحميل والجودة"
    override val groupStorageTitle: String = "التخزين والنسخ الاحتياطي"
    override val groupUpdatesTitle: String = "التحديثات والمحرك"
    override val videoPlaybackError: String = "تعذّر تشغيل صيغة هذا الفيديو داخل التطبيق."
}

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.AR) ArabicStrings else EnglishStrings
