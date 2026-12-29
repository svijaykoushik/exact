package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Behaviours of the manager that the vectors cannot express, because a vector is one manager and one reset. */
class CalculatorManagerTest {
    private val table = TestVectors.commandTable()
    private val display = RecordingCalcDisplay()
    private val manager = CalculatorManager(display)

    private fun send(vararg names: String) = names.forEach { manager.sendCommand(table.getValue(it)) }

    @Test
    fun resetClearsMemoryOnlyThroughTheStandardEngine() {
        // As upstream's Reset does (CalculatorManager.cpp): MemorizedNumberClearAll sends MCLEAR to the current engine,
        // which is the standard one after SetStandardMode, so the scientific engine keeps its memory value.
        manager.reset()
        send("ModeScientific", "Command5", "CommandSTORE")
        manager.reset()
        send("ModeScientific", "CommandRECALL")
        assertEquals("5", display.primary)
    }

    @Test
    fun standardMemoryIsClearedByReset() {
        manager.reset()
        send("Command7", "CommandSTORE")
        manager.reset()
        send("CommandRECALL")
        assertEquals("0", display.primary)
    }

    @Test
    fun selectingAModeClearsThatEngineButNotItsMemory() {
        manager.reset()
        send("Command3", "CommandSTORE", "Command9", "ModeScientific", "ModeBasic")
        assertEquals("0", display.primary)
        send("CommandRECALL")
        assertEquals("3", display.primary)
    }

    @Test
    fun precisionFollowsTheMode() {
        manager.reset()
        send("Command1", "CommandDIV", "Command3", "CommandEQU")
        assertEquals("0.3333333333333333", display.primary) // 16 digits
        send("ModeScientific", "Command1", "CommandDIV", "Command3", "CommandEQU")
        assertEquals("0.33333333333333333333333333333333", display.primary) // 32 digits
        send("ModeProgrammer", "Command7", "CommandDIV", "Command2", "CommandEQU")
        assertEquals("3", display.primary) // programmer mode divides integers
    }

    @Test
    fun everyCommandReportsInputChangedOnce() {
        manager.reset()
        display.resetCounts()
        send("Command1", "Command2", "CommandADD", "CommandASIN")
        // ASIN is two engine commands but one manager command.
        assertEquals(4, display.input)
    }

    @Test
    fun theDegreeUnitIsTracked() {
        manager.reset()
        assertEquals(Command.CommandDEG, manager.getCurrentDegreeMode())
        send("ModeScientific", "CommandRAD")
        assertEquals(Command.CommandRAD, manager.getCurrentDegreeMode())
        manager.reset()
        assertEquals(Command.CommandDEG, manager.getCurrentDegreeMode())
    }

    @Test
    fun resultForAnotherRadixLeavesTheDisplayAlone() {
        manager.reset()
        send("ModeProgrammer", "Command2", "Command5", "Command5")
        assertEquals("FF", manager.getResultForRadix(16, 32, false))
        assertEquals("255", display.primary)
        assertTrue(manager.isEngineRecording())
    }

    @Test
    fun pasteErrorShowsInvalidInput() {
        manager.reset()
        manager.displayPasteError()
        assertEquals("Invalid input", display.primary)
        assertTrue(display.error)
    }

    // getDisplayCommandsSnapshot adds the operand being typed only while it is being typed (recording) and not yet in history.
    private fun snapshotKinds(vararg names: String): List<String> {
        manager.reset()
        send(*names)
        return manager.getDisplayCommandsSnapshot().map { it::class.simpleName!! }
    }

    @Test
    fun snapshotIncludesTheOperandBeingTyped() {
        assertEquals(listOf("OpndCommand"), snapshotKinds("Command1", "Command2"))
        assertEquals(listOf("OpndCommand", "BinaryCommand", "OpndCommand"), snapshotKinds("Command1", "Command2", "CommandADD", "Command3"))
    }

    @Test
    fun snapshotDoesNotRepeatAnOperandAlreadyInHistory() {
        assertEquals(listOf("OpndCommand", "BinaryCommand"), snapshotKinds("Command1", "Command2", "CommandADD"))
        assertEquals(listOf("OpndCommand", "UnaryCommand"), snapshotKinds("Command9", "CommandSQR"))
    }

    @Test
    fun snapshotLeavesOutARecalledValue() {
        // After a recall the engine is not recording and no operand was added to the history.
        assertEquals(emptyList<String>(), snapshotKinds("Command5", "CommandSTORE", "CommandCLEAR", "CommandRECALL"))
    }
}
