package io.github.svijaykoushik.exact.sounds

import org.junit.Assert.assertEquals
import org.junit.Test

class KeySoundPlayerTest {
    private val built = mutableListOf<Sound>()
    private val played = mutableListOf<Sound>()
    private val released = mutableListOf<Sound>()

    private fun player(broken: Set<Sound> = emptySet(), failingPlay: Boolean = false) = KeySoundPlayer { data ->
        val sound = Sound.entries.single { samples(it).contentEquals(data) }
        check(sound !in broken)
        built += sound
        object : Voice {
            override fun play() {
                check(!failingPlay)
                played += sound
            }
            override fun release() { released += sound }
        }
    }

    @Test fun offBuildsAndPlaysNothing() {
        val player = player()
        Sound.entries.forEach(player::play)
        assertEquals(emptyList<Sound>(), built)
        assertEquals(emptyList<Sound>(), played)
    }

    @Test fun beepBuildsOneVoiceAndPlaysItForEverything() {
        val player = player().apply { setting = KeySounds.Beep }
        player.play(Sound.Digit7)
        player.play(Sound.Fall)
        assertEquals(listOf(Sound.Beep), built)
        assertEquals(listOf(Sound.Beep, Sound.Beep), played)
    }

    @Test fun musicPlaysEachSoundAsItself() {
        val player = player().apply { setting = KeySounds.Music }
        val music = Sound.entries - Sound.Beep
        music.forEach(player::play)
        assertEquals(music, built)
        assertEquals(music, played)
    }

    @Test fun changingTheSettingReleasesTheOldVoices() {
        val player = player().apply { setting = KeySounds.Music }
        player.setting = KeySounds.Beep
        assertEquals(Sound.entries - Sound.Beep, released)
        player.setting = KeySounds.Off
        assertEquals(Sound.entries, released.sortedBy { it.ordinal })
        player.play(Sound.Digit1)
        assertEquals(emptyList<Sound>(), played)
    }

    @Test fun theSameSettingAgainBuildsNothingNew() {
        val player = player().apply { setting = KeySounds.Beep }
        player.setting = KeySounds.Beep
        assertEquals(listOf(Sound.Beep), built)
        assertEquals(emptyList<Sound>(), released)
    }

    @Test fun releaseFreesAndALaterSettingBuildsAgain() {
        val player = player().apply { setting = KeySounds.Beep }
        player.release()
        player.setting = KeySounds.Beep
        assertEquals(listOf(Sound.Beep, Sound.Beep), built)
        assertEquals(listOf(Sound.Beep), released)
    }

    @Test fun aVoiceThatFailsIsIgnored() {
        val player = player(broken = setOf(Sound.Digit1)).apply { setting = KeySounds.Music }
        player.play(Sound.Digit1)
        player.play(Sound.Digit2)
        assertEquals(listOf(Sound.Digit2), played)
        player(failingPlay = true).apply { setting = KeySounds.Beep }.play(Sound.Click)
    }
}
