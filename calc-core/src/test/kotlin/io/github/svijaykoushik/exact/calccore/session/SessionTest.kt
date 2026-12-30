package io.github.svijaykoushik.exact.calccore.session

import io.github.svijaykoushik.exact.calccore.engine.DefaultResourceProvider
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour of the view-model logic of [CalculatorSession]. Tests marked "upstream" are transcribed from
 * `StandardCalculatorViewModelTests.cs` and `HistoryTests.cs` of the Microsoft repository.
 */
class SessionTest {
    private val digitKeys = listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)

    private fun CalculatorSession.type(text: String): CalculatorState {
        var s = state
        for (c in text) {
            s = when (c) {
                in '0'..'9' -> press(digitKeys[c - '0'])
                '.' -> press(Key.Decimal)
                '+' -> press(Key.Add)
                '-' -> press(Key.Subtract)
                '*' -> press(Key.Multiply)
                '/' -> press(Key.Divide)
                '=' -> press(Key.Equals)
                else -> throw IllegalArgumentException("no key for '$c'")
            }
        }
        return s
    }

    private fun scientific() = CalculatorSession(mode = SessionMode.Scientific)

    @Test fun startsAtZero() {
        val s = CalculatorSession().state
        assertEquals("0", s.primaryText)
        assertEquals("", s.expressionText)
        assertFalse(s.isError)
        assertEquals(SessionMode.Standard, s.mode)
        assertEquals(AngleMode.Degrees, s.angleMode)
        assertTrue(s.memory.isEmpty() && s.history.isEmpty())
    }

    @Test fun addsWithoutAndroid() {
        val c = CalculatorSession()
        val s = c.type("2+3=")
        assertEquals("5", s.primaryText)
        assertEquals(listOf(HistoryEntry("2   +   3 =", "5")), s.history)
    }

    @Test fun keysHaveDistinctCommands() {
        val commands = Key.values().map { it.command }
        assertEquals(commands.size, commands.toSet().size)
    }

    @Test fun expressionAndParentheses() {
        val c = scientific()
        c.press(Key.OpenParenthesis)
        c.type("1+")
        val s = c.state
        assertEquals(1, s.openParentheses)
        assertEquals("(1 + ", s.expressionText)
    }

    // ---- upstream ButtonPressedCalculatorModeSwitch ----
    @Test fun upstreamModeSwitchOrderOfOperations() {
        val c = CalculatorSession()
        assertEquals("9", c.type("1+2*3=").primaryText) // standard: left to right
        c.setMode(SessionMode.Scientific)
        assertEquals("7", c.type("1+2*3=").primaryText) // scientific: precedence
    }

    @Test fun upstreamCalculationResultInvalidInput() {
        val c = scientific()
        c.press(Key.Five)
        val s = c.press(Key.ArcSin)
        assertEquals("Invalid input", s.primaryText)
        assertTrue(s.isError)
    }

    // ---- error state: the view model clears it, and only digits and the point go on ----
    @Test fun keyAfterErrorIsDroppedAfterClearing() {
        val c = CalculatorSession()
        assertTrue(c.type("1/0=").isError)
        val s = c.press(Key.Add)
        assertFalse(s.isError)
        assertEquals("0", s.primaryText)
        assertEquals("", s.expressionText)
    }

    @Test fun digitAfterErrorStartsANewNumber() {
        val c = CalculatorSession()
        assertTrue(c.type("1/0=").isError)
        val s = c.press(Key.Seven)
        assertFalse(s.isError)
        assertEquals("7", s.primaryText)
    }

    @Test fun decimalPointAfterErrorGoesOn() {
        val c = CalculatorSession()
        c.type("1/0=")
        assertEquals("0.", c.press(Key.Decimal).primaryText)
    }

    // ---- upstream PasteExpressions ----
    @Test fun upstreamPasteExpressions() {
        val c = CalculatorSession()
        // `OnPaste` is called directly by the upstream test, without the validation of the paste command
        fun paste(t: String) = c.pasteUnchecked(t)
        assertEquals("-0.99", paste("-0.99").primaryText)
        assertEquals("2", paste("1+1=").primaryText)
        assertEquals("1", paste("0=").primaryText) // the result of the previous operation
        assertEquals("-1", paste("-1").primaryText)
        val negated = paste("-(1+1)")
        assertEquals("-2", negated.primaryText)
        assertEquals("negate(1 + 1)", negated.expressionText)
        val deep = paste("-(-(-1))")
        assertEquals("-1", deep.primaryText)
        assertEquals("negate(0 - (0 - 1))", deep.expressionText)

        c.setMode(SessionMode.Scientific)
        assertFalse(c.state.isExponentialFormat)
        assertEquals("1.23e+10", paste("1.23e+10").primaryText)
        assertEquals("1.23e+10", paste("1.23e10").primaryText)
        assertEquals("135.e+10", paste("135e10").primaryText)
        assertEquals("1.23e-10", paste("1.23e-10").primaryText)
        assertEquals("1.23e-10", paste("1.23E-10").primaryText)
        assertEquals("135.e+10", paste("135E10").primaryText)
    }

    @Test fun pasteRejectedShowsInvalidInput() {
        val c = CalculatorSession()
        c.type("12")
        val r = c.paste("abc")
        assertFalse(r.accepted)
        assertTrue(r.state.isError)
        assertEquals("Invalid input", r.state.primaryText)
    }

    @Test fun pasteIgnoresGroupSeparatorsAndSpaces() {
        val c = CalculatorSession()
        val r = c.paste("1,234 + 5")
        assertTrue(r.accepted)
        assertEquals("5", r.state.primaryText)
        assertEquals("1234 + ", r.state.expressionText)
    }

    @Test fun pasteCaretAndPercentOnlyMapInScientific() {
        assertEquals("8", scientific().pasteUnchecked("2^3=").primaryText)
        // '^' maps to nothing in standard mode: the key is ignored and the digits are entered
        assertEquals("23", CalculatorSession().pasteUnchecked("2^3").primaryText)
        // the validator of the paste command does not accept it in standard mode
        assertFalse(CalculatorSession().paste("2^3").accepted)
    }

    // ---- copy and locales ----
    @Test fun copyValueDropsGroupSeparators() {
        val c = CalculatorSession()
        val s = c.type("1234")
        assertEquals("1,234", s.primaryText)
        assertEquals("1234", s.copyText)
        assertEquals("1234", c.copyValue())
    }

    @Test fun copyValueOfAnErrorIsItsText() {
        val c = CalculatorSession()
        assertEquals("Cannot divide by zero", c.type("1/0=").copyText)
    }

    @Test fun separatorsOfTheLocale() {
        val settings = LocalizationSettings(LocaleData(decimalSeparator = ',', groupSeparator = '.'))
        val c = CalculatorSession(settings)
        val s = c.type("12345") .let { c.press(Key.Decimal) }.let { c.press(Key.Five) }
        assertEquals("12.345,5", s.primaryText)
        assertEquals("12345,5", s.copyText)
    }

    private val arabic = LocaleData(resolvedName = "ar-SA", digits = "٠١٢٣٤٥٦٧٨٩".toList())

    @Test fun arabicIndicDigitsAreShownAndCopiedAsAscii() {
        val c = CalculatorSession(LocalizationSettings(arabic))
        val s = c.type("12")
        assertEquals("١٢", s.primaryText)
        assertEquals("12", s.copyText)
        assertEquals("١٢ + ", c.press(Key.Add).expressionText)
    }

    @Test fun arabicIndicDigitsCanBePasted() {
        val c = CalculatorSession(LocalizationSettings(arabic))
        val r = c.paste("١٢+٣")
        assertTrue(r.accepted)
        assertEquals("٣", r.state.primaryText)
        assertEquals("١٢ + ", r.state.expressionText)
    }

    // ---- memory ----
    @Test fun memoryStoreLoadAddSubtractClear() {
        val c = CalculatorSession()
        c.type("5"); c.memorize()
        c.press(Key.Clear); c.type("3"); c.memorize()
        assertEquals(listOf("3", "5"), c.state.memory) // newest first
        c.press(Key.Clear); c.type("2")
        assertEquals(listOf("5", "5"), c.memoryAdd(0).memory) // 3 + 2
        assertEquals(listOf("3", "5"), c.memorySubtract(0).memory) // 5 - 2
        assertEquals("5", c.memoryLoad(1).primaryText)
        assertEquals(listOf("5"), c.memoryClear(0).memory)
        assertTrue(c.memoryClearAll().memory.isEmpty())
    }

    @Test fun memoryIndexesOutOfRangeAreIgnored() {
        val c = CalculatorSession()
        c.type("5"); c.memorize()
        val before = c.state
        assertEquals(before, c.memoryLoad(3))
        assertEquals(before, c.memoryLoad(-1))
        assertEquals(before, c.memoryAdd(1))
        assertEquals(before, c.memorySubtract(7))
        assertEquals(before, c.memoryClear(1))
    }

    @Test fun memoryAddAndSubtractOnEmptyMemoryStore() {
        val c = CalculatorSession()
        c.type("4")
        assertEquals(listOf("4"), c.memoryAdd(0).memory)
        val d = CalculatorSession()
        d.type("4")
        assertEquals(listOf("-4"), d.memorySubtract(0).memory)
    }

    @Test fun memoryIsKeptWhenTheModeChanges() {
        val c = CalculatorSession()
        c.type("9"); c.memorize()
        assertEquals(listOf("9"), c.setMode(SessionMode.Scientific).memory)
        assertEquals(listOf("9"), c.setMode(SessionMode.Standard).memory)
    }

    @Test fun memoryDoesNothingInAnError() {
        val c = CalculatorSession()
        c.type("5"); c.memorize()
        c.type("/0=")
        assertEquals(listOf("5"), c.memorize().memory)
        assertTrue(c.state.isError)
    }

    // ---- history (upstream HistoryTests) ----
    @Test fun upstreamHistoryItemClicked() {
        val c = scientific()
        c.type("1+5+3=")
        val s = c.selectHistory(0)
        assertEquals("9", s.primaryText)
        assertTrue(s.expressionText.startsWith("1 + 5 + "))
    }

    @Test fun upstreamHistoryMaxItems() {
        val c = CalculatorSession()
        c.type("1+1=")
        for (i in 1 until 20) c.type("1+2=")
        assertEquals(20, c.state.history.size)
        assertEquals(HistoryEntry("1   +   1 =", "2"), c.state.history.last())
        c.type("1+5=")
        assertEquals(20, c.state.history.size)
        assertEquals(HistoryEntry("1   +   2 =", "3"), c.state.history.last())
        assertEquals(HistoryEntry("1   +   5 =", "6"), c.state.history.first())
    }

    @Test fun upstreamHistoryClear() {
        val c = scientific()
        c.type("1+2=")
        c.setMode(SessionMode.Standard)
        c.type("1+2=")
        assertTrue(c.clearHistory().history.isEmpty())
        assertTrue(c.clearHistory().history.isEmpty()) // empty list: no change
    }

    @Test fun upstreamReloadHistoryPerMode() {
        val c = CalculatorSession(mode = SessionMode.Scientific)
        for (i in 0 until 5) c.type("1+$i=")
        c.setMode(SessionMode.Standard)
        for (i in 0 until 2) c.type("1+$i=")
        val standard = c.state.history
        assertEquals(2, standard.size)
        assertEquals(HistoryEntry("1   +   0 =", "1"), standard.last())
        val sci = c.setMode(SessionMode.Scientific).history
        assertEquals(5, sci.size)
        for (i in 0 until 5) assertEquals(HistoryEntry("1   +   $i =", "${1 + i}"), sci[sci.size - 1 - i])
        assertEquals(standard, c.setMode(SessionMode.Standard).history)
    }

    @Test fun upstreamHistoryAcrossAngleModes() {
        val c = scientific()
        c.press(Key.Degrees); c.press(Key.One); c.press(Key.Sin); c.press(Key.Add)
        c.press(Key.Radians); c.press(Key.One); c.press(Key.Sin); c.press(Key.Add)
        c.press(Key.Grads); c.press(Key.One); c.press(Key.Sin); c.press(Key.Equals)
        val r = DefaultResourceProvider
        val expected = r.getCEngineString("67") + "( 1 )   +   " + r.getCEngineString("73") + "( 1 )   +   " + r.getCEngineString("79") + "( 1 ) ="
        assertEquals(expected, c.state.history.single().expression)
        assertEquals(AngleMode.Grads, c.state.angleMode)
    }

    // The standard calculator adds an item at each chained operator, so 1+5+3= makes "1+5=6" and "6+3=9"; upstream
    // takes Items[Count - 1], the oldest, which is the last position here.
    @Test fun upstreamHistoryLoadAndContinue() {
        val c = CalculatorSession()
        c.type("1+5+3=")
        assertEquals(listOf("9", "6"), c.state.history.map { it.result })
        c.selectHistory(c.state.history.size - 1)
        assertEquals("11", c.type("+5=").primaryText) // (1 + 5) + 5
        assertEquals("6", c.selectHistory(c.state.history.size - 1).primaryText)
        assertEquals("9", c.selectHistory(c.state.history.size - 2).primaryText)
    }

    @Test fun selectingTheNewestItemContinuesFromItsExpression() {
        val c = CalculatorSession()
        c.type("1+5+3=")
        c.selectHistory(0)
        assertEquals("14", c.type("+5=").primaryText) // (6 + 3) + 5
    }

    @Test fun historyItemsStaySelectable() {
        val c = CalculatorSession()
        c.type("1+5+3=")
        assertEquals("6", c.selectHistory(1).primaryText)
        assertEquals("9", c.selectHistory(0).primaryText)
    }

    @Test fun historyPositionOutOfRangeIsIgnored() {
        val c = CalculatorSession()
        c.type("2+3=")
        val before = c.state
        assertEquals(before, c.selectHistory(1))
        assertEquals(before, c.selectHistory(-1))
        assertEquals(before, c.deleteHistory(4))
        assertEquals(before, c.deleteHistory(-1))
    }

    @Test fun deleteHistoryRemovesTheItemAtThatPosition() {
        val c = CalculatorSession()
        c.type("1+1=")
        c.type("2+2=")
        c.type("3+3=")
        val s = c.deleteHistory(1) // the middle one, 2+2
        assertEquals(listOf("6", "2"), s.history.map { it.result })
    }

    @Test fun selectingAnItemShowsItsExpressionAndResult() {
        val c = CalculatorSession()
        c.type("2+3=")
        c.type("9")
        val s = c.selectHistory(0)
        assertEquals("5", s.primaryText)
        assertEquals("2 + 3=", s.expressionText)
        assertFalse(s.isError)
    }

    // ---- mode, angle and exponent flags ----
    @Test fun modeChangeClearsTheError() {
        val c = CalculatorSession()
        assertTrue(c.type("1/0=").isError)
        assertFalse(c.setMode(SessionMode.Scientific).isError)
    }

    @Test fun angleModeFollowsTheKeys() {
        val c = scientific()
        assertEquals(AngleMode.Radians, c.press(Key.Radians).angleMode)
        assertEquals(AngleMode.Grads, c.press(Key.Grads).angleMode)
        assertEquals(AngleMode.Degrees, c.press(Key.Degrees).angleMode)
    }

    @Test fun exponentialFormatToggleAndClear() {
        val c = scientific()
        assertTrue(c.press(Key.FToE).isExponentialFormat)
        assertFalse(c.press(Key.FToE).isExponentialFormat)
        c.press(Key.FToE)
        assertFalse(c.press(Key.Clear).isExponentialFormat)
    }

    @Test fun maxDigitsReachedIsReportedForTheLastKey() {
        val c = CalculatorSession()
        var s = c.state
        for (i in 0 until 17) s = c.press(Key.Nine)
        assertTrue(s.maxDigitsReached)
        assertFalse(c.press(Key.Clear).maxDigitsReached)
    }

    @Test fun statesWithEqualContentAreEqual() {
        val a = CalculatorSession().also { it.type("2+3=") }.state
        val b = CalculatorSession().also { it.type("2+3=") }.state
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    // Added after the mutation check of the session: out-of-range deletes, the percent sign and exponent at the end
    // of a pasted text, and the sign of a reloaded negative decimal.
    @Test fun deleteOutsideTheListChangesNothing() {
        val c = CalculatorSession()
        c.type("2+3=")
        val before = c.state
        assertEquals(before, c.deleteHistory(-1))
        assertEquals(before, c.deleteHistory(before.history.size))
        assertEquals(before, c.deleteHistory(99))
    }

    @Test fun pastedPercentIsModuloOnlyInScientific() {
        val sci = scientific()
        sci.pasteUnchecked("7%3")
        assertEquals("3", sci.state.primaryText)
        assertEquals("7 Mod ", sci.state.expressionText)
        val std = CalculatorSession()
        std.pasteUnchecked("7%3")
        // upstream maps '%' only in the scientific calculator; elsewhere the character is skipped
        assertEquals("73", std.state.primaryText)
        assertEquals("", std.state.expressionText)
    }

    @Test fun pastedExponentAtTheEndDoesNotReadPastIt() {
        val c = scientific()
        c.pasteUnchecked("1e")
        assertFalse(c.state.primaryText.isEmpty())
    }

    @Test fun reloadedNegativeDecimalKeepsItsSign() {
        val c = CalculatorSession()
        c.type("0.5")
        c.press(Key.Negate)
        c.type("+1=")
        assertEquals("0.5", c.state.primaryText)
        c.press(Key.Clear)
        val s = c.selectHistory(0)
        assertEquals("0.5", s.primaryText)
        assertEquals("-0.5 + 1=", s.expressionText)
        c.type("+1=")
        assertEquals("1.5", c.state.primaryText)
    }

    @Test fun canClearEntryTracksActiveInputAndError() {
        val c = CalculatorSession()
        assertFalse(c.state.canClearEntry)
        assertTrue(c.type("12").canClearEntry)
        assertFalse(c.press(Key.Add).canClearEntry)
        assertTrue(c.type("34").canClearEntry)
        val afterCe = c.press(Key.ClearEntry)
        assertFalse(afterCe.canClearEntry)
        assertEquals("0", afterCe.primaryText)
        assertEquals("12 + ", afterCe.expressionText)
        assertFalse(c.type("5=").canClearEntry)
        assertFalse(c.type("1/0=").canClearEntry)
        assertTrue(c.state.isError)
    }

    @Test fun updateSettingsFromEnUsToEnInPreservesEntryMemoryAndHistory() {
        val c = CalculatorSession(LocalizationSettings(LocaleData.EN_US))
        c.type("1+2=")
        c.type("1000")
        c.memorize()
        val before = c.type("250000")
        assertEquals("250,000", before.primaryText)
        assertTrue(before.canClearEntry)

        val enIn = LocalizationSettings(LocaleData(decimalSeparator = '.', groupSeparator = ',', grouping = "3;2;0"))
        val updated = c.updateSettings(enIn)
        assertEquals("2,50,000", updated.primaryText)
        assertTrue(updated.canClearEntry)
        assertEquals(listOf("1,000"), updated.memory)
        assertEquals(1, updated.history.size)

        val continued = c.type("+1=")
        assertEquals("2,50,001", continued.primaryText)
    }

    @Test fun updateSettingsToDeDeUpdatesSeparators() {
        val c = CalculatorSession(LocalizationSettings(LocaleData.EN_US))
        assertEquals("1,234.5", c.type("1234.5").primaryText)

        val deDe = LocalizationSettings(LocaleData(decimalSeparator = ',', groupSeparator = '.', grouping = "3;0"))
        val updated = c.updateSettings(deDe)
        assertEquals("1.234,5", updated.primaryText)
        assertEquals("1234,5", updated.copyText)
    }
}
