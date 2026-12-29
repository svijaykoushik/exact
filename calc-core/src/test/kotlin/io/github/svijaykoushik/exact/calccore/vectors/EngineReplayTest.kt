package io.github.svijaykoushik.exact.calccore.vectors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests of the replay harness itself, with fake engines. */
class EngineReplayTest {
    private fun prefix(seq: Int, k: Int, commands: List<String>, primary: String) =
        Vector("engine/basic/$seq/$k", "basic", commands, primary, "", false, "oracle x", "input=$k")

    private val vectors = listOf(
        prefix(1, 1, listOf("Command1"), "1"),
        prefix(1, 2, listOf("Command1", "Command2"), "12"),
        prefix(1, 3, listOf("Command1", "Command2", "Command3"), "123"),
        prefix(2, 1, listOf("Command4"), "4"),
    )

    @Test
    fun reportsOnlyTheShortestFailingPrefixOfEachSequence() {
        // Wrong from the second key on: prefixes 2 and 3 of sequence 1 differ, sequence 2 is fine.
        val engine = VectorEngine { _, commands ->
            val shown = when {
                commands.size >= 2 -> "X"
                else -> commands.last().removePrefix("Command")
            }
            VectorResult(shown, "", false, "input=${commands.size}")
        }
        val report = EngineReplay.replay(vectors, engine)
        assertFalse(report.ok)
        assertEquals(2, report.failingVectors)
        assertEquals(1, report.firstFailures.size)
        assertTrue(report.firstFailures.single(), "engine/basic/1/2" in report.firstFailures.single())
    }

    @Test
    fun callbackCountsAreComparedExactly() {
        val engine = VectorEngine { _, commands -> VectorResult(commands.joinToString("") { it.removePrefix("Command") }, "", false, "input=0") }
        val report = EngineReplay.replay(vectors, engine)
        assertEquals(vectors.size, report.failingVectors)
        assertTrue(report.mismatches.all { it.field == "callbacks" })
    }

    @Test
    fun anExactEngineIsAccepted() {
        val engine = VectorEngine { _, commands ->
            VectorResult(commands.joinToString("") { it.removePrefix("Command") }, "", false, "input=${commands.size}")
        }
        assertTrue(EngineReplay.replay(vectors, engine).ok)
    }

    @Test
    fun prefixIdsSplit() {
        assertEquals("engine/basic/12" to 5, EngineReplay.splitPrefixId("engine/basic/12/5"))
        assertEquals("oracle/x/1" to 0, EngineReplay.splitPrefixId("oracle/x/1"))
    }
}
