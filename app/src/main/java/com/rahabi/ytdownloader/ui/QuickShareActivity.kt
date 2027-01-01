package com.rahabi.ytdownloader.ui

import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rahabi.ytdownloader.MainActivity
import com.rahabi.ytdownloader.data.SettingsRepository
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AppLanguage
import com.rahabi.ytdownloader.model.AppSettings
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.model.DownloadMode
import com.rahabi.ytdownloader.model.DownloadTask
import com.rahabi.ytdownloader.model.MediaPlatform
import com.rahabi.ytdownloader.model.QualityPreset
import com.rahabi.ytdownloader.model.ThemeMode
import com.rahabi.ytdownloader.service.DownloadService
import com.rahabi.ytdownloader.service.DownloadStateHolder
import com.rahabi.ytdownloader.ui.theme.RahabiYtTheme
import com.rahabi.ytdownloader.ui.theme.rahabiColors
import java.util.UUID

class QuickShareActivity : ComponentActivity() {

    private lateinit var repo: SettingsRepository
    private val sharedUrlState = mutableStateOf<String?>(null)
    private var readClipboardPending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = SettingsRepository(applicationContext)
        val settings = repo.loadSettings()

        val incomingText = when {
            intent?.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
                intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> intent?.getStringExtra(EXTRA_URL)
        }
        sharedUrlState.value = incomingText?.let { YtDlpEngine.extractFirstUrl(it) }
        readClipboardPending = sharedUrlState.value == null &&
            intent?.getBooleanExtra(EXTRA_READ_CLIPBOARD, false) == true

