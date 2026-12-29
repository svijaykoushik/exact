// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CalculatorHistory.cpp (the behaviour tested here)

package io.github.svijaykoushik.exact.calccore.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CalculatorHistoryTest {
    private fun add(h: CalculatorHistory, text: String, result: String) =
        h.addToHistory(listOf(text to 0, " + " to -1, "1" to 1), listOf(BinaryCommand(93)), result)

    @Test
    fun addedItemHoldsTokensCommandsExpressionAndResult() {
        val h = CalculatorHistory(20)
        val index = add(h, "2", "3")
        assertEquals(0, index)
        val item = h.getHistoryItem(0)
        assertEquals(listOf("2" to 0, " + " to -1, "1" to 1), item.tokens)
        assertEquals("2  +  1", item.expression) // token texts joined by single spaces; the operator token has its own
        assertEquals("3", item.result)
        assertEquals(1, item.commands.size)
    }

    @Test
    fun indexesGrowAndAFullListDropsTheOldestItem() {
        val h = CalculatorHistory(3)
        assertEquals(listOf(0, 1, 2), (1..3).map { add(h, "$it", "r$it") })
        assertEquals(2, add(h, "4", "r4")) // full: the oldest is dropped and the new item is last
        assertEquals(listOf("r2", "r3", "r4"), h.getHistory().map { it.result })
        assertEquals(3, h.maxHistorySize)
    }

    @Test
    fun removeReturnsWhetherThereWasAnItem() {
        val h = CalculatorHistory(20)
        for (i in 1..3) add(h, "$i", "r$i")
        assertTrue(h.removeItem(1))
        assertEquals(listOf("r1", "r3"), h.getHistory().map { it.result })
        assertFalse(h.removeItem(5))
        assertFalse(h.removeItem(-1))
        assertEquals(2, h.getHistory().size)
    }

    @Test
    fun clearEmptiesTheList() {
        val h = CalculatorHistory(20)
        add(h, "1", "r")
        h.clearHistory()
        assertEquals(emptyList<HistoryItem>(), h.getHistory())
    }

    @Test
    fun readingAMissingItemThrows() {
        val h = CalculatorHistory(20)
        try {
            h.getHistoryItem(0)
            fail("expected IndexOutOfBoundsException")
        } catch (e: IndexOutOfBoundsException) {
            // expected
        }
    }

    @Test
    fun addItemAddsAnExistingItem() {
        val h = CalculatorHistory(20)
        add(h, "1", "r")
        val item = h.getHistoryItem(0)
        assertEquals(1, h.addItem(item))
        assertSame(item, h.getHistoryItem(1))
    }

    @Test
    fun theListsGivenAreCopied() {
        val tokens = mutableListOf("1" to 0)
        val commands = mutableListOf<ExpressionCommand>(BinaryCommand(93))
        val h = CalculatorHistory(20)
        h.addToHistory(tokens, commands, "r")
        tokens.add("x" to 1)
        commands.clear()
        assertEquals(1, h.getHistoryItem(0).tokens.size)
        assertEquals(1, h.getHistoryItem(0).commands.size)
    }
}
