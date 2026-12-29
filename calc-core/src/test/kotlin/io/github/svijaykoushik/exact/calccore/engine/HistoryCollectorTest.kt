package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.AngleType
import io.github.svijaykoushik.exact.calccore.ratpack.CalcException
import io.github.svijaykoushik.exact.calccore.ratpack.RatContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The expression text and commands the history collector builds. The expected strings are what the Microsoft
 * engine displays for the same keystrokes (taken from `testdata/engine-basic.tsv`, and for the cases it cannot
 * express, from reading `History.cpp`).
 */
class HistoryCollectorTest {
    private val ctx = RatContext().also { it.configure(10, 32) }
    private val math = RationalMath(ctx)
    private val text = EngineText(DefaultResourceProvider)
    private val display = RecordingCalcDisplay()
    private val received = mutableListOf<Triple<List<Pair<String, Int>>, List<ExpressionCommand>, String>>()
    private val history = HistoryCollector(
        display,
        object : HistoryDisplay {
            override fun addToHistory(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>, result: String): Int {
                received.add(Triple(tokens.toList(), commands.toList(), result))
                return received.size - 1
            }
        },
        '.',
        text,
    )

    private fun operand(s: String) = history.addOpndToHistory(s, Rational.of(0))

    @Test
    fun unaryOperatorWrapsTheLastOperand() {
        operand("0")
        history.addUnaryOpToHistory(Idc.IDC_SQR, false, AngleType.Degrees)
        assertEquals("sqr(0)", display.expression)
        history.addUnaryOpToHistory(Idc.IDC_SQRT, false, AngleType.Degrees)
        assertEquals("√(sqr(0))", display.expression)
    }

    @Test
    fun binaryOperatorAddsSpacesAroundTheSymbol() {
        operand("0")
        history.addBinOpToHistory(Idc.IDC_MUL, false)
        assertEquals("0 × ", display.expression)
        operand("7")
        history.addUnaryOpToHistory(Idc.IDC_SQRT, false, AngleType.Degrees)
        assertEquals("0 × √(7)", display.expression)
    }

    @Test
    fun changingTheLastBinaryOperatorReplacesIt() {
        operand("5")
        history.addBinOpToHistory(Idc.IDC_ADD, false)
        history.changeLastBinOp(Idc.IDC_MUL, false, false)
        assertEquals("5 × ", display.expression)
    }

    @Test
    fun precedenceInversionEnclosesTheExpressionInBrackets() {
        operand("1")
        history.addBinOpToHistory(Idc.IDC_MUL, false)
        operand("2")
        history.addBinOpToHistory(Idc.IDC_MUL, false)
        history.changeLastBinOp(Idc.IDC_PWR, true, false)
        assertEquals("(1 × 2) ^ ", display.expression)
    }

    @Test
    fun braceCommandsAndTokensAreRecorded() {
        history.addOpenBraceToHistory()
        operand("1")
        history.addBinOpToHistory(Idc.IDC_ADD, false)
        operand("2")
        history.addCloseBraceToHistory()
        assertEquals("(1 + 2)", display.expression)
        assertEquals(
            listOf(CommandType.Parentheses, CommandType.OperandCommand, CommandType.BinaryCommand, CommandType.OperandCommand, CommandType.Parentheses),
            display.lastCommands.map { it.commandType },
        )
    }

    @Test
    fun unaryOperatorAfterACloseBraceDoesNotAddBracketsAgain() {
        history.addOpenBraceToHistory()
        operand("1")
        history.addCloseBraceToHistory()
        history.addUnaryOpToHistory(Idc.IDC_SQRT, false, AngleType.Degrees)
        assertEquals("√(1)", display.expression)
    }

    @Test
    fun trigonometricCommandsCarryTheAngleCommand() {
        operand("30")
        history.addUnaryOpToHistory(Idc.IDC_SIN, false, AngleType.Degrees)
        assertEquals("sin₀(30)", display.expression)
        val unary = display.lastCommands.last() as UnaryCommand
        assertEquals(listOf(Command.CommandDEG, Idc.IDC_SIN), unary.commands)
    }

