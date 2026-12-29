package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import io.github.svijaykoushik.exact.calccore.vectors.VectorFile
import io.github.svijaykoushik.exact.calccore.vectors.VectorEngine
import io.github.svijaykoushik.exact.calccore.vectors.VectorResult

/**
 * Runs vectors through the Kotlin [CalculatorManager] the way `tools/oracle/driver.cpp` runs them through the Microsoft
 * one: a new manager per vector, a reset, then the mode command and the commands, with the callback counts taken from
 * the end of the reset.
 */
internal class ManagerVectorEngine(
    private val provider: ResourceProvider = DefaultResourceProvider,
    private val randomSource: RandomSource = RandomSource { 0.5 },
) : VectorEngine {
    private val table = TestVectors.commandTable()
    private val ops = TestVectors.operationTable()

    override fun run(mode: String, commands: List<String>): VectorResult {
        val display = RecordingCalcDisplay()
        val manager = CalculatorManager(display, provider, randomSource)
        manager.reset() // Reset reports the initial display through the callbacks
        display.resetCounts()
        val modeCommand = when (mode) {
            "basic" -> null
            "scientific" -> "ModeScientific"
            "programmer" -> "ModeProgrammer"
            else -> throw IllegalArgumentException("unknown mode '$mode'")
        }
        for (name in listOfNotNull(modeCommand) + commands) {
            val id = table[name]
            if (id != null) {
                manager.sendCommand(id)
                continue
            }
            val operation = VectorFile.parseOperation(name, ops) ?: throw IllegalArgumentException("unknown command '$name'")
            apply(manager, operation)
        }
        return VectorResult(display.primary, display.expression, display.error, display.callbacks(), ManagerState.format(manager, display))
    }

    /** The manager call of a `manager-ops.tsv` operation (see tools/oracle/driver.cpp, applyOp). */
    private fun apply(manager: CalculatorManager, operation: VectorFile.Operation) {
        val index = operation.argument ?: 0
        when (operation.name) {
            "MemorizeNumber" -> manager.memorizeNumber()
            "MemorizedNumberClearAll" -> manager.memorizedNumberClearAll()
            "MemorizedNumberLoad" -> manager.memorizedNumberLoad(index)
            "MemorizedNumberAdd" -> manager.memorizedNumberAdd(index)
            "MemorizedNumberSubtract" -> manager.memorizedNumberSubtract(index)
            "MemorizedNumberClear" -> manager.memorizedNumberClear(index)
            "RemoveHistoryItem" -> manager.removeHistoryItem(index)
            "ClearHistory" -> manager.clearHistory()
            "HistoryLoadMode" -> manager.setInHistoryItemLoadMode(index != 0)
            "SetRadixHex" -> manager.setRadix(RadixType.Hex)
            "SetRadixDecimal" -> manager.setRadix(RadixType.Decimal)
            "SetRadixOctal" -> manager.setRadix(RadixType.Octal)
            "SetRadixBinary" -> manager.setRadix(RadixType.Binary)
            "Reset" -> manager.reset()
            "ResetKeepMemory" -> manager.reset(false)
            else -> throw IllegalArgumentException("unknown operation '${operation.name}'")
        }
    }
}
