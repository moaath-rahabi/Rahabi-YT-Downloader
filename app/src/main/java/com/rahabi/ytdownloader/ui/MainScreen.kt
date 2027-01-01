package com.rahabi.ytdownloader.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahabi.ytdownloader.engine.CookieStore
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.model.LibrarySortOrder
import com.rahabi.ytdownloader.model.LinkedAccountStatus
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.PlaylistEntryItem
import com.rahabi.ytdownloader.model.QualityOption
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.TaskStatus
import com.rahabi.ytdownloader.model.ThemeMode
import com.rahabi.ytdownloader.model.VideoPreview
import com.rahabi.ytdownloader.model.WhatsAppStatusItem
import com.rahabi.ytdownloader.service.MiniAudioPlayer
import com.rahabi.ytdownloader.service.MiniPlayerState
import com.rahabi.ytdownloader.ui.components.CircularIconAction
import com.rahabi.ytdownloader.ui.components.EmeraldGradientButton
import com.rahabi.ytdownloader.ui.components.EmeraldProgressBar
import com.rahabi.ytdownloader.ui.components.EmeraldToastBanner
import com.rahabi.ytdownloader.ui.components.EmptyStateView
import com.rahabi.ytdownloader.ui.components.FloatingGlassBottomBar
import com.rahabi.ytdownloader.ui.components.RahabiCard
import com.rahabi.ytdownloader.ui.components.RahabiSegmentedControl
import com.rahabi.ytdownloader.ui.components.RahabiTopBar
import com.rahabi.ytdownloader.ui.theme.TabularNumberStyle
import com.rahabi.ytdownloader.ui.theme.rahabiColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
    val urlError by viewModel.urlError.collectAsStateWithLifecycle()
    val customFileNameInput by viewModel.customFileNameInput.collectAsStateWithLifecycle()
    val clipStartInput by viewModel.clipStartInput.collectAsStateWithLifecycle()
    val clipEndInput by viewModel.clipEndInput.collectAsStateWithLifecycle()
    val duplicateMatch by viewModel.duplicateMatch.collectAsStateWithLifecycle()
    val isSavingThumbnail by viewModel.isSavingThumbnail.collectAsStateWithLifecycle()
    val splitByChapters by viewModel.splitByChapters.collectAsStateWithLifecycle()
    val subtitlesOnly by viewModel.subtitlesOnly.collectAsStateWithLifecycle()
    val isProcessingLocalTool by viewModel.isProcessingLocalTool.collectAsStateWithLifecycle()
    val localToolMessage by viewModel.localToolMessage.collectAsStateWithLifecycle()
    val miniPlayerState by MiniAudioPlayer.state.collectAsStateWithLifecycle()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val selectedOptionId by viewModel.selectedOptionId.collectAsStateWithLifecycle()
    val isLoadingPreview by viewModel.isLoadingPreview.collectAsStateWithLifecycle()
    val isLoadingSizes by viewModel.isLoadingSizes.collectAsStateWithLifecycle()
    val isExpandingPlaylist by viewModel.isExpandingPlaylist.collectAsStateWithLifecycle()
    val playlistEntries by viewModel.playlistEntries.collectAsStateWithLifecycle()
    val selectedPlaylistIds by viewModel.selectedPlaylistIds.collectAsStateWithLifecycle()
    val previewError by viewModel.previewError.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val isUpdating by viewModel.isUpdatingEngine.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val linkedAccounts by viewModel.linkedAccounts.collectAsStateWithLifecycle()
    val whatsAppState by viewModel.whatsAppState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val strings = remember(settings.language) { stringsFor(settings.language) }
    val resolvedDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val layoutDirection = if (settings.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val config = LocalConfiguration.current
    val isCompactHeight = config.screenHeightDp < 700
    val isCompactWidth = config.screenWidthDp < 360
    val horizontalPad = if (isCompactWidth) 12.dp else 16.dp
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var showLocalToolsDialog by remember { mutableStateOf(false) }
    var activeLoginPlatform by remember { mutableStateOf<SocialAccountPlatform?>(null) }
    var activeStatusPreview by remember { mutableStateOf<WhatsAppStatusItem?>(null) }
    var activeVideoList by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var activeVideoIndex by remember { mutableIntStateOf(-1) }

    BackHandler(enabled = showAboutScreen && activeLoginPlatform == null && activeStatusPreview == null && activeVideoIndex < 0) {
        showAboutScreen = false
    }

    val activeQueueCount = tasks.count {
        it.status == TaskStatus.QUEUED ||
            it.status == TaskStatus.PREPARING ||
            it.status == TaskStatus.DOWNLOADING ||
            it.status == TaskStatus.PAUSED ||
            it.status == TaskStatus.SAVING
    }
    val hasFailedTasks = tasks.any { it.status == TaskStatus.FAILED }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(4000L)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            viewModel.refreshWhatsAppStatuses()
        }
    }

    LaunchedEffect(showAboutScreen) {
        if (showAboutScreen) {
            viewModel.refreshCacheSize()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(modifier = Modifier.fillMaxSize()) {
        val loginPlatform = activeLoginPlatform
        if (loginPlatform != null) {
            SocialLoginScreen(
                platform = loginPlatform,
                strings = strings,
                horizontalPad = horizontalPad,
                onSaveSession = { userAgent -> viewModel.savePlatformCookies(loginPlatform, userAgent) },
                onBack = { activeLoginPlatform = null }
            )
        } else if (showAboutScreen) {
            AboutScreen(
                strings = strings,
                settings = settings,
                horizontalPad = horizontalPad,
                updateState = updateState,
                isUpdatingEngine = isUpdating,
                cacheSizeBytes = cacheSizeBytes,
                linkedAccounts = linkedAccounts,
                onBack = { showAboutScreen = false },
                onCheckAppUpdate = { viewModel.checkForAppUpdate(manual = true) },
                onReopenUpdateDialog = viewModel::reopenUpdateDialog,
                onUpdateEngine = { viewModel.updateYtDlp(silent = false) },
                onSelectYtDlpChannel = viewModel::setYtDlpChannel,
                onToggleAutoUpdateEngine = viewModel::setAutoUpdateEngine,
                onToggleAutoCheckAppUpdates = viewModel::setAutoCheckAppUpdates,
                onToggleWifiOnly = viewModel::setWifiOnlyDownloads,
                onToggleClipboardAutoDetect = viewModel::setClipboardAutoDetect,
                onToggleSponsorBlock = viewModel::setSponsorBlockEnabled,
                onSelectThemeMode = viewModel::setThemeMode,
                onSelectAudioFormat = viewModel::setAudioFormat,
                onSelectSubtitleLangMode = viewModel::setSubtitleLangMode,
                onSelectSpeedLimit = viewModel::setSpeedLimit,
                onSelectFilenameTemplate = viewModel::setFilenameTemplate,
                onToggleAutoRetry = viewModel::setAutoRetryOnReconnect,
                onToggleWaAutoSave = viewModel::setWaAutoSaveStatuses,
                onPickCustomFolder = viewModel::setCustomSaveFolder,
                onResetCustomFolder = viewModel::clearCustomSaveFolder,
                onExportBackup = viewModel::exportBackup,
                onImportBackup = viewModel::importBackup,
                onOpenLocalTools = { showLocalToolsDialog = true },
                onClearCache = viewModel::clearAppCache,
                onToggleUseCookies = viewModel::setUseCookies,
                onConnectAccount = { activeLoginPlatform = it },
                onDisconnectAccount = viewModel::disconnectPlatform
            )
        } else {
            Scaffold(
                containerColor = colors.background,
                topBar = {
                    RahabiTopBar(
                        title = strings.appTitle,
                        langLabel = strings.langToggle,
                        darkTheme = resolvedDark,
                        hasUpdateAvailable = updateState.availableUpdate != null,
                        aboutContentDesc = strings.aboutTitle,
                        horizontalPadding = horizontalPad,
                        compact = isCompactHeight,
                        onToggleLang = viewModel::toggleLanguage,
                        onToggleTheme = { viewModel.toggleTheme(resolvedDark) },
                        onOpenAbout = { showAboutScreen = true }
                    )
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = miniPlayerState.currentItem != null,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(150))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                MiniAudioPlayerBar(
                                    state = miniPlayerState,
                                    horizontalPad = horizontalPad,
                                    onTogglePlayPause = MiniAudioPlayer::togglePlayPause,
                                    onPrevious = { MiniAudioPlayer.playPrevious(context) },
                                    onNext = { MiniAudioPlayer.playNext(context) },
                                    onSeekTo = MiniAudioPlayer::seekTo,
                                    onClose = MiniAudioPlayer::stop
                                )
                            }
                        }
                        FloatingGlassBottomBar(
                            selectedTab = selectedTab,
                            labels = listOf(
                                strings.navDownload,
                                strings.navStatus,
                                strings.navQueue,
                                strings.navLibrary
                            ),
                            statusCount = whatsAppState.items.count { !it.isSaved },
                            activeQueueCount = activeQueueCount,
                            hasFailedTasks = hasFailedTasks,
                            libraryCount = history.size,
                            compact = isCompactHeight,
                            onSelectTab = { selectedTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                val bottomContentPadding = innerPadding.calculateBottomPadding() + 14.dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .padding(top = innerPadding.calculateTopPadding())
                        .imePadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                    ) {
                        val showBgUpdateBar = updateState.availableUpdate != null &&
                            updateState.dialogDismissed &&
                            (updateState.isDownloading || updateState.isPaused || updateState.downloadedApkFile != null)
                        AnimatedVisibility(
                            visible = showBgUpdateBar,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(200))
                        ) {
                            updateState.availableUpdate?.let { pending ->
                                val pct = (updateState.downloadProgress * 100f).toInt().coerceIn(0, 100)
                                val label = when {
                                    updateState.downloadedApkFile != null -> "${strings.updateReadyBgBanner} (v${pending.versionName})"
                                    updateState.isDownloading -> "${strings.updateDownloadingBgBanner} · $pct%"
                                    else -> "${strings.updatePausedBgBanner} ($pct%)"
                                }
                                Surface(
                                    onClick = viewModel::reopenUpdateDialog,
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.emeraldTint,
                                    border = BorderStroke(1.dp, colors.emeraldBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = horizontalPad, vertical = 6.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SystemUpdateAlt,
                                                contentDescription = null,
                                                tint = colors.emerald,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = colors.emerald,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (updateState.isDownloading || updateState.isPaused) {
                                            EmeraldProgressBar(progress = updateState.downloadProgress, height = 4.dp)
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = bannerMessage != null,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(200))
                        ) {
                            bannerMessage?.let { msg ->
                                EmeraldToastBanner(
                                    message = msg,
                                    onDismiss = viewModel::dismissBanner,
                                    modifier = Modifier.padding(horizontal = horizontalPad, vertical = 6.dp)
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                            },
                            label = "tabSwitch",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                0 -> DownloadTabContent(
                                    strings = strings,
                                    settings = settings,
                                    urlInput = urlInput,
                                    urlError = urlError,
                                    customFileNameInput = customFileNameInput,
                                    clipStartInput = clipStartInput,
                                    clipEndInput = clipEndInput,
                                    duplicateMatch = duplicateMatch,
                                    isSavingThumbnail = isSavingThumbnail,
                                    preview = preview,
                                    selectedOptionId = selectedOptionId,
                                    selectedPlaylistCount = selectedPlaylistIds.size,
                                    isLoadingPreview = isLoadingPreview,
                                    isLoadingSizes = isLoadingSizes,
                                    isExpandingPlaylist = isExpandingPlaylist,
                                    isUpdatingEngine = isUpdating,
                                    hasActiveQueue = activeQueueCount > 0,
                                    previewError = previewError,
                                    isCompactHeight = isCompactHeight,
                                    isCompactWidth = isCompactWidth,
                                    horizontalPad = horizontalPad,
                                    bottomContentPadding = bottomContentPadding,
                                    linkedAccounts = linkedAccounts,
                                    onUrlChange = viewModel::onUrlChange,
                                    onCustomFileNameChange = viewModel::onCustomFileNameChange,
                                    onClipStartChange = viewModel::onClipStartChange,
                                    onClipEndChange = viewModel::onClipEndChange,
                                    onSaveThumbnail = viewModel::savePreviewThumbnail,
                                    onPasteAndFetch = viewModel::applySharedText,
                                    onFetchPreview = viewModel::fetchPreview,
                                    onOpenPlaylistPicker = { showPlaylistSheet = true },
                                    onConnectAccount = { activeLoginPlatform = it },
                                    onUpdateEngineAndRetry = {
                                        viewModel.updateYtDlp(silent = false, retryPreviewOnSuccess = true)
                                    },
                                    onSelectOption = viewModel::selectQualityOption,
                                    onModeChange = viewModel::setMode,
                                    onQualityChange = viewModel::setQuality,
                                    onAudioBitrateChange = viewModel::setAudioBitrate,
                                    onAudioFormatChange = viewModel::setAudioFormat,
                                    splitByChapters = splitByChapters,
                                    subtitlesOnly = subtitlesOnly,
                                    onSplitByChaptersChange = viewModel::setSplitByChapters,
                                    onSubtitlesOnlyChange = viewModel::setSubtitlesOnly,
                                    onOpenLocalTools = { showLocalToolsDialog = true },
                                    onSubtitlesChange = viewModel::setIncludeSubtitles,
                                    onEnqueue = {
                                        viewModel.enqueueDownload {
                                            selectedTab = 2
                                        }
                                    }
                                )

                                1 -> WhatsAppStatusTabContent(
                                    strings = strings,
                                    state = whatsAppState,
                                    horizontalPad = horizontalPad,
                                    bottomContentPadding = bottomContentPadding,
                                    onSelectSource = viewModel::selectWhatsAppSource,
                                    onSelectFilter = viewModel::setWhatsAppFilter,
                                    onFolderPicked = viewModel::onWhatsAppFolderPicked,
                                    onRefresh = viewModel::refreshWhatsAppStatuses,
                                    onSaveItem = viewModel::saveWhatsAppStatus,
                                    onSaveAll = viewModel::saveAllVisibleWhatsAppStatuses,
                                    onToggleSelect = viewModel::toggleWhatsAppSelection,
                                    onSelectAllVisible = viewModel::selectAllVisibleWhatsApp,
                                    onClearSelection = viewModel::clearWhatsAppSelection,
                                    onSaveSelected = viewModel::saveSelectedWhatsAppStatuses,
                                    onPreviewStatus = { activeStatusPreview = it }
                                )

                                2 -> QueueTabContent(
                                    strings = strings,
                                    tasks = tasks,
                                    history = history,
                                    horizontalPad = horizontalPad,
                                    bottomContentPadding = bottomContentPadding,
                                    onPause = viewModel::pauseTask,
                                    onResume = viewModel::resumeTask,
                                    onRemove = viewModel::removeQueueTask,
                                    onPauseAll = viewModel::pauseAllTasks,
                                    onResumeRemaining = viewModel::resumeRemainingTasks,
                                    onClearCompleted = viewModel::clearCompletedTasks,
                                    onClearAll = viewModel::clearAllQueueTasks,
                                    onOpenVideoPlayer = { list, idx ->
                                        activeVideoList = list
                                        activeVideoIndex = idx
                                    },
                                    onShowToast = viewModel::showBannerMessage,
                                    onGoToDownload = { selectedTab = 0 }
                                )

                                else -> LibraryTabContent(
                                    strings = strings,
                                    history = history,
                                    horizontalPad = horizontalPad,
                                    bottomContentPadding = bottomContentPadding,
                                    onRemove = viewModel::removeHistoryItem,
                                    onClearAll = viewModel::clearAllHistory,
                                    onOpenVideoPlayer = { list, idx ->
                                        activeVideoList = list
                                        activeVideoIndex = idx
                                    },
                                    onShowToast = viewModel::showBannerMessage,
                                    onGoToDownload = { selectedTab = 0 }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showPlaylistSheet && playlistEntries.isNotEmpty()) {
            PlaylistPickerSheet(
                strings = strings,
                entries = playlistEntries,
                selectedIds = selectedPlaylistIds,
                onToggleEntry = viewModel::togglePlaylistEntry,
                onSelectAll = viewModel::selectAllPlaylistEntries,
                onDeselectAll = viewModel::deselectAllPlaylistEntries,
                onDismiss = { showPlaylistSheet = false }
            )
        }

        if (updateState.availableUpdate != null && !updateState.dialogDismissed) {
            AppUpdateDialog(
                strings = strings,
                updateState = updateState,
                onStartDownload = viewModel::startAppUpdateDownload,
                onPauseDownload = viewModel::pauseAppUpdateDownload,
                onCancelDownload = viewModel::cancelAppUpdateDownload,
                onMinimize = viewModel::minimizeUpdateDialog,
                onRefreshPermission = viewModel::refreshInstallPermissionState,
                onDismiss = viewModel::dismissUpdateDialog
            )
        }

        if (showLocalToolsDialog) {
            LocalMediaToolsDialog(
                strings = strings,
                defaultAudioFormat = settings.audioFormat,
                defaultAudioBitrate = settings.audioBitrate,
                isProcessing = isProcessingLocalTool,
                statusMessage = localToolMessage,
                onRun = { uri, action, fmt, br, s, e, name ->
                    viewModel.runLocalMediaTool(
                        sourceUri = uri,
                        action = action,
                        audioFormat = fmt,
                        audioBitrate = br,
                        startSec = s,
                        endSec = e,
                        customName = name,
                        onDone = { showLocalToolsDialog = false }
                    )
                },
                onDismiss = {
                    viewModel.clearLocalToolMessage()
                    showLocalToolsDialog = false
                }
            )
        }

        // True in-window fullscreen overlays hoisted above Scaffold so WindowInsets match exact screen bounds
        activeStatusPreview?.let { previewItem ->
            val syncedItem = whatsAppState.items.firstOrNull { it.id == previewItem.id } ?: previewItem
            StatusPreviewOverlay(
                item = syncedItem,
                isSaving = syncedItem.id in whatsAppState.savingIds,
                strings = strings,
                onSave = { viewModel.saveWhatsAppStatus(syncedItem) },
                onDismiss = { activeStatusPreview = null }
            )
        }

        if (activeVideoIndex >= 0 && activeVideoIndex < activeVideoList.size) {
            InAppVideoPlayerDialog(
                videos = activeVideoList,
                initialIndex = activeVideoIndex,
                strings = strings,
                onOpenExternally = { video ->
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(video.uriString), video.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(viewIntent) }
                },
                onShare = { video ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = video.mimeType
                        putExtra(Intent.EXTRA_STREAM, Uri.parse(video.uriString))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(shareIntent, video.title)) }
                },
                onDismiss = { activeVideoIndex = -1 }
            )
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadTabContent(
    strings: AppStrings,
    settings: AppSettings,
    urlInput: String,
    urlError: String?,
    customFileNameInput: String,
    clipStartInput: String,
    clipEndInput: String,
    duplicateMatch: DuplicateMatch?,
    isSavingThumbnail: Boolean,
    preview: VideoPreview?,
    selectedOptionId: String?,
    selectedPlaylistCount: Int,
    isLoadingPreview: Boolean,
    isLoadingSizes: Boolean,
    isExpandingPlaylist: Boolean,
    isUpdatingEngine: Boolean,
    hasActiveQueue: Boolean,
    previewError: String?,
    isCompactHeight: Boolean,
    isCompactWidth: Boolean,
    horizontalPad: Dp,
    bottomContentPadding: Dp,
    linkedAccounts: List<LinkedAccountStatus>,
    onUrlChange: (String) -> Unit,
    onCustomFileNameChange: (String) -> Unit,
    onClipStartChange: (String) -> Unit,
    onClipEndChange: (String) -> Unit,
    onSaveThumbnail: () -> Unit,
    onPasteAndFetch: (String) -> Unit,
    onFetchPreview: () -> Unit,
    onOpenPlaylistPicker: () -> Unit,
    onConnectAccount: (SocialAccountPlatform) -> Unit,
    onUpdateEngineAndRetry: () -> Unit,
    onSelectOption: (QualityOption) -> Unit,
    onModeChange: (DownloadMode) -> Unit,
    onQualityChange: (QualityPreset) -> Unit,
    onAudioBitrateChange: (AudioBitrate) -> Unit,
    onAudioFormatChange: (AudioFormat) -> Unit,
    splitByChapters: Boolean,
    subtitlesOnly: Boolean,
    onSplitByChaptersChange: (Boolean) -> Unit,
    onSubtitlesOnlyChange: (Boolean) -> Unit,
    onOpenLocalTools: () -> Unit,
    onSubtitlesChange: (Boolean) -> Unit,
    onEnqueue: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val lifecycleOwner = LocalLifecycleOwner.current

    var clipboardSocialUrl by remember { mutableStateOf<String?>(null) }

    fun scanClipboardForSupportedLink() {
        if (!settings.clipboardAutoDetect) {
            clipboardSocialUrl = null
            return
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()
        val found = clip?.let { YtDlpEngine.extractFirstUrl(it) }
            ?.takeIf { YtDlpEngine.isSupportedSocialUrl(it) }
        clipboardSocialUrl = found
    }

    LaunchedEffect(settings.clipboardAutoDetect) {
        scanClipboardForSupportedLink()
    }

    DisposableEffect(lifecycleOwner, settings.clipboardAutoDetect) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scanClipboardForSupportedLink()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cardPad = if (isCompactHeight) 12.dp else 16.dp
    val fontScale = LocalDensity.current.fontScale
    val batchUrls = remember(urlInput) { YtDlpEngine.extractAllUrls(urlInput) }
    var showCustomizeSection by remember(preview?.url) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 12.dp)
    ) {
        // 1. Unified URL Input Card
        RahabiCard(contentPadding = cardPad) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings.urlLabel, style = MaterialTheme.typography.labelMedium) },
                placeholder = {
                    Text(
                        text = strings.urlPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                isError = urlError != null,
                supportingText = urlError?.let { { Text(it, color = colors.destructive) } },
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    textDirection = TextDirection.Ltr
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.emerald,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedContainerColor = colors.elevatedSurface,
                    unfocusedContainerColor = colors.elevatedSurface,
                    focusedLabelColor = colors.emerald,
                    unfocusedLabelColor = colors.textMuted,
                    cursorColor = colors.emerald
                ),
                trailingIcon = {
                    if (urlInput.isNotEmpty()) {
                        IconButton(onClick = { onUrlChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = strings.clear, tint = colors.textMuted)
                        }
                    }
                }
            )

            // Batch multi-link indicator OR Supported Platforms Hint OR Detected Platform Badge
            val inputPlatform = remember(urlInput) {
                YtDlpEngine.extractFirstUrl(urlInput)?.let { YtDlpEngine.detectPlatform(it) }
            }
            val inputAccountPlatform = inputPlatform?.let { CookieStore.platformForMedia(it) }
            val inputAccountLinked = inputAccountPlatform != null &&
                linkedAccounts.any { it.platform == inputAccountPlatform && it.isConnected }
            if (batchUrls.size > 1) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.emeraldTint,
                    border = BorderStroke(1.dp, colors.emeraldBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Queue, null, tint = colors.emerald, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${strings.batchLinksDetectedPrefix} ${batchUrls.size} ${strings.batchLinksDetectedSuffix}",
                            style = TabularNumberStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                            color = colors.emerald
                        )
                    }
                }
            } else if (inputPlatform != null && inputPlatform != MediaPlatform.OTHER) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlatformBadge(platform = inputPlatform)
                    if (inputAccountPlatform != null) {
                        val linkedAndActive = inputAccountLinked && settings.useCookies
                        Surface(
                            onClick = { onConnectAccount(inputAccountPlatform) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (linkedAndActive) colors.emeraldTint else colors.elevatedSurface,
                            border = BorderStroke(
                                1.dp,
                                if (linkedAndActive) colors.emeraldBorder else colors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (linkedAndActive) Icons.Default.CheckCircle else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (linkedAndActive) colors.emerald else colors.textMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (linkedAndActive) strings.linkedLocallyBadge else strings.linkForStoriesChip,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (linkedAndActive) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (linkedAndActive) colors.emerald else colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else if (urlInput.isBlank()) {
                Text(
                    text = strings.supportedPlatformsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Auto-detected Clipboard Chip
            val suggestedClip = clipboardSocialUrl?.takeIf {
                it != YtDlpEngine.extractFirstUrl(urlInput)
            }
            AnimatedVisibility(visible = suggestedClip != null) {
                suggestedClip?.let { link ->
                    val clipPlatform = YtDlpEngine.detectPlatform(link)
                    val chipText = "${clipPlatform.displayName} · ${strings.clipboardDetectedSuffix}"
                    Surface(
                        onClick = { onPasteAndFetch(link) },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.emeraldTint,
                        border = BorderStroke(1.dp, colors.emeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.emerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Full-width Paste + Fetch Details row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()
                        if (!clip.isNullOrBlank()) {
                            onPasteAndFetch(clip.trim())
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.cardBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(0.38f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.ContentPaste, null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.paste,
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                val isFetching = isLoadingPreview || isLoadingSizes
                Surface(
                    onClick = { if (!isFetching) onFetchPreview() },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.emerald,
                    modifier = Modifier
                        .weight(0.62f)
                        .heightIn(min = 44.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.onEmerald
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = colors.onEmerald,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isFetching) strings.fetchingInfo else strings.fetchInfo,
                            color = colors.onEmerald,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Smart Duplicate Detection Banner
        AnimatedVisibility(visible = duplicateMatch != null && batchUrls.size <= 1) {
            duplicateMatch?.let { match ->
                val hist = match.historyEntry
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.emeraldTint,
                    border = BorderStroke(1.dp, colors.emeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hist != null) strings.duplicateInLibraryBanner else strings.duplicateInQueueBanner,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (hist != null) {
                            TextButton(
                                onClick = {
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(hist.uriString), hist.mimeType)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(viewIntent) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.heightIn(min = 30.dp)
                            ) {
                                Text(strings.openExistingBtn, color = colors.emerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Loading Skeleton Card when preview == null
        AnimatedVisibility(visible = isLoadingPreview && preview == null) {
            RahabiCard(contentPadding = 14.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.2.dp,
                        color = colors.emerald
                    )
                    Text(
                        text = strings.fetchingInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Preview Error + Smart Engine / Auth-Error Recovery Card
        AnimatedVisibility(visible = previewError != null && !isLoadingPreview && !isLoadingSizes) {
            previewError?.let { err ->
                val detectedPlatform = YtDlpEngine.extractFirstUrl(urlInput)
                    ?.let { YtDlpEngine.detectPlatform(it) }
                val authAccountPlatform = detectedPlatform?.let { CookieStore.platformForMedia(it) }
                val alreadyLinked = authAccountPlatform != null &&
                    linkedAccounts.any { it.platform == authAccountPlatform && it.isConnected }
                val isEngineError = YtDlpEngine.isEngineUpdateRecommendedError(err)
                val isAuthError = YtDlpEngine.isAuthRequiredError(err)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.destructive,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    if (isEngineError || (isAuthError && authAccountPlatform != null)) {
                        RahabiCard(borderColor = colors.emeraldBorder, contentPadding = 12.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEngineError) Icons.Default.Refresh else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = colors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isEngineError) strings.engineErrorPromptTitle else strings.authErrorPromptTitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (isEngineError) {
                                EmeraldGradientButton(
                                    text = if (isUpdatingEngine) strings.updatingEngine else strings.updateEngineAndRetryButton,
                                    icon = Icons.Default.Refresh,
                                    isLoading = isUpdatingEngine,
                                    minHeight = 44.dp,
                                    onClick = onUpdateEngineAndRetry
                                )
                            }
                            if (isAuthError && authAccountPlatform != null) {
                                val accountLabel = if (alreadyLinked) {
                                    "${strings.authErrorReconnectButton} (${authAccountPlatform.displayName})"
                                } else {
                                    "${strings.authErrorConnectButton} (${authAccountPlatform.displayName})"
                                }
                                if (isEngineError) {
                                    OutlinedButton(
                                        onClick = { onConnectAccount(authAccountPlatform) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.emeraldBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 42.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = colors.emerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = accountLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.emerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    EmeraldGradientButton(
                                        text = accountLabel,
                                        icon = Icons.Default.Link,
                                        minHeight = 44.dp,
                                        onClick = { onConnectAccount(authAccountPlatform) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Compact Media / Playlist Preview Card
        AnimatedVisibility(visible = preview != null) {
            preview?.let { info ->
                RahabiCard(
                    borderColor = if (info.playlistItemCount > 0) colors.emeraldBorder else colors.cardBorder,
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (info.playlistItemCount > 0) Modifier.clickable(onClick = onOpenPlaylistPicker)
                                else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(88.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.elevatedSurface)
                        ) {
                            MediaThumbnail(
                                remoteUrl = info.thumbnailUrl,
                                contentDescription = info.title,
                                fallbackIcon = when {
                                    info.playlistItemCount > 0 -> Icons.AutoMirrored.Filled.PlaylistPlay
                                    info.isPhotoPost -> Icons.Default.Image
                                    else -> Icons.Default.PlayArrow
                                },
                                fallbackTint = colors.emerald,
                                fallbackIconSize = 28.dp,
                                modifier = Modifier.fillMaxSize()
                            )

                            val badgeText = when {
                                info.playlistItemCount > 0 -> "${info.playlistItemCount}"
                                info.isPhotoPost -> "${info.photoUrls.size}"
                                info.durationSeconds > 0L -> YtDlpEngine.formatDuration(info.durationSeconds)
                                else -> ""
                            }
                            if (badgeText.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = Color.White,
                                        style = TabularNumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = info.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (info.playlistItemCount > 0) {
                                val countDisplay = if (selectedPlaylistCount in 1 until info.playlistItemCount) {
                                    "$selectedPlaylistCount/${info.playlistItemCount}"
                                } else {
                                    "${info.playlistItemCount}"
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.emeraldTint,
                                    border = BorderStroke(1.dp, colors.emeraldBorder)
                                ) {
                                    Text(
                                        text = "${strings.playlistBadge} · $countDisplay ${strings.videosCountLabel}",
                                        style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        color = colors.emerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (info.platform != MediaPlatform.OTHER) {
                                        PlatformBadge(platform = info.platform)
                                    }
                                    if (info.uploader.isNotBlank()) {
                                        Text(
                                            text = info.uploader,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.emerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                        }

                        if (info.playlistItemCount > 0) {
                            IconButton(onClick = onOpenPlaylistPicker, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = strings.selectPlaylistVideos,
                                    tint = colors.emerald
                                )
                            }
                        }
                    }

                    // Compact Resolution & File-Size Pills for single videos
                    if (info.playlistItemCount == 0) {
                        if (info.options.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                info.options.forEach { option ->
                                    val selected = option.id == selectedOptionId
                                    val sizeStr = YtDlpEngine.formatBytes(option.estimatedBytes)
                                    val labelText = if (sizeStr.isNotEmpty()) "${option.label} · $sizeStr" else option.label
                                    SelectableTechPill(
                                        text = labelText,
                                        selected = selected,
                                        onClick = { onSelectOption(option) }
                                    )
                                }
                            }
                        } else if (isLoadingSizes) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.emerald
                                )
                                Text(
                                    text = strings.loadingSizes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }

                        // Compact utility chips: Save Thumbnail + Rename/Trim toggle
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!info.thumbnailUrl.isNullOrBlank()) {
                                Surface(
                                    onClick = { if (!isSavingThumbnail) onSaveThumbnail() },
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.elevatedSurface,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isSavingThumbnail) {
                                            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = colors.emerald)
                                        } else {
                                            Icon(Icons.Default.Image, null, tint = colors.emerald, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = strings.saveThumbnailBtn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { showCustomizeSection = !showCustomizeSection },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showCustomizeSection || customFileNameInput.isNotBlank() || clipStartInput.isNotBlank() || clipEndInput.isNotBlank()) {
                                    colors.emeraldTint
                                } else {
                                    colors.elevatedSurface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (showCustomizeSection || customFileNameInput.isNotBlank() || clipStartInput.isNotBlank() || clipEndInput.isNotBlank()) {
                                        colors.emeraldBorder
                                    } else {
                                        colors.cardBorder
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.ContentCut, null, tint = colors.emerald, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = strings.customizeOptionsToggle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showCustomizeSection) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customFileNameInput,
                                    onValueChange = onCustomFileNameChange,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(strings.customFilenameLabel, style = MaterialTheme.typography.labelSmall) },
                                    placeholder = {
                                        Text(
                                            text = strings.customFilenamePlaceholder,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.emerald,
                                        unfocusedBorderColor = colors.cardBorder,
                                        focusedContainerColor = colors.elevatedSurface,
                                        unfocusedContainerColor = colors.elevatedSurface,
                                        cursorColor = colors.emerald
                                    )
                                )
                                if (!info.isPhotoPost) {
                                    Text(
                                        text = strings.trimSectionLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = clipStartInput,
                                            onValueChange = onClipStartChange,
                                            modifier = Modifier.weight(1f),
                                            label = { Text(strings.clipStartLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            textStyle = TabularNumberStyle.copy(fontSize = 13.sp, textDirection = TextDirection.Ltr),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.emerald,
                                                unfocusedBorderColor = colors.cardBorder,
                                                focusedContainerColor = colors.elevatedSurface,
                                                unfocusedContainerColor = colors.elevatedSurface,
                                                cursorColor = colors.emerald
                                            )
                                        )
                                        OutlinedTextField(
                                            value = clipEndInput,
                                            onValueChange = onClipEndChange,
                                            modifier = Modifier.weight(1f),
                                            label = { Text(strings.clipEndLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            textStyle = TabularNumberStyle.copy(fontSize = 13.sp, textDirection = TextDirection.Ltr),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.emerald,
                                                unfocusedBorderColor = colors.cardBorder,
                                                focusedContainerColor = colors.elevatedSurface,
                                                unfocusedContainerColor = colors.elevatedSurface,
                                                cursorColor = colors.emerald
                                            )
                                        )
                                    }
                                    Text(
                                        text = strings.clipHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Download Options Card
        RahabiCard(contentPadding = cardPad) {
            Text(
                text = strings.modeTitle,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted
            )

            val modeIdx = when (settings.defaultMode) {
                DownloadMode.SINGLE_VIDEO -> 0
                DownloadMode.PLAYLIST -> 1
                DownloadMode.AUDIO_MP3 -> 2
            }
            RahabiSegmentedControl(
                options = listOf(strings.modeSingleShort, strings.modePlaylistShort, strings.modeAudioShort),
                selectedIndex = modeIdx,
                onSelect = { idx ->
                    onModeChange(
                        when (idx) {
                            0 -> DownloadMode.SINGLE_VIDEO
                            1 -> DownloadMode.PLAYLIST
                            else -> DownloadMode.AUDIO_MP3
                        }
                    )
                }
            )

            AnimatedContent(
                targetState = settings.defaultMode == DownloadMode.AUDIO_MP3,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "qualitySwap"
            ) { isAudio ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isAudio) {
                        Text(
                            text = strings.audioFormatTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioFormat.entries.forEach { fmt ->
                                EqualWidthQualityPill(
                                    text = fmt.label,
                                    selected = settings.audioFormat == fmt,
                                    onClick = { onAudioFormatChange(fmt) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (settings.audioFormat != AudioFormat.FLAC) {
                            Text(
                                text = strings.audioBitrateTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AudioBitrate.entries.forEach { bitrate ->
                                    EqualWidthQualityPill(
                                        text = bitrate.label,
                                        selected = settings.audioBitrate == bitrate,
                                        onClick = { onAudioBitrateChange(bitrate) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        FilterChip(
                            selected = false,
                            onClick = onOpenLocalTools,
                            label = {
                                Text(strings.localToolsButtonLabel, style = MaterialTheme.typography.labelSmall)
                            },
                            leadingIcon = {
                                Icon(Icons.Default.VideoFile, null, tint = colors.emerald, modifier = Modifier.size(15.dp))
                            }
                        )
                    } else {
                        Text(
                            text = strings.qualityTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted
                        )
                        val qualityItems = listOf(
                            QualityPreset.ULTRA_4K to strings.quality4k,
                            QualityPreset.COMPATIBLE_1080 to strings.qualityCompatible,
                            QualityPreset.DATA_SAVER_720 to strings.quality720,
                            QualityPreset.BEST to strings.qualityBest
                        )
                        val pillFontSize = if (isCompactWidth) 11.sp else 12.sp
                        if (isCompactWidth && fontScale > 1.15f) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                maxItemsInEachRow = 2,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qualityItems.forEach { (preset, label) ->
                                    EqualWidthQualityPill(
                                        text = label,
                                        selected = settings.defaultQuality == preset,
                                        fontSize = pillFontSize,
                                        onClick = { onQualityChange(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qualityItems.forEach { (preset, label) ->
                                    EqualWidthQualityPill(
                                        text = label,
                                        selected = settings.defaultQuality == preset,
                                        fontSize = pillFontSize,
                                        onClick = { onQualityChange(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Subtitles Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Subtitles,
                                    contentDescription = null,
                                    tint = colors.emerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = strings.subtitlesLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = strings.subtitlesHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = settings.includeSubtitles,
                                onCheckedChange = onSubtitlesChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onEmerald,
                                    checkedTrackColor = colors.emerald,
                                    uncheckedThumbColor = colors.textMuted,
                                    uncheckedTrackColor = colors.elevatedSurface,
                                    uncheckedBorderColor = colors.cardBorder
                                )
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = splitByChapters,
                                onClick = { onSplitByChaptersChange(!splitByChapters) },
                                label = {
                                    Text(strings.splitChaptersLabel, style = MaterialTheme.typography.labelSmall)
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.ViewList, null, modifier = Modifier.size(15.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldTint,
                                    selectedLabelColor = colors.emerald,
                                    selectedLeadingIconColor = colors.emerald
                                )
                            )
                            FilterChip(
                                selected = subtitlesOnly,
                                onClick = { onSubtitlesOnlyChange(!subtitlesOnly) },
                                label = {
                                    Text(strings.subtitlesOnlyLabel, style = MaterialTheme.typography.labelSmall)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Subtitles, null, modifier = Modifier.size(15.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldTint,
                                    selectedLabelColor = colors.emerald,
                                    selectedLeadingIconColor = colors.emerald
                                )
                            )
                            FilterChip(
                                selected = false,
                                onClick = onOpenLocalTools,
                                label = {
                                    Text(strings.localToolsButtonLabel, style = MaterialTheme.typography.labelSmall)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.VideoFile, null, tint = colors.emerald, modifier = Modifier.size(15.dp))
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Prominent Emerald Gradient CTA
        val ctaLabel = when {
            isExpandingPlaylist -> strings.loadingPlaylist
            batchUrls.size > 1 -> "${strings.addBatchToQueuePrefix} (${batchUrls.size})"
            hasActiveQueue -> strings.addToQueue
            else -> strings.startDownload
        }
        EmeraldGradientButton(
            text = ctaLabel,
            icon = Icons.Default.Download,
            minHeight = if (isCompactHeight) 48.dp else 54.dp,
            isLoading = isExpandingPlaylist,
            enabled = !isExpandingPlaylist,
            onClick = onEnqueue
        )
    }
}

@Composable
private fun PlatformBadge(platform: MediaPlatform) {
    val colors = MaterialTheme.rahabiColors
    val accent = Color(platform.colorHex)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = platform.displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectableTechPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.emerald else colors.elevatedSurface,
        animationSpec = tween(180),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onEmerald else colors.textPrimary,
        animationSpec = tween(180),
        label = "pillFg"
    )
    val border = if (selected) colors.emerald else colors.cardBorder

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = text,
            color = fg,
            style = TabularNumberStyle.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun EqualWidthQualityPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 12.sp
) {
    val colors = MaterialTheme.rahabiColors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.emerald else colors.elevatedSurface,
        animationSpec = tween(180),
        label = "eqBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onEmerald else colors.textPrimary,
        animationSpec = tween(180),
        label = "eqFg"
    )
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, if (selected) colors.emerald else colors.cardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            style = TabularNumberStyle.copy(
                fontSize = fontSize,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistPickerSheet(
    strings: AppStrings,
    entries: List<PlaylistEntryItem>,
    selectedIds: Set<String>,
    onToggleEntry: (String) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = strings.selectPlaylistVideos,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${selectedIds.size} / ${entries.size} ${strings.selectedCountLabel}",
                        style = TabularNumberStyle.copy(fontSize = 12.sp),
                        color = colors.emerald
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = if (selectedIds.size == entries.size) onDeselectAll else onSelectAll) {
                        Text(
                            text = if (selectedIds.size == entries.size) strings.deselectAll else strings.selectAll,
                            color = colors.emerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    val checked = entry.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (checked) colors.emeraldTint else colors.elevatedSurface)
                            .border(
                                1.dp,
                                if (checked) colors.emeraldBorder else colors.cardBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleEntry(entry.id) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleEntry(entry.id) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.emerald,
                                checkmarkColor = colors.onEmerald,
                                uncheckedColor = colors.textMuted
                            )
                        )
                        MediaThumbnail(
                            remoteUrl = entry.thumbnailUrl,
                            contentDescription = entry.title,
                            fallbackIcon = Icons.Default.PlayArrow,
                            fallbackTint = colors.emerald,
                            fallbackIconSize = 20.dp,
                            modifier = Modifier
                                .width(64.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.background)
                        )
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            EmeraldGradientButton(
                text = strings.doneLabel,
                icon = Icons.Default.Download,
                enabled = selectedIds.isNotEmpty(),
                onClick = onDismiss
            )
        }
    }
}

private fun taskToHistoryEntry(task: DownloadTask, history: List<HistoryEntry>): HistoryEntry? {
    val uriStr = task.savedUriString?.takeIf { it.isNotBlank() } ?: return null
    history.firstOrNull { it.uriString == uriStr }?.let { return it }
    val mime = task.savedMimeType?.takeIf { it.isNotBlank() }
        ?: if (task.mode == DownloadMode.AUDIO_MP3) "audio/mpeg" else "video/mp4"
    return HistoryEntry(
        id = "queue_${task.id}",
        title = task.savedFileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: task.title,
        fileName = task.savedFileName ?: task.title,
        uriString = uriStr,
        mimeType = mime,
        mode = task.mode,
        timestampMillis = task.createdAt,
        thumbnailUrl = task.thumbnailUrl,
        qualityLabel = task.qualityLabel,
        fileSizeBytes = task.estimatedBytes ?: 0L,
        durationSeconds = task.durationSeconds,
        sourceUrl = task.url
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueueTabContent(
    strings: AppStrings,
    tasks: List<DownloadTask>,
    history: List<HistoryEntry>,
    horizontalPad: Dp,
    bottomContentPadding: Dp,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRemove: (String) -> Unit,
    onPauseAll: () -> Unit,
    onResumeRemaining: () -> Unit,
    onClearCompleted: () -> Unit,
    onClearAll: () -> Unit,
    onOpenVideoPlayer: (List<HistoryEntry>, Int) -> Unit,
    onShowToast: (String) -> Unit,
    onGoToDownload: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    var filterTab by remember { mutableIntStateOf(0) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val totalCount = tasks.size
    val completedCount = tasks.count { it.status == TaskStatus.COMPLETED }
    val failedCount = tasks.count { it.status == TaskStatus.FAILED }
    val remainingCount = tasks.count { it.status != TaskStatus.COMPLETED && it.status != TaskStatus.CANCELLED }
    val hasRunningOrQueued = tasks.any { it.isRunning || it.status == TaskStatus.QUEUED }
    val hasPausedOrFailed = tasks.any { it.status == TaskStatus.PAUSED || it.status == TaskStatus.FAILED }
    val activeSpeedText = tasks.firstOrNull { it.isRunning && it.speedText.isNotBlank() }?.speedText

    val orderedTasks = remember(tasks, filterTab) {
        val base = when (filterTab) {
            1 -> tasks.filter { it.status != TaskStatus.COMPLETED && it.status != TaskStatus.CANCELLED }
            2 -> tasks.filter { it.status == TaskStatus.COMPLETED }
            else -> tasks
        }
        val active = base.filter { it.isRunning }
        val queued = base.filter { it.status == TaskStatus.QUEUED }
        val pausedOrFailed = base.filter { it.status == TaskStatus.PAUSED || it.status == TaskStatus.FAILED }
        val done = base.filter { it.status == TaskStatus.COMPLETED || it.status == TaskStatus.CANCELLED }.reversed()
        active + queued + pausedOrFailed + done
    }

    val openCompletedTask: (DownloadTask) -> Unit = { clickedTask ->
        val entry = taskToHistoryEntry(clickedTask, history)
        if (entry != null) {
            val isAudio = entry.mimeType.startsWith("audio/") || entry.mode == DownloadMode.AUDIO_MP3
            val isVideo = !isAudio && entry.mimeType.startsWith("video/")
            when {
                isAudio -> {
                    val audioQueue = orderedTasks
                        .filter { it.status == TaskStatus.COMPLETED && !it.savedUriString.isNullOrBlank() }
                        .mapNotNull { taskToHistoryEntry(it, history) }
                        .filter { it.mimeType.startsWith("audio/") || it.mode == DownloadMode.AUDIO_MP3 }
                        .distinctBy { it.uriString }
                    MiniAudioPlayer.play(context, entry, audioQueue.ifEmpty { listOf(entry) })
                }
                isVideo -> {
                    val videoQueue = orderedTasks
                        .filter { it.status == TaskStatus.COMPLETED && !it.savedUriString.isNullOrBlank() }
                        .mapNotNull { taskToHistoryEntry(it, history) }
                        .filter {
                            !(it.mimeType.startsWith("audio/") || it.mode == DownloadMode.AUDIO_MP3) &&
                                it.mimeType.startsWith("video/")
                        }
                        .distinctBy { it.uriString }
                    val list = videoQueue.ifEmpty { listOf(entry) }
                    val idx = list.indexOfFirst { it.uriString == entry.uriString }.coerceAtLeast(0)
                    onOpenVideoPlayer(list, idx)
                }
                else -> {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(entry.uriString), entry.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(viewIntent) }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (tasks.isNotEmpty()) {
            item(key = "queue_summary") {
                RahabiCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val summaryText = buildList {
                            add("${strings.queueSummaryDone}: $completedCount / $totalCount")
                            add("${strings.queueSummaryRemaining}: $remainingCount")
                            if (failedCount > 0) add("${strings.queueSummaryFailed}: $failedCount")
                        }.joinToString(" · ")
                        Text(
                            text = summaryText,
                            style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (!activeSpeedText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.cyanGlow.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = activeSpeedText,
                                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = colors.cyanGlow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    EmeraldProgressBar(
                        progress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f,
                        height = 6.dp
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasRunningOrQueued) {
                            OutlinedButton(
                                onClick = onPauseAll,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.cardBorder),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Icon(Icons.Default.Pause, null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.pauseAll, color = colors.textPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (hasPausedOrFailed) {
                            Surface(
                                onClick = onResumeRemaining,
                                shape = RoundedCornerShape(12.dp),
                                color = colors.emerald
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, tint = colors.onEmerald, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = strings.resumeRemaining,
                                        color = colors.onEmerald,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                        if (completedCount > 0) {
                            TextButton(
                                onClick = onClearCompleted,
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Text(
                                    text = strings.clearFinished,
                                    color = colors.textMuted,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        if (tasks.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearAllDialog = true },
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, null, tint = colors.destructive, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.clearAllQueue,
                                    color = colors.destructive,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            item(key = "queue_filters") {
                RahabiSegmentedControl(
                    options = listOf(
                        "${strings.queueFilterAll} ($totalCount)",
                        "${strings.queueFilterRemaining} ($remainingCount)",
                        "${strings.queueFilterCompleted} ($completedCount)"
                    ),
                    selectedIndex = filterTab,
                    onSelect = { filterTab = it }
                )
            }
        }

        if (orderedTasks.isEmpty()) {
            item(key = "queue_empty") {
                EmptyStateView(
                    icon = Icons.Default.Queue,
                    title = strings.queueEmptyTitle,
                    subtitle = strings.queueEmptyDesc,
                    ctaText = if (tasks.isEmpty()) strings.backToDownload else null,
                    onCtaClick = if (tasks.isEmpty()) onGoToDownload else null
                )
            }
        } else {
            items(orderedTasks, key = { it.id }) { task ->
                QueueTaskCard(
                    strings = strings,
                    task = task,
                    onPause = { onPause(task.id) },
                    onResume = { onResume(task.id) },
                    onRemove = { onRemove(task.id) },
                    onPlayCompleted = { openCompletedTask(task) },
                    onCopyUrl = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("url", task.url))
                        onShowToast(strings.linkCopiedToast)
                    }
                )
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textMuted,
            title = { Text(strings.clearAllQueueConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.clearAllQueueConfirmMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        onClearAll()
                    }
                ) {
                    Text(strings.confirmClearBtn, color = colors.destructive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(strings.cancel, color = colors.textMuted)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueueTaskCard(
    strings: AppStrings,
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    onPlayCompleted: () -> Unit,
    onCopyUrl: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val statusText = when (task.status) {
        TaskStatus.QUEUED -> strings.statusQueued
        TaskStatus.PREPARING -> strings.statusPreparing
        TaskStatus.DOWNLOADING -> strings.statusDownloading
        TaskStatus.PAUSED -> strings.statusPaused
        TaskStatus.SAVING -> strings.statusSaving
        TaskStatus.COMPLETED -> strings.statusCompleted
        TaskStatus.FAILED -> strings.statusFailed
        TaskStatus.CANCELLED -> strings.statusCancelled
    }

    RahabiCard(
        borderColor = when {
            task.status == TaskStatus.FAILED -> colors.destructive.copy(alpha = 0.45f)
            task.status == TaskStatus.COMPLETED -> colors.emeraldBorder
            else -> colors.cardBorder
        },
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        if (task.status == TaskStatus.COMPLETED && !task.savedUriString.isNullOrBlank()) {
                            onPlayCompleted()
                        }
                    },
                    onLongClick = onCopyUrl
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact 68x50 Thumbnail
            val isTaskAudio = task.mode == DownloadMode.AUDIO_MP3 ||
                task.savedMimeType?.startsWith("audio/") == true
            val isTaskImage = task.savedMimeType?.startsWith("image/") == true
            MediaThumbnail(
                remoteUrl = task.thumbnailUrl,
                localUriString = task.savedUriString,
                mimeType = task.savedMimeType.orEmpty().ifBlank { if (isTaskAudio) "audio/mpeg" else "video/mp4" },
                isAudio = isTaskAudio,
                contentDescription = task.title,
                fallbackIcon = when {
                    isTaskAudio -> Icons.Default.AudioFile
                    isTaskImage -> Icons.Default.Image
                    task.status == TaskStatus.COMPLETED -> Icons.Default.PlayArrow
                    else -> Icons.Default.Download
                },
                fallbackTint = colors.emerald,
                fallbackIconSize = 22.dp,
                modifier = Modifier
                    .width(68.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.elevatedSurface)
            )

            // Content Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val playlistPos = if (task.playlistTotal > 0 && task.playlistIndex > 0) {
                    "${task.playlistIndex}/${task.playlistTotal}"
                } else null
                val pct = task.progress.toInt().coerceIn(0, 100)
                val estStr = YtDlpEngine.formatBytes(task.estimatedBytes)

                val metaParts = buildList {
                    playlistPos?.let { add(it) }
                    if (task.qualityLabel.isNotBlank()) add(task.qualityLabel)
                    if (task.isRunning && task.speedText.isNotBlank()) add(task.speedText)
                    if (task.isRunning || task.status == TaskStatus.PAUSED) {
                        if (task.sizeText.isNotBlank()) add(task.sizeText) else if (estStr.isNotEmpty()) add(estStr)
                        if (pct > 0) add("$pct%") else add(statusText)
                    } else {
                        if (estStr.isNotEmpty()) add(estStr)
                        add(statusText)
                    }
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = TabularNumberStyle.copy(fontSize = 11.sp),
                    color = when (task.status) {
                        TaskStatus.COMPLETED -> colors.emerald
                        TaskStatus.FAILED -> colors.destructive
                        TaskStatus.DOWNLOADING -> colors.cyanGlow
                        else -> colors.textMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                task.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.destructive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Compact Circular Icon Buttons on End
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.isRunning) {
                    CircularIconAction(
                        icon = Icons.Default.Pause,
                        contentDescription = strings.pause,
                        tint = colors.textPrimary,
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.cardBorder,
                        onClick = onPause
                    )
                } else if (task.status == TaskStatus.PAUSED || task.status == TaskStatus.FAILED) {
                    CircularIconAction(
                        icon = if (task.status == TaskStatus.FAILED) Icons.Default.Refresh else Icons.Default.PlayArrow,
                        contentDescription = if (task.status == TaskStatus.FAILED) strings.retry else strings.resume,
                        tint = colors.onEmerald,
                        containerColor = colors.emerald,
                        borderColor = colors.emerald,
                        onClick = onResume
                    )
                }

                if (task.status == TaskStatus.COMPLETED && !task.savedUriString.isNullOrBlank()) {
                    val mime = task.savedMimeType ?: "video/mp4"
                    CircularIconAction(
                        icon = if (mime.startsWith("image/")) Icons.Default.Image else Icons.Default.PlayArrow,
                        contentDescription = strings.openFile,
                        tint = colors.onEmerald,
                        containerColor = colors.emerald,
                        borderColor = colors.emerald,
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = onPlayCompleted
                    )
                    CircularIconAction(
                        icon = Icons.Default.Share,
                        contentDescription = strings.shareFile,
                        tint = colors.textPrimary,
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.cardBorder,
                        size = 32.dp,
                        iconSize = 15.dp,
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = mime
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(task.savedUriString))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, task.title)) }
                        }
                    )
                    CircularIconAction(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = strings.removeFromQueue,
                        tint = colors.destructive,
                        containerColor = colors.destructive.copy(alpha = 0.10f),
                        borderColor = colors.destructive.copy(alpha = 0.35f),
                        size = 30.dp,
                        iconSize = 15.dp,
                        onClick = onRemove
                    )
                } else {
                    CircularIconAction(
                        icon = Icons.Default.Close,
                        contentDescription = strings.removeFromQueue,
                        tint = colors.destructive,
                        containerColor = colors.destructive.copy(alpha = 0.10f),
                        borderColor = colors.destructive.copy(alpha = 0.35f),
                        onClick = onRemove
                    )
                }
            }
        }

        if (task.isRunning || task.status == TaskStatus.PAUSED || task.status == TaskStatus.COMPLETED) {
            val isIndeterminate = task.status == TaskStatus.PREPARING ||
                (task.status == TaskStatus.DOWNLOADING && task.progress <= 0f)
            EmeraldProgressBar(
                progress = if (isIndeterminate) null else (task.progress / 100f).coerceIn(0f, 1f),
                height = 4.dp
            )
        }
    }
}

@Composable
private fun LibraryTabContent(
    strings: AppStrings,
    history: List<HistoryEntry>,
    horizontalPad: Dp,
    bottomContentPadding: Dp,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenVideoPlayer: (List<HistoryEntry>, Int) -> Unit,
    onShowToast: (String) -> Unit,
    onGoToDownload: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0: All, 1: Videos, 2: Audio, 3: Photos
    var sortOrder by remember { mutableStateOf(LibrarySortOrder.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val totalBytes = remember(history) { history.sumOf { it.fileSizeBytes.coerceAtLeast(0L) } }
    val filtered = remember(history, searchQuery, filterTab, sortOrder) {
        val q = searchQuery.trim().lowercase()
        val matched = history.filter { item ->
            val isAudio = item.mode == DownloadMode.AUDIO_MP3 || item.mimeType.startsWith("audio/")
            val isImage = item.mimeType.startsWith("image/")
            val catOk = when (filterTab) {
                1 -> !isAudio && !isImage
                2 -> isAudio
                3 -> isImage
                else -> true
            }
            val searchOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.qualityLabel.lowercase().contains(q)
            catOk && searchOk
        }
        when (sortOrder) {
            LibrarySortOrder.NEWEST -> matched.sortedByDescending { it.timestampMillis }
            LibrarySortOrder.LARGEST -> matched.sortedByDescending { it.fileSizeBytes }
            LibrarySortOrder.NAME -> matched.sortedBy { it.title.lowercase() }
        }
    }

    if (history.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = bottomContentPadding),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateView(
                icon = Icons.Default.VideoLibrary,
                title = strings.historyEmptyTitle,
                subtitle = strings.historyEmptyDesc,
                ctaText = strings.goToDownload,
                onCtaClick = onGoToDownload
            )
        }
        return
    }

    val totalSizeStr = YtDlpEngine.formatBytes(totalBytes)
    val storageText = if (totalSizeStr.isNotEmpty()) {
        "${strings.savedFolderHint} · $totalSizeStr"
    } else {
        "${strings.savedFolderHint} · ${history.size}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "lib_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = strings.searchLibraryPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, null, tint = colors.textMuted, modifier = Modifier.size(19.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.emerald,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    cursorColor = colors.emerald
                )
            )
        }

        item(key = "lib_filter") {
            RahabiSegmentedControl(
                options = listOf(
                    strings.libraryFilterAll,
                    strings.libraryFilterVideos,
                    strings.libraryFilterAudio,
                    strings.libraryFilterPhotos
                ),
                selectedIndex = filterTab,
                onSelect = { filterTab = it }
            )
        }

        item(key = "lib_storage") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.elevatedSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                        Text(
                            text = storageText,
                            style = TabularNumberStyle.copy(fontSize = 11.sp),
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    val sortLabel = when (sortOrder) {
                        LibrarySortOrder.NEWEST -> strings.sortNewest
                        LibrarySortOrder.LARGEST -> strings.sortLargest
                        LibrarySortOrder.NAME -> strings.sortName
                    }
                    Surface(
                        onClick = { sortMenuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.elevatedSurface,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Sort, null, tint = colors.emerald, modifier = Modifier.size(15.dp))
                            Text(
                                text = sortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = colors.elevatedSurface
                    ) {
                        listOf(
                            LibrarySortOrder.NEWEST to strings.sortNewest,
                            LibrarySortOrder.LARGEST to strings.sortLargest,
                            LibrarySortOrder.NAME to strings.sortName
                        ).forEach { (order, label) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = if (sortOrder == order) colors.emerald else colors.textPrimary,
                                        fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    sortOrder = order
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                CircularIconAction(
                    icon = Icons.Default.DeleteSweep,
                    contentDescription = strings.clearAllLibrary,
                    tint = colors.destructive,
                    containerColor = colors.destructive.copy(alpha = 0.10f),
                    borderColor = colors.destructive.copy(alpha = 0.35f),
                    size = 32.dp,
                    iconSize = 16.dp,
                    onClick = { showClearAllDialog = true }
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "lib_empty_search") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noSearchResults,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val isAudioItem = item.mimeType.startsWith("audio/") || item.mode == DownloadMode.AUDIO_MP3
                val isVideoItem = !isAudioItem && item.mimeType.startsWith("video/")
                val openExternallyAction = {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(item.uriString), item.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(viewIntent) }
                    Unit
                }
                LibraryMediaCard(
                    strings = strings,
                    item = item,
                    onOpen = {
                        when {
                            isAudioItem -> {
                                val audioQueue = filtered.filter {
                                    it.mimeType.startsWith("audio/") || it.mode == DownloadMode.AUDIO_MP3
                                }
                                MiniAudioPlayer.play(context, item, audioQueue)
                            }
                            isVideoItem -> {
                                val videoQueue = filtered.filter {
                                    !(it.mimeType.startsWith("audio/") || it.mode == DownloadMode.AUDIO_MP3) &&
                                        it.mimeType.startsWith("video/")
                                }
                                onOpenVideoPlayer(
                                    videoQueue,
                                    videoQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                                )
                            }
                            else -> openExternallyAction()
                        }
                    },
                    onOpenExternally = if (isAudioItem || isVideoItem) openExternallyAction else null,
                    onShare = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = item.mimeType
                            putExtra(Intent.EXTRA_STREAM, Uri.parse(item.uriString))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, item.title)) }
                    },
                    onOpenFolder = {
                        val folderIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "resource/folder")
                        }
                        val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                            data = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                        }
                        runCatching { context.startActivity(folderIntent) }
                            .onFailure { runCatching { context.startActivity(fallbackIntent) } }
                    },
                    onCopyLink = if (!item.sourceUrl.isNullOrBlank()) {
                        {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("url", item.sourceUrl))
                            onShowToast(strings.linkCopiedToast)
                        }
                    } else null,
                    onRemove = { onRemove(item.id) }
                )
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textMuted,
            title = { Text(strings.clearAllLibraryConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.clearAllLibraryConfirmMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        onClearAll()
                    }
                ) {
                    Text(strings.confirmClearBtn, color = colors.destructive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(strings.cancel, color = colors.textMuted)
                }
            }
        )
    }
}

@Composable
private fun LibraryMediaCard(
    strings: AppStrings,
    item: HistoryEntry,
    onOpen: () -> Unit,
    onOpenExternally: (() -> Unit)? = null,
    onShare: () -> Unit,
    onOpenFolder: () -> Unit,
    onCopyLink: (() -> Unit)?,
    onRemove: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    var menuExpanded by remember { mutableStateOf(false) }

    RahabiCard(contentPadding = 12.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.elevatedSurface)
            ) {
                val isImageItem = item.mimeType.startsWith("image/")
                val isAudioItem = item.mode == DownloadMode.AUDIO_MP3 || item.mimeType.startsWith("audio/")
                MediaThumbnail(
                    remoteUrl = item.thumbnailUrl,
                    localUriString = item.uriString,
                    mimeType = item.mimeType,
                    isAudio = isAudioItem,
                    contentDescription = item.title,
                    fallbackIcon = when {
                        isAudioItem -> Icons.Default.AudioFile
                        isImageItem -> Icons.Default.Image
                        else -> Icons.Default.PlayArrow
                    },
                    fallbackTint = colors.emerald,
                    fallbackIconSize = 24.dp,
                    modifier = Modifier.fillMaxSize()
                )
                val dur = YtDlpEngine.formatDuration(item.durationSeconds)
                if (dur.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = dur,
                            color = Color.White,
                            style = TabularNumberStyle.copy(fontSize = 10.sp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val sizeText = YtDlpEngine.formatBytes(item.fileSizeBytes)
                val sub = listOfNotNull(
                    item.qualityLabel.takeIf { it.isNotBlank() },
                    sizeText.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = TabularNumberStyle.copy(fontSize = 11.sp),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.emeraldTint
                ) {
                    Text(
                        text = strings.downloadedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.emerald,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CircularIconAction(
                    icon = if (item.mimeType.startsWith("image/")) Icons.Default.Image else Icons.Default.PlayArrow,
                    contentDescription = strings.openFile,
                    tint = colors.onEmerald,
                    containerColor = colors.emerald,
                    borderColor = colors.emerald,
                    size = 38.dp,
                    iconSize = 20.dp,
                    onClick = onOpen
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = colors.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.elevatedSurface
                    ) {
                        if (onOpenExternally != null) {
                            DropdownMenuItem(
                                text = { Text(strings.openExternallyMenu, color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = colors.emerald) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenExternally()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(strings.shareFile, color = colors.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Share, null, tint = colors.emerald) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.openFolder, color = colors.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null, tint = colors.emerald) },
                            onClick = {
                                menuExpanded = false
                                onOpenFolder()
                            }
                        )
                        if (onCopyLink != null) {
                            DropdownMenuItem(
                                text = { Text(strings.copyLink, color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = colors.emerald) },
                                onClick = {
                                    menuExpanded = false
                                    onCopyLink()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(strings.deleteItem, color = colors.destructive) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = colors.destructive) },
                            onClick = {
                                menuExpanded = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MiniAudioPlayerBar(
    state: MiniPlayerState,
    horizontalPad: Dp,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onClose: () -> Unit
) {
    val item = state.currentItem ?: return
    val colors = MaterialTheme.rahabiColors
    val dur = state.durationMs.coerceAtLeast(1)
    val pos = state.positionMs.coerceIn(0, dur)
    val fraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(horizontal = horizontalPad, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.elevatedSurface,
        border = BorderStroke(1.dp, colors.emeraldBorder),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.emeraldTint)
                        .border(1.dp, colors.emeraldBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    MediaThumbnail(
                        remoteUrl = item.thumbnailUrl,
                        localUriString = item.uriString,
                        mimeType = item.mimeType.ifBlank { "audio/mpeg" },
                        isAudio = true,
                        contentDescription = item.title,
                        fallbackIcon = Icons.Default.AudioFile,
                        fallbackTint = colors.emerald,
                        fallbackIconSize = 20.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val posText = YtDlpEngine.formatDuration((pos / 1000L).coerceAtLeast(0L)).ifEmpty { "0:00" }
                    val durText = YtDlpEngine.formatDuration((state.durationMs / 1000L).coerceAtLeast(0L)).ifEmpty { "0:00" }
                    val trackMeta = if (state.playlist.size > 1) {
                        "$posText / $durText · ${state.currentIndex + 1}/${state.playlist.size}"
                    } else {
                        "$posText / $durText"
                    }
                    Text(
                        text = state.error ?: trackMeta,
                        style = TabularNumberStyle.copy(fontSize = 11.sp),
                        color = if (state.error != null) colors.destructive else colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPrevious,
                        enabled = state.hasPrevious || state.positionMs > 0,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = if (state.hasPrevious || state.positionMs > 0) {
                                colors.textPrimary
                            } else {
                                colors.textMuted.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    CircularIconAction(
                        icon = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = colors.onEmerald,
                        containerColor = colors.emerald,
                        borderColor = colors.emerald,
                        size = 36.dp,
                        iconSize = 20.dp,
                        onClick = onTogglePlayPause
                    )
                    IconButton(
                        onClick = onNext,
                        enabled = state.hasNext,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = if (state.hasNext) {
                                colors.textPrimary
                            } else {
                                colors.textMuted.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (state.durationMs > 0) {
                Slider(
                    value = fraction,
                    onValueChange = { f -> onSeekTo((f * dur).toInt()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(colors.emerald)
                        )
                    },
                    track = { sliderState ->
                        val range = sliderState.valueRange.endInclusive - sliderState.valueRange.start
                        val frac = if (range > 0f) {
                            ((sliderState.value - sliderState.valueRange.start) / range).coerceIn(0f, 1f)
                        } else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.trackBg)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.emerald)
                            )
                        }
                    }
                )
            }
        }
    }
}
