package io.github.svijaykoushik.exact.sounds

import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.haptics.Pulse
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** What the user chose to hear. */
internal enum class KeySounds { Off, Beep, Music }

/** Frequencies sounding together for a time. */
internal class Segment(val millis: Int, vararg val frequencies: Double)

private const val C4 = 261.63
private const val G4 = 392.00
private const val A4 = 440.00
private const val C5 = 523.25
private const val D5 = 587.33
private const val E5 = 659.25
private const val F5 = 698.46
private const val G5 = 783.99
private const val A5 = 880.00
private const val B5 = 987.77
private const val C6 = 1046.50
private const val D6 = 1174.66

private const val NOTE = 150
private const val CHIME = 60
private const val FALL = 90

private fun note(vararg frequencies: Double) = listOf(Segment(NOTE, *frequencies))

/** Every sound of the app (spec: key-sounds). [Beep] is what Beep plays for all of them; [level] is the peak, 0 to 1. */
internal enum class Sound(val segments: List<Segment>, val level: Double = 0.5) {
    Digit0(note(G4)),
    Digit1(note(C5)),
    Digit2(note(D5)),
    Digit3(note(E5)),
    Digit4(note(F5)),
    Digit5(note(G5)),
    Digit6(note(A5)),
    Digit7(note(B5)),
    Digit8(note(C6)),
    Digit9(note(D6)),
    Add(note(C5, E5)),
    Subtract(note(A4, C5)),
    Multiply(note(D5, F5)),
    Divide(note(E5, G5)),
    Equals(listOf(Segment(CHIME, C5), Segment(CHIME, E5), Segment(CHIME, G5), Segment(NOTE, C6))),
    Fall(listOf(Segment(FALL, G4), Segment(NOTE, C4))),
    Click(listOf(Segment(25, 1500.0)), level = 0.3),
    Beep(listOf(Segment(70, A5))),
}

/** The sound of a control that has none of its own: what destroys something falls, the rest clicks. */
internal fun Pulse.sound(): Sound = if (this == Pulse.Destructive) Sound.Fall else Sound.Click

/** Digits, the four operators and equals have their own sound; any other key follows its [pulse]. */
internal fun Key.sound(pulse: Pulse): Sound = when (this) {
    Key.Zero -> Sound.Digit0
    Key.One -> Sound.Digit1
    Key.Two -> Sound.Digit2
    Key.Three -> Sound.Digit3
    Key.Four -> Sound.Digit4
    Key.Five -> Sound.Digit5
    Key.Six -> Sound.Digit6
    Key.Seven -> Sound.Digit7
    Key.Eight -> Sound.Digit8
    Key.Nine -> Sound.Digit9
    Key.Add -> Sound.Add
    Key.Subtract -> Sound.Subtract
    Key.Multiply -> Sound.Multiply
    Key.Divide -> Sound.Divide
    Key.Equals -> Sound.Equals
    else -> pulse.sound()
}

internal const val SAMPLE_RATE = 44_100
private const val ATTACK_MILLIS = 3

/** 16-bit mono samples of [sound]. Each segment rises quickly and fades to silence, so that nothing clicks. */
internal fun samples(sound: Sound): ShortArray {
    val lengths = sound.segments.map { SAMPLE_RATE * it.millis / 1000 }
    val out = ShortArray(lengths.sum())
    val attack = SAMPLE_RATE * ATTACK_MILLIS / 1000
    var start = 0
    sound.segments.forEachIndexed { index, segment ->
        val length = lengths[index]
        for (i in 0 until length) {
            val envelope = min(1.0, i.toDouble() / attack) * (length - 1 - i) / (length - 1)
            // the mean of the tones, so that a chord cannot exceed the peak of a single note
            val wave = segment.frequencies.sumOf { sin(2 * PI * it * i / SAMPLE_RATE) } / segment.frequencies.size
            out[start + i] = (wave * envelope * sound.level * Short.MAX_VALUE).roundToInt().toShort()
        }
        start += length
    }
    return out
}
