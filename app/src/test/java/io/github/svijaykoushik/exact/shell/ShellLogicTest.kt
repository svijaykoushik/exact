package io.github.svijaykoushik.exact.shell

import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.calccore.session.Radix
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import io.github.svijaykoushik.exact.calccore.session.WordSize
import io.github.svijaykoushik.exact.scientific.trigKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class ShellLogicTest {
    private class FakeStore(var mode: SessionMode = SessionMode.Standard, var converter: Boolean = false) : ModeStore {
        override fun load() = mode
        override fun save(mode: SessionMode) { this.mode = mode }
        override fun loadConverter() = converter
        override fun saveConverter(open: Boolean) { converter = open }
    }

    private fun vm(store: ModeStore = FakeStore()) = CalculatorViewModel(CalculatorSession(mode = store.load()), store)

    @Test fun stateFlowFollowsTheKeys() {
        val v = vm()
        v.press(Key.Two); v.press(Key.Add); v.press(Key.Three); v.press(Key.Equals)
        assertEquals("5", v.state.value.primaryText)
    }

    @Test fun modeIsRememberedAndRestored() {
        val store = FakeStore()
        vm(store).setMode(SessionMode.Scientific)
        assertEquals(SessionMode.Scientific, store.mode)
        assertEquals(SessionMode.Scientific, vm(store).state.value.mode)
    }

    @Test fun programmerModeIsRememberedAndRestored() {
        val store = FakeStore()
        vm(store).setMode(SessionMode.Programmer)
        assertEquals(SessionMode.Programmer, store.mode)
        assertEquals(SessionMode.Programmer, vm(store).state.value.mode)
    }

    @Test fun opensInTheSessionModeByDefault() {
        assertEquals(AppMode.Standard, vm().appMode.value)
        assertEquals(AppMode.Programmer, vm(FakeStore(SessionMode.Programmer)).appMode.value)
    }

    @Test fun converterIsRememberedAndRestored() {
        val store = FakeStore(SessionMode.Scientific)
        val v = vm(store)
        v.setAppMode(AppMode.Converter)
        assertEquals(AppMode.Converter, v.appMode.value)
        assertTrue(store.converter)
        assertEquals(AppMode.Converter, vm(store).appMode.value)
        // the session mode behind it stays the last calculator mode
        assertEquals(SessionMode.Scientific, vm(store).state.value.mode)
    }

    @Test fun pickingACalculatorModeLeavesTheConverter() {
        val store = FakeStore()
        val v = vm(store)
        v.openConverter()
        v.setAppMode(AppMode.Programmer)
        assertEquals(AppMode.Programmer, v.appMode.value)
        assertEquals(SessionMode.Programmer, v.state.value.mode)
        assertTrue(!store.converter)
        assertEquals(AppMode.Programmer, vm(store).appMode.value)
    }

    @Test fun theConverterLeavesTheCalculationAndMemoryAlone() {
        val v = vm()
        v.press(Key.Seven); v.memorize()
        v.press(Key.Eight)
        val before = v.state.value
        v.openConverter()
        assertEquals(before.primaryText, v.state.value.primaryText)
        assertEquals(before.memory, v.state.value.memory)
    }

    @Test fun everyAppModeButTheConverterIsASessionMode() {
        assertEquals(listOf(SessionMode.Standard, SessionMode.Scientific, SessionMode.Programmer, null), AppMode.values().map { it.session })
    }

    @Test fun programmerIntentsReachTheSession() {
        val v = vm(FakeStore(SessionMode.Programmer))
        v.press(Key.Five)
        v.setRadix(Radix.Hexadecimal)
        assertEquals(Radix.Hexadecimal, v.state.value.radix)
        v.setWordSize(WordSize.Byte)
        assertEquals(8, v.state.value.bits.size)
        v.toggleBit(1)
        assertEquals("7", v.state.value.primaryText)
        assertTrue(v.state.value.bits[1])
    }

    @Test fun copyValueIsTheUngroupedNumber() {
        val v = vm()
        for (k in listOf(Key.One, Key.Two, Key.Three, Key.Four)) v.press(k)
        assertEquals("1,234", v.state.value.primaryText)
        assertEquals("1234", v.copyValue())
    }

    @Test fun rejectedPasteSendsAMessage() {
        val v = vm()
        v.paste("abc")
        assertTrue(v.state.value.isError)
        // the extra buffer holds the message until a collector comes; tryEmit without subscribers drops it, so the state is the signal
    }

    @Test fun acceptedPasteEntersTheNumber() {
        val v = vm()
        v.paste("12+3")
        assertEquals("3", v.state.value.primaryText)
        assertEquals("12 + ", v.state.value.expressionText)
    }

    @Test fun memoryAndHistoryIntentsReachTheSession() {
        val v = vm()
        v.press(Key.Five); v.memorize()
        assertEquals(listOf("5"), v.state.value.memory)
        v.press(Key.Clear); v.press(Key.Two); v.press(Key.Add); v.press(Key.Three); v.press(Key.Equals)
        assertEquals(1, v.state.value.history.size)
        v.deleteHistory(0)
        assertTrue(v.state.value.history.isEmpty())
        v.memoryClearAll()
        assertTrue(v.state.value.memory.isEmpty())
    }

    @Test fun pendingOperatorFromTheExpression() {
        assertEquals(Key.Add, pendingOperator("12 + "))
        assertEquals(Key.Subtract, pendingOperator("12 - "))
        assertEquals(Key.Multiply, pendingOperator("12 \u00d7 "))
        assertEquals(Key.Divide, pendingOperator("12 \u00f7 "))
        assertNull(pendingOperator("12 + 3="))
        assertNull(pendingOperator(""))
        assertNull(pendingOperator("sqr(3)"))
    }

    @Test fun pendingOperatorOfTheSessionExpression() {
        val v = vm()
        v.press(Key.Two); v.press(Key.Multiply)
        assertEquals(Key.Multiply, pendingOperator(v.state.value.expressionText))
        v.press(Key.Three)
        assertEquals(Key.Multiply, pendingOperator(v.state.value.expressionText))
        v.press(Key.Equals)
        assertNull(pendingOperator(v.state.value.expressionText))
    }

    @Test fun trigKeysFollowTheToggles() {
        assertEquals(listOf(Key.Sin, Key.Cos, Key.Tan), (0..2).map { trigKey(it, false, false, false) })
        assertEquals(listOf(Key.Sec, Key.Csc, Key.Cot), (0..2).map { trigKey(it, false, false, true) })
        assertEquals(listOf(Key.Sinh, Key.Cosh, Key.Tanh), (0..2).map { trigKey(it, false, true, false) })
        assertEquals(listOf(Key.Sech, Key.Csch, Key.Coth), (0..2).map { trigKey(it, false, true, true) })
        assertEquals(listOf(Key.ArcSin, Key.ArcCos, Key.ArcTan), (0..2).map { trigKey(it, true, false, false) })
        assertEquals(listOf(Key.ArcSec, Key.ArcCsc, Key.ArcCot), (0..2).map { trigKey(it, true, false, true) })
        assertEquals(listOf(Key.ArcSinh, Key.ArcCosh, Key.ArcTanh), (0..2).map { trigKey(it, true, true, false) })
        assertEquals(listOf(Key.ArcSech, Key.ArcCsch, Key.ArcCoth), (0..2).map { trigKey(it, true, true, true) })
    }

    @Test fun refreshLocaleUpdatesFormattingAndPreservesCalculationState() {
        val v = vm()
        v.press(Key.One); v.press(Key.Add); v.press(Key.Two); v.press(Key.Equals)
        v.press(Key.One); v.press(Key.Zero); v.press(Key.Zero); v.press(Key.Zero); v.memorize()
        v.press(Key.One); v.press(Key.Zero); v.press(Key.Zero); v.press(Key.Zero); v.press(Key.Zero); v.press(Key.Zero)
        assertEquals("100,000", v.state.value.primaryText)

        val enIn = LocaleData(decimalSeparator = '.', groupSeparator = ',', grouping = "3;2;0")
        v.refreshLocale(Locale.forLanguageTag("en-IN")) { enIn }

        assertEquals("1,00,000", v.state.value.primaryText)
        assertEquals(listOf("1,000"), v.state.value.memory)
        assertEquals(1, v.state.value.history.size)
        assertEquals('.', v.decimalSeparator.value)

        val deDe = LocaleData(decimalSeparator = ',', groupSeparator = '.', grouping = "3;0")
        v.refreshLocale(Locale.forLanguageTag("de-DE")) { deDe }

        assertEquals("100.000", v.state.value.primaryText)
        assertEquals(',', v.decimalSeparator.value)
    }
}
