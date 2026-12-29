package io.github.svijaykoushik.exact.calccore.engine

/**
 * The manager state of the vector files' `state` column, in the format `tools/oracle/driver.cpp` prints: sections
 * separated by U+241D, items by U+241E, parts of a history item by U+241F:
 * `memory=` the last list reported by setMemorizedNumbers, `history=` expression, result and serialized commands of each
 * item of the current list, `added=` and `memchanged=` the indexes reported, `memlist=` the number of lists reported.
 */
internal object ManagerState {
    private const val SECTION = "\u241D"
    private const val ITEM = "\u241E"
    private const val PART = "\u241F"

    fun format(manager: CalculatorManager, display: RecordingCalcDisplay): String {
        val history = manager.getHistoryItems().joinToString(ITEM) { item ->
            listOf(item.expression, item.result, serialize(item.commands)).joinToString(PART)
        }
        return listOf(
            "memory=" + display.memory.joinToString(ITEM),
            "history=$history",
            "added=" + display.historyItems.joinToString(","),
            "memchanged=" + display.memoryChanged.joinToString(","),
            "memlist=" + display.memoryListCalls,
        ).joinToString(SECTION)
    }

    /** One token per command: `N:<neg><sci><dec>:ids` operand, `U:ids` unary, `B:id` binary, `P:id` parenthesis. */
    fun serialize(commands: List<ExpressionCommand>): String {
        val out = ArrayList<String>()
        val visitor = object : SerializeCommandVisitor {
            override fun visit(opndCmd: OpndCommand) {
                val flags = (if (opndCmd.isNegative()) "1" else "0") + (if (opndCmd.isSciFmt()) "1" else "0") +
                    (if (opndCmd.isDecimalPresent()) "1" else "0")
                out += "N:$flags:" + opndCmd.commands.joinToString(",")
            }

            override fun visit(unaryCmd: UnaryCommand) {
                out += "U:" + unaryCmd.commands.joinToString(",")
            }

            override fun visit(binaryCmd: BinaryCommand) {
                out += "B:" + binaryCmd.command
            }

            override fun visit(paraCmd: Parentheses) {
                out += "P:" + paraCmd.command
            }
        }
        for (c in commands) c.accept(visitor)
        return out.joinToString(" ")
    }
}
