package com.rahabi.ytdownloader.ui

import android.app.Activity
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rahabi.ytdownloader.engine.LocalToolAction
import com.rahabi.ytdownloader.engine.WhatsAppStatusStore
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import com.rahabi.ytdownloader.ui.components.EmeraldGradientButton
import com.rahabi.ytdownloader.ui.components.RahabiSegmentedControl
import com.rahabi.ytdownloader.ui.theme.TabularNumberStyle
import com.rahabi.ytdownloader.ui.theme.rahabiColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalMediaToolsDialog(
    strings: AppStrings,
    defaultAudioFormat: AudioFormat,
    defaultAudioBitrate: AudioBitrate,
    isProcessing: Boolean,
    statusMessage: String?,
    onRun: (
        sourceUri: Uri,
        action: LocalToolAction,
        audioFormat: AudioFormat,
        audioBitrate: AudioBitrate,
        startSec: Long?,
        endSec: Long?,
        customName: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedName by remember { mutableStateOf<String?>(null) }
    var selectedAction by remember { mutableStateOf(LocalToolAction.EXTRACT_AUDIO) }
    var audioFormat by remember { mutableStateOf(defaultAudioFormat) }
    var audioBitrate by remember { mutableStateOf(defaultAudioBitrate) }
    var customName by remember { mutableStateOf("") }
    var startText by remember { mutableStateOf("") }
    var endText by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) {
            pickedUri = uri
            pickedName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment ?: "video.mp4"
            localError = null
        }
    }

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.localToolsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    IconButton(onClick = { if (!isProcessing) onDismiss() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = colors.textMuted)
                    }
                }

                Text(
                    text = strings.localToolsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                OutlinedButton(
                    onClick = {
                        if (!isProcessing) {
                            picker.launch(WhatsAppStatusStore.buildOpenDocumentAtRootIntent(arrayOf("video/*")))
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (pickedUri != null) colors.emeraldBorder else colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoFile,
                        contentDescription = null,
                        tint = colors.emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = pickedName ?: strings.localToolsPickVideo,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val actionIdx = when (selectedAction) {
                    LocalToolAction.EXTRACT_AUDIO -> 0
                    LocalToolAction.COMPRESS_720P -> 1
                    LocalToolAction.COMPRESS_480P -> 2
                }
                RahabiSegmentedControl(
                    options = listOf(
                        strings.localToolsExtractAudio,
                        strings.localToolsCompress720,
                        strings.localToolsCompress480
                    ),
                    selectedIndex = actionIdx,
                    onSelect = { idx ->
                        selectedAction = when (idx) {
                            0 -> LocalToolAction.EXTRACT_AUDIO
                            1 -> LocalToolAction.COMPRESS_720P
                            else -> LocalToolAction.COMPRESS_480P
                        }
                    }
                )

                if (selectedAction == LocalToolAction.EXTRACT_AUDIO) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.audioFormatTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AudioFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = audioFormat == fmt,
                                    onClick = { audioFormat = fmt },
                                    label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = if (audioFormat == fmt) {
                                        { Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.emeraldTint,
                                        selectedLabelColor = colors.emerald,
                                        selectedLeadingIconColor = colors.emerald
                                    )
                                )
                            }
                        }
                        if (audioFormat != AudioFormat.FLAC) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AudioBitrate.entries.forEach { br ->
                                    FilterChip(
                                        selected = audioBitrate == br,
                                        onClick = { audioBitrate = br },
                                        label = { Text(br.label, style = TabularNumberStyle.copy(fontSize = 11.sp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.emeraldTint,
                                            selectedLabelColor = colors.emerald
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.customFilenameLabel, style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.emerald,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedContainerColor = colors.elevatedSurface,
                        unfocusedContainerColor = colors.elevatedSurface
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it; localError = null },
                        modifier = Modifier.weight(1f),
                        label = { Text(strings.clipStartLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        singleLine = true,
                        textStyle = TabularNumberStyle.copy(fontSize = 13.sp, textDirection = TextDirection.Ltr),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.emerald,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedContainerColor = colors.elevatedSurface,
                            unfocusedContainerColor = colors.elevatedSurface
                        )
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it; localError = null },
                        modifier = Modifier.weight(1f),
                        label = { Text(strings.clipEndLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        singleLine = true,
                        textStyle = TabularNumberStyle.copy(fontSize = 13.sp, textDirection = TextDirection.Ltr),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.emerald,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedContainerColor = colors.elevatedSurface,
                            unfocusedContainerColor = colors.elevatedSurface
                        )
                    )
                }

                if (isProcessing) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.emeraldTint,
                        border = BorderStroke(1.dp, colors.emeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.emerald
                            )
                            Text(
                                text = strings.localToolsProcessing,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.emerald
                            )
                        }
                    }
                } else {
                    val err = localError ?: statusMessage
                    if (!err.isNullOrBlank()) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.destructive
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                EmeraldGradientButton(
                    text = strings.localToolsRunBtn,
                    icon = if (selectedAction == LocalToolAction.EXTRACT_AUDIO) Icons.Default.AudioFile else Icons.Default.Compress,
                    enabled = pickedUri != null && !isProcessing,
                    isLoading = isProcessing,
                    onClick = {
                        val uri = pickedUri ?: return@EmeraldGradientButton
                        val s = if (startText.isNotBlank()) {
                            YtDlpEngine.parseTimecodeToSeconds(startText.trim()) ?: run {
                                localError = strings.invalidClipRangeError
                                return@EmeraldGradientButton
                            }
                        } else null
                        val e = if (endText.isNotBlank()) {
                            YtDlpEngine.parseTimecodeToSeconds(endText.trim()) ?: run {
                                localError = strings.invalidClipRangeError
                                return@EmeraldGradientButton
                            }
                        } else null
                        if (e != null && s != null && e <= s) {
                            localError = strings.invalidClipRangeError
                            return@EmeraldGradientButton
                        }
                        onRun(
                            uri,
                            selectedAction,
                            audioFormat,
                            audioBitrate,
                            s,
                            e,
                            customName.takeIf { it.isNotBlank() }
                        )
                    }
                )
            }
        }
    }
}
