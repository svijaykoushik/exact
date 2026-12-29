package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.vectors.VectorResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The scenarios of the `calculator-input`, `calculator-engine` and `calculation-manager` specs of change engine-core,
 * as executable tests. The expected values are what the Microsoft engine shows (checked with the oracle).
 */
class SpecScenariosTest {
    private val engine = ManagerVectorEngine(randomSource = { 0.5 })

    /** Keys are command names without the `Command` prefix, separated by spaces. */
    private fun keys(mode: String, sequence: String): VectorResult =
        engine.run(mode, sequence.split(" ").map { "Command$it" })

    private fun check(mode: String, sequence: String, primary: String, expression: String? = null, error: Boolean = false) {
        val r = keys(mode, sequence)
        assertEquals("display after '$sequence' in $mode mode", primary, r.primary)
        if (expression != null) assertEquals("expression after '$sequence' in $mode mode", expression, r.expression)
        assertEquals("error flag after '$sequence'", error, r.error)
    }

    // ---- calculator-input ----

    @Test fun secondDecimalPoint() = check("basic", "1 PNT 5 PNT 2", "1.52")

    @Test fun backspace() = check("basic", "1 2 3 BACK BACK", "1")

    @Test fun tooManyDigitsInStandardMode() = check("basic", "1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0", "1,234,567,890,123,456")

    @Test fun digitThatWouldExceedTheWord() = check("programmer", "9 2 2 3 3 7 2 0 3 6 8 5 4 7 7 5 8 0 8", "922,337,203,685,477,580")

    @Test fun digitThatWouldExceedAByte() = check("programmer", "1 2 8 Byte 1 2 8", "12")

    @Test fun negatingInHexadecimal() = check("programmer", "Hex 2 5 5 SIGN", "FFFF FFFF FFFF FDAB", "negate(255)")

    @Test fun enteringAnExponent() = check("scientific", "1 EXP 2 0", "1.e+20")

    @Test fun decimalFractionIsExact() = check("basic", "0 PNT 1 ADD 0 PNT 2 EQU", "0.3")

    // ---- calculator-engine ----

    @Test fun operatorReplaced() = check("basic", "5 ADD MUL 3 EQU", "15", "5 × 3=")

    @Test fun repeatedEquals() = check("basic", "2 MUL 3 EQU EQU EQU", "54", "18 × 3=")

    @Test fun equalsAfterANewOperand() = check("basic", "5 ADD 3 EQU 7 EQU", "10", "7 + 3=")

    @Test fun precedenceInScientificMode() = check("scientific", "2 ADD 3 MUL 4 EQU", "14")

    @Test fun leftToRightInStandardMode() = check("basic", "2 ADD 3 MUL 4 EQU", "20")

    @Test fun parentheses() = check("scientific", "OPENP 2 ADD 3 CLOSEP MUL 4 EQU", "20", "(2 + 3) × 4=")

    @Test fun unclosedParenthesis() = check("scientific", "OPENP 1 ADD 2 EQU", "3", "(1 + 2)=")

    @Test fun reciprocal() = check("basic", "4 REC", "0.25", "1/(4)")

    @Test fun nestedFunctions() = check("basic", "9 SQR SQR", "6,561", "sqr(sqr(9))")

    @Test fun angleUnit() = check("scientific", "3 0 SIN", "0.5", "sin₀(30)")

    @Test fun percent() = check("basic", "5 0 ADD 1 0 PERCENT", "5", "50 + 5")

    @Test fun divisionByZero() = check("basic", "1 DIV 0 EQU", "Cannot divide by zero", "1 ÷ ", error = true)

    @Test fun zeroOverZero() = check("basic", "0 DIV 0 EQU", "Result is undefined", error = true)

    @Test fun invalidInput() = check("basic", "2 SIGN SQRT", "Invalid input", "√(-2)", error = true)

    @Test fun hexadecimalDisplay() = check("programmer", "2 5 5 Hex", "FF")

    @Test fun wordSize() = check("programmer", "1 2 8 Byte", "-128")

    @Test fun shift() = check("programmer", "5 LSHF 2 EQU", "20", "5 Lsh 2=")

    @Test fun grouping() = check("scientific", "2 PWR 1 0 EQU", "1,024")

    @Test fun repeatingFraction() = check("basic", "1 DIV 3 EQU", "0.3333333333333333")

    @Test fun roundingIsNotCarried() = check("basic", "1 DIV 3 EQU MUL 3 EQU", "1", "0.3333333333333333 × 3=")

    @Test fun injectedRandomSource() {
        val r = ManagerVectorEngine(randomSource = { 0.25 }).run("basic", listOf("CommandRand"))
        assertEquals("0.25", r.primary)
    }

    @Test fun storeAndRecall() = check("basic", "3 STORE 5 ADD RECALL EQU", "8", "5 + 3=")

    // ---- calculation-manager ----

    @Test
    fun modesStartCleared() {
        // Each mode selection switches to decimal and clears, so keys entered before it are gone.
        assertEquals("0", engine.run("basic", listOf("Command7", "ModeScientific")).primary)
        val r = engine.run("basic", listOf("Command7", "ModeScientific", "Command8", "ModeProgrammer", "ModeScientific", "ModeBasic"))
        assertEquals("0", r.primary)
        assertFalse(r.error)
    }

    @Test
    fun inverseSineSendsTheInverseToggleThenSine() {
        // 0.5 then the inverse-sine command in degrees: 30, with the inverse function in the expression.
        val r = engine.run("scientific", listOf("Command0", "CommandPNT", "Command5", "CommandASIN"))
        assertEquals("30", r.primary)
        assertEquals("sin₀⁻¹(0.5)", r.expression)
    }

    @Test
    fun resetRestoresDegreesAndPlainFormat() {
        val display = RecordingCalcDisplay()
        val table = io.github.svijaykoushik.exact.calccore.vectors.TestVectors.commandTable()
        val manager = CalculatorManager(display)
        manager.reset()
        for (c in listOf("ModeScientific", "CommandRAD", "CommandFE")) manager.sendCommand(table.getValue(c))
        manager.reset()
        for (c in listOf("ModeScientific", "Command3", "Command0", "CommandSIN")) manager.sendCommand(table.getValue(c))
        assertEquals("0.5", display.primary)
        assertEquals(Command.CommandDEG, manager.getCurrentDegreeMode())
    }

    @Test
    fun callbackValuesForDivisionByZero() {
        val r = keys("basic", "1 DIV 0 EQU")
        assertEquals("Cannot divide by zero", r.primary)
        assertTrue(r.error)
    }
}
