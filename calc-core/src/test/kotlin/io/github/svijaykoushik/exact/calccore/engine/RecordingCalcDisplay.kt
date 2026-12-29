package io.github.svijaykoushik.exact.calccore.engine

/**
 * A [CalcDisplay] that records what the oracle driver records: the last primary text and error flag, the expression
 * as its tokens joined, and the callback counts since the last [resetCounts].
 */
internal class RecordingCalcDisplay : CalcDisplay {
    var primary: String = ""
    var error: Boolean = false
    var expression: String = ""
    var lastCommands: List<ExpressionCommand> = emptyList()
    var maxDigits = 0
    var binaryOperator = 0
    var input = 0
    var noRightParen = 0
    var parens = 0
    val historyItems = mutableListOf<Int>()
    val memoryChanged = mutableListOf<Int>()
    var memory: List<String> = emptyList()
    var memoryListCalls = 0

    fun resetCounts() {
        historyItems.clear()
        memoryChanged.clear()
        memoryListCalls = 0
        maxDigits = 0
        binaryOperator = 0
        input = 0
        noRightParen = 0
        parens = 0
    }

    /** The counts in the vector files' `callbacks` column format. */
    fun callbacks(): String = "maxdigits=$maxDigits binop=$binaryOperator input=$input norparen=$noRightParen parens=$parens"

    override fun setPrimaryDisplay(text: String, isError: Boolean) {
        primary = text
        error = isError
    }

    override fun setIsInError(isInError: Boolean) {
        error = isInError
    }

    override fun setExpressionDisplay(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>) {
        expression = tokens.joinToString("") { it.first }
        lastCommands = commands.toList()
    }

    override fun setParenthesisNumber(count: Int) {
        parens = count
    }

    override fun onNoRightParenAdded() {
        noRightParen++
    }

    override fun maxDigitsReached() {
        maxDigits++
    }

    override fun binaryOperatorReceived() {
        binaryOperator++
    }

    override fun onHistoryItemAdded(addedItemIndex: Int) {
        historyItems.add(addedItemIndex)
    }

    override fun setMemorizedNumbers(memorizedNumbers: List<String>) {
        memory = memorizedNumbers.toList()
        memoryListCalls++
    }

    override fun memoryItemChanged(indexOfMemory: Int) {
        memoryChanged.add(indexOfMemory)
    }

    override fun inputChanged() {
        input++
    }
}
