package com.rahabi.ytdownloader.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rahabi.ytdownloader.BuildConfig
import com.rahabi.ytdownloader.R
import com.rahabi.ytdownloader.engine.AppUpdater
import com.rahabi.ytdownloader.engine.WhatsAppStatusStore
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.FilenameTemplate
import com.rahabi.ytdownloader.model.LinkedAccountStatus
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.model.SpeedLimitOption
import com.rahabi.ytdownloader.model.SubtitleLanguageMode
import com.rahabi.ytdownloader.model.ThemeMode
import com.rahabi.ytdownloader.model.YtDlpChannel
import com.rahabi.ytdownloader.service.AppUpdateUiState
import com.rahabi.ytdownloader.ui.components.CircularIconAction
import com.rahabi.ytdownloader.ui.components.EmeraldGradientButton
import com.rahabi.ytdownloader.ui.components.EmeraldProgressBar
import com.rahabi.ytdownloader.ui.components.RahabiCard
import com.rahabi.ytdownloader.ui.components.RahabiSegmentedControl
import com.rahabi.ytdownloader.ui.theme.TabularNumberStyle
import com.rahabi.ytdownloader.ui.theme.rahabiColors

private const val URL_PORTFOLIO = "https://moaath-rahabi.github.io/"
private const val URL_TOOLS_EN = "https://moaath-rahabi.github.io/tools.html"
private const val URL_TOOLS_AR = "https://moaath-rahabi.github.io/tools.html?lang=ar"
private const val URL_GITHUB_PROFILE = "https://github.com/moaath-rahabi"
private const val URL_APP_REPO = "https://github.com/moaath-rahabi/Rahabi-YT-Downloader"
private const val EMAIL_DEVELOPER = "mo2222ath@gmail.com"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(
    strings: AppStrings,
    settings: AppSettings,
    horizontalPad: Dp,
    updateState: AppUpdateUiState,
    isUpdatingEngine: Boolean,
    cacheSizeBytes: Long,
    linkedAccounts: List<LinkedAccountStatus>,
    onBack: () -> Unit,
    onCheckAppUpdate: () -> Unit,
    onReopenUpdateDialog: () -> Unit,
    onUpdateEngine: () -> Unit,
    onSelectYtDlpChannel: (YtDlpChannel) -> Unit,
    onToggleAutoUpdateEngine: (Boolean) -> Unit,
    onToggleAutoCheckAppUpdates: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleClipboardAutoDetect: (Boolean) -> Unit,
    onToggleSponsorBlock: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAudioFormat: (AudioFormat) -> Unit,
    onSelectSubtitleLangMode: (SubtitleLanguageMode) -> Unit,
    onSelectSpeedLimit: (SpeedLimitOption) -> Unit,
    onSelectFilenameTemplate: (FilenameTemplate) -> Unit,
    onToggleAutoRetry: (Boolean) -> Unit,
    onToggleWaAutoSave: (Boolean) -> Unit,
    onPickCustomFolder: (Uri?) -> Unit,
    onResetCustomFolder: () -> Unit,
    onExportBackup: (Uri?) -> Unit,
    onImportBackup: (Uri?) -> Unit,
    onOpenLocalTools: () -> Unit,
    onClearCache: () -> Unit,
    onToggleUseCookies: (Boolean) -> Unit,
    onConnectAccount: (SocialAccountPlatform) -> Unit,
    onDisconnectAccount: (SocialAccountPlatform) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val language = settings.language
    val useCookies = settings.useCookies

    val customFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) onPickCustomFolder(uri)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) onImportBackup(uri)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var generalExpanded by remember { mutableStateOf(true) }
    var downloadsExpanded by remember { mutableStateOf(false) }
    var storageExpanded by remember { mutableStateOf(false) }
    var updatesExpanded by remember { mutableStateOf(false) }
    val formattedCache = YtDlpEngine.formatBytes(cacheSizeBytes).ifEmpty { "0 KB" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header with Back Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .padding(horizontal = horizontalPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularIconAction(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary,
                containerColor = colors.elevatedSurface,
                borderColor = colors.cardBorder,
                size = 36.dp,
                iconSize = 18.dp,
                onClick = onBack
            )
            Text(
                text = strings.aboutTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Fixed 3-Tab Switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = horizontalPad, vertical = 6.dp)
        ) {
            RahabiSegmentedControl(
                options = listOf(strings.tabSettings, strings.tabAccountsTools, strings.tabAbout),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
        }

        // Background app update strip visible across all tabs
        updateState.availableUpdate?.let { pendingUpdate ->
            val showBgStrip = updateState.isDownloading || updateState.isPaused || updateState.downloadedApkFile != null
            if (showBgStrip) {
                val pct = (updateState.downloadProgress * 100f).toInt().coerceIn(0, 100)
                val bannerTitle = when {
                    updateState.downloadedApkFile != null -> "${strings.updateReadyBgBanner} (v${pendingUpdate.versionName})"
                    updateState.isDownloading -> "${strings.updateDownloadingBgBanner} · $pct%"
                    else -> "${strings.updatePausedBgBanner} ($pct%)"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = horizontalPad, vertical = 4.dp)
                ) {
                    Surface(
                        onClick = onReopenUpdateDialog,
                        shape = RoundedCornerShape(12.dp),
                        color = colors.emeraldTint,
                        border = BorderStroke(1.dp, colors.emeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (updateState.downloadedApkFile != null) Icons.Default.InstallMobile else Icons.Default.SystemUpdateAlt,
                                    contentDescription = null,
                                    tint = colors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = bannerTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.emerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (updateState.isDownloading || updateState.isPaused) {
                                EmeraldProgressBar(progress = updateState.downloadProgress, height = 5.dp)
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = horizontalPad, end = horizontalPad, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedTab == 0) {
                // Group 1: Appearance & General (expanded by default)
                val themeSummary = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> strings.themeSystem
                    ThemeMode.DARK -> strings.themeDark
                    ThemeMode.LIGHT -> strings.themeLight
                }
                SettingsGroupCard(
                    icon = Icons.Default.Palette,
                    title = strings.groupGeneralTitle,
                    summary = themeSummary,
                    expanded = generalExpanded,
                    onToggle = { generalExpanded = !generalExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.themeModeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        RahabiSegmentedControl(
                            options = listOf(strings.themeSystem, strings.themeDark, strings.themeLight),
                            selectedIndex = when (settings.themeMode) {
                                ThemeMode.SYSTEM -> 0
                                ThemeMode.DARK -> 1
                                ThemeMode.LIGHT -> 2
                            },
                            onSelect = { idx ->
                                onSelectThemeMode(
                                    when (idx) {
                                        0 -> ThemeMode.SYSTEM
                                        1 -> ThemeMode.DARK
                                        else -> ThemeMode.LIGHT
                                    }
                                )
                            }
                        )
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.clipboardAutoDetectLabel,
                        subtitle = strings.clipboardAutoDetectHint,
                        checked = settings.clipboardAutoDetect,
                        onCheckedChange = onToggleClipboardAutoDetect
                    )

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.waAutoSaveLabel,
                        subtitle = strings.waAutoSaveHint,
                        checked = settings.waAutoSaveStatuses,
                        onCheckedChange = onToggleWaAutoSave
                    )
                }

                // Group 2: Downloads & Quality (collapsed by default)
                SettingsGroupCard(
                    icon = Icons.Default.Tune,
                    title = strings.groupDownloadsTitle,
                    summary = "${settings.audioFormat.label} · ${settings.subtitleLangMode.ytDlpLangs.uppercase()} · ${settings.speedLimit.label}",
                    expanded = downloadsExpanded,
                    onToggle = { downloadsExpanded = !downloadsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.audioFormatTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        RahabiSegmentedControl(
                            options = AudioFormat.entries.map { it.label },
                            selectedIndex = AudioFormat.entries.indexOf(settings.audioFormat).coerceAtLeast(0),
                            onSelect = { idx -> onSelectAudioFormat(AudioFormat.entries[idx]) }
                        )
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.subtitleLangLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        RahabiSegmentedControl(
                            options = listOf("AR+EN", "AR", "EN", strings.subtitleLangAll),
                            selectedIndex = SubtitleLanguageMode.entries.indexOf(settings.subtitleLangMode).coerceAtLeast(0),
                            onSelect = { idx -> onSelectSubtitleLangMode(SubtitleLanguageMode.entries[idx]) }
                        )
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.speedLimitLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        RahabiSegmentedControl(
                            options = SpeedLimitOption.entries.map { if (it == SpeedLimitOption.UNLIMITED) "∞" else it.ytDlpArg ?: "∞" },
                            selectedIndex = SpeedLimitOption.entries.indexOf(settings.speedLimit).coerceAtLeast(0),
                            onSelect = { idx -> onSelectSpeedLimit(SpeedLimitOption.entries[idx]) }
                        )
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.filenameTemplateLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val tmpls = listOf(
                                FilenameTemplate.TITLE to strings.tmplTitle,
                                FilenameTemplate.UPLOADER_TITLE to strings.tmplUploaderTitle,
                                FilenameTemplate.TITLE_QUALITY to strings.tmplTitleQuality,
                                FilenameTemplate.DATE_TITLE to strings.tmplDateTitle
                            )
                            tmpls.forEach { (tmpl, label) ->
                                val selected = settings.filenameTemplate == tmpl
                                Surface(
                                    onClick = { onSelectFilenameTemplate(tmpl) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) colors.emerald else colors.elevatedSurface,
                                    border = BorderStroke(1.dp, if (selected) colors.emerald else colors.cardBorder)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.onEmerald else colors.textPrimary,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.wifiOnlyLabel,
                        subtitle = strings.wifiOnlyHint,
                        checked = settings.wifiOnlyDownloads,
                        onCheckedChange = onToggleWifiOnly
                    )

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.autoRetryLabel,
                        subtitle = strings.autoRetryHint,
                        checked = settings.autoRetryOnReconnect,
                        onCheckedChange = onToggleAutoRetry
                    )

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.sponsorBlockLabel,
                        subtitle = strings.sponsorBlockHint,
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = onToggleSponsorBlock
                    )
                }

                // Group 3: Storage & Backup (collapsed by default)
                val folderSummary = if (settings.customSaveTreeUri != null) {
                    strings.customSaveFolderCustom
                } else {
                    "Default"
                }
                SettingsGroupCard(
                    icon = Icons.Default.FolderOpen,
                    title = strings.groupStorageTitle,
                    summary = "$folderSummary · $formattedCache",
                    expanded = storageExpanded,
                    onToggle = { storageExpanded = !storageExpanded }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.customSaveFolderLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (settings.customSaveTreeUri != null) strings.customSaveFolderCustom else strings.customSaveFolderDefault,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settings.customSaveTreeUri != null) colors.emerald else colors.textMuted
                            )
                        }
                        OutlinedButton(
                            onClick = { customFolderPicker.launch(WhatsAppStatusStore.buildOpenDeviceFolderTreeIntent()) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.cardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text(strings.chooseFolderBtn, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                        if (settings.customSaveTreeUri != null) {
                            TextButton(
                                onClick = onResetCustomFolder,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(strings.resetFolderBtn, style = MaterialTheme.typography.labelSmall, color = colors.destructive)
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.backupSectionLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.backupSectionHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { exportBackupLauncher.launch("rahabi_backup.json") },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                            ) {
                                Text(strings.exportBackupBtn, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    importBackupLauncher.launch(
                                        WhatsAppStatusStore.buildOpenDocumentAtRootIntent(arrayOf("application/json", "*/*"))
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                            ) {
                                Text(strings.importBackupBtn, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.clearCacheLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${strings.clearCacheHint} · $formattedCache",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        OutlinedButton(
                            onClick = onClearCache,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.cardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CleaningServices,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.clearCacheAction,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // Group 4: Updates & Engine (collapsed by default)
                val channelLabel = if (settings.ytDlpChannel == YtDlpChannel.NIGHTLY) {
                    strings.channelNightly
                } else {
                    strings.channelStable
                }
                SettingsGroupCard(
                    icon = Icons.Default.SystemUpdateAlt,
                    title = strings.groupUpdatesTitle,
                    summary = "v${BuildConfig.VERSION_NAME} · $channelLabel",
                    expanded = updatesExpanded,
                    onToggle = { updatesExpanded = !updatesExpanded }
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { if (!updateState.isChecking) onCheckAppUpdate() },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.emerald,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (updateState.isChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.onEmerald
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdateAlt,
                                        contentDescription = null,
                                        tint = colors.onEmerald,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (updateState.isChecking) strings.checkingAppUpdate else strings.checkAppUpdate,
                                    color = colors.onEmerald,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onUpdateEngine,
                            enabled = !isUpdatingEngine,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.cardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                        ) {
                            if (isUpdatingEngine) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.emerald
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = strings.updateEngine,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    updateState.statusMessage?.let { msg ->
                        Text(text = msg, style = MaterialTheme.typography.bodySmall, color = colors.emerald)
                    }
                    updateState.errorMessage?.takeIf { updateState.availableUpdate == null }?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.ytDlpChannelLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.ytDlpChannelHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        RahabiSegmentedControl(
                            options = listOf(strings.channelNightly, strings.channelStable),
                            selectedIndex = if (settings.ytDlpChannel == YtDlpChannel.NIGHTLY) 0 else 1,
                            onSelect = { idx ->
                                onSelectYtDlpChannel(
                                    if (idx == 0) YtDlpChannel.NIGHTLY else YtDlpChannel.STABLE
                                )
                            }
                        )
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.autoUpdateEngineLabel,
                        subtitle = strings.autoUpdateEngineHint,
                        checked = settings.autoUpdateEngine,
                        onCheckedChange = onToggleAutoUpdateEngine
                    )

                    HorizontalDivider(color = colors.cardBorder)

                    SettingsSwitchRow(
                        title = strings.autoCheckAppUpdateLabel,
                        subtitle = strings.autoCheckAppUpdateHint,
                        checked = settings.autoCheckAppUpdates,
                        onCheckedChange = onToggleAutoCheckAppUpdates
                    )
                }
            }

            // Tab 1: Accounts & Tools
            if (selectedTab == 1) {
                RahabiCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.emeraldTint)
                                .border(1.dp, colors.emeraldBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MusicNote, null, tint = colors.emerald, modifier = Modifier.size(19.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.localToolsTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = strings.localToolsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    EmeraldGradientButton(
                        text = strings.localToolsTitle,
                        icon = Icons.Default.MusicNote,
                        minHeight = 46.dp,
                        onClick = onOpenLocalTools
                    )
                }

                // Connected Accounts (Local Cookies)
                RahabiCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = colors.emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.accountsSectionTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = strings.accountsSectionSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.elevatedSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.useCookiesLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = strings.useCookiesHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        Switch(
                            checked = useCookies,
                            onCheckedChange = onToggleUseCookies,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onEmerald,
                                checkedTrackColor = colors.emerald,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.surface,
                                uncheckedBorderColor = colors.cardBorder
                            )
                        )
                    }
                }

                linkedAccounts.forEachIndexed { idx, status ->
                    val accent = Color(status.platform.mediaPlatform.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = status.platform.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (status.isConnected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.emerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (status.isConnected) {
                                        if (status.cookieCount > 0) {
                                            "${strings.accountConnected} · ${status.cookieCount} ${strings.cookiesCountSuffix}"
                                        } else {
                                            strings.accountConnected
                                        }
                                    } else {
                                        strings.accountNotConnected
                                    },
                                    style = TabularNumberStyle.copy(fontSize = 11.sp),
                                    color = if (status.isConnected) colors.emerald else colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = { onConnectAccount(status.platform) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (status.isConnected) colors.elevatedSurface else colors.emeraldTint,
                            border = BorderStroke(
                                1.dp,
                                if (status.isConnected) colors.cardBorder else colors.emeraldBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = colors.emerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (status.isConnected) strings.reconnectAccount else strings.connectAccount,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.emerald,
                                    maxLines = 1
                                )
                            }
                        }

                        if (status.isConnected) {
                            IconButton(
                                onClick = { onDisconnectAccount(status.platform) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = strings.disconnectAccount,
                                    tint = colors.destructive,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (idx < linkedAccounts.lastIndex) {
                        HorizontalDivider(color = colors.cardBorder)
                    }
                }
                }
            } // end Tab 1 Connected Accounts

            // Tab 2: About
            if (selectedTab == 2) {
                RahabiCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.brand_logo),
                            contentDescription = strings.appTitle,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, colors.emeraldBorder, RoundedCornerShape(14.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Rahabi Downloader",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.emeraldTint,
                                border = BorderStroke(1.dp, colors.emeraldBorder)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = colors.emerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.aboutTagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )

                    OutlinedButton(
                        onClick = { if (!updateState.isChecking) onCheckAppUpdate() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.emeraldBorder),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                    ) {
                        Icon(Icons.Default.SystemUpdateAlt, null, tint = colors.emerald, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (updateState.isChecking) strings.checkingAppUpdate else strings.checkAppUpdate,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.emerald
                        )
                    }
                }

                // App Features
                RahabiCard {
                Text(
                    text = strings.featuresSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )

                val features = listOf(
                    Triple(Icons.Default.HighQuality, strings.feat1Title, strings.feat1Desc),
                    Triple(Icons.Default.MusicNote, strings.feat2Title, strings.feat2Desc),
                    Triple(Icons.AutoMirrored.Filled.PlaylistPlay, strings.feat3Title, strings.feat3Desc),
                    Triple(Icons.Default.PauseCircle, strings.feat4Title, strings.feat4Desc),
                    Triple(Icons.Default.Translate, strings.feat5Title, strings.feat5Desc),
                    Triple(Icons.Default.Lock, strings.feat6Title, strings.feat6Desc)
                )
                features.forEachIndexed { idx, (icon, title, desc) ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.emeraldTint)
                                .border(1.dp, colors.emeraldBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(18.dp))
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    if (idx < features.lastIndex) {
                        HorizontalDivider(color = colors.cardBorder)
                    }
                }
            }

            // Card 3: Developer & Work
            RahabiCard {
                Text(
                    text = strings.developerSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(colors.emeraldTint)
                            .border(1.dp, colors.emeraldBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Code, null, tint = colors.emerald, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.developerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.developerRole,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.emerald
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(strings.developerEduChip, strings.developerCertChip).forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.elevatedSurface,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Verified, null, tint = colors.emerald, modifier = Modifier.size(13.dp))
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strings.developerBio,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            // Card 4: Links & Contact
            RahabiCard {
                Text(
                    text = strings.linksSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )

                val toolsUrl = if (language == AppLanguage.AR) URL_TOOLS_AR else URL_TOOLS_EN
                AboutLinkRow(
                    icon = Icons.Default.Public,
                    title = strings.linkPortfolio,
                    subtitle = strings.linkPortfolioSub,
                    onClick = { openExternalUrl(context, URL_PORTFOLIO) }
                )
                HorizontalDivider(color = colors.cardBorder)
                AboutLinkRow(
                    icon = Icons.Default.Web,
                    title = strings.linkToolsHub,
                    subtitle = strings.linkToolsHubSub,
                    onClick = { openExternalUrl(context, toolsUrl) }
                )
                HorizontalDivider(color = colors.cardBorder)
                AboutLinkRow(
                    icon = Icons.Default.Code,
                    title = strings.linkGitHub,
                    subtitle = strings.linkGitHubSub,
                    onClick = { openExternalUrl(context, URL_GITHUB_PROFILE) }
                )
                HorizontalDivider(color = colors.cardBorder)
                AboutLinkRow(
                    icon = Icons.Default.Language,
                    title = strings.linkAppRepo,
                    subtitle = strings.linkAppRepoSub,
                    onClick = { openExternalUrl(context, URL_APP_REPO) }
                )
                HorizontalDivider(color = colors.cardBorder)
                AboutLinkRow(
                    icon = Icons.Default.Email,
                    title = strings.linkEmail,
                    subtitle = strings.linkEmailSub,
                    onClick = { openExternalUrl(context, "mailto:$EMAIL_DEVELOPER") }
                )
                HorizontalDivider(color = colors.cardBorder)
                AboutLinkRow(
                    icon = Icons.Default.Share,
                    title = strings.shareApp,
                    subtitle = strings.shareAppSub,
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, strings.shareAppMessage)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, strings.shareApp)) }
                    }
                )
            }
            } // end Tab 2
        }
    }
}

@Composable
private fun SettingsGroupCard(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    RahabiCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.emeraldTint)
                    .border(1.dp, colors.emeraldBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!expanded && summary.isNotBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.emeraldTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onEmerald,
                checkedTrackColor = colors.emerald,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.elevatedSurface,
                uncheckedBorderColor = colors.cardBorder
            )
        )
    }
}

