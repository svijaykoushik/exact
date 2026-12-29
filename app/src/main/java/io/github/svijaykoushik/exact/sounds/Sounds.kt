package io.github.svijaykoushik.exact.sounds

import androidx.compose.runtime.staticCompositionLocalOf

internal fun interface Sounds {
    fun play(sound: Sound)
}

/** Silent unless the activity (or a test) provides an implementation. */
internal val LocalSounds = staticCompositionLocalOf { Sounds {} }

/** One loaded sound. */
internal interface Voice {
    fun play()
    fun release()
}

/**
 * Plays the sounds of the chosen [setting], holding only the voices that setting needs. A voice that cannot be built
 * or played is left out: a sound must never stop a key from acting.
 */
internal class KeySoundPlayer(private val build: (ShortArray) -> Voice) : Sounds {
    private var voices: Map<Sound, Voice> = emptyMap()

    var setting: KeySounds = KeySounds.Off
        set(value) {
            if (value == field) return
            releaseVoices()
            field = value
            val needed = when (value) {
                KeySounds.Off -> emptyList()
                KeySounds.Beep -> listOf(Sound.Beep)
                KeySounds.Music -> Sound.entries - Sound.Beep
            }
            voices = needed.mapNotNull { sound -> runCatching { sound to build(samples(sound)) }.getOrNull() }.toMap()
        }

    override fun play(sound: Sound) {
        val voice = voices[if (setting == KeySounds.Beep) Sound.Beep else sound] ?: return
        runCatching { voice.play() }
    }

    /** Frees the voices; a later [setting] builds them again. */
    fun release() {
        setting = KeySounds.Off
    }

    private fun releaseVoices() {
        voices.values.forEach { runCatching { it.release() } }
        voices = emptyMap()
    }
}

