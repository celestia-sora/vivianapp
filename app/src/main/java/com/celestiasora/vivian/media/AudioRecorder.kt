package com.celestiasora.vivian.media

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Records 16 kHz mono PCM into a WAV file that /api/stt accepts directly.
 */
class AudioRecorder(private val context: Context) {

    private var record: AudioRecord? = null
    private var writer: Thread? = null
    private var target: File? = null
    private var writtenBytes = 0

    @Volatile
    private var active = false

    var onAmplitude: ((Float) -> Unit)? = null

    val isRecording: Boolean get() = active

    fun start(): Boolean {
        if (active) return false
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuffer <= 0) return false
        val bufferSize = maxOf(minBuffer, SAMPLE_RATE / 2)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (_: Exception) {
            return false
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        val file = File(context.cacheDir, "vivian_rec_${System.currentTimeMillis()}.wav")
        target = file
        writtenBytes = 0
        active = true
        record = recorder
        recorder.startRecording()

        writer = Thread {
            try {
                FileOutputStream(file).use { output ->
                    output.write(wavHeader(0))
                    val buffer = ByteArray(bufferSize)
                    while (active) {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            output.write(buffer, 0, read)
                            writtenBytes += read

                            // Compute real-time RMS amplitude normalized to 0.0f..1.0f
                            var sum = 0.0
                            val sampleCount = read / 2
                            var i = 0
                            while (i < read - 1) {
                                val sample = ((buffer[i + 1].toInt() shl 8) or (buffer[i].toInt() and 0xFF)).toShort()
                                sum += sample * sample
                                i += 2
                            }
                            if (sampleCount > 0) {
                                val rms = sqrt(sum / sampleCount)
                                val level = (rms / 3500.0).coerceIn(0.0, 1.0).toFloat()
                                onAmplitude?.invoke(level)
                            }
                        } else if (read < 0) {
                            break
                        }
                    }
                    output.flush()
                }
                RandomAccessFile(file, "rw").use { raf ->
                    raf.seek(0)
                    raf.write(wavHeader(writtenBytes))
                }
            } catch (_: Exception) {
                // Stop/cancel may race with the read loop; the caller decides
                // whether the remaining file is usable.
            } finally {
                onAmplitude?.invoke(0f)
            }
        }.apply {
            name = "vivian-audio-writer"
            isDaemon = true
            start()
        }
        return true
    }

    suspend fun stop(): File? = withContext(Dispatchers.IO) {
        if (!active) return@withContext null
        active = false
        onAmplitude?.invoke(0f)
        runCatching { record?.stop() }
        runCatching { writer?.join(2_000) }
        runCatching { record?.release() }
        record = null
        writer = null
        val file = target
        target = null
        file?.takeIf { it.exists() && it.length() > WAV_HEADER_SIZE }
    }

    fun cancel() {
        active = false
        onAmplitude?.invoke(0f)
        runCatching { record?.stop() }
        runCatching { record?.release() }
        record = null
        target?.delete()
        target = null
    }

    private fun wavHeader(dataSize: Int): ByteArray {
        val buffer = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        val channels = 1
        val bitsPerSample = 16
        val byteRate = SAMPLE_RATE * channels * bitsPerSample / 8
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(channels.toShort())
        buffer.putInt(SAMPLE_RATE)
        buffer.putInt(byteRate)
        buffer.putShort((channels * bitsPerSample / 8).toShort())
        buffer.putShort(bitsPerSample.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        return buffer.array()
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val WAV_HEADER_SIZE = 44
    }
}
