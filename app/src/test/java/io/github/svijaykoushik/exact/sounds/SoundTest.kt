package io.github.svijaykoushik.exact.sounds

import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.haptics.Pulse
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundTest {
    private fun frequencies(sound: Sound) = sound.segments.map { it.frequencies.toList() }

    @Test fun digitsAreTheNotesOfTheSpec() {
        val notes = listOf(392.00, 523.25, 587.33, 659.25, 698.46, 783.99, 880.00, 987.77, 1046.50, 1174.66)
        assertEquals(notes.map { listOf(listOf(it)) }, Key.decimalDigits.map { frequencies(it.sound(Pulse.Tap)) })
    }

    @Test fun operatorsAreTheChordsOfTheSpec() {
        assertEquals(listOf(listOf(523.25, 659.25)), frequencies(Key.Add.sound(Pulse.Tap)))
        assertEquals(listOf(listOf(440.00, 523.25)), frequencies(Key.Subtract.sound(Pulse.Tap)))
        assertEquals(listOf(listOf(587.33, 698.46)), frequencies(Key.Multiply.sound(Pulse.Tap)))
        assertEquals(listOf(listOf(659.25, 783.99)), frequencies(Key.Divide.sound(Pulse.Tap)))
    }

    @Test fun equalsRisesAndTheDestructiveToneFalls() {
        assertEquals(listOf(523.25, 659.25, 783.99, 1046.50), Sound.Equals.segments.map { it.frequencies.single() })
        val fall = Pulse.Destructive.sound().segments.map { it.frequencies.single() }
        assertTrue(fall.zipWithNext().all { (a, b) -> b < a })
    }

    @Test fun onlyDigitsOperatorsAndEqualsHaveTheirOwnSound() {
        val own = Key.decimalDigits + setOf(Key.Add, Key.Subtract, Key.Multiply, Key.Divide, Key.Equals)
        for (key in Key.entries - own) {
            assertEquals(key.name, Sound.Click, key.sound(Pulse.Tap))
            assertEquals(key.name, Sound.Fall, key.sound(Pulse.Destructive))
        }
    }

    @Test fun theWavFileDescribesAndHoldsTheSamples() {
        val data = shortArrayOf(0, 1, -2, Short.MAX_VALUE, Short.MIN_VALUE)
        val file = ByteBuffer.wrap(wav(data)).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(54, file.capacity())
        assertEquals("RIFF", String(file.array(), 0, 4))
        assertEquals(46, file.getInt(4))
        assertEquals("WAVEfmt ", String(file.array(), 8, 8))
        assertEquals(listOf(1, 1), listOf(file.getShort(20).toInt(), file.getShort(22).toInt()))
        assertEquals(listOf(SAMPLE_RATE, SAMPLE_RATE * 2), listOf(file.getInt(24), file.getInt(28)))
        assertEquals(listOf(2, 16), listOf(file.getShort(32).toInt(), file.getShort(34).toInt()))
        assertEquals("data", String(file.array(), 36, 4))
        assertEquals(10, file.getInt(40))
        assertEquals(data.toList(), List(data.size) { file.getShort(44 + it * 2) })
    }

    @Test fun samplesLastAsLongAsTheSegments() {
        for (sound in Sound.entries) {
            assertEquals(sound.name, sound.segments.sumOf { SAMPLE_RATE * it.millis / 1000 }, samples(sound).size)
        }
    }

    @Test fun everySegmentStartsAndEndsInSilence() {
        for (sound in Sound.entries) {
            val data = samples(sound)
            var start = 0
            for (segment in sound.segments) {
                val length = SAMPLE_RATE * segment.millis / 1000
                assertEquals(sound.name, 0, data[start].toInt())
                assertEquals(sound.name, 0, data[start + length - 1].toInt())
                start += length
            }
        }
    }

    @Test fun nothingExceedsItsLevelAndEverythingIsAudible() {
        for (sound in Sound.entries) {
            val peak = samples(sound).maxOf { abs(it.toInt()) }
            assertTrue("${sound.name} $peak", peak <= sound.level * Short.MAX_VALUE + 1)
            assertTrue("${sound.name} $peak", peak > sound.level * Short.MAX_VALUE / 2)
        }
    }
}
