package com.celestiasora.vivian.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream

/** Plays Vivian's ElevenLabs MP3 replies with an on-disk cache. */
class TtsPlayer(private val context: Context) {

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()
    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private var player: MediaPlayer? = null
    private var visualizer: Visualizer? = null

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
                startAmplitudeCapture(mp.audioSessionId)
                _speaking.value = true
                mp.start()
            }
            media.setOnCompletionListener { mp ->
                Log.d("TtsPlayer", "MediaPlayer completed")
                _speaking.value = false
                stopAmplitudeCapture()
                player = null
                runCatching { mp.release() }
                onFinished()
            }
            media.setOnErrorListener { mp, what, extra ->
                Log.e("TtsPlayer", "MediaPlayer error: what=$what, extra=$extra")
                _speaking.value = false
                stopAmplitudeCapture()
                player = null
                runCatching { mp.release() }
                onFinished()
                true
            }
            media.prepareAsync()
        } catch (error: Exception) {
            Log.e("TtsPlayer", "Failed to start playback", error)
            _speaking.value = false
            stopAmplitudeCapture()
            player = null
            runCatching { media.release() }
            onFinished()
        }
    }

    fun stop() {
        val media = player ?: return
        player = null
        _speaking.value = false
        stopAmplitudeCapture()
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

    private fun startAmplitudeCapture(audioSessionId: Int) {
        stopAmplitudeCapture()
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.d("TtsPlayer", "Lip sync amplitude unavailable until microphone permission is granted")
            return
        }
        runCatching {
            val captureSize = Visualizer.getCaptureSizeRange()[1]
            Visualizer(audioSessionId).apply {
                setCaptureSize(captureSize)
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    private var timeLevel = 0f
                    private var spectralLevel = 0f

                    override fun onWaveFormDataCapture(v: Visualizer, data: ByteArray, samplingRate: Int) {
                        waveformLevel(data)
                    }

                    override fun onFftDataCapture(v: Visualizer, data: ByteArray, samplingRate: Int) {
                        var sum = 0.0
                        var count = 0
                        var bin = 1
                        while (bin < data.size / 2) {
                            val real = data[2 * bin].toInt()
                            val imaginary = data[2 * bin + 1].toInt()
                            sum += kotlin.math.sqrt((real * real + imaginary * imaginary).toDouble()) / 128.0
                            count++
                            bin++
                        }
                        spectralLevel = if (count > 0) (sum / count).toFloat() else 0f
                        publishCombinedLevel()
                    }

                    private fun waveformLevel(data: ByteArray) {
                        var sum = 0.0
                        data.forEach { sample ->
                            val centered = (sample.toInt() and 0xFF) - 128
                            sum += centered * centered
                        }
                        val rms = kotlin.math.sqrt(sum / data.size) / 128.0
                        timeLevel = rms.toFloat()
                        publishCombinedLevel()
                    }

                    private fun publishCombinedLevel() {
                        val value = (timeLevel * 4.8f + spectralLevel * 1.8f).coerceIn(0f, 1f)
                        val previous = _amplitude.value
                        val smoothing = if (value > previous) 0.55f else 0.25f
                        _amplitude.value = previous + (value - previous) * smoothing
                    }
                }, Visualizer.getMaxCaptureRate(), true, true)
                enabled = true
            }.also { visualizer = it }
        }.onFailure { error ->
            Log.w("TtsPlayer", "Unable to read TTS playback amplitude", error)
            _amplitude.value = 0f
        }
    }

    private fun stopAmplitudeCapture() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        _amplitude.value = 0f
    }

    private fun cacheFile(key: String, bytes: ByteArray): File {
        val file = File(context.cacheDir, "vivian_tts_${key.hashCode().toUInt()}.mp3")
        file.writeBytes(bytes)
        return file
    }
}
