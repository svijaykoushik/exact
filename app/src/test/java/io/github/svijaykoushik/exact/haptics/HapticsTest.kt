package io.github.svijaykoushik.exact.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticsTest {
    private val unused: () -> Boolean = { throw AssertionError("the setting is not read here") }

    @Test fun aDeviceWithoutAVibratorIsSilent() {
        assertEquals(Delivery.None, delivery(31, hasVibrator = false, unused))
        assertEquals(Delivery.None, delivery(36, hasVibrator = false, unused))
    }

    @Test fun beforeApi33TheSettingDecides() {
        for (sdk in listOf(26, 32)) {
            assertEquals(Delivery.Sonification, delivery(sdk, hasVibrator = true) { true })
            assertEquals(Delivery.None, delivery(sdk, hasVibrator = true) { false })
        }
    }

    @Test fun fromApi33TheSystemAppliesTheSetting() {
        assertEquals(Delivery.TouchUsage, delivery(33, hasVibrator = true, unused))
    }

    @Test fun theDestructiveBuzzIsLongerThanTheTick() {
        assertTrue(Pulse.Destructive.timings.sum() > Pulse.Tap.timings.sum())
    }
}
