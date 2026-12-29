// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/History.cpp, src/CalcManager/Header Files/History.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.AngleType
import io.github.svijaykoushik.exact.calccore.ratpack.CalcException

internal const val MAXPRECDEPTH: Int = 25

/** `E_BOUNDS`, which `Truncate` throws. */
internal const val E_BOUNDS: Int = 0x8000000B.toInt()

private const val ASCII_0 = 48

/** `CHistoryCollector`: builds the expression shown above the result, as tokens and the commands behind them. */
internal class HistoryCollector(
    private var calcDisplay: CalcDisplay?,
    private var historyDisplay: HistoryDisplay?,
    private var decimalSymbol: Char,
    private val text: EngineText,
) {
    private var lastOpStartIndex = -1 // index of the beginning of the last operand added to the history
    private var lastBinOpStartIndex = -1 // index of the beginning of the last binary operator added to the history
    private val operandIndices = IntArray(MAXPRECDEPTH) // stack of the operand's beginning for each '('
    private var curOperandIndex = 0
    private var lastOpndBrace = false // the last operand in history is already braced
    private var tokens: MutableList<Pair<String, Int>>? = null
    private var commands: MutableList<ExpressionCommand>? = null

    init {
        reinitHistory()
    }

    private fun reinitHistory() {
        lastOpStartIndex = -1
        lastBinOpStartIndex = -1
        curOperandIndex = 0
        lastOpndBrace = false
        tokens?.clear()
        commands?.clear()
    }

    fun addOpndToHistory(numStr: String, rat: Rational, repetition: Boolean = false) {
        val commandEnd = addCommand(getOperandCommandsFromString(numStr, rat))
        lastOpStartIndex = ichAddSzToEquationSz(numStr, commandEnd)
        if (repetition) setExpressionDisplay()
        lastOpndBrace = false
        lastBinOpStartIndex = -1
    }

    fun removeLastOpndFromHistory() {
        truncateEquationSzFromIch(lastOpStartIndex)
        setExpressionDisplay()
        lastOpStartIndex = -1
        // This will not restore lastBinOpStartIndex, as it isn't possible to remove that also later
    }

    fun addBinOpToHistory(opCode: Int, isIntegerMode: Boolean, noRepetition: Boolean = true) {
        val commandEnd = addCommand(BinaryCommand(opCode))
        lastBinOpStartIndex = ichAddSzToEquationSz(" ", -1)
        ichAddSzToEquationSz(text.opCodeToBinaryString(opCode, isIntegerMode), commandEnd)
        ichAddSzToEquationSz(" ", -1)
        if (noRepetition) setExpressionDisplay()
        lastOpStartIndex = -1
    }

    /**
     * Called when a binary operator such as the one of `1+2+` changes to another (`1+2*`). A precedence inversion
     * (`1*2*` to `1*2^`) gets explicit brackets so that the inversion is visible: `(1*2)^`.
     */
    fun changeLastBinOp(opCode: Int, precInvToHigher: Boolean, isIntegerMode: Boolean) {
        truncateEquationSzFromIch(lastBinOpStartIndex)
        if (precInvToHigher) enclosePrecInversionBrackets()
        addBinOpToHistory(opCode, isIntegerMode)
    }

    fun pushLastOpndStart(ichOpndStart: Int = -1) {
        val ich = if (ichOpndStart == -1) lastOpStartIndex else ichOpndStart
        if (curOperandIndex < operandIndices.size) operandIndices[curOperandIndex++] = ich
    }

    fun popLastOpndStart() {
        if (curOperandIndex > 0) lastOpStartIndex = operandIndices[--curOperandIndex]
    }

    fun addOpenBraceToHistory() {
        addCommand(Parentheses(Idc.IDC_OPENP))
        val ichOpndStart = ichAddSzToEquationSz(text.opCodeToString(Idc.IDC_OPENP), -1)
        pushLastOpndStart(ichOpndStart)
        setExpressionDisplay()
        lastBinOpStartIndex = -1
    }

    fun addCloseBraceToHistory() {
        addCommand(Parentheses(Idc.IDC_CLOSEP))
        ichAddSzToEquationSz(text.opCodeToString(Idc.IDC_CLOSEP), -1)
        setExpressionDisplay()
        popLastOpndStart()
        lastBinOpStartIndex = -1
        lastOpndBrace = true
    }

    fun enclosePrecInversionBrackets() {
        // Top of the operand starts index, or 0 if nothing is in the top
        val ichStart = if (curOperandIndex > 0) operandIndices[curOperandIndex - 1] else 0
        insertSzInEquationSz(text.opCodeToString(Idc.IDC_OPENP), -1, ichStart)
        ichAddSzToEquationSz(text.opCodeToString(Idc.IDC_CLOSEP), -1)
    }

    fun fOpndAddedToHistory(): Boolean = lastOpStartIndex != -1

    /**
     * Does the postfix to prefix translation of the input and adds the text to the history: doing `2 + 4 sqrt`
     * goes back in history and wraps 4 in `sqrt(4)`.
     */
    fun addUnaryOpToHistory(opCode: Int, inv: Boolean, angleType: AngleType) {
        val commandEnd: Int
        // When successfully applying a unary op, there should be an operand already.
        // A very special case of % which is a funny post op unary op.
        if (Idc.IDC_PERCENT == opCode) {
            commandEnd = addCommand(UnaryCommand(opCode))
            ichAddSzToEquationSz(text.opCodeToString(opCode), commandEnd)
        } else {
            val expressionCommand: ExpressionCommand
            if (Idc.IDC_SIGN == opCode) {
                expressionCommand = UnaryCommand(opCode)
            } else {
                val angleOpCode = when (angleType) {
                    AngleType.Degrees -> Command.CommandDEG
                    AngleType.Radians -> Command.CommandRAD
                    AngleType.Gradians -> Command.CommandGRAD
                }
                expressionCommand = when (opCode) {
                    Idc.IDC_SIN -> UnaryCommand(angleOpCode, if (inv) Command.CommandASIN else Idc.IDC_SIN)
                    Idc.IDC_COS -> UnaryCommand(angleOpCode, if (inv) Command.CommandACOS else Idc.IDC_COS)
                    Idc.IDC_TAN -> UnaryCommand(angleOpCode, if (inv) Command.CommandATAN else Idc.IDC_TAN)
                    Idc.IDC_SINH -> UnaryCommand(if (inv) Command.CommandASINH else Idc.IDC_SINH)
                    Idc.IDC_COSH -> UnaryCommand(if (inv) Command.CommandACOSH else Idc.IDC_COSH)
                    Idc.IDC_TANH -> UnaryCommand(if (inv) Command.CommandATANH else Idc.IDC_TANH)
                    Idc.IDC_SEC -> UnaryCommand(angleOpCode, if (inv) Command.CommandASEC else Idc.IDC_SEC)
                    Idc.IDC_CSC -> UnaryCommand(angleOpCode, if (inv) Command.CommandACSC else Idc.IDC_CSC)
                    Idc.IDC_COT -> UnaryCommand(angleOpCode, if (inv) Command.CommandACOT else Idc.IDC_COT)
                    Idc.IDC_SECH -> UnaryCommand(if (inv) Command.CommandASECH else Idc.IDC_SECH)
                    Idc.IDC_CSCH -> UnaryCommand(if (inv) Command.CommandACSCH else Idc.IDC_CSCH)
                    Idc.IDC_COTH -> UnaryCommand(if (inv) Command.CommandACOTH else Idc.IDC_COTH)
                    Idc.IDC_LN -> UnaryCommand(if (inv) Command.CommandPOWE else Idc.IDC_LN)
                    else -> UnaryCommand(opCode)
                }
            }
            commandEnd = addCommand(expressionCommand)
            var operandStr = text.opCodeToUnaryString(opCode, inv, angleType)
            // The operand is already covered in braces if lastOpndBrace: no need for additional braces around it
            if (!lastOpndBrace) operandStr += text.opCodeToString(Idc.IDC_OPENP)
            insertSzInEquationSz(operandStr, commandEnd, lastOpStartIndex)
            if (!lastOpndBrace) ichAddSzToEquationSz(text.opCodeToString(Idc.IDC_CLOSEP), -1)
        }
        setExpressionDisplay()
        lastOpndBrace = false
        // lastOpStartIndex remains the same as the last operand is just replaced by unaryop(lastopnd)
        lastBinOpStartIndex = -1
    }

    /** Called after `=` with the result: clears the running line and adds an element to the history of equations. */
    fun completeHistoryLine(numStr: String) {
        val history = historyDisplay
        if (history != null) {
            val addedItemIndex = history.addToHistory(tokens ?: emptyList(), commands ?: emptyList(), numStr)
            calcDisplay?.onHistoryItemAdded(addedItemIndex)
        }
        tokens = null
        commands = null
        reinitHistory()
    }

    fun completeEquation(numStr: String) {
        // Add only the '=' token and not the EQU command, because the EQU command breaks loading from history
        ichAddSzToEquationSz(text.opCodeToString(Idc.IDC_EQU), -1)
        setExpressionDisplay()
        completeHistoryLine(numStr)
    }

    fun clearHistoryLine(errStr: String) {
        if (errStr.isEmpty()) { // in case of error let the display stay as it is
            calcDisplay?.setExpressionDisplay(emptyList(), emptyList())
            reinitHistory()
        }
    }

    private fun ichAddSzToEquationSz(str: String, commandIndex: Int): Int {
        val list = tokens ?: mutableListOf<Pair<String, Int>>().also { tokens = it }
        list.add(Pair(str, commandIndex))
        return list.size - 1
    }

    private fun insertSzInEquationSz(str: String, commandIndex: Int, ich: Int) {
        tokens!!.add(ich, Pair(str, commandIndex))
    }

    /**
     * Chops off the current equation from the given token index. Upstream also tries to truncate the commands, but its
     * condition (`minIdx != -1 || curTokenId < minIdx`, with `minIdx` starting at -1) is never true, so it never does.
     */
    private fun truncateEquationSzFromIch(ich: Int) {
        val list = tokens!!
        // `ich` is unsigned upstream: -1 is out of range and Truncate throws E_BOUNDS
        if (ich < 0 || ich >= list.size) throw CalcException(E_BOUNDS)
        list.subList(ich, list.size).clear()
    }

    private fun setExpressionDisplay() {
        calcDisplay?.setExpressionDisplay(tokens ?: emptyList(), commands ?: emptyList())
    }

    fun addCommand(command: ExpressionCommand): Int {
        val list = commands ?: mutableListOf<ExpressionCommand>().also { commands = it }
        list.add(command)
        return list.size - 1
    }

    /** Updates the operands in the expression to the current radix. */
    fun updateHistoryExpression(math: RationalArithmetic, radix: Int, precision: Int) {
        val list = tokens ?: return
        for (i in list.indices) {
            val commandPosition = list[i].second
            if (commandPosition != -1) {
                val expCommand = commands!![commandPosition]
                if (expCommand is OpndCommand) {
                    val s = expCommand.getString(math, radix, precision)
                    list[i] = Pair(s, commandPosition)
                    expCommand.commands = getOperandCommandsFromString(s)
                }
            }
        }
        setExpressionDisplay()
    }

    fun setDecimalSymbol(symbol: Char) {
        decimalSymbol = symbol
    }

    /** The commands that type a number string. */
    private fun getOperandCommandsFromString(numStr: String): MutableList<Int> {
        val result = mutableListOf<Int>()
        val negative = numStr[0] == '-'
        for (i in (if (negative) 1 else 0) until numStr.length) {
            val c = numStr[i]
            if (c == decimalSymbol) {
                result.add(Idc.IDC_PNT)
            } else if (c == 'e') {
                result.add(Idc.IDC_EXP)
            } else if (c == '-') {
                result.add(Idc.IDC_SIGN)
            } else if (c == '+') {
                // Ignore.
            } else {
                result.add(c.code - ASCII_0 + Idc.IDC_0)
            }
        }
        // If the number is negative, append a sign command at the end.
        if (negative) result.add(Idc.IDC_SIGN)
        return result
    }

    fun getOperandCommandsFromString(numStr: String, rat: Rational): OpndCommand {
        val result = mutableListOf<Int>()
        val negative = numStr[0] == '-'
        var sciFmt = false
        var decimal = false
        for (i in (if (negative) 1 else 0) until numStr.length) {
            val c = numStr[i]
            if (c == decimalSymbol) {
                result.add(Idc.IDC_PNT)
                if (!sciFmt) decimal = true
            } else if (c == 'e') {
                result.add(Idc.IDC_EXP)
                sciFmt = true
            } else if (c == '-') {
                result.add(Idc.IDC_SIGN)
            } else if (c == '+') {
                // Ignore.
            } else {
                result.add(c.code - ASCII_0 + Idc.IDC_0)
            }
        }
        val operandCommand = OpndCommand(result, negative, decimal, sciFmt)
        operandCommand.initialize(rat)
        return operandCommand
    }

    fun getCommands(): List<ExpressionCommand> = commands?.toList() ?: emptyList()
}