        setContent {
            val isDark = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val url = sharedUrlState.value
            val isRtl = settings.language == AppLanguage.AR

            RahabiYtTheme(darkTheme = isDark, applySystemBars = false) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    QuickShareSheet(
                        url = url,
                        settings = settings,
                        isArabic = isRtl,
                        onDismiss = { finish() },
                        onOpenFullApp = { openInFullApp(url) },
                        onDownload = { mode, quality, audioFormat, includeSubs, splitChapters, subsOnly ->
                            if (url != null) {
                                enqueueQuickDownload(
                                    url = url,
                                    settings = settings,
                                    mode = mode,
                                    quality = quality,
                                    audioFormat = audioFormat,
                                    includeSubs = includeSubs,
                                    splitChapters = splitChapters,
                                    subsOnly = subsOnly
                                )
                            } else {
                                openInFullApp(null)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && readClipboardPending) {
            readClipboardPending = false
            val cm = getSystemService(ClipboardManager::class.java)
            val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            val foundUrl = clipText?.let { YtDlpEngine.extractFirstUrl(it) }
            if (foundUrl != null) {
                sharedUrlState.value = foundUrl
            } else {
                val isAr = repo.loadSettings().language == AppLanguage.AR
                Toast.makeText(
                    this,
                    if (isAr) "لا يوجد رابط مدعوم في الحافظة" else "No supported link found in clipboard",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun openInFullApp(url: String?) {
        val fullIntent = Intent(this, MainActivity::class.java).apply {
            if (!url.isNullOrBlank()) {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(fullIntent)
        finish()
    }

    private fun enqueueQuickDownload(
        url: String,
        settings: AppSettings,
        mode: DownloadMode,
        quality: QualityPreset,
        audioFormat: AudioFormat,
        includeSubs: Boolean,
        splitChapters: Boolean,
        subsOnly: Boolean
    ) {
        val isAr = settings.language == AppLanguage.AR
        val platform = YtDlpEngine.detectPlatform(url)
        val isAudio = mode == DownloadMode.AUDIO_MP3
        val qualityLabel = when {
            subsOnly -> "SRT"
            isAudio -> "${audioFormat.label} ${settings.audioBitrate.label}"
            else -> when (quality) {
                QualityPreset.ULTRA_4K -> "4K"
                QualityPreset.COMPATIBLE_1080 -> "1080p"
                QualityPreset.DATA_SAVER_720 -> "720p"
                QualityPreset.BEST -> "Best"
            }
        }
        val title = url.substringAfter("://").take(64)
        val task = DownloadTask(
            id = UUID.randomUUID().toString(),
            url = url,
            title = title,
            thumbnailUrl = YtDlpEngine.quickThumbnailUrlFor(url),
            mode = mode,
            quality = quality,
            qualityLabel = qualityLabel,
            audioBitrate = settings.audioBitrate,
            audioFormat = audioFormat,
            platform = platform,
            includeSubtitles = includeSubs || subsOnly,
            subtitlesOnly = subsOnly,
            subtitleLangMode = settings.subtitleLangMode,
            splitByChapters = splitChapters
        )
        DownloadStateHolder.hydrateTasks(repo.loadPendingTasks())
        DownloadStateHolder.enqueueTask(task)
        repo.savePendingTasks(DownloadStateHolder.tasks.value)
        DownloadService.processQueue(applicationContext)
        Toast.makeText(
            this,
            if (isAr) "تمت إضافة الرابط للطابور ($qualityLabel)" else "Added to queue ($qualityLabel)",
            Toast.LENGTH_SHORT
        ).show()
        finish()
    }

    companion object {
        const val EXTRA_READ_CLIPBOARD = "extra_read_clipboard"
        const val EXTRA_URL = "extra_url"
    }
}

private enum class QuickPreset {
    P1080, P720, P4K, AUDIO
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickShareSheet(
    url: String?,
    settings: AppSettings,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onOpenFullApp: () -> Unit,
    onDownload: (DownloadMode, QualityPreset, AudioFormat, Boolean, Boolean, Boolean) -> Unit
) {
    val rc = MaterialTheme.rahabiColors
    val platform = remember(url) { url?.let { YtDlpEngine.detectPlatform(it) } ?: MediaPlatform.OTHER }

    var selectedPreset by remember {
        mutableStateOf(
            when {
                settings.defaultMode == DownloadMode.AUDIO_MP3 -> QuickPreset.AUDIO
                settings.defaultQuality == QualityPreset.ULTRA_4K -> QuickPreset.P4K
                settings.defaultQuality == QualityPreset.DATA_SAVER_720 -> QuickPreset.P720
                else -> QuickPreset.P1080
            }
        )
    }
    var selectedAudioFormat by remember { mutableStateOf(settings.audioFormat) }
    var includeSubs by remember { mutableStateOf(settings.includeSubtitles) }
    var splitChapters by remember { mutableStateOf(false) }
    var subsOnly by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            color = rc.surface,
            border = BorderStroke(1.dp, rc.cardBorder),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (url != null) Color(platform.colorHex) else rc.emerald)
                        )
                        Text(
                            text = if (isArabic) "تحميل سريع" else "Quick Download",
                            style = MaterialTheme.typography.titleMedium,
                            color = rc.textPrimary
                        )
                        if (url != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(platform.colorHex).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = platform.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(platform.colorHex),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = rc.textMuted)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = rc.elevatedSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = url ?: if (isArabic) {
                            "لم يتم العثور على رابط مدعوم. افتح التطبيق للصق أو التعديل."
                        } else {
                            "No supported link found. Open the app to paste or edit."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (url != null) rc.textPrimary else rc.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                if (url != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val items = listOf(
                            QuickPreset.P1080 to "1080p",
                            QuickPreset.P720 to "720p",
                            QuickPreset.P4K to "4K",
                            QuickPreset.AUDIO to (if (isArabic) "صوت" else "Audio")
                        )
                        items.forEach { (preset, label) ->
                            val selected = selectedPreset == preset && !subsOnly
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        subsOnly = false
                                        selectedPreset = preset
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) rc.emerald else rc.elevatedSurface,
                                border = if (selected) null else BorderStroke(1.dp, rc.cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) rc.onEmerald else rc.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (selectedPreset == QuickPreset.AUDIO && !subsOnly) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AudioFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = selectedAudioFormat == fmt,
                                    onClick = { selectedAudioFormat = fmt },
                                    label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = if (selectedAudioFormat == fmt) {
                                        { Icon(Icons.Rounded.AudioFile, null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = rc.emeraldTint,
                                        selectedLabelColor = rc.emerald,
                                        selectedLeadingIconColor = rc.emerald
                                    )
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = includeSubs && !subsOnly,
                            onClick = {
                                subsOnly = false
                                includeSubs = !includeSubs
                            },
                            label = {
                                Text(
                                    if (isArabic) "ترجمة مدمجة" else "Subtitles",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = rc.emeraldTint,
                                selectedLabelColor = rc.emerald,
                                selectedLeadingIconColor = rc.emerald
                            )
                        )
                        FilterChip(
                            selected = splitChapters && !subsOnly,
                            onClick = {
                                subsOnly = false
                                splitChapters = !splitChapters
                            },
                            label = {
                                Text(
                                    if (isArabic) "تقسيم بالفصول" else "Chapters",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ViewList, null, modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = rc.emeraldTint,
                                selectedLabelColor = rc.emerald,
                                selectedLeadingIconColor = rc.emerald
                            )
                        )
                        FilterChip(
                            selected = subsOnly,
                            onClick = { subsOnly = !subsOnly },
                            label = {
                                Text(
                                    if (isArabic) "الترجمة فقط (.srt)" else "Subs Only (.srt)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = rc.emeraldTint,
                                selectedLabelColor = rc.emerald
                            )
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFullApp,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, rc.cardBorder)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(17.dp), tint = rc.textPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "فتح التطبيق" else "Full App",
                            color = rc.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    if (url != null) {
                        Button(
                            onClick = {
                                val mode = if (selectedPreset == QuickPreset.AUDIO && !subsOnly) {
                                    DownloadMode.AUDIO_MP3
                                } else {
                                    DownloadMode.SINGLE_VIDEO
                                }
                                val quality = when (selectedPreset) {
                                    QuickPreset.P4K -> QualityPreset.ULTRA_4K
                                    QuickPreset.P720 -> QualityPreset.DATA_SAVER_720
                                    else -> QualityPreset.COMPATIBLE_1080
                                }
                                onDownload(mode, quality, selectedAudioFormat, includeSubs, splitChapters, subsOnly)
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = rc.emerald,
                                contentColor = rc.onEmerald
                            )
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) "تحميل الآن" else "Download",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
