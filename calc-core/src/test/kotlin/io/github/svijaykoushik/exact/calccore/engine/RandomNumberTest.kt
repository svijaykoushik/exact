package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The random-number command: the printing of the double, and the source that can be replaced. */
class RandomNumberTest {
    private val table = TestVectors.commandTable()

    private fun run(mode: String, source: Double, vararg commands: String): RecordingCalcDisplay {
        val display = RecordingCalcDisplay()
        val manager = CalculatorManager(display, DefaultResourceProvider) { source }
        manager.reset()
        val all = (if (mode == "scientific") listOf("ModeScientific") else if (mode == "programmer") listOf("ModeProgrammer") else emptyList()) + commands
        for (name in all) manager.sendCommand(table.getValue(name))
        return display
    }

    @Test
    fun injectedSourceInStandardMode() {
        val d = run("basic", 0.25, "CommandRand")
        assertEquals("0.25", d.primary)
        assertEquals(false, d.error)
    }

    @Test
    fun injectedSourceInScientificMode() {
        val d = run("scientific", 0.75, "CommandRand")
        assertEquals("0.75", d.primary)
    }

    @Test
    fun theRandomKeyDoesNothingInProgrammerMode() {
        val d = run("programmer", 0.25, "Command7", "CommandRand")
        assertEquals("7", d.primary)
    }

    @Test
    fun theNumberReplacesTheOneBeingTypedAndTakesPartInTheCalculation() {
        val d = run("basic", 0.5, "Command4", "CommandMUL", "CommandRand", "CommandEQU")
        assertEquals("2", d.primary)
    }

    @Test
    fun valuesAreRoundedToThePrecisionOfTheMode() {
        // 1 - 2^-53 is 0.99999999999999988898; standard mode (16 decimals) prints 0.9999999999999999 and
        // scientific mode (32 decimals) prints the exact binary value 0.99999999999999988897769753748434595763683319091796875 rounded to 32 decimals.
        val almostOne = 1.0 - Math.pow(2.0, -53.0)
        assertEquals("0.9999999999999999", run("basic", almostOne, "CommandRand").primary)
        assertEquals("0.99999999999999988897769753748435", run("scientific", almostOne, "CommandRand").primary)
    }

    @Test
    fun fixedTextMatchesTheCppRuntimeForEveryCommittedCase() {
        var n = 0
        for (line in TestVectors.text("random-fixed.tsv").split("\n")) {
            if (line.isEmpty() || line.startsWith("#")) continue
            val (bits, precision, text) = line.split("\t")
            val value = Double.fromBits(java.lang.Long.parseUnsignedLong(bits, 16))
            assertEquals("bits $bits at $precision decimals", text, fixedDecimalText(value, precision.toInt()))
            n++
        }
        assertTrue("the file has cases", n > 300)
    }

    @Test
    fun randomClearsTheInverseFlag() {
        // Upstream sets m_bInv = false after the random number, as after pi and e: the sine is a sine, not an arcsine.
        val d = run("scientific", 0.5, "CommandINV", "CommandRand", "CommandSIN")
        assertEquals("0.00872653549837", d.primary.take(16)) // sine of 0.5 degrees
        assertEquals("sin₀(0.5)", d.expression)
    }
}
