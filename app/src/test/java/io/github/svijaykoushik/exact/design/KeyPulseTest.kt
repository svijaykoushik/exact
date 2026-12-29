package io.github.svijaykoushik.exact.design

import io.github.svijaykoushik.exact.haptics.Pulse
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyPulseTest {
    @Test fun everyRoleHasItsPulse() {
        val expected = mapOf(
            KeyRole.Digit to Pulse.Tap,
            KeyRole.Operator to Pulse.Tap,
            KeyRole.Equals to Pulse.Tap,
            KeyRole.Function to Pulse.Tap,
            KeyRole.Clear to Pulse.Destructive,
            KeyRole.Memory to Pulse.Tap,
            KeyRole.Toggle to Pulse.Tap,
        )
        assertEquals(expected, KeyRole.values().associateWith { it.pulse() })
    }
}
