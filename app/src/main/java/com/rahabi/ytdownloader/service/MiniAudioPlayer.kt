package com.rahabi.ytdownloader.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.rahabi.ytdownloader.model.HistoryEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MiniPlayerState(
    val currentItem: HistoryEntry? = null,
    val playlist: List<HistoryEntry> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val error: String? = null
) {
    val hasPrevious: Boolean get() = currentIndex > 0 && playlist.isNotEmpty()
    val hasNext: Boolean get() = currentIndex >= 0 && currentIndex + 1 < playlist.size
}

/**
 * Lightweight zero-bloat in-app audio player backed by Android's built-in MediaPlayer.
 */
object MiniAudioPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var pollJob: Job? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(MiniPlayerState())
    val state: StateFlow<MiniPlayerState> = _state.asStateFlow()

    fun play(
        context: Context,
        entry: HistoryEntry,
        playlist: List<HistoryEntry> = emptyList()
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        val effectiveList = if (playlist.isNotEmpty()) playlist else listOf(entry)
        val idx = effectiveList.indexOfFirst { it.id == entry.id }.let { if (it >= 0) it else 0 }
        val current = _state.value

        if (current.currentItem?.id == entry.id && mediaPlayer != null && !current.isPreparing) {
            _state.update { it.copy(playlist = effectiveList, currentIndex = idx) }
            togglePlayPause()
            return
        }

        playAtIndex(ctx, effectiveList, idx)
    }

    fun playNext(context: Context) {
        val current = _state.value
        if (!current.hasNext) return
        val ctx = context.applicationContext
        appContext = ctx
        playAtIndex(ctx, current.playlist, current.currentIndex + 1)
    }

    fun playPrevious(context: Context) {
        val current = _state.value
        if (current.hasPrevious) {
            val ctx = context.applicationContext
            appContext = ctx
            playAtIndex(ctx, current.playlist, current.currentIndex - 1)
        } else {
            seekTo(0)
        }
    }

    private fun playAtIndex(
        ctx: Context,
        playlist: List<HistoryEntry>,
        index: Int
    ) {
        val entry = playlist.getOrNull(index) ?: return
        releasePlayer()
        _state.value = MiniPlayerState(
            currentItem = entry,
            playlist = playlist,
            currentIndex = index,
            isPreparing = true,
            isPlaying = false,
            positionMs = 0,
            durationMs = (entry.durationSeconds * 1000L).toInt().coerceAtLeast(0),
            error = null
        )

        val uri = runCatching { Uri.parse(entry.uriString) }.getOrNull()
        if (uri == null) {
            _state.update { it.copy(isPreparing = false, isPlaying = false, error = "Invalid audio URI") }
            return
        }

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(ctx, uri)
                setOnPreparedListener { player ->
                    val dur = player.duration.coerceAtLeast(0)
                    player.start()
                    _state.update {
                        it.copy(
                            isPreparing = false,
                            isPlaying = true,
                            durationMs = dur,
                            positionMs = 0,
                            error = null
                        )
                    }
                    startPolling()
                }
                setOnCompletionListener {
                    stopPolling()
                    val latest = _state.value
                    val storedCtx = appContext
                    if (latest.hasNext && storedCtx != null) {
                        playAtIndex(storedCtx, latest.playlist, latest.currentIndex + 1)
                    } else {
                        _state.update {
                            it.copy(isPlaying = false, positionMs = it.durationMs)
                        }
                    }
                }
                setOnErrorListener { _, what, extra ->
                    stopPolling()
                    _state.update {
                        it.copy(
                            isPreparing = false,
                            isPlaying = false,
                            error = "Playback error ($what/$extra)"
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure { err ->
            releasePlayer()
            _state.update {
                it.copy(
                    isPreparing = false,
                    isPlaying = false,
                    error = err.message ?: "Could not play audio"
                )
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                stopPolling()
                _state.update { it.copy(isPlaying = false, positionMs = mp.currentPosition.coerceAtLeast(0)) }
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                stopPolling()
                _state.update { it.copy(isPlaying = false, positionMs = mp.currentPosition.coerceAtLeast(0)) }
            } else {
                if (mp.duration > 0 && mp.currentPosition >= mp.duration - 250) {
                    mp.seekTo(0)
                }
                mp.start()
                _state.update { it.copy(isPlaying = true, error = null) }
                startPolling()
            }
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        runCatching {
            mp.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun seekBy(deltaMs: Int) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun stop() {
        releasePlayer()
        _state.value = MiniPlayerState()
    }

    private fun startPolling() {
        stopPolling()
        pollJob = scope.launch {
            while (true) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { mp.currentPosition.coerceAtLeast(0) }.getOrDefault(0)
                val dur = runCatching { mp.duration.coerceAtLeast(0) }.getOrDefault(_state.value.durationMs)
                _state.update { it.copy(positionMs = pos, durationMs = if (dur > 0) dur else it.durationMs) }
                delay(300L)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun releasePlayer() {
        stopPolling()
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
