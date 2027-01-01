package com.rahabi.ytdownloader.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import com.rahabi.ytdownloader.service.MiniAudioPlayer
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.rahabi.ytdownloader.engine.WhatsAppStatusStore
import com.rahabi.ytdownloader.model.WhatsAppSource
import com.rahabi.ytdownloader.model.WhatsAppStatusFilter
import com.rahabi.ytdownloader.model.WhatsAppStatusItem
import com.rahabi.ytdownloader.ui.components.CircularIconAction
import com.rahabi.ytdownloader.ui.components.EmeraldGradientButton
import com.rahabi.ytdownloader.ui.components.EmptyStateView
import com.rahabi.ytdownloader.ui.components.RahabiCard
import com.rahabi.ytdownloader.ui.components.RahabiSegmentedControl
import com.rahabi.ytdownloader.ui.theme.TabularNumberStyle
import com.rahabi.ytdownloader.ui.theme.rahabiColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun WhatsAppStatusTabContent(
    strings: AppStrings,
    state: WhatsAppStatusUiState,
    horizontalPad: Dp,
    bottomContentPadding: Dp,
    onSelectSource: (WhatsAppSource) -> Unit,
    onSelectFilter: (WhatsAppStatusFilter) -> Unit,
    onFolderPicked: (WhatsAppSource, Uri?) -> Unit,
    onRefresh: () -> Unit,
    onSaveItem: (WhatsAppStatusItem) -> Unit,
    onSaveAll: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAllVisible: () -> Unit,
    onClearSelection: () -> Unit,
    onSaveSelected: () -> Unit,
    onPreviewStatus: (WhatsAppStatusItem) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val lifecycleOwner = LocalLifecycleOwner.current

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        onFolderPicked(state.selectedSource, result.data?.data)
    }

    fun launchFolderPicker() {
        runCatching {
            folderPickerLauncher.launch(WhatsAppStatusStore.buildOpenTreeIntent(state.selectedSource))
        }
    }

    // Auto-refresh when returning from WhatsApp so newly viewed statuses show immediately.
    DisposableEffect(lifecycleOwner, state.hasPermission, state.selectedSource) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && state.hasPermission) {
                onRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sources = listOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS)
    val selectedSourceIndex = sources.indexOf(state.selectedSource).coerceAtLeast(0)
    val visibleItems = state.visibleItems
    val unsavedVisibleCount = visibleItems.count { !it.isSaved }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = horizontalPad, end = horizontalPad, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Source switcher: WhatsApp vs WhatsApp Business
        RahabiSegmentedControl(
            options = listOf(strings.waSourceNormal, strings.waSourceBusiness),
            selectedIndex = selectedSourceIndex,
            onSelect = { idx -> onSelectSource(sources[idx]) }
        )

        if (!state.hasPermission) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RahabiCard(borderColor = colors.emeraldBorder, contentPadding = 18.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.emeraldTint)
                                .border(1.dp, colors.emeraldBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.waSetupTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (state.selectedSource == WhatsAppSource.WHATSAPP) {
                                    strings.waSourceNormal
                                } else {
                                    strings.waSourceBusiness
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.emerald
                            )
                        }
                    }

                    Text(
                        text = strings.waSetupSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SetupStepRow(number = "1", text = strings.waStep1)
                        SetupStepRow(number = "2", text = strings.waStep2)
                        SetupStepRow(number = "3", text = strings.waStep3)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.elevatedSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = strings.waHiddenFolderHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    EmeraldGradientButton(
                        text = strings.waGrantAccessBtn,
                        icon = Icons.Default.FolderOpen,
                        onClick = ::launchFolderPicker
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.waPrivacyFootnote,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }
        } else {
            // Multi-select Action Bar OR Filter + Actions Bar
            if (state.isSelectionMode) {
                val selectedItems = state.items.filter { it.id in state.selectedIds }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.emeraldTint,
                    border = BorderStroke(1.dp, colors.emeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = onClearSelection, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${selectedItems.size} ${strings.waSelectedCountSuffix}",
                                style = TabularNumberStyle.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                                color = colors.emerald
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularIconAction(
                                icon = Icons.Default.SelectAll,
                                contentDescription = strings.selectAll,
                                tint = colors.textPrimary,
                                containerColor = colors.elevatedSurface,
                                borderColor = colors.cardBorder,
                                size = 32.dp,
                                iconSize = 16.dp,
                                onClick = onSelectAllVisible
                            )
                            Surface(
                                onClick = { if (!state.isSavingAll) onSaveSelected() },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.emerald
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Download, null, tint = colors.onEmerald, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = strings.waSaveSelectedBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onEmerald
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    shareMultipleStatusItems(context, selectedItems)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.elevatedSurface,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Share, null, tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = strings.waShareSelectedBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            } else FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipPill(
                        label = "${strings.waFilterAll} (${state.items.size})",
                        selected = state.filter == WhatsAppStatusFilter.ALL,
                        onClick = { onSelectFilter(WhatsAppStatusFilter.ALL) }
                    )
                    FilterChipPill(
                        label = strings.waFilterImages,
                        selected = state.filter == WhatsAppStatusFilter.IMAGES,
                        onClick = { onSelectFilter(WhatsAppStatusFilter.IMAGES) }
                    )
                    FilterChipPill(
                        label = strings.waFilterVideos,
                        selected = state.filter == WhatsAppStatusFilter.VIDEOS,
                        onClick = { onSelectFilter(WhatsAppStatusFilter.VIDEOS) }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (unsavedVisibleCount > 0) {
                        Surface(
                            onClick = { if (!state.isSavingAll) onSaveAll() },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.emeraldTint,
                            border = BorderStroke(1.dp, colors.emeraldBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (state.isSavingAll) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.emerald
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        tint = colors.emerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "${strings.waSaveAllBtn} ($unsavedVisibleCount)",
                                    style = TabularNumberStyle.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.emerald,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    CircularIconAction(
                        icon = Icons.Default.Refresh,
                        contentDescription = strings.waRefreshBtn,
                        tint = colors.textPrimary,
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.cardBorder,
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = onRefresh
                    )
                    CircularIconAction(
                        icon = Icons.Default.FolderOpen,
                        contentDescription = strings.waChangeFolderBtn,
                        tint = colors.textPrimary,
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.cardBorder,
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = ::launchFolderPicker
                    )
                }
            }

            when {
                state.isLoading && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = bottomContentPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.emerald)
                    }
                }

                visibleItems.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = bottomContentPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmptyStateView(
                                icon = Icons.Default.AutoStories,
                                title = strings.waEmptyTitle,
                                subtitle = strings.waEmptySubtitle,
                                ctaText = strings.waRefreshBtn,
                                onCtaClick = onRefresh
                            )
                            OutlinedButton(
                                onClick = ::launchFolderPicker,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.waChangeFolderBtn,
                                    color = colors.textPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(top = 2.dp, bottom = bottomContentPadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleItems, key = { it.id }) { item ->
                            val isSelected = item.id in state.selectedIds
                            StatusGridTile(
                                item = item,
                                isSaving = item.id in state.savingIds,
                                isSelectionMode = state.isSelectionMode,
                                isSelected = isSelected,
                                strings = strings,
                                onPreview = {
                                    if (state.isSelectionMode) onToggleSelect(item.id)
                                    else onPreviewStatus(item)
                                },
                                onLongPress = { onToggleSelect(item.id) },
                                onSave = { onSaveItem(item) },
                                onShare = { shareStatusItem(context, item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupStepRow(number: String, text: String) {
    val colors = MaterialTheme.rahabiColors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(colors.emerald),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = colors.onEmerald,
                style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.emerald else colors.elevatedSurface,
        border = BorderStroke(1.dp, if (selected) colors.emerald else colors.cardBorder)
    ) {
        Text(
            text = label,
            color = if (selected) colors.onEmerald else colors.textMuted,
            style = TabularNumberStyle.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StatusGridTile(
    item: WhatsAppStatusItem,
    isSaving: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    strings: AppStrings,
    onPreview: () -> Unit,
    onLongPress: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val model = remember(item.uriString, item.isVideo) {
        ImageRequest.Builder(context)
            .data(Uri.parse(item.uriString))
            .apply {
                if (item.isVideo) {
                    decoderFactory(VideoFrameDecoder.Factory())
                    videoFrameMillis(500L)
                }
            }
            .crossfade(true)
            .build()
    }
    var thumbLoaded by remember(item.uriString, item.isVideo) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.elevatedSurface)
            .border(
                if (isSelected) 2.5.dp else 1.dp,
                when {
                    isSelected -> colors.emerald
                    item.isSaved -> colors.emeraldBorder
                    else -> colors.cardBorder
                },
                RoundedCornerShape(18.dp)
            )
            .combinedClickable(
                onClick = onPreview,
                onLongClick = onLongPress
            )
    ) {
        if (!thumbLoaded) {
            Icon(
                imageVector = if (item.isVideo) Icons.Default.PlayArrow else Icons.Default.Image,
                contentDescription = null,
                tint = colors.emerald.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(32.dp)
                    .align(Alignment.Center)
            )
        }
        AsyncImage(
            model = model,
            contentDescription = item.fileName,
            contentScale = ContentScale.Crop,
            onSuccess = { thumbLoaded = true },
            onError = { thumbLoaded = false },
            modifier = Modifier.fillMaxSize()
        )

        // Top badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.isVideo) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = strings.waVideoLabel,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(1.dp))
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.emerald else Color.Black.copy(alpha = 0.45f))
                        .border(1.5.dp, if (isSelected) colors.emerald else Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.onEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else if (item.isSaved) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.emerald
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.onEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = strings.waSavedBadge,
                            color = colors.onEmerald,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Bottom scrim with Save + Share buttons (hidden during multi-select)
        if (!isSelectionMode) Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { if (!isSaving) onSave() },
                    shape = RoundedCornerShape(10.dp),
                    color = if (item.isSaved) colors.emerald.copy(alpha = 0.25f) else colors.emerald,
                    border = if (item.isSaved) BorderStroke(1.dp, colors.emerald) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 2.dp,
                                color = if (item.isSaved) colors.emerald else colors.onEmerald
                            )
                        } else {
                            Icon(
                                imageVector = if (item.isSaved) Icons.Default.DownloadDone else Icons.Default.Download,
                                contentDescription = null,
                                tint = if (item.isSaved) colors.emerald else colors.onEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (item.isSaved) strings.waSavedBadge else strings.waSaveBtn,
                            color = if (item.isSaved) colors.emerald else colors.onEmerald,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onShare),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = strings.shareFile,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPreviewOverlay(
    item: WhatsAppStatusItem,
    isSaving: Boolean,
    strings: AppStrings,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.rahabiColors
    val model = remember(item.uriString, item.isVideo) {
        ImageRequest.Builder(context)
            .data(Uri.parse(item.uriString))
            .apply { if (item.isVideo) videoFrameMillis(500L) }
            .crossfade(true)
            .build()
    }
    var isVideoPlaying by remember(item.uriString) { mutableStateOf(true) }
    var videoViewRef by remember(item.uriString) { mutableStateOf<VideoView?>(null) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(item.isVideo) {
        if (item.isVideo) {
            MiniAudioPlayer.pause()
        }
    }

    if (item.isVideo) {
        DisposableEffect(item.uriString) {
            onDispose {
                runCatching { videoViewRef?.stopPlayback() }
                videoViewRef = null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (item.isVideo) strings.waVideoLabel else strings.waPhotoLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.isVideo) {
                        IconButton(onClick = { openStatusExternally(context, item) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = strings.openExternallyMenu,
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            // Center media preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (item.isVideo) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                videoViewRef = this
                                setVideoURI(Uri.parse(item.uriString))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                                setOnClickListener {
                                    if (isPlaying) {
                                        pause()
                                        isVideoPlaying = false
                                    } else {
                                        start()
                                        isVideoPlaying = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                    )
                    if (!isVideoPlaying) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.waPlayVideoBtn,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                } else {
                    AsyncImage(
                        model = model,
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
            }

            // Bottom action buttons strictly inside safeDrawingPadding
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmeraldGradientButton(
                    text = if (item.isSaved) strings.waSavedBadge else strings.waSaveBtn,
                    icon = if (item.isSaved) Icons.Default.DownloadDone else Icons.Default.Download,
                    isLoading = isSaving,
                    minHeight = 48.dp,
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { repostStatusToWhatsApp(context, item) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.emeraldBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Repeat, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.waRepostBtn,
                        color = colors.emerald,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = { shareStatusItem(context, item) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = strings.shareFile, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun shareStatusItem(context: Context, item: WhatsAppStatusItem) {
    runCatching {
        val uri = Uri.parse(item.uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, item.fileName))
    }
}

private fun shareMultipleStatusItems(context: Context, items: List<WhatsAppStatusItem>) {
    if (items.isEmpty()) return
    if (items.size == 1) {
        shareStatusItem(context, items.first())
        return
    }
    runCatching {
        val uris = ArrayList(items.map { Uri.parse(it.uriString) })
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "${items.size} statuses"))
    }
}

private fun repostStatusToWhatsApp(context: Context, item: WhatsAppStatusItem) {
    val uri = Uri.parse(item.uriString)
    val targeted = Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        setPackage(item.source.packageName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(targeted)
    }.onFailure {
        shareStatusItem(context, item)
    }
}

private fun openStatusExternally(context: Context, item: WhatsAppStatusItem) {
    runCatching {
        val uri = Uri.parse(item.uriString)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