@Composable
fun AppUpdateDialog(
    strings: AppStrings,
    updateState: AppUpdateUiState,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onMinimize: () -> Unit,
    onRefreshPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val update = updateState.availableUpdate ?: return
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val keepAlive = updateState.isDownloading || updateState.isPaused || updateState.downloadedApkFile != null
    Dialog(onDismissRequest = { if (keepAlive) onMinimize() else onDismiss() }) {
        RahabiCard(borderColor = colors.emeraldBorder) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.emeraldTint)
                        .border(1.dp, colors.emeraldBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SystemUpdateAlt, null, tint = colors.emerald, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.updateAvailableTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${update.versionName}",
                        style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = colors.emerald
                    )
                }
                val sizeStr = YtDlpEngine.formatBytes(update.apkSizeBytes)
                if (sizeStr.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.elevatedSurface,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Text(
                            text = sizeStr,
                            style = TabularNumberStyle.copy(fontSize = 11.sp),
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (update.releaseNotes.isNotBlank()) {
                Text(
                    text = strings.whatsNewLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.elevatedSurface)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            if (updateState.isDownloading || updateState.isPaused) {
                val pct = (updateState.downloadProgress * 100f).toInt().coerceIn(0, 100)
                val dlStr = YtDlpEngine.formatBytes(updateState.downloadedBytes).ifEmpty { "0 KB" }
                val totStr = YtDlpEngine.formatBytes(updateState.totalBytes)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (updateState.isPaused) strings.updatePausedLabel else strings.downloadingUpdate,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (totStr.isNotEmpty()) "$pct% · $dlStr / $totStr" else "$pct%",
                            style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = colors.emerald
                        )
                    }
                    EmeraldProgressBar(progress = updateState.downloadProgress, height = 6.dp)
                }
            }

            updateState.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.destructive
                )
            }

            val downloadedApk = updateState.downloadedApkFile
            if (downloadedApk != null) {
                if (updateState.needsInstallPermission) {
                    Text(
                        text = strings.installPermissionHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    EmeraldGradientButton(
                        text = strings.allowInstallPermission,
                        icon = Icons.Default.InstallMobile,
                        minHeight = 46.dp,
                        onClick = {
                            runCatching { context.startActivity(AppUpdater.createInstallPermissionIntent(context)) }
                        }
                    )
                } else {
                    EmeraldGradientButton(
                        text = strings.installNow,
                        icon = Icons.Default.InstallMobile,
                        minHeight = 46.dp,
                        onClick = {
                            runCatching { context.startActivity(AppUpdater.createInstallApkIntent(context, downloadedApk)) }
                        }
                    )
                }
                TextButton(onClick = onMinimize, modifier = Modifier.align(Alignment.End)) {
                    Text(strings.later, color = colors.textMuted)
                }
            } else if (updateState.isDownloading) {
                EmeraldGradientButton(
                    text = strings.continueInBackground,
                    icon = Icons.Default.SystemUpdateAlt,
                    minHeight = 44.dp,
                    onClick = onMinimize
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPauseDownload,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                    ) {
                        Icon(Icons.Default.Pause, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.pauseUpdate, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text(strings.cancelUpdate, color = colors.destructive)
                    }
                }
            } else if (updateState.isPaused) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .weight(0.36f)
                            .heightIn(min = 46.dp)
                    ) {
                        Text(strings.cancelUpdate, color = colors.destructive, style = MaterialTheme.typography.labelLarge)
                    }
                    EmeraldGradientButton(
                        text = strings.resumeUpdate,
                        icon = Icons.Default.PlayArrow,
                        minHeight = 46.dp,
                        onClick = onStartDownload,
                        modifier = Modifier.weight(0.64f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .weight(0.38f)
                            .heightIn(min = 46.dp)
                    ) {
                        Text(strings.later, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    EmeraldGradientButton(
                        text = strings.updateNow,
                        icon = Icons.Default.Download,
                        minHeight = 46.dp,
                        onClick = onStartDownload,
                        modifier = Modifier.weight(0.62f)
                    )
                }
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
