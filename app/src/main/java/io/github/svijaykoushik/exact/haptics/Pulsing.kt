package io.github.svijaykoushik.exact.haptics

import androidx.compose.runtime.Composable
import io.github.svijaykoushik.exact.sounds.LocalSounds
import io.github.svijaykoushik.exact.sounds.Sound
import io.github.svijaykoushik.exact.sounds.sound

/**
 * A click handler that vibrates with [pulse], plays [sound] and then does [onClick], for calculator keys and every
 * other control that is not navigation.
 */
@Composable
internal fun pulsing(pulse: Pulse = Pulse.Tap, sound: Sound = pulse.sound(), onClick: () -> Unit): () -> Unit {
    val haptics = LocalHaptics.current
    val sounds = LocalSounds.current
    return {
        haptics.play(pulse)
        sounds.play(sound)
        onClick()
    }
}
