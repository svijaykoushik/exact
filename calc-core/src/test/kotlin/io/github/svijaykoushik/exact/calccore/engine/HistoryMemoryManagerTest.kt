package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The scenarios of the `calculator-memory`, `calculator-history` and `calculation-manager` specs of change history-memory. */
class HistoryMemoryManagerTest {
    private val table = TestVectors.commandTable()
    private val display = RecordingCalcDisplay()
    private val manager = CalculatorManager(display).also { it.reset() }

    private fun send(vararg names: String) = names.forEach { manager.sendCommand(table.getValue(it)) }

    private fun digits(n: Int) = n.toString().map { "Command$it" }.toTypedArray()

    // ---- memory ----

    @Test
    fun storedNumbersAreReportedNewestFirst() {
        send("Command1")
        manager.memorizeNumber()
        send("CommandCLEAR", "Command2")
        manager.memorizeNumber()
        assertEquals(listOf("2", "1"), display.memory)
    }

    @Test
    fun memoryHoldsAtMostOneHundredNumbers() {
        for (i in 1..101) {
            send("CommandCLEAR", *digits(i))
            manager.memorizeNumber()
        }
        assertEquals(100, display.memory.size)
        assertEquals("101", display.memory.first())
        assertEquals("2", display.memory.last())
    }

    @Test
    fun storingInAnErrorStateChangesNothingAndReportsNothing() {
        send("Command1")
        manager.memorizeNumber()
        send("CommandDIV", "Command0", "CommandEQU")
        val calls = display.memoryListCalls
        manager.memorizeNumber()
        assertEquals(calls, display.memoryListCalls)
        assertEquals(listOf("1"), display.memory)
    }

    @Test
    fun recallOfAnOlderItem() {
        send("Command1")
        manager.memorizeNumber()
        send("CommandCLEAR", "Command2")
        manager.memorizeNumber()
        send("CommandCLEAR")
        manager.memorizedNumberLoad(1)
        assertEquals("1", display.primary)
        manager.memorizedNumberLoad(0)
        assertEquals("2", display.primary)
    }

    @Test
    fun recallInAnOperation() {
        send("Command3")
        manager.memorizeNumber()
        send("CommandCLEAR", "Command5", "CommandADD")
        manager.memorizedNumberLoad(0)
        send("CommandEQU")
        assertEquals("8", display.primary)
        assertEquals("5 + 3=", display.expression)
    }

    @Test
    fun addToAnItemReportsTheListThenTheChange() {
        send("Command5")
        manager.memorizeNumber()
        send("CommandCLEAR", "Command3")
        display.memoryChanged.clear()
        val calls = display.memoryListCalls
        manager.memorizedNumberAdd(0)
        assertEquals(listOf("8"), display.memory)
        assertEquals(calls + 1, display.memoryListCalls)
        assertEquals(listOf(0), display.memoryChanged)
    }

    @Test
    fun subtractFromAnItem() {
        send("Command5")
        manager.memorizeNumber()
        send("CommandCLEAR", "Command3")
        manager.memorizedNumberSubtract(0)
        assertEquals(listOf("2"), display.memory)
    }

    @Test
    fun addAndSubtractWithAnEmptyList() {
        send("Command4")
        manager.memorizedNumberAdd(0)
        assertEquals(listOf("4"), display.memory)
        manager.memorizedNumberClearAll()
        manager.memorizedNumberSubtract(0)
        assertEquals(listOf("-4"), display.memory)
        // The two nested subtractions and the store each report the list, and each subtraction reports the change.
        assertEquals(listOf(0, 0, 0), display.memoryChanged.takeLast(3))
    }

    @Test
    fun clearOneAndClearOutOfRangeReportNothing() {
        for (n in 1..3) {
            send("CommandCLEAR", "Command$n")
            manager.memorizeNumber()
        }
        val calls = display.memoryListCalls
        manager.memorizedNumberClear(1)
        manager.memorizedNumberClear(7)
        assertEquals(calls, display.memoryListCalls)
        manager.setMemorizedNumbersString()
        assertEquals(listOf("3", "1"), display.memory)
    }

    @Test
    fun clearAllReportsAnEmptyListAndClearsTheEngineMemory() {
        send("Command6")
        manager.memorizeNumber()
        manager.memorizedNumberClearAll()
        assertEquals(emptyList<String>(), display.memory)
        send("CommandCLEAR", "CommandRECALL")
        assertEquals("0", display.primary)
    }

    @Test
    fun stringsFollowTheRadixAndGroupDigits() {
        send("ModeProgrammer", "Command2", "Command5", "Command5")
        manager.memorizeNumber()
        manager.setRadix(RadixType.Hex)
        assertEquals(listOf("FF"), display.memory)
        manager.setRadix(RadixType.Decimal)
        assertEquals(listOf("255"), display.memory)
        send("ModeBasic", *digits(1234567))
        manager.memorizeNumber()
        assertEquals(listOf("1,234,567", "255"), display.memory)
    }

    @Test
    fun indexPastTheListThrowsAndChangesNothing() {
        send("Command1")
        manager.memorizeNumber()
        send("CommandCLEAR", "Command9")
        for (call in listOf<() -> Unit>({ manager.memorizedNumberLoad(3) }, { manager.memorizedNumberAdd(3) }, { manager.memorizedNumberSubtract(3) })) {
            try {
                call()
                fail("expected IndexOutOfBoundsException")
            } catch (e: IndexOutOfBoundsException) {
                // expected
            }
        }
        assertEquals("9", display.primary)
        assertEquals(listOf("1"), display.memory)
        manager.memorizedNumberAdd(0)
        assertEquals(listOf("10"), display.memory)
    }

