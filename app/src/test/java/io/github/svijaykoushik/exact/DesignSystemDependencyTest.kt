package io.github.svijaykoushik.exact

import io.github.svijaykoushik.designsystem.theme.EvenLightColorScheme
import io.github.svijaykoushik.designsystem.theme.LightEvenColors
import io.github.svijaykoushik.designsystem.theme.PaperInk
import io.github.svijaykoushik.designsystem.theme.SageLight
import org.junit.Assert.assertEquals
import org.junit.Test

/** Proves the Even Design System artifact is on the app's unit-test classpath and exposes its tokens. */
class DesignSystemDependencyTest {
    @Test
    fun evenTokensAreAvailable() {
        assertEquals(SageLight, EvenLightColorScheme.primary)
        assertEquals(PaperInk, LightEvenColors.ink)
    }
}
