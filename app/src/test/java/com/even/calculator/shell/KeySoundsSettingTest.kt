package com.even.calculator.shell

import com.even.calculator.calccore.session.CalculatorSession
import com.even.calculator.calccore.session.SessionMode
import com.even.calculator.sounds.KeySounds
import org.junit.Assert.assertEquals
import org.junit.Test

class KeySoundsSettingTest {
    private class MemoryStore : ModeStore {
        private var sounds = KeySounds.Off
        override fun load() = SessionMode.Standard
        override fun save(mode: SessionMode) {}
        override fun loadKeySounds() = sounds
        override fun saveKeySounds(sounds: KeySounds) { this.sounds = sounds }
    }

    private fun viewModel(store: ModeStore) = CalculatorViewModel(CalculatorSession(), store)

    @Test fun theChoiceStartsOffAndSurvivesANewViewModel() {
        val store = MemoryStore()
        val first = viewModel(store)
        assertEquals(KeySounds.Off, first.keySounds.value)
        first.setKeySounds(KeySounds.Music)
        assertEquals(KeySounds.Music, first.keySounds.value)
        assertEquals(KeySounds.Music, viewModel(store).keySounds.value)
    }
}
