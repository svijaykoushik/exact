package io.github.svijaykoushik.exact.calccore.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The programmer calculator as the session exposes it (spec `calculator-programmer`). */
class ProgrammerSessionTest {
    private val digits = listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)

    private fun programmer() = CalculatorSession(mode = SessionMode.Programmer)

    private fun CalculatorSession.number(text: String): CalculatorState {
        var s = state
        for (c in text) s = press(if (c in '0'..'9') digits[c - '0'] else Key.valueOf("Hex$c"))
        return s
    }

    @Test fun entersProgrammerMode() {
        val s = CalculatorSession().setMode(SessionMode.Programmer)
        assertEquals(Radix.Decimal, s.radix)
        assertEquals(WordSize.QWord, s.wordSize)
        assertEquals("0", s.primaryText)
        assertTrue(s.history.isEmpty())
        assertEquals(64, s.bits.size)
    }

    @Test fun startsInProgrammerMode() {
        assertEquals(SessionMode.Programmer, programmer().state.mode)
    }

    @Test fun memoryKeptIntoProgrammer() {
        val c = CalculatorSession()
        c.press(Key.Seven)
        c.memorize()
        assertEquals(listOf("7"), c.setMode(SessionMode.Programmer).memory)
    }

    @Test fun noHistoryInProgrammer() {
        val c = CalculatorSession()
        c.press(Key.One); c.press(Key.Add); c.press(Key.One); c.press(Key.Equals)
        assertEquals(1, c.state.history.size)
        assertTrue(c.setMode(SessionMode.Programmer).history.isEmpty())
        c.press(Key.Two); c.press(Key.Add); c.press(Key.Three)
        assertTrue(c.press(Key.Equals).history.isEmpty())
        assertTrue(c.clearHistory().history.isEmpty())
        assertTrue(c.selectHistory(0).history.isEmpty())
        assertEquals(1, c.setMode(SessionMode.Standard).history.size)
    }

    @Test fun hexadecimal() {
        val c = programmer()
        c.number("255")
        val s = c.setRadix(Radix.Hexadecimal)
        assertEquals("FF", s.primaryText)
        assertEquals(Radix.Hexadecimal, s.radix)
    }

    @Test fun byteWord() {
        val c = programmer()
        c.number("128")
        val s = c.setWordSize(WordSize.Byte)
        assertEquals("-128", s.primaryText)
        assertEquals(WordSize.Byte, s.wordSize)
        assertEquals(8, s.bits.size)
    }

    @Test fun everyWordSizeHasItsBits() {
        val c = programmer()
        for (w in WordSize.values()) assertEquals(w.bits, c.setWordSize(w).bits.size)
    }

    @Test fun shiftLeft() {
        val c = programmer()
        c.press(Key.Five); c.press(Key.LeftShift); c.press(Key.Two)
        assertEquals("20", c.press(Key.Equals).primaryText)
    }

    @Test fun bitwiseAnd() {
        val c = programmer()
        c.number("12"); c.press(Key.And); c.number("10")
        assertEquals("8", c.press(Key.Equals).primaryText)
    }

    @Test fun otherBitwiseKeys() {
        fun run(a: String, k: Key, b: String): String {
            val c = programmer(); c.number(a); c.press(k); c.number(b); return c.press(Key.Equals).primaryText
        }
        assertEquals("14", run("12", Key.Or, "10"))
        assertEquals("6", run("12", Key.Xor, "10"))
        assertEquals("-9", run("12", Key.Nand, "10"))
        assertEquals("-15", run("12", Key.Nor, "10"))
        assertEquals("1", run("4", Key.RightShift, "2"))
    }

    @Test fun notIsUnary() {
        val c = programmer()
        c.press(Key.Five)
        assertEquals("-6", c.press(Key.Not).primaryText)
    }

    @Test fun rotateByte() {
        val c = programmer()
        c.setWordSize(WordSize.Byte)
        c.number("5")
        assertEquals("10", c.press(Key.RotateLeft).primaryText)
        c.toggleBit(7)
        c.press(Key.Clear)
        c.toggleBit(7) // -128: the top bit
        assertEquals("1", c.press(Key.RotateLeft).primaryText)
    }

    @Test fun enabledDigitsPerRadix() {
        val c = programmer()
        assertEquals(Key.decimalDigits, c.state.enabledDigits)
        assertEquals(setOf(Key.Zero, Key.One), c.setRadix(Radix.Binary).enabledDigits)
        assertEquals(8, c.setRadix(Radix.Octal).enabledDigits.size)
        assertEquals(16, c.setRadix(Radix.Hexadecimal).enabledDigits.size)
        assertTrue(Key.HexF in c.state.enabledDigits)
        assertFalse(Key.HexA in c.setRadix(Radix.Decimal).enabledDigits)
    }

    @Test fun disabledDigitIsIgnored() {
        val c = programmer()
        c.press(Key.One)
        c.setRadix(Radix.Binary)
        val before = c.state
        assertEquals(before, c.press(Key.Two))
        assertEquals(before, c.press(Key.HexA))
        assertEquals("1", c.press(Key.One).primaryText)
    }

    @Test fun hexLettersAreIgnoredOutsideProgrammerDigitsInStandard() {
        val c = CalculatorSession()
        val before = c.state
        assertEquals(before, c.press(Key.HexA))
        assertEquals(Key.decimalDigits, before.enabledDigits)
    }

    @Test fun renderingsInAllRadixes() {
        val c = programmer()
        c.number("10")
        val r = c.state.radixRenderings
        assertEquals("A", r.hexadecimal)
        assertEquals("10", r.decimal)
        assertEquals("12", r.octal)
        assertEquals("1010", r.binary)
        c.press(Key.Clear); c.number("1")
        assertEquals("0001", c.state.radixRenderings.binary)
        c.press(Key.Clear)
        assertEquals("0", c.state.radixRenderings.binary)
    }

    @Test fun renderingsAreGrouped() {
        val c = programmer()
        c.number("1000")
        val r = c.state.radixRenderings
        assertEquals("3E8", r.hexadecimal)
        assertEquals("1,000", r.decimal)
        assertEquals("0011 1110 1000", r.binary)
    }

    @Test fun renderingsEmptyInError() {
        val c = programmer()
        c.press(Key.One); c.press(Key.Divide); c.press(Key.Zero)
        val s = c.press(Key.Equals)
        assertTrue(s.isError)
        assertEquals(RadixRenderings(), s.radixRenderings)
        assertTrue(s.bits.isEmpty())
    }

    @Test fun neutralOutsideProgrammer() {
        val s = CalculatorSession().state
        assertEquals(Radix.Decimal, s.radix)
        assertEquals(RadixRenderings(), s.radixRenderings)
        assertTrue(s.bits.isEmpty())
        assertEquals(s, CalculatorSession(mode = SessionMode.Standard).state)
    }

    @Test fun toggleBit() {
        val c = programmer()
        val s = c.toggleBit(3)
        assertEquals("8", s.primaryText)
        assertTrue(s.bits[3])
        assertEquals(1, s.bits.count { it })
        val back = c.toggleBit(3)
        assertEquals("0", back.primaryText)
        assertTrue(back.bits.none { it })
    }

    @Test fun toggleOutOfRange() {
        val c = programmer()
        c.setWordSize(WordSize.Byte)
        val before = c.state
        assertEquals(before, c.toggleBit(8))
        assertEquals(before, c.toggleBit(-1))
        assertEquals(before, c.toggleBit(63))
    }

    @Test fun toggleJustOutsideTheWordChangesNothingEvenWithAPendingOperator() {
        // The sequence of vector engine/programmer/71/8: the engine would write `Lsh 0` into the expression for a bit
        // outside the word, which shows after the next operator.
        fun run(bit: Int?): CalculatorState {
            val c = programmer()
            c.press(Key.Equals); c.press(Key.Add); c.press(Key.LeftShift); c.press(Key.CloseParenthesis)
            c.setWordSize(WordSize.DWord)
            if (bit != null) c.toggleBit(bit)
            c.setWordSize(WordSize.Word)
            return c.press(Key.Divide)
        }
        val without = run(null)
        for (bit in listOf(32, 62, -1)) assertEquals("bit $bit", without, run(bit))
    }

    @Test fun toggleSignBitIsNegative() {
        val c = programmer()
        c.setWordSize(WordSize.Byte)
        val s = c.toggleBit(7)
        assertEquals("-128", s.primaryText)
        assertEquals(List(8) { it == 7 }, s.bits)
    }

    @Test fun negativeValueBitsFollowTheWord() {
        val c = programmer()
        c.press(Key.One); c.press(Key.Negate)
        assertEquals("-1", c.state.primaryText)
        assertTrue(c.state.bits.all { it })
        c.setWordSize(WordSize.Byte)
        assertEquals(8, c.state.bits.size)
        assertTrue(c.state.bits.all { it })
    }

    @Test fun toggleDuringEntryUsesTheTypedValue() {
        val c = programmer()
        c.number("5")
        assertEquals(listOf(true, false, true), c.state.bits.take(3))
        assertEquals("4", c.toggleBit(0).primaryText)
    }

    @Test fun toggleOutsideProgrammerIsIgnored() {
        val c = CalculatorSession()
        val before = c.state
        assertEquals(before, c.toggleBit(0))
        assertEquals(before, c.setRadix(Radix.Binary))
        assertEquals(before, c.setWordSize(WordSize.Byte))
        c.press(Key.Five)
        val five = c.state
        assertEquals(five, c.setRadix(Radix.Binary))
        assertEquals(five, c.setWordSize(WordSize.Byte))
        assertEquals(five, c.toggleBit(1))
        assertEquals("5", c.press(Key.Equals).primaryText)
    }

    @Test fun toggleInErrorClearsTheErrorAndFlips() {
        val c = programmer()
        c.press(Key.One); c.press(Key.Divide); c.press(Key.Zero); c.press(Key.Equals)
        val s = c.toggleBit(0)
        assertFalse(s.isError)
        assertEquals("1", s.primaryText)
    }

    @Test fun wordSizeInErrorOnlyClearsTheError() {
        val c = programmer()
        c.press(Key.One); c.press(Key.Divide); c.press(Key.Zero); c.press(Key.Equals)
        val s = c.setWordSize(WordSize.Byte)
        assertFalse(s.isError)
        assertEquals(WordSize.QWord, s.wordSize)
    }

    @Test fun hexDigitAfterErrorGoesOn() {
        val c = programmer()
        c.setRadix(Radix.Hexadecimal)
        c.press(Key.One); c.press(Key.Divide); c.press(Key.Zero); c.press(Key.Equals)
        val s = c.press(Key.HexA)
        assertFalse(s.isError)
        assertEquals("A", s.primaryText)
    }

    @Test fun radixChangeInErrorClearsTheError() {
        val c = programmer()
        c.press(Key.One); c.press(Key.Divide); c.press(Key.Zero); c.press(Key.Equals)
        val s = c.setRadix(Radix.Hexadecimal)
        assertFalse(s.isError)
        assertEquals(Radix.Hexadecimal, s.radix)
    }

    @Test fun errorThenProgrammerKey() {
        val c = programmer()
        c.press(Key.One); c.press(Key.Divide); c.press(Key.Zero); c.press(Key.Equals)
        val s = c.press(Key.And)
        assertFalse(s.isError)
        assertEquals("0", s.primaryText)
    }

    @Test fun hexPaste() {
        val c = programmer()
        c.setRadix(Radix.Hexadecimal)
        val r = c.paste("FF")
        assertTrue(r.accepted)
        assertEquals("FF", r.state.primaryText)
    }

    @Test fun hexPasteWithE() {
        val c = programmer()
        c.setRadix(Radix.Hexadecimal)
        val r = c.paste("1E")
        assertTrue(r.accepted)
        assertEquals("1E", r.state.primaryText)
    }

    @Test fun pasteOverTheWordIsRejected() {
        val c = programmer()
        c.setWordSize(WordSize.Byte)
        assertFalse(c.paste("300").accepted)
        assertTrue(c.paste("127").accepted)
    }

    @Test fun pasteBinaryRejectsDigitsOutsideTheBase() {
        val c = programmer()
        c.setRadix(Radix.Binary)
        assertFalse(c.paste("12").accepted)
        assertTrue(c.paste("101").accepted)
    }

    @Test fun modeSwitchBackKeepsRadixReadBackFromEngine() {
        val c = programmer()
        c.setRadix(Radix.Hexadecimal)
        assertEquals(Radix.Decimal, c.setMode(SessionMode.Standard).radix)
        assertEquals(Radix.Decimal, c.setMode(SessionMode.Programmer).radix)
    }

    @Test fun everyKeyStillHasADistinctCommand() {
        val commands = Key.values().map { it.name to it }.map { (_, k) -> k }
        assertEquals(commands.size, commands.toSet().size)
    }
}
