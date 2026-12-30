package io.github.svijaykoushik.exact.localization

import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidLocaleProviderTest {
    @Test fun groupingOfUniformThree() {
        assertEquals("3;0", AndroidLocaleProvider.groupingOf(isGroupingUsed = true, groupingSize = 3, secondaryGroupingSize = 0))
        assertEquals("3;0", AndroidLocaleProvider.groupingOf(isGroupingUsed = true, groupingSize = 3, secondaryGroupingSize = 3))
    }

    @Test fun groupingOfIndianPrimaryAndSecondary() {
        assertEquals("3;2;0", AndroidLocaleProvider.groupingOf(isGroupingUsed = true, groupingSize = 3, secondaryGroupingSize = 2))
    }

    @Test fun groupingOfDisabledOrZero() {
        assertEquals("0;0", AndroidLocaleProvider.groupingOf(isGroupingUsed = false, groupingSize = 3, secondaryGroupingSize = 2))
        assertEquals("0;0", AndroidLocaleProvider.groupingOf(isGroupingUsed = true, groupingSize = 0, secondaryGroupingSize = 0))
    }
}
