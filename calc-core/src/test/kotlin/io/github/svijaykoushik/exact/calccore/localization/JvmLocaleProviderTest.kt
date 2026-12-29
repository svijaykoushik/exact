package io.github.svijaykoushik.exact.calccore.localization

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class JvmLocaleProviderTest {
    private fun data(tag: String) = JvmLocaleProvider.localeData(Locale.forLanguageTag(tag))

    @Test fun enUsEqualsTheDefault() = assertEquals(LocaleData.EN_US, data("en-US"))

    @Test fun germanSeparators() {
        val d = data("de-DE")
        assertEquals(',', d.decimalSeparator)
        assertEquals('.', d.groupSeparator)
        assertEquals("3;0", d.grouping)
    }

    @Test fun aSecondaryGroupSizeCannotBeReadFromJavaText() {
        // The JDK's DecimalFormat has one grouping size; en-IN gives the primary only (see the provider's comment).
        assertEquals("3;0", data("en-IN").grouping)
    }

    @Test fun arabicIndicDigitsWhenTheLocaleAsksForThem() {
        val d = data("ar-u-nu-arab")
        assertEquals((0..9).map { '\u0660' + it }, d.digits)
    }

    @Test fun anUnknownLocaleGivesAUsableAnswer() {
        val d = data("xx-YY")
        assertEquals(10, d.digits.size)
        assertEquals(true, d.grouping.endsWith(";0") || d.grouping.endsWith("0"))
    }

    @Test fun theRootLocaleKeepsTheDefaultName() = assertEquals("en-US", JvmLocaleProvider.localeData(Locale.ROOT).resolvedName)

    @Test fun everyAvailableLocaleGivesAValidGroupingString() {
        for (l in Locale.getAvailableLocales()) {
            val d = JvmLocaleProvider.localeData(l)
            assertEquals(l.toString(), true, Regex("(\\d+;)*0").matches(d.grouping))
        }
    }

    @Test fun groupingFollowsTheFormat() {
        val f = java.text.DecimalFormat("#,##0.###")
        assertEquals("3;0", JvmLocaleProvider.groupingOf(f))
        f.groupingSize = 4
        assertEquals("4;0", JvmLocaleProvider.groupingOf(f))
        f.isGroupingUsed = false
        assertEquals("0;0", JvmLocaleProvider.groupingOf(f))
        f.isGroupingUsed = true
        f.groupingSize = 0
        assertEquals("0;0", JvmLocaleProvider.groupingOf(f))
    }
}