    @Test
    fun inverseCommandsUseTheInverseFunctionIds() {
        operand("1")
        history.addUnaryOpToHistory(Idc.IDC_SIN, true, AngleType.Radians)
        val unary = display.lastCommands.last() as UnaryCommand
        assertEquals(listOf(Command.CommandRAD, Command.CommandASIN), unary.commands)
        operand("2")
        history.addUnaryOpToHistory(Idc.IDC_LN, true, AngleType.Radians)
        assertEquals(listOf(Command.CommandPOWE), (display.lastCommands.last() as UnaryCommand).commands)
    }

    @Test
    fun percentIsAPostfixToken() {
        operand("5")
        history.addUnaryOpToHistory(Idc.IDC_PERCENT, false, AngleType.Degrees)
        assertEquals("5%", display.expression.replace(" ", ""))
    }

    @Test
    fun completeEquationAppendsEqualsAndHandsTheLineToTheHistorySink() {
        operand("5")
        history.addBinOpToHistory(Idc.IDC_MUL, false)
        operand("3")
        history.completeEquation("15")
        assertEquals("5 × 3=", display.expression)
        assertEquals(1, received.size)
        assertEquals("15", received[0].third)
        assertEquals(listOf(0), display.historyItems)
        assertFalse(history.fOpndAddedToHistory())
    }

    @Test
    fun clearHistoryLineClearsTheDisplayOnlyWithoutAnError() {
        operand("5")
        history.addBinOpToHistory(Idc.IDC_ADD, false)
        history.clearHistoryLine("Cannot divide by zero")
        assertEquals("5 + ", display.expression)
        history.clearHistoryLine("")
        assertEquals("", display.expression)
        assertFalse(history.fOpndAddedToHistory())
    }

    @Test
    fun removingTheLastOperandOutOfRangeThrowsBounds() {
        // Upstream Truncate throws E_BOUNDS when the index is not in the token list (here -1: nothing was added).
        history.addBinOpToHistory(Idc.IDC_ADD, false)
        try {
            history.removeLastOpndFromHistory()
            fail("expected E_BOUNDS")
        } catch (e: CalcException) {
            assertEquals(E_BOUNDS, e.code)
        }
    }

    @Test
    fun updateHistoryExpressionRewritesOperandsInANewRadix() {
        val sixteen = math.ofUnsigned64(255L)
        history.addOpndToHistory("255", sixteen)
        history.updateHistoryExpression(math, 16, 32)
        assertEquals("FF", display.expression)
    }

    @Test
    fun operandCommandsFromAString() {
        val command = history.getOperandCommandsFromString("-1.5e+3", Rational.of(0))
        assertEquals(listOf(Idc.IDC_0 + 1, Idc.IDC_PNT, Idc.IDC_0 + 5, Idc.IDC_EXP, Idc.IDC_0 + 3), command.commands)
        assertTrue(command.isNegative())
        assertTrue(command.isSciFmt())
        assertTrue(command.isDecimalPresent())
        val plain = history.getOperandCommandsFromString("12.5", Rational.of(0))
        assertTrue(plain.isDecimalPresent())
        assertFalse(plain.isSciFmt())
    }

    @Test
    fun operandCommandTokens() {
        assertEquals("0.5", OpndCommand(mutableListOf(Idc.IDC_0, Idc.IDC_0, Idc.IDC_PNT, Idc.IDC_0 + 5), false, true, false).getToken('.'))
        assertEquals("0", OpndCommand(mutableListOf(Idc.IDC_0, Idc.IDC_0), false, false, false).getToken('.'))
        assertEquals("120", OpndCommand(mutableListOf(Idc.IDC_0, Idc.IDC_0 + 1, Idc.IDC_0 + 2, Idc.IDC_0), false, false, false).getToken('.'))
        assertEquals("-7", OpndCommand(mutableListOf(Idc.IDC_0 + 7), true, false, false).getToken('.'))
        assertEquals("1.e+2", OpndCommand(mutableListOf(Idc.IDC_0 + 1, Idc.IDC_PNT, Idc.IDC_EXP, Idc.IDC_0 + 2), false, true, true).getToken('.'))
        assertEquals("1.e-2", OpndCommand(mutableListOf(Idc.IDC_0 + 1, Idc.IDC_PNT, Idc.IDC_EXP, Idc.IDC_SIGN, Idc.IDC_0 + 2), false, true, true).getToken('.'))
    }

