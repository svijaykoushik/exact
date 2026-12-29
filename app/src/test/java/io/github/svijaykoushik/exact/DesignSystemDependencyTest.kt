package io.github.svijaykoushik.exact

import com.even.designsystem.theme.EvenLightColorScheme
import com.even.designsystem.theme.LightEvenColors
import com.even.designsystem.theme.PaperInk
import com.even.designsystem.theme.SageLight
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
