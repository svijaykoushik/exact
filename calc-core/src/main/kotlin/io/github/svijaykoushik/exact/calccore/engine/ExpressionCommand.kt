// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/ExpressionCommand.cpp, src/CalcManager/ExpressionCommand.h, src/CalcManager/ExpressionCommandInterface.h

package io.github.svijaykoushik.exact.calccore.engine

/** `CalculationManager::CommandType`. */
internal enum class CommandType { UnaryCommand, BinaryCommand, OperandCommand, Parentheses }

/** `IExpressionCommand`. */
internal sealed interface ExpressionCommand {
    val commandType: CommandType
    fun accept(visitor: SerializeCommandVisitor)
}

/** `ISerializeCommandVisitor`. */
internal interface SerializeCommandVisitor {
    fun visit(opndCmd: OpndCommand)
    fun visit(unaryCmd: UnaryCommand)
    fun visit(binaryCmd: BinaryCommand)
    fun visit(paraCmd: Parentheses)
}

/** `CParentheses`. */
internal class Parentheses(val command: Int) : ExpressionCommand {
    override val commandType: CommandType get() = CommandType.Parentheses
    override fun accept(visitor: SerializeCommandVisitor) = visitor.visit(this)
}

/** `CUnaryCommand`: one or two command ids (an angle command and the function). */
internal class UnaryCommand private constructor(var commands: MutableList<Int>) : ExpressionCommand {
    constructor(command: Int) : this(mutableListOf(command))
    constructor(command1: Int, command2: Int) : this(mutableListOf(command1, command2))

    override val commandType: CommandType get() = CommandType.UnaryCommand

    fun setCommand(command: Int) {
        commands.clear()
        commands.add(command)
    }

    fun setCommands(command1: Int, command2: Int) {
        commands.clear()
        commands.add(command1)
        commands.add(command2)
    }

    override fun accept(visitor: SerializeCommandVisitor) = visitor.visit(this)
}

/** `CBinaryCommand`. */
internal class BinaryCommand(var command: Int) : ExpressionCommand {
    override val commandType: CommandType get() = CommandType.BinaryCommand
    override fun accept(visitor: SerializeCommandVisitor) = visitor.visit(this)
}

/** `COpndCommand`: an operand as the commands that typed it. */
internal class OpndCommand(
    var commands: MutableList<Int>,
    private var negative: Boolean,
    private var decimal: Boolean,
    private var sciFmt: Boolean,
) : ExpressionCommand {
    private var initialized = false
    private var token = ""
    private var value: Rational = Rational()

    override val commandType: CommandType get() = CommandType.OperandCommand

    fun initialize(rat: Rational) {
        value = rat
        initialized = true
    }

    fun appendCommand(command: Int) {
        if (sciFmt) {
            clearAllAndAppendCommand(command)
        } else {
            commands.add(command)
        }
        if (command == Idc.IDC_PNT) decimal = true
    }

    fun toggleSign() {
        for (opCode in commands) {
            if (opCode != Idc.IDC_0) {
                negative = !negative
                break
            }
        }
    }

    fun removeFromEnd() {
        if (sciFmt) {
            clearAllAndAppendCommand(Command.Command0)
        } else {
            val nCommands = commands.size
            if (nCommands == 1) {
                clearAllAndAppendCommand(Command.Command0)
            } else {
                val opCode = commands[nCommands - 1]
                if (opCode == Idc.IDC_PNT) decimal = false
                commands.removeAt(nCommands - 1)
            }
        }
    }

    fun isNegative(): Boolean = negative
    fun isSciFmt(): Boolean = sciFmt
    fun isDecimalPresent(): Boolean = decimal

    private fun clearAllAndAppendCommand(command: Int) {
        commands.clear()
        commands.add(command)
        sciFmt = false
        negative = false
        decimal = false
    }

    fun getToken(decimalSymbol: Char): String {
        val sb = StringBuilder()
        val nCommands = commands.size
        for (i in 0 until nCommands) {
            val opCode = commands[i]
            if (opCode == Idc.IDC_PNT) {
                sb.append(decimalSymbol)
            } else if (opCode == Idc.IDC_EXP) {
                sb.append(CH_EXP)
                val nextOpCode = commands[i + 1] // upstream: m_commands->at(i + 1), which throws when out of range
                if (nextOpCode != Idc.IDC_SIGN) sb.append(CH_PLUS)
            } else if (opCode == Idc.IDC_SIGN) {
                sb.append(CH_NEGATE)
            } else {
                sb.append(opCode - Idc.IDC_0)
            }
        }
        token = sb.toString()
        for (i in token.indices) {
            if (token[i] != '0') {
                // upstream: erase(0, i - 1) with an unsigned count, which is everything when i is 0
                val count = if (token[i] == decimalSymbol) (if (i == 0) token.length else i - 1) else i
                token = token.substring(minOf(count, token.length))
                if (negative) token = CH_NEGATE.toString() + token
                return token
            }
        }
        token = "0"
        return token
    }

    /** `GetString`: the operand's value as text, or empty when it was never initialized. */
    fun getString(math: RationalArithmetic, radix: Int, precision: Int): String =
        if (initialized) math.toString(value, radix, io.github.svijaykoushik.exact.calccore.ratpack.NumberFormat.Float, precision) else ""

    override fun accept(visitor: SerializeCommandVisitor) = visitor.visit(this)

    private companion object {
        const val CH_NEGATE = '-'
        const val CH_EXP = 'e'
        const val CH_PLUS = '+'
    }
}
