package com.celestiasora.vivian.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream

/** Plays Vivian's ElevenLabs MP3 replies with an on-disk cache. */
class TtsPlayer(private val context: Context) {

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private var player: MediaPlayer? = null

    fun play(bytes: ByteArray, cacheKey: String, onFinished: () -> Unit = {}) {
        stop()
        if (bytes.isEmpty()) {
            Log.w("TtsPlayer", "play called with empty bytes")
            onFinished()
            return
        }
        val file = cacheFile(cacheKey, bytes)
        val media = MediaPlayer()
        player = media
        try {
            media.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            media.setVolume(1.0f, 1.0f)
            FileInputStream(file).use { fis ->
                media.setDataSource(fis.fd)
            }
            media.setOnPreparedListener { mp ->
                Log.d("TtsPlayer", "MediaPlayer prepared, starting playback (duration: ${mp.duration}ms)")
                _speaking.value = true
                mp.start()
            }
            media.setOnCompletionListener { mp ->
                Log.d("TtsPlayer", "MediaPlayer completed")
                _speaking.value = false
                player = null
                runCatching { mp.release() }
                onFinished()
            }
            media.setOnErrorListener { mp, what, extra ->
                Log.e("TtsPlayer", "MediaPlayer error: what=$what, extra=$extra")
                _speaking.value = false
                player = null
                runCatching { mp.release() }
                onFinished()
                true
            }
            media.prepareAsync()
        } catch (error: Exception) {
            Log.e("TtsPlayer", "Failed to start playback", error)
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
        runCatching {
            if (media.isPlaying) media.stop()
        }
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
        file.writeBytes(bytes)
        return file
    }
}
