// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CalculatorHistory.cpp, src/CalcManager/CalculatorHistory.h

package io.github.svijaykoushik.exact.calccore.engine

/**
 * `HISTORYITEM` (with its `HISTORYITEMVECTOR`): one finished calculation. [tokens] are the expression's texts with the
 * index of the command each stands for (-1 for none), [commands] the expression commands, [expression] the token texts
 * joined by single spaces and [result] the result text.
 */
internal class HistoryItem(
    val tokens: List<Pair<String, Int>>,
    val commands: List<ExpressionCommand>,
    val expression: String,
    val result: String,
)

/**
 * `CalculatorHistory`: a list of at most [maxHistorySize] history items, oldest first. Adding to a full list drops the
 * oldest item.
 */
internal class CalculatorHistory(val maxHistorySize: Int) : HistoryDisplay {
    private val historyItems = ArrayList<HistoryItem>()

    /** Adds the finished calculation and returns the index of the new item. The lists are copied: the engine reuses its own. */
    override fun addToHistory(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>, result: String): Int {
        val copiedTokens = tokens.toList()
        val item = HistoryItem(copiedTokens, commands.toList(), generatedExpression(copiedTokens), result)
        return addItem(item)
    }

    /** Adds [item] and returns its index; a full list drops its oldest item first. */
    fun addItem(item: HistoryItem): Int {
        if (historyItems.size >= maxHistorySize) historyItems.removeAt(0)
        historyItems.add(item)
        return historyItems.size - 1
    }

    /** Removes item [index]; false when there is none. */
    fun removeItem(index: Int): Boolean {
        if (index < 0 || index >= historyItems.size) return false
        historyItems.removeAt(index)
        return true
    }

    fun getHistory(): List<HistoryItem> = historyItems.toList()

    /** Throws [IndexOutOfBoundsException] when there is no item [index] (upstream asserts and throws `out_of_range`). */
    fun getHistoryItem(index: Int): HistoryItem = historyItems[index]

    fun clearHistory() = historyItems.clear()

    private fun generatedExpression(tokens: List<Pair<String, Int>>): String = tokens.joinToString(" ") { it.first }
}
