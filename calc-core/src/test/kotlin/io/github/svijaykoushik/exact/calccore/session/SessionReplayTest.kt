package io.github.svijaykoushik.exact.calccore.session

import io.github.svijaykoushik.exact.calccore.engine.Command
import io.github.svijaykoushik.exact.calccore.engine.RandomSource
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import io.github.svijaykoushik.exact.calccore.vectors.Vector
import io.github.svijaykoushik.exact.calccore.vectors.VectorFile
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Replays testdata/session-vectors.tsv (see tools/oracle/gen_session.py) through [CalculatorSession] by key: the display text, expression, error flag, memory list
 * and history must equal the oracle's, exactly. A vector is not compared (and is counted by reason) when it uses a
 * command that is not a standard or scientific key, a manager operation the session does not offer, or when it
 * presses a key while the calculator is in error, where the Microsoft view model clears the error first (and drops
 * the key unless it is a digit or the decimal point) and the bare engine does not; SessionTest covers that.
 */
abstract class SessionReplayBase(private val file: String, private val minimumCompared: Int, private val part: Int = 0, private val parts: Int = 1) {
    private val table = TestVectors.commandTable()
    private val ops = TestVectors.operationTable()
    private val keyById: Map<Int, Key> = Key.values().groupBy { it.command }.mapValues { it.value.first() }

    private class Skip(val reason: String) : Exception(reason, null, false, false)

    private fun settings(): LocalizationSettings {
        val s = TestVectors.separators(file) ?: return LocalizationSettings()
        return LocalizationSettings(LocaleData(decimalSeparator = s.decimal, groupSeparator = s.thousand, grouping = s.grouping))
    }

    private fun run(vector: Vector): CalculatorSession {
        val mode = when (vector.mode) {
            "scientific" -> SessionMode.Scientific
            "programmer" -> SessionMode.Programmer
            else -> SessionMode.Standard
        }
        val session = CalculatorSession(settings(), mode, RandomSource { 0.5 })
        for ((position, name) in vector.commands.withIndex()) {
            // The session's own start is the mode command and the radix selection the vectors begin with.
            if (position < 2 && (name == "ModeBasic" || name == "SetRadixDecimal")) continue
            val id = table[name]
            if (id != null) {
                when (name) {
                    "ModeBasic" -> session.setMode(SessionMode.Standard)
                    "ModeScientific" -> session.setMode(SessionMode.Scientific)
                    "CommandHex" -> programmerOperation(session) { session.setRadix(Radix.Hexadecimal) }
                    "CommandDec" -> programmerOperation(session) { session.setRadix(Radix.Decimal) }
                    "CommandOct" -> programmerOperation(session) { session.setRadix(Radix.Octal) }
                    "CommandBin" -> programmerOperation(session) { session.setRadix(Radix.Binary) }
                    "CommandQword" -> programmerOperation(session) { session.setWordSize(WordSize.QWord) }
                    "CommandDword" -> programmerOperation(session) { session.setWordSize(WordSize.DWord) }
                    "CommandWord" -> programmerOperation(session) { session.setWordSize(WordSize.Word) }
                    "CommandByte" -> programmerOperation(session) { session.setWordSize(WordSize.Byte) }
                    else -> if (id in Command.CommandBINEDITSTART..Command.CommandBINEDITEND) {
                        // The engine records a pending operator in the expression even when the bit is outside the word; the
                        // Microsoft app has no toggle for such a bit, and the session ignores the call.
                        val bit = id - Command.CommandBINEDITSTART
                        if (bit >= session.state.wordSize.bits) throw Skip("bit outside the word")
                        programmerOperation(session) { session.toggleBit(bit) }
                    } else {
                        val key = keyById[id] ?: throw Skip("not a key: $name")
                        if (session.state.isError) throw Skip("key after error")
                        if (key in Key.decimalDigits || key in Key.hexLetters) {
                            if (key !in session.state.enabledDigits) throw Skip("digit the radix does not allow")
                        }
                        session.press(key)
                    }
                }
                continue
            }
            val op = VectorFile.parseOperation(name, ops) ?: throw IllegalArgumentException("unknown command '$name'")
            val i = op.argument ?: 0
            when (op.name) {
                "MemorizeNumber" -> session.memorize()
                "MemorizedNumberLoad" -> session.memoryLoad(i)
                "MemorizedNumberAdd" -> session.memoryAdd(i)
                "MemorizedNumberSubtract" -> session.memorySubtract(i)
                "MemorizedNumberClear" -> session.memoryClear(i)
                "MemorizedNumberClearAll" -> session.memoryClearAll()
                "RemoveHistoryItem" -> session.deleteHistory(session.state.history.size - 1 - i)
                "ClearHistory" -> session.clearHistory()
                else -> throw Skip("operation ${op.name}")
            }
        }
        return session
    }

