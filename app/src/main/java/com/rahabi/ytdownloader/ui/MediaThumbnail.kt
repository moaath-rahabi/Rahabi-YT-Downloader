package com.rahabi.ytdownloader.ui

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.decode.VideoFrameDecoder
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.key.Keyer
import coil.request.ImageRequest
import coil.request.Options
import coil.request.videoFrameMillis
import okio.Buffer

data class AudioArtUri(val uri: Uri)

class AudioArtKeyer : Keyer<AudioArtUri> {
    override fun key(data: AudioArtUri, options: Options): String = "audio_art:${data.uri}"
}

class AudioArtFetcher(
    private val data: AudioArtUri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val mmr = MediaMetadataRetriever()
        val bytes = try {
            mmr.setDataSource(options.context, data.uri)
            mmr.embeddedPicture
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
        if (bytes == null || bytes.isEmpty()) {
            throw IllegalStateException("No embedded audio artwork")
        }
        return SourceResult(
            source = ImageSource(Buffer().write(bytes), options.context),
            mimeType = null,
            dataSource = DataSource.DISK
        )
    }

    class Factory : Fetcher.Factory<AudioArtUri> {
        override fun create(
            data: AudioArtUri,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = AudioArtFetcher(data, options)
    }
}

@Composable
fun MediaThumbnail(
    remoteUrl: String?,
    localUriString: String? = null,
    mimeType: String = "",
    isAudio: Boolean = false,
    contentDescription: String?,
    fallbackIcon: ImageVector,
    fallbackTint: Color,
    fallbackIconSize: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val candidates = remember(context, remoteUrl, localUriString, mimeType, isAudio) {
        val trimmedRemote = remoteUrl?.trim().orEmpty()
        val httpRemoteUrl = trimmedRemote.takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true)
        }
        val remoteAsLocalUri = trimmedRemote
            .takeIf {
                it.startsWith("content://", ignoreCase = true) ||
                    it.startsWith("file://", ignoreCase = true)
            }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val localUri = localUriString
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: remoteAsLocalUri

        val isLocalImage = mimeType.startsWith("image/", ignoreCase = true)
        val isLocalAudio = isAudio || mimeType.startsWith("audio/", ignoreCase = true)
        val isLocalVideo = !isLocalAudio && !isLocalImage && mimeType.startsWith("video/", ignoreCase = true)

        fun httpRequest(url: String): ImageRequest =
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build()

        fun localImageRequest(uri: Uri): ImageRequest =
            ImageRequest.Builder(context)
                .data(uri)
                .crossfade(true)
                .build()

        fun localVideoRequest(uri: Uri): ImageRequest =
            ImageRequest.Builder(context)
                .data(uri)
                .decoderFactory(VideoFrameDecoder.Factory())
                .videoFrameMillis(500L)
                .crossfade(true)
                .build()

        fun localAudioArtRequest(uri: Uri): ImageRequest =
            ImageRequest.Builder(context)
                .data(AudioArtUri(uri))
                .crossfade(true)
                .build()

        buildList {
            when {
                isLocalImage && localUri != null -> {
                    add(localImageRequest(localUri))
                    httpRemoteUrl?.let { add(httpRequest(it)) }
                }
                isLocalVideo && localUri != null -> {
                    httpRemoteUrl?.let { add(httpRequest(it)) }
                    add(localVideoRequest(localUri))
                }
                isLocalAudio && localUri != null -> {
                    httpRemoteUrl?.let { add(httpRequest(it)) }
                    add(localAudioArtRequest(localUri))
                }
                else -> {
                    httpRemoteUrl?.let { add(httpRequest(it)) }
                    localUri?.let { uri ->
                        if (mimeType.startsWith("video/", ignoreCase = true)) {
                            add(localVideoRequest(uri))
                        } else {
                            add(localImageRequest(uri))
                        }
                    }
                }
            }
        }
    }

    var candidateIndex by remember(remoteUrl, localUriString, mimeType, isAudio) {
        mutableIntStateOf(0)
    }
    var loadedSuccess by remember(remoteUrl, localUriString, mimeType, isAudio) {
        mutableStateOf(false)
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (!loadedSuccess) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = fallbackTint,
                modifier = Modifier.size(fallbackIconSize)
            )
        }
        val currentRequest = candidates.getOrNull(candidateIndex)
        if (currentRequest != null) {
            AsyncImage(
                model = currentRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { loadedSuccess = true },
                onError = { state ->
                    if (state.result.request === currentRequest) {
                        loadedSuccess = false
                        candidateIndex++
                    }
                }
            )
        }
    }
}
