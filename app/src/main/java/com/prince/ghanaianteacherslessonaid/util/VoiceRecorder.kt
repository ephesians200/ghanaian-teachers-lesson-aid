package com.prince.ghanaianteacherslessonaid.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Records a voice memo to files/diary_audio/<name>.m4a. */
class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    var currentFile: File? = null
        private set

    val isRecording: Boolean get() = recorder != null

    fun start(): Boolean {
        stopQuietly()
        return try {
            val dir = File(context.filesDir, "diary_audio").apply { mkdirs() }
            val file = File(dir, "memo_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
            else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64_000)
            r.setAudioSamplingRate(22_050)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            currentFile = file
            true
        } catch (e: Exception) {
            recorder = null
            currentFile = null
            false
        }
    }

    /** Stops and returns the file name (inside diary_audio), or null if nothing usable was recorded. */
    fun stop(): String? {
        val r = recorder ?: return null
        recorder = null
        return try {
            r.stop()
            r.release()
            currentFile?.name
        } catch (e: Exception) {
            // stop() fails if recording was too short
            try { r.release() } catch (_: Exception) {}
            currentFile?.delete()
            null
        }
    }

    fun stopQuietly() {
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
    }
}

/** Plays one voice memo at a time. */
class VoicePlayer {
    private var player: MediaPlayer? = null

    fun play(file: File, onDone: () -> Unit) {
        stop()
        try {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stop(); onDone() }
                prepare()
                start()
            }
        } catch (e: Exception) {
            stop()
            onDone()
        }
    }

    fun stop() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
    }
}
