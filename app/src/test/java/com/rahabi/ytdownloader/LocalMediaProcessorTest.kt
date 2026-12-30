package com.rahabi.ytdownloader

import com.rahabi.ytdownloader.engine.LocalMediaProcessor
import com.rahabi.ytdownloader.engine.LocalToolAction
import com.rahabi.ytdownloader.model.AudioBitrate
import com.rahabi.ytdownloader.model.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaProcessorTest {

    @Test
    fun buildFfmpegCommand_extractAudioFormatsAndTrim() {
        val mp3Cmd = LocalMediaProcessor.buildFfmpegCommand(
            inputPath = "/in.mp4",
            outputPath = "/out.mp3",
            action = LocalToolAction.EXTRACT_AUDIO,
            audioFormat = AudioFormat.MP3,
            audioBitrate = AudioBitrate.KBPS_320,
            startSec = 10L,
            endSec = 40L
        )
        assertTrue(mp3Cmd.contains("-ss"))
        assertTrue(mp3Cmd.contains("00:00:10"))
        assertTrue(mp3Cmd.contains("-t"))
        assertTrue(mp3Cmd.contains("00:00:30"))
        assertTrue(mp3Cmd.contains("libmp3lame"))
        assertTrue(mp3Cmd.contains("320k"))
        assertEquals("/out.mp3", mp3Cmd.last())

        val flacCmd = LocalMediaProcessor.buildFfmpegCommand(
            inputPath = "/in.mp4",
            outputPath = "/out.flac",
            action = LocalToolAction.EXTRACT_AUDIO,
            audioFormat = AudioFormat.FLAC
        )
        assertTrue(flacCmd.contains("-vn"))
        assertTrue(flacCmd.contains("flac"))

        val opusCmd = LocalMediaProcessor.buildFfmpegCommand(
            inputPath = "/in.mp4",
            outputPath = "/out.opus",
            action = LocalToolAction.EXTRACT_AUDIO,
            audioFormat = AudioFormat.OPUS,
            audioBitrate = AudioBitrate.KBPS_320
        )
        assertTrue(opusCmd.contains("libopus"))
        assertTrue(opusCmd.contains("192k"))

        val m4aCmd = LocalMediaProcessor.buildFfmpegCommand(
            inputPath = "/in.mp4",
            outputPath = "/out.m4a",
            action = LocalToolAction.EXTRACT_AUDIO,
            audioFormat = AudioFormat.M4A,
            audioBitrate = AudioBitrate.KBPS_128
        )
        assertTrue(m4aCmd.contains("aac"))
        assertTrue(m4aCmd.contains("128k"))
    }

    @Test
    fun buildFfmpegCommand_compress720pAnd480p() {
        val cmd720 = LocalMediaProcessor.buildFfmpegCommand(
            inputPath = "/in.mp4",
            outputPath = "/out720.mp4",
            action = LocalToolAction.COMPRESS_720P
        )
        assertTrue(cmd720.any { it.contains("1280") })
        assertTrue(cmd720.contains("libx264"))
        assertTrue(cmd720.contains("+faststart"))

        val cmd480 = LocalMediaProcessor.buildFfmpegCommand(
            inputPath = "/in.mp4",
            outputPath = "/out480.mp4",
            action = LocalToolAction.COMPRESS_480P
        )
        assertTrue(cmd480.any { it.contains("854") })
        assertTrue(cmd480.contains("30"))
        assertTrue(cmd480.contains("96k"))
    }
}
