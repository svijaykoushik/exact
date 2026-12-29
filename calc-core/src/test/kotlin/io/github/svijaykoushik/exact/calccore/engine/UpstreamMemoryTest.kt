// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalculatorUnitTests/CalculatorManagerTest.cpp (CalculatorManagerTestMemory)

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The values `CalculatorManagerTestMemory` asserts, checked two ways: against the oracle's answers recorded in the
 * curated `memhist/curated/upstream-memory` vectors (so the oracle path agrees with Microsoft's own test), and by
 * running the same calls on the Kotlin manager.
 */
class UpstreamMemoryTest {
    private val vectors = TestVectors.load("memory-history.tsv").filter { it.id.startsWith("memhist/curated/upstream-memory/") }.associateBy { it.id.substringAfterLast('/').toInt() }

    private fun memoryOf(state: String) = state.split("\u241d")[0].removePrefix("memory=").split("\u241e").filter { it.isNotEmpty() }

    /** Upstream compares only as many items as the shorter list has. */
    private fun assertPrefixEquals(expected: List<String>, actual: List<String>) {
        val n = minOf(expected.size, actual.size)
        assertTrue("$actual", n > 0)
        assertEquals(expected.take(n), actual.take(n))
    }

    @Test
    fun theOracleAgreesWithTheValuesMicrosoftAsserts() {
        assertEquals("1", vectors.getValue(1).primary)
        assertEquals("1", vectors.getValue(2).primary)
        assertEquals("1", vectors.getValue(3).primary)
        assertEquals("2", vectors.getValue(4).primary)
        assertPrefixEquals(listOf("2", "1", "-1"), memoryOf(vectors.getValue(5).state!!))
        assertPrefixEquals(listOf("4", "3", "1"), memoryOf(vectors.getValue(6).state!!))
        assertPrefixEquals(listOf("2.5", "1.5", "-0.5"), memoryOf(vectors.getValue(7).state!!))
    }

    @Test
    fun theKotlinManagerGivesTheSameValues() {
        val engine = ManagerVectorEngine()
        for ((n, v) in vectors) {
            val r = engine.run(v.mode, v.commands)
            assertEquals("vector $n primary", v.primary, r.primary)
            assertEquals("vector $n state", v.state, r.state)
        }
    }

    @Test
    fun overTheLimitTheOldestNumbersAreDropped() {
        // Upstream stores 101 numbers (1, 11, 111, ...) and expects the list to keep 100.
        val display = RecordingCalcDisplay()
        val manager = CalculatorManager(display)
        manager.reset()
        val one = TestVectors.commandTable().getValue("Command1")
        repeat(101) {
            manager.sendCommand(one)
            manager.memorizeNumber()
        }
        assertEquals(100, display.memory.size)
    }
}
