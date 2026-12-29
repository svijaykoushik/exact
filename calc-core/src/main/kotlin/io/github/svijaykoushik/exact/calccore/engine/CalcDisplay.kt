// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Header Files/ICalcDisplay.h, src/CalcManager/Header Files/IHistoryDisplay.h

package io.github.svijaykoushik.exact.calccore.engine

/**
 * `ICalcDisplay`: what the engine tells its user interface. Tokens are `(text, command index)` pairs, the
 * command index being -1 for a token that has no command. The lists are the engine's live ones: copy what you keep.
 */
internal interface CalcDisplay {
    fun setPrimaryDisplay(text: String, isError: Boolean)
    fun setIsInError(isInError: Boolean)
    fun setExpressionDisplay(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>)
    fun setParenthesisNumber(count: Int)
    fun onNoRightParenAdded()
    fun maxDigitsReached()
    fun binaryOperatorReceived()
    fun onHistoryItemAdded(addedItemIndex: Int)
    fun setMemorizedNumbers(memorizedNumbers: List<String>)
    fun memoryItemChanged(indexOfMemory: Int)
    fun inputChanged()
}

/** `IHistoryDisplay`: receives each completed equation. */
internal interface HistoryDisplay {
    /** Returns the index of the added history item. */
    fun addToHistory(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>, result: String): Int
}
