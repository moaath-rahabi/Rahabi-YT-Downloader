package com.rahabi.ytdownloader.ui

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rahabi.ytdownloader.engine.YtDlpEngine
import com.rahabi.ytdownloader.model.HistoryEntry
import com.rahabi.ytdownloader.service.MiniAudioPlayer
import com.rahabi.ytdownloader.ui.theme.TabularNumberStyle
import com.rahabi.ytdownloader.ui.theme.rahabiColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppVideoPlayerDialog(
    videos: List<HistoryEntry>,
    initialIndex: Int,
    strings: AppStrings,
    onOpenExternally: (HistoryEntry) -> Unit,
    onShare: (HistoryEntry) -> Unit,
    onDismiss: () -> Unit
) {
    if (videos.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val colors = MaterialTheme.rahabiColors
    var currentIndex by remember(videos, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0)))
    }
    val currentVideo = videos.getOrNull(currentIndex) ?: videos.first()

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember(currentVideo.id) { mutableStateOf(false) }
    var isPreparing by remember(currentVideo.id) { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var durationMs by remember(currentVideo.id) { mutableIntStateOf(0) }
    var positionMs by remember(currentVideo.id) { mutableIntStateOf(0) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    var playbackError by remember(currentVideo.id) { mutableStateOf(false) }

    var videoViewRef by remember(currentVideo.id) { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember(currentVideo.id) { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(Unit) {
        MiniAudioPlayer.pause()
    }

    LaunchedEffect(isMuted, mediaPlayerRef) {
        runCatching {
            val vol = if (isMuted) 0f else 1f
            mediaPlayerRef?.setVolume(vol, vol)
        }
    }

    LaunchedEffect(currentVideo.id, isPlaying, isDraggingSlider) {
        while (isPlaying && !isDraggingSlider) {
            val view = videoViewRef
            if (view != null) {
                val pos = runCatching { view.currentPosition.coerceAtLeast(0) }.getOrDefault(positionMs)
                val dur = runCatching { view.duration.coerceAtLeast(0) }.getOrDefault(durationMs)
                positionMs = pos
                if (dur > 0) durationMs = dur
            }
            delay(250L)
        }
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
    ) {
        // Centered Video Surface inside safe drawing bounds
        key(currentVideo.id) {
            DisposableEffect(currentVideo.id) {
                onDispose {
                    runCatching { videoViewRef?.stopPlayback() }
                    videoViewRef = null
                    mediaPlayerRef = null
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.Center
            ) {
                if (!playbackError) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                videoViewRef = this
                                setOnPreparedListener { mp ->
                                    mediaPlayerRef = mp
                                    val vol = if (isMuted) 0f else 1f
                                    runCatching { mp.setVolume(vol, vol) }
                                    durationMs = mp.duration.coerceAtLeast(0)
                                    isPreparing = false
                                    playbackError = false
                                    start()
                                    isPlaying = true
                                }
                                setOnCompletionListener {
                                    if (currentIndex + 1 < videos.size) {
                                        currentIndex++
                                    } else {
                                        isPlaying = false
                                        positionMs = durationMs
                                    }
                                }
                                setOnErrorListener { _, _, _ ->
                                    isPreparing = false
                                    isPlaying = false
                                    playbackError = true
                                    true
                                }
                                runCatching {
                                    setVideoURI(Uri.parse(currentVideo.uriString))
                                }.onFailure {
                                    isPreparing = false
                                    playbackError = true
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.videoPlaybackError,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { onOpenExternally(currentVideo) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = colors.onEmerald
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.openExternallyMenu,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isPreparing && !playbackError) {
                    CircularProgressIndicator(color = colors.emerald)
                }
            }
        }

        // Strict in-window Column overlay inside safeDrawingPadding so bottom controls never clip
        AnimatedVisibility(
            visible = showControls || playbackError,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                // Top Gradient Scrim + Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentVideo.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (videos.size > 1) {
                            Text(
                                text = "${currentIndex + 1} / ${videos.size}",
                                color = Color.White.copy(alpha = 0.75f),
                                style = TabularNumberStyle.copy(fontSize = 11.sp)
                            )
                        }
                    }
                    IconButton(onClick = { onOpenExternally(currentVideo) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = strings.openExternallyMenu,
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { onShare(currentVideo) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = strings.shareFile,
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                // Center Transport Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (!playbackError) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (videos.size > 1) {
                                Surface(
                                    onClick = { if (currentIndex > 0) currentIndex-- },
                                    enabled = currentIndex > 0,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.50f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.SkipPrevious,
                                            contentDescription = "Previous",
                                            tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    videoViewRef?.let { v ->
                                        val target = (positionMs - 10_000).coerceAtLeast(0)
                                        runCatching { v.seekTo(target) }
                                        positionMs = target
                                    }
                                },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.50f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Replay10,
                                        contentDescription = "-10s",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    videoViewRef?.let { v ->
                                        if (isPlaying) {
                                            runCatching { v.pause() }
                                            isPlaying = false
                                        } else {
                                            if (durationMs > 0 && positionMs >= durationMs - 250) {
                                                runCatching { v.seekTo(0) }
                                                positionMs = 0
                                            }
                                            runCatching { v.start() }
                                            isPlaying = true
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = colors.emerald,
                                modifier = Modifier.size(58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) strings.pause else strings.resume,
                                        tint = colors.onEmerald,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    videoViewRef?.let { v ->
                                        val maxDur = durationMs.coerceAtLeast(0)
                                        val target = if (maxDur > 0) (positionMs + 10_000).coerceAtMost(maxDur) else positionMs + 10_000
                                        runCatching { v.seekTo(target) }
                                        positionMs = target
                                    }
                                },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.50f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Forward10,
                                        contentDescription = "+10s",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            if (videos.size > 1) {
                                Surface(
                                    onClick = { if (currentIndex + 1 < videos.size) currentIndex++ },
                                    enabled = currentIndex + 1 < videos.size,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.50f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = "Next",
                                            tint = if (currentIndex + 1 < videos.size) Color.White else Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Gradient Scrim + Slim Seek Bar + Time + Mute
                if (!playbackError) {
                    val safeDur = durationMs.coerceAtLeast(1)
                    val liveFraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                    val displayFraction = if (isDraggingSlider) dragFraction else liveFraction
                    val displayPosMs = if (isDraggingSlider) (dragFraction * durationMs).toInt() else positionMs

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Slider(
                            value = displayFraction,
                            onValueChange = { f ->
                                isDraggingSlider = true
                                dragFraction = f.coerceIn(0f, 1f)
                            },
                            onValueChangeFinished = {
                                val target = (dragFraction * durationMs).toInt().coerceIn(0, durationMs.coerceAtLeast(0))
                                runCatching { videoViewRef?.seekTo(target) }
                                positionMs = target
                                isDraggingSlider = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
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
                                        .background(Color.White.copy(alpha = 0.25f))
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val posStr = YtDlpEngine.formatDuration((displayPosMs / 1000L).coerceAtLeast(0L)).ifEmpty { "0:00" }
                            val durStr = YtDlpEngine.formatDuration((durationMs / 1000L).coerceAtLeast(0L)).ifEmpty { "0:00" }
                            Text(
                                text = "$posStr / $durStr",
                                color = Color.White,
                                style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            )
                            Surface(
                                onClick = { isMuted = !isMuted },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