    @Test
    fun operandCommandEditing() {
        val c = OpndCommand(mutableListOf(Idc.IDC_0 + 1, Idc.IDC_PNT, Idc.IDC_0 + 2), false, true, false)
        c.removeFromEnd()
        c.removeFromEnd()
        assertFalse("removing the decimal point clears the flag", c.isDecimalPresent())
        c.removeFromEnd()
        assertEquals(listOf(Command.Command0), c.commands)
        c.appendCommand(Idc.IDC_PNT)
        assertTrue(c.isDecimalPresent())
        val zero = OpndCommand(mutableListOf(Idc.IDC_0, Idc.IDC_0), false, false, false)
        zero.toggleSign()
        assertFalse("a zero-only operand cannot be negated", zero.isNegative())
        c.toggleSign() // upstream only skips zero digits, so "0." counts as non-zero
        assertTrue(c.isNegative())
        val one = OpndCommand(mutableListOf(Idc.IDC_0 + 1), false, false, false)
        one.toggleSign()
        assertTrue(one.isNegative())
        val sci = OpndCommand(mutableListOf(Idc.IDC_0 + 1, Idc.IDC_EXP, Idc.IDC_0 + 2), true, true, true)
        sci.appendCommand(Idc.IDC_0 + 4)
        assertEquals("appending to a scientific operand starts over", listOf(Idc.IDC_0 + 4), sci.commands)
        assertFalse(sci.isNegative() || sci.isSciFmt() || sci.isDecimalPresent())
    }

    @Test
    fun visitorsReceiveTheirOwnCommandKind() {
        val seen = mutableListOf<String>()
        val visitor = object : SerializeCommandVisitor {
            override fun visit(opndCmd: OpndCommand) { seen.add("opnd") }
            override fun visit(unaryCmd: UnaryCommand) { seen.add("unary") }
            override fun visit(binaryCmd: BinaryCommand) { seen.add("binary") }
            override fun visit(paraCmd: Parentheses) { seen.add("paren") }
        }
        listOf(OpndCommand(mutableListOf(), false, false, false), UnaryCommand(Idc.IDC_SQR), BinaryCommand(Idc.IDC_ADD), Parentheses(Idc.IDC_OPENP))
            .forEach { it.accept(visitor) }
        assertEquals(listOf("opnd", "unary", "binary", "paren"), seen)
    }

    @Test
    fun operatorNamesFollowTheAngleType() {
        assertEquals("sin₀", text.opCodeToUnaryString(Idc.IDC_SIN, false, AngleType.Degrees))
        assertEquals("sinᵣ", text.opCodeToUnaryString(Idc.IDC_SIN, false, AngleType.Radians))
        assertEquals(text.getString(Sids.SIDS_SING), text.opCodeToUnaryString(Idc.IDC_SIN, false, AngleType.Gradians))
        assertEquals(text.getString(Sids.SIDS_ASING), text.opCodeToUnaryString(Idc.IDC_SIN, true, AngleType.Gradians))
        assertEquals(text.getString(Sids.SIDS_MOD), text.opCodeToBinaryString(Idc.IDC_MOD, false))
        assertEquals(text.getString(Sids.SIDS_PROGRAMMER_MOD), text.opCodeToBinaryString(Idc.IDC_MOD, true))
        // An operator that is not in the table falls back to the string of its command id.
        assertEquals("+", text.opCodeToBinaryString(Idc.IDC_ADD, false))
    }
}