    @Test
    fun theEnginesMemoryValueStaysReadableAfterAStore() {
        // Upstream's accessor moves the value out (a later key recall would be undefined); this port keeps it.
        send("Command7")
        manager.memorizeNumber()
        send("CommandCLEAR", "CommandRECALL")
        assertEquals("7", display.primary)
    }

    // ---- history ----

    private fun calc(vararg names: String) = send("CommandCLEAR", *names)

    @Test
    fun finishedCalculationsAddItems() {
        calc("Command2", "CommandADD", "Command3", "CommandEQU")
        val items = manager.getHistoryItems()
        assertEquals(1, items.size)
        assertEquals("2   +   3 =", items[0].expression)
        assertEquals("5", items[0].result)
        assertEquals(listOf(0), display.historyItems)
        assertEquals("N:000:132 B:93 N:000:133", ManagerState.serialize(items[0].commands))
    }

    @Test
    fun aUnaryFunctionAloneAddsNothingUntilEquals() {
        calc("Command9", "CommandSQRT")
        assertTrue(manager.getHistoryItems().isEmpty())
        send("CommandEQU")
        assertEquals("√( 9 ) =", manager.getHistoryItems().single().expression)
        assertEquals("3", manager.getHistoryItems().single().result)
    }

    @Test
    fun aFullListDropsTheOldestAndReportsIndexNineteen() {
        for (n in 1..21) calc("Command1", "CommandADD", *digits(n), "CommandEQU")
        val items = manager.getHistoryItems()
        assertEquals(20, items.size)
        assertEquals("3", items.first().result)
        assertEquals("22", items.last().result)
        assertEquals(19, display.historyItems.last())
        assertEquals((0..19).toList() + 19, display.historyItems)
        assertEquals(20, manager.maxHistorySize())
    }

    @Test
    fun programmerModeKeepsNoHistoryAndLeavesTheCurrentList() {
        calc("Command1", "CommandADD", "Command1", "CommandEQU")
        send("ModeProgrammer")
        calc("Command2", "CommandADD", "Command3", "CommandEQU")
        assertEquals(1, manager.getHistoryItems().size) // still the standard list
        assertEquals(1, display.historyItems.size)
    }

    @Test
    fun standardAndScientificKeepSeparateLists() {
        calc("Command1", "CommandADD", "Command1", "CommandEQU")
        send("ModeScientific")
        calc("Command2", "CommandADD", "Command2", "CommandEQU")
        assertEquals("2", manager.getHistoryItems(CalculatorMode.Standard).single().result)
        assertEquals("4", manager.getHistoryItems(CalculatorMode.Scientific).single().result)
        assertEquals("4", manager.getHistoryItems().single().result)
        send("ModeProgrammer")
        assertEquals("4", manager.getHistoryItems().single().result) // programmer leaves it as it was
        send("ModeBasic")
        assertEquals("2", manager.getHistoryItems().single().result)
    }

    @Test
    fun removeClearAndSet() {
        for (n in 1..3) calc("Command1", "CommandADD", "Command$n", "CommandEQU")
        assertTrue(manager.removeHistoryItem(1))
        assertEquals(listOf("2", "4"), manager.getHistoryItems().map { it.result })
        assertFalse(manager.removeHistoryItem(5))
        val saved = manager.getHistoryItems()
        manager.clearHistory()
        assertTrue(manager.getHistoryItems().isEmpty())
        display.historyItems.clear()
        manager.setHistoryItems(saved)
        assertEquals(listOf(0, 1), display.historyItems)
        assertEquals(listOf("2", "4"), manager.getHistoryItems().map { it.result })
    }

    @Test
    fun readingAMissingHistoryItemThrows() {
        try {
            manager.getHistoryItem(0)
            fail("expected IndexOutOfBoundsException")
        } catch (e: IndexOutOfBoundsException) {
            // expected
        }
    }

    @Test
    fun resetKeepsHistoryAndClearsTheMemoryList() {
        calc("Command2", "CommandADD", "Command3", "CommandEQU")
        send("Command4")
        manager.memorizeNumber()
        manager.reset()
        assertEquals(1, manager.getHistoryItems().size)
        assertEquals(emptyList<String>(), display.memory)
    }

    @Test
    fun anItemDoesNotChangeWhenCalculationContinues() {
        calc("Command2", "CommandADD", "Command3", "CommandEQU")
        val item = manager.getHistoryItems().single()
        val before = Triple(item.tokens.toList(), ManagerState.serialize(item.commands), item.expression)
        send("CommandMUL", "Command4", "CommandEQU", "CommandSQRT", "CommandNULL")
        assertEquals(before, Triple(item.tokens.toList(), ManagerState.serialize(item.commands), item.expression))
    }

    @Test
    fun loadModeHoldsBackPrimaryAndExpressionButNotTheRest() {
        calc("Command1")
        manager.setInHistoryItemLoadMode(true)
        val input = display.input
        send("Command2")
        assertEquals("1", display.primary)
        assertEquals(input + 1, display.input)
        manager.setInHistoryItemLoadMode(false)
        send("Command3")
        assertEquals("123", display.primary)
    }
}