    /** The radix, word and bit operations: in an error the view model clears the error first (and the bare engine does not), so those vectors are not compared. */
    private fun programmerOperation(session: CalculatorSession, operation: () -> Unit) {
        if (session.state.isError) throw Skip("operation after error")
        operation()
    }

    /** The radix renderings and bits of the oracle: hex, decimal, octal, grouped binary, ungrouped binary. */
    private fun programmerProblems(st: CalculatorState, oracle: List<String>): List<String> {
        val problems = ArrayList<String>()
        val raw = oracle[4]
        val expected = if (oracle[0].isEmpty()) listOf(st.primaryText, st.primaryText, st.primaryText, st.primaryText) else {
            val grouped = oracle[3]
            val pad = if (grouped.isEmpty() || grouped == "0") 0 else (4 - grouped.count { it != ' ' } % 4) % 4
            listOf(oracle[0], oracle[1], oracle[2], "0".repeat(pad) + grouped)
        }
        val r = st.radixRenderings
        val actual = listOf(r.hexadecimal, r.decimal, r.octal, r.binary)
        if (actual != expected) problems += "renderings $actual != $expected"
        val bits = List(st.wordSize.bits) { i -> raw.getOrNull(raw.length - 1 - i) == '1' }
        if (raw.length > st.wordSize.bits) problems += "binary text '$raw' is longer than the ${st.wordSize.bits}-bit word"
        if (st.bits != bits) problems += "bits differ for '$raw'"
        return problems
    }

    @Test
    fun replay() {
        val exclusions = TestVectors.replayExclusions()
        val skipped = sortedMapOf<String, Int>()
        val failures = ArrayList<String>()
        var compared = 0
        for ((index, v) in TestVectors.load(file).withIndex()) {
            if (index % parts != part || v.id in exclusions) continue
            val s = try {
                run(v)
            } catch (e: Skip) {
                skipped.merge(e.reason, 1, Int::plus)
                continue
            }
            compared++
            val st = s.state
            val problems = ArrayList<String>()
            if (st.primaryText != v.primary) problems += "primary '${st.primaryText}' != '${v.primary}'"
            if (v.expression != null && st.expressionText != v.expression) problems += "expression '${st.expressionText}' != '${v.expression}'"
            if (v.error != null && st.isError != v.error) problems += "error ${st.isError} != ${v.error}"
            val state = v.state
            if (state != null) {
                val sections = state.split("\u241D")
                val memory = sections[0].removePrefix("memory=").let { if (it.isEmpty()) emptyList() else it.split("\u241E") }
                val history = sections[1].removePrefix("history=").let {
                    if (it.isEmpty()) emptyList() else it.split("\u241E").map { item -> item.split("\u241F").let { p -> HistoryEntry(p[0], p[1]) } }
                }
                // MemorizedNumberClear reports no list upstream (the view removes the item itself), so the oracle's last list is stale.
                if (v.commands.none { it.startsWith("MemorizedNumberClear:") } && st.memory != memory) problems += "memory ${st.memory} != $memory"
                if (st.history != history.reversed()) problems += "history ${st.history} != ${history.reversed()}"
                val radix = sections.firstOrNull { it.startsWith("radix=") }
                if (radix != null && v.error != true) problems += programmerProblems(st, radix.removePrefix("radix=").split("\u241E"))
            }
            if (problems.isNotEmpty()) failures += "${v.id} [${v.commands.joinToString(" ")}]: ${problems.joinToString("; ")}"
        }
        println("session replay $file: compared=$compared skipped=$skipped")
        assertTrue("$file: ${failures.size} of $compared differ:\n" + failures.take(10).joinToString("\n"), failures.isEmpty())
        assertTrue("$file: only $compared vectors compared, skipped $skipped", compared >= minimumCompared)
    }
}

class SessionVectorsReplayTest : SessionReplayBase("session-vectors.tsv", 2500)

// the programmer file is the slowest replay (the state holds four renderings of the value per key), so it runs as three parallel parts
class SessionProgrammerVectorsReplayTest : SessionReplayBase("session-programmer-vectors.tsv", 850, 0, 3)
class SessionProgrammerVectorsReplayTest2 : SessionReplayBase("session-programmer-vectors.tsv", 850, 1, 3)
class SessionProgrammerVectorsReplayTest3 : SessionReplayBase("session-programmer-vectors.tsv", 850, 2, 3)
