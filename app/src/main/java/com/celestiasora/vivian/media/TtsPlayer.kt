package com.celestiasora.vivian.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** Plays Vivian's ElevenLabs MP3 replies with a tiny on-disk cache. */
class TtsPlayer(private val context: Context) {

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private var player: MediaPlayer? = null

    fun play(bytes: ByteArray, cacheKey: String, onFinished: () -> Unit = {}) {
        stop()
        val file = cacheFile(cacheKey, bytes)
        val media = MediaPlayer()
        player = media
        try {
            media.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            media.setDataSource(file.absolutePath)
            media.setOnPreparedListener {
                _speaking.value = true
                it.start()
            }
            media.setOnCompletionListener {
                _speaking.value = false
                player = null
                it.release()
                onFinished()
            }
            media.setOnErrorListener { failed, _, _ ->
                _speaking.value = false
                player = null
                runCatching { failed.release() }
                onFinished()
                true
            }
            media.prepareAsync()
        } catch (_: Exception) {
            _speaking.value = false
            player = null
            runCatching { media.release() }
            onFinished()
        }
    }

    fun stop() {
        val media = player ?: return
        player = null
        _speaking.value = false
        runCatching { media.stop() }
        runCatching { media.release() }
    }

    fun release() {
        stop()
        runCatching {
            context.cacheDir.listFiles { file -> file.name.startsWith("vivian_tts_") }
                ?.forEach { it.delete() }
        }
    }

    private fun cacheFile(key: String, bytes: ByteArray): File {
        val file = File(context.cacheDir, "vivian_tts_${key.hashCode().toUInt()}.mp3")
        if (!file.exists() || file.length() < 1_024) {
            file.writeBytes(bytes)
        }
        return file
    }
}
