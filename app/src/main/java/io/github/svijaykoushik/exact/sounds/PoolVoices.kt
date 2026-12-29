package io.github.svijaykoushik.exact.sounds

import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val STREAMS = 8
private const val HEADER_BYTES = 44

/** [samples] as a 16-bit mono WAV file. */
internal fun wav(samples: ShortArray): ByteArray {
    val dataBytes = samples.size * Short.SIZE_BYTES
    val out = ByteBuffer.allocate(HEADER_BYTES + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
    out.put("RIFF".toByteArray()).putInt(HEADER_BYTES - 8 + dataBytes).put("WAVE".toByteArray())
    // the format chunk: PCM, one channel, the rate, bytes per second, bytes per frame, bits per sample
    out.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(SAMPLE_RATE)
        .putInt(SAMPLE_RATE * Short.SIZE_BYTES).putShort(Short.SIZE_BYTES.toShort()).putShort(Short.SIZE_BITS.toShort())
    out.put("data".toByteArray()).putInt(dataBytes)
    samples.forEach { out.putShort(it) }
    return out.array()
}

/**
 * Voices in one [SoundPool] on the media stream, without audio focus. Every play is a stream of its own, so a fast
 * second press never has to wait for the first to stop. The pool loads from files, so the computed samples go to
 * [directory] first; it exists only while a voice does.
 */
internal class PoolVoices(private val directory: File) {
    private var pool: SoundPool? = null
    private var voices = 0

    fun voice(samples: ShortArray): Voice {
        val file = File(directory, "key-sound-${samples.contentHashCode()}.wav")
        file.writeBytes(wav(samples))
        val pool = pool ?: newPool().also { pool = it }
        // loading goes on in the background; a press before it ends is silent
        val id = pool.load(file.path, 1)
        voices++
        return object : Voice {
            override fun play() {
                pool.play(id, 1f, 1f, 1, 0, 1f)
            }

            override fun release() {
                pool.unload(id)
                if (--voices == 0) {
                    pool.release()
                    this@PoolVoices.pool = null
                }
            }
        }
    }

    private fun newPool() = SoundPool.Builder()
        .setMaxStreams(STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
}
