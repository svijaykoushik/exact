// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.ViewModels/StandardCalculatorViewModel.cs, src/Calculator.ViewModels/HistoryViewModel.cs, src/Calculator.ViewModels/Common/CopyPasteManager.cs

package io.github.svijaykoushik.exact.calccore.session

import io.github.svijaykoushik.exact.calccore.engine.CalcDisplay
import io.github.svijaykoushik.exact.calccore.engine.CalculatorManager
import io.github.svijaykoushik.exact.calccore.engine.CalculatorMode
import io.github.svijaykoushik.exact.calccore.engine.Command
import io.github.svijaykoushik.exact.calccore.engine.CommandType
import io.github.svijaykoushik.exact.calccore.engine.BinaryCommand
import io.github.svijaykoushik.exact.calccore.engine.ExpressionCommand
import io.github.svijaykoushik.exact.calccore.engine.LocaleResourceProvider
import io.github.svijaykoushik.exact.calccore.engine.OpndCommand
import io.github.svijaykoushik.exact.calccore.engine.Parentheses
import io.github.svijaykoushik.exact.calccore.engine.RadixType
import io.github.svijaykoushik.exact.calccore.engine.RandomSource
import io.github.svijaykoushik.exact.calccore.engine.UnaryCommand
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.paste.BitLength
import io.github.svijaykoushik.exact.calccore.paste.CopyPasteValidator
import io.github.svijaykoushik.exact.calccore.paste.NumberBase
import io.github.svijaykoushik.exact.calccore.paste.ViewMode

/**
 * A standard, scientific or programmer calculator: the logic of Microsoft's `StandardCalculatorViewModel` and `HistoryViewModel`
 * for those three modes, over the engine, without any UI type. Every call is synchronous and returns the new state; the
 * class is not thread safe.
 *
 * Ported: the engine's display callbacks as state (localized), key handling (an error is cleared first and only digit
 * keys go on), paste (`OnPaste`, `MapCharacterToButtonId`, validation by [CopyPasteValidator]), the memory and history
 * handlers, history item selection (`SetHistoryExpressionDisplay`/`Recalculate`) and the mode change
 * (`SetCalculatorType`), and for programmer mode the radix and word size selection, bit flipping, the radix renderings
 * and the enabling of digit keys. Left out: narrator announcements and trace logging, the expression editing mode
 * (tapping a token), state save and restore, the always-on-top flags.
 */
class CalculatorSession internal constructor(
    private var settings: LocalizationSettings,
    mode: SessionMode,
    randomSource: RandomSource,
) {
    constructor(settings: LocalizationSettings = LocalizationSettings(), mode: SessionMode = SessionMode.Standard) :
        this(settings, mode, RandomSource { kotlin.random.Random.nextDouble() })

    private val sink = Sink()
    private val resourceProvider = LocaleResourceProvider(settings)
    private val manager = CalculatorManager(sink, resourceProvider, randomSource)
    private var mode = SessionMode.Standard
    private var exponentialFormat = false
    private var maxDigits = false
    private var memory: List<String> = emptyList()

    init {
        manager.reset()
        changeMode(mode)
    }

    /** The current state. */
    val state: CalculatorState get() = snapshot()

    /** The value for the clipboard: ASCII digits, the locale's decimal separator, no group separators. */
    fun copyValue(): String = state.copyText

    /**
     * `OnButtonPressed`: in an error only a digit key goes on, after the error is cleared. A digit the radix does not
     * allow (see [CalculatorState.enabledDigits]) is ignored with no change; Microsoft only disables its button.
     */
    fun press(key: Key): CalculatorState {
        if (isDigitKey(key) && key !in Key.digitsOf(currentRadix())) return snapshot()
        maxDigits = false
        if (sink.isError) {
            manager.sendCommand(Command.CommandCLEAR)
            if (!isRecoverable(key.command)) return snapshot()
        }
        when (key) {
            Key.Clear, Key.ClearEntry -> exponentialFormat = false
            Key.FToE -> exponentialFormat = !exponentialFormat
            else -> {}
        }
        manager.sendCommand(key.command)
        return snapshot()
    }

    /** Switches between the calculators (`SetCalculatorType`): memory is kept. */
    fun setMode(newMode: SessionMode): CalculatorState {
        changeMode(newMode)
        return snapshot()
    }

    /**
     * Replaces the active localization settings and refreshes initialized engines without resetting the current
     * calculation, memory, or history.
     */
    fun updateSettings(newSettings: LocalizationSettings): CalculatorState {
        settings = newSettings
        resourceProvider.settings = newSettings
        manager.settingsChanged()
        return snapshot()
    }

    // ---- programmer ----

    /** `SwitchProgrammerModeBase`: shows the value in [radix]; only in programmer mode. An error is cleared first. */
    fun setRadix(radix: Radix): CalculatorState {
        if (mode != SessionMode.Programmer) return snapshot()
        clearError()
        manager.setRadix(
            when (radix) {
                Radix.Hexadecimal -> RadixType.Hex
                Radix.Decimal -> RadixType.Decimal
                Radix.Octal -> RadixType.Octal
                Radix.Binary -> RadixType.Binary
            },
        )
        maxDigits = false
        return snapshot()
    }

    /**
     * Selects the word (QWORD, DWORD, WORD, BYTE); the value is truncated or sign-extended by the engine. Only in
     * programmer mode. The word commands are not recoverable, so in an error only the error is cleared, as for any key.
     */
    fun setWordSize(size: WordSize): CalculatorState {
        if (mode != SessionMode.Programmer) return snapshot()
        if (sink.isError) {
            manager.sendCommand(Command.CommandCLEAR)
            return snapshot()
        }
        manager.sendCommand(
            when (size) {
                WordSize.QWord -> Command.CommandQword
                WordSize.DWord -> Command.CommandDword
                WordSize.Word -> Command.CommandWord
                WordSize.Byte -> Command.CommandByte
            },
        )
        maxDigits = false
        return snapshot()
    }

    /**
     * Flips bit [index] (0 is the least significant) of the value, as the bit-edit command of the programmer panel does.
     * An index outside the word, or a call outside programmer mode, changes nothing. The bit-edit commands are
     * recoverable: in an error the error is cleared and the bit is flipped.
     */
    fun toggleBit(index: Int): CalculatorState {
        if (mode != SessionMode.Programmer || index < 0 || index >= wordBits()) return snapshot()
        clearError()
        maxDigits = false
        manager.sendCommand(Command.CommandBINEDITSTART + index)
        return snapshot()
    }

    // ---- paste ----

    /**
     * `OnPasteCommand` and `OnPaste`: the text is validated for the current mode; text that is not accepted shows the
     * error "Invalid input" on the display, as the Microsoft app does.
     */
    fun paste(text: String): PasteResult {
        maxDigits = false
        val validated = CopyPasteValidator.validatePasteExpression(text, viewMode(), pasteBase(), pasteBits(), settings)
        if (CopyPasteValidator.isErrorMessage(validated)) {
            manager.displayPasteError()
            return PasteResult(false, snapshot())
        }
        enter(validated)
        return PasteResult(true, snapshot())
    }

    private fun pasteBase(): NumberBase = if (mode == SessionMode.Programmer) numberBase(currentRadix()) else NumberBase.Unknown

    private fun pasteBits(): BitLength = if (mode == SessionMode.Programmer) bitLength(currentWord()) else BitLength.Unknown

    /** `OnPaste` without the validation of `GetStringToPaste`: the Microsoft tests call it directly. */
    internal fun pasteUnchecked(text: String): CalculatorState {
        maxDigits = false
        enter(text)
        return snapshot()
    }

    private class Mapped(val command: Int, val canSendNegate: Boolean)

    /** `MapCharacterToButtonId`: the command of a pasted character, or null. */
    private fun mapCharacter(ch: Char): Mapped? {
        var command: Int? = null
        var canNegate = false
        when (ch) {
            in '0'..'9' -> { command = Command.Command0 + (ch - '0'); canNegate = true }
            '*' -> command = Command.CommandMUL
            '+' -> command = Command.CommandADD
            '-' -> command = Command.CommandSUB
            '/' -> command = Command.CommandDIV
            '^' -> if (mode == SessionMode.Scientific) command = Command.CommandPWR
            '%' -> if (mode == SessionMode.Scientific) command = Command.CommandMOD
            '=' -> command = Command.CommandEQU
            '(' -> command = Command.CommandOPENP
            ')' -> command = Command.CommandCLOSEP
            'a', 'A' -> command = Command.CommandA
            'b', 'B' -> command = Command.CommandB
            'c', 'C' -> command = Command.CommandC
            'd', 'D' -> command = Command.CommandD
            'e', 'E' -> command = if (mode == SessionMode.Programmer) Command.CommandE else Command.CommandEXP
            'f', 'F' -> command = Command.CommandF
            else -> if (ch == settings.getDecimalSeparator()) command = Command.CommandPNT
        }
        if (command == null && settings.isLocalizedDigit(ch)) {
            command = Command.Command0 + (ch - settings.getDigitSymbolFromEnUsDigit('0'))
            canNegate = true
        }
        if (command == null) return null
        if (command == Command.Command0) canNegate = false
        return Mapped(command, canNegate)
    }

    /** The body of `OnPaste`: clear the entry, then send the commands of the characters with the negate handling. */
    private fun enter(pasted: String) {
        var isFirstLegalChar = true
        manager.sendCommand(Command.CommandCENTR)
        var sendNegate = false
        var isPreviousOperator = false
        val negateStack = ArrayList<Boolean>()

        var i = 0
        while (i < pasted.length) {
            var sendCommand = true
            val mapped = mapCharacter(pasted[i])
            if (mapped == null) {
                i++
                continue
            }
            val command = mapped.command
            var canSendNegate = mapped.canSendNegate

            if (isFirstLegalChar || isPreviousOperator) {
                isFirstLegalChar = false
                isPreviousOperator = false
                if (command == Command.CommandSUB) {
                    sendNegate = true
                    sendCommand = false
                }
                if (command == Command.CommandADD) sendCommand = false
            }

            when (command) {
                Command.CommandOPENP -> {
                    negateStack.add(sendNegate)
                    sendNegate = false
                }
                Command.CommandCLOSEP -> {
                    if (negateStack.isNotEmpty()) {
                        sendNegate = negateStack.removeAt(negateStack.size - 1)
                        canSendNegate = true
                    } else {
                        sendCommand = false
                    }
                }
                Command.CommandADD, Command.CommandSUB, Command.CommandMUL, Command.CommandDIV -> isPreviousOperator = true
                else -> {}
            }

            if (sendCommand) {
                manager.sendCommand(command)
                if (sendNegate) {
                    if (canSendNegate) manager.sendCommand(Command.CommandSIGN)
                    if (command != Command.Command0 && command != Command.CommandPNT) sendNegate = false
                }
            }

            if (command == Command.CommandEXP && i + 1 < pasted.length) {
                val next = mapCharacter(pasted[i + 1])
                if (next?.command == Command.CommandSUB) {
                    manager.sendCommand(Command.CommandSIGN)
                    i++
                } else if (next?.command == Command.CommandADD) {
                    i++
                }
            }
            i++
        }
    }

    // ---- memory ----

    /** `OnMemoryButtonPressed`: stores the displayed value at the front of the memory list. */
    fun memorize(): CalculatorState {
        manager.memorizeNumber()
        return snapshot()
    }

    /** `OnMemoryItemPressed`: recalls item [index]; ignored when there is none. */
    fun memoryLoad(index: Int): CalculatorState {
        if (index in memory.indices) manager.memorizedNumberLoad(index)
        return snapshot()
    }

    /** `OnMemoryAdd`: adds the displayed value to item [index]; with an empty memory it stores the value. */
    fun memoryAdd(index: Int): CalculatorState {
        if (memory.isEmpty() || index in memory.indices) manager.memorizedNumberAdd(index)
        return snapshot()
    }

    /** `OnMemorySubtract`: subtracts the displayed value from item [index]; with an empty memory it stores the negated value. */
    fun memorySubtract(index: Int): CalculatorState {
        if (memory.isEmpty() || index in memory.indices) manager.memorizedNumberSubtract(index)
        return snapshot()
    }

    /** `OnMemoryClear`: removes item [index]; ignored when there is none. */
    fun memoryClear(index: Int): CalculatorState {
        if (index in memory.indices) {
            manager.memorizedNumberClear(index)
            manager.setMemorizedNumbersString()
        }
        return snapshot()
    }

    /** `OnClearMemoryCommand`. */
    fun memoryClearAll(): CalculatorState {
        manager.memorizedNumberClearAll()
        return snapshot()
    }

    // ---- history ----

    /**
     * `SelectHistoryItem`: replays the item's commands (displays muted, as `SetHistoryExpressionDisplay` does) so the
     * calculation can go on, then shows the item's expression and result. [position] is the place in [CalculatorState.history].
     */
    fun selectHistory(position: Int): CalculatorState {
        if (mode == SessionMode.Programmer) return snapshot()
        val items = manager.getHistoryItems()
        val index = items.size - 1 - position
        if (position < 0 || index < 0) return snapshot()
        val item = items[index]
        val degreeMode = manager.getCurrentDegreeMode()

        manager.setInHistoryItemLoadMode(true)
        manager.reset(false)
        if (mode == SessionMode.Scientific) manager.sendCommand(Command.ModeScientific)
        if (exponentialFormat) manager.sendCommand(Command.CommandFE)
        manager.sendCommand(degreeMode)
        for (command in commandsOf(item.commands)) manager.sendCommand(command)
        manager.sendCommand(Command.CommandFE)
        manager.sendCommand(Command.CommandFE)
        manager.setInHistoryItemLoadMode(false)

        sink.expressionTokens = item.tokens.joinToString("") { it.first }
        sink.primary = item.result
        sink.isError = false
        maxDigits = false
        return snapshot()
    }

    /** `DeleteItem`: removes the history item at [position] of [CalculatorState.history]. */
    fun deleteHistory(position: Int): CalculatorState {
        if (mode == SessionMode.Programmer) return snapshot()
        val index = manager.getHistoryItems().size - 1 - position
        if (position >= 0 && index >= 0) manager.removeHistoryItem(index)
        return snapshot()
    }

    /** `OnClear` of the history list. */
    fun clearHistory(): CalculatorState {
        if (mode == SessionMode.Programmer) return snapshot() // the manager's current list is still the previous mode's
        manager.clearHistory()
        return snapshot()
    }

    // ---- internals ----

    private fun changeMode(newMode: SessionMode) {
        sink.isError = false
        mode = newMode
        manager.sendCommand(
            when (newMode) {
                SessionMode.Standard -> Command.ModeBasic
                SessionMode.Scientific -> Command.ModeScientific
                SessionMode.Programmer -> Command.ModeProgrammer
            },
        )
        manager.setRadix(RadixType.Decimal)
        maxDigits = false
    }

    private fun viewMode(): ViewMode = when (mode) {
        SessionMode.Standard -> ViewMode.Standard
        SessionMode.Scientific -> ViewMode.Scientific
        SessionMode.Programmer -> ViewMode.Programmer
    }

    private fun clearError() {
        if (sink.isError) manager.sendCommand(Command.CommandCLEAR)
    }

    private fun isDigitKey(key: Key): Boolean = key in Key.decimalDigits || key in Key.hexLetters

    private fun currentRadix(): Radix = if (mode != SessionMode.Programmer) Radix.Decimal else when (manager.getCurrentRadix()) {
        16 -> Radix.Hexadecimal
        8 -> Radix.Octal
        2 -> Radix.Binary
        else -> Radix.Decimal
    }

    private fun wordBits(): Int = manager.getWordBitWidth().takeIf { it > 0 } ?: 64

    private fun currentWord(): WordSize = WordSize.values().firstOrNull { it.bits == wordBits() } ?: WordSize.QWord

    private fun numberBase(radix: Radix): NumberBase = when (radix) {
        Radix.Hexadecimal -> NumberBase.Hex
        Radix.Decimal -> NumberBase.Dec
        Radix.Octal -> NumberBase.Oct
        Radix.Binary -> NumberBase.Bin
    }

    private fun bitLength(word: WordSize): BitLength = when (word) {
        WordSize.QWord -> BitLength.QWord
        WordSize.DWord -> BitLength.DWord
        WordSize.Word -> BitLength.Word
        WordSize.Byte -> BitLength.Byte
    }

    /** `IsRecoverableCommand`: the digits, the decimal point and A to F (the bit-edit commands are [toggleBit], which clears the error itself). */
    private fun isRecoverable(command: Int): Boolean =
        command in Command.Command0..Command.Command9 || command == Command.CommandPNT || command in Command.CommandA..Command.CommandF

    /** `GetCommandsFromExpressionCommands`. */
    private fun commandsOf(expression: List<ExpressionCommand>): List<Int> {
        val result = ArrayList<Int>()
        for (c in expression) {
            when (c.commandType) {
                CommandType.UnaryCommand -> result.addAll((c as UnaryCommand).commands)
                CommandType.BinaryCommand -> result.add((c as BinaryCommand).command)
                CommandType.Parentheses -> result.add((c as Parentheses).command)
                CommandType.OperandCommand -> {
                    val operand = c as OpndCommand
                    var needSign = operand.isNegative()
                    for (code in operand.commands) {
                        result.add(code)
                        if (needSign && code != Command.Command0) {
                            result.add(Command.CommandSIGN)
                            needSign = false
                        }
                    }
                }
            }
        }
        return result
    }

    private fun snapshot(): CalculatorState {
        val modeHistory = if (mode == SessionMode.Programmer) emptyList() else manager.getHistoryItems()
        val history = ArrayList<HistoryEntry>(modeHistory.size)
        for (i in modeHistory.indices.reversed()) {
            val item = modeHistory[i]
            history.add(HistoryEntry(settings.localizeDisplayValue(item.expression), settings.localizeDisplayValue(item.result)))
        }
        val primaryText = settings.localizeDisplayValue(sink.primary)
        val angle = when (manager.getCurrentDegreeMode()) {
            Command.CommandRAD -> AngleMode.Radians
            Command.CommandGRAD -> AngleMode.Grads
            else -> AngleMode.Degrees
        }
        val programmer = mode == SessionMode.Programmer
        val radix = currentRadix()
        val word = if (programmer) currentWord() else WordSize.QWord
        val renderings = if (programmer && !sink.isError) renderings() else RadixRenderings()
        val bits = if (programmer && !sink.isError) bitsOf(word) else emptyList()
        return CalculatorState(
            mode = mode,
            primaryText = primaryText,
            expressionText = settings.localizeDisplayValue(sink.expressionTokens),
            isError = sink.isError,
            openParentheses = sink.parentheses,
            memory = memory.map { settings.localizeDisplayValue(it) },
            history = history,
            angleMode = angle,
            isExponentialFormat = exponentialFormat,
            maxDigitsReached = maxDigits,
            copyText = copyTextOf(sink.primary, sink.isError),
            canClearEntry = !sink.isError && manager.isRecordingEntry(),
            radix = radix,
            wordSize = word,
            radixRenderings = renderings,
            bits = bits,
            enabledDigits = Key.digitsOf(radix),
        )
    }

    /** `UpdateProgrammerPanelDisplay`: the value in each radix, grouped, with the locale's digits. */
    private fun renderings(): RadixRenderings {
        fun text(radix: Int) = manager.getResultForRadix(radix, PROGRAMMER_PRECISION, true)
        val hex = text(16)
        // an empty hexadecimal result (no value to convert) shows the display value in all four, as upstream does
        val raw = if (hex.isEmpty()) listOf(sink.primary, sink.primary, sink.primary, sink.primary) else listOf(hex, text(10), text(8), addPadding(text(2)))
        val (h, d, o, b) = raw.map { settings.localizeDisplayValue(it) }
        return RadixRenderings(hexadecimal = h, decimal = d, octal = o, binary = b)
    }

    /** `AddPadding`: the binary text gets leading zeros up to a whole nibble, except for the value 0. */
    private fun addPadding(binary: String): String {
        if (binary.isEmpty() || binary == "0") return binary
        val pad = (4 - binary.count { it != ' ' } % 4) % 4
        return "0".repeat(pad) + binary
    }

    /** The binary digits the engine writes for the value, padded to the word; index 0 is the least significant bit. */
    private fun bitsOf(word: WordSize): List<Boolean> {
        val digits = manager.getResultForRadix(2, PROGRAMMER_PRECISION, false)
        return List(word.bits) { i -> digits.getOrNull(digits.length - 1 - i) == '1' }
    }

    /** `GetRawDisplayValue` with ASCII digits: an error text is kept, a number loses its group separators. */
    private fun copyTextOf(primary: String, isError: Boolean): String =
        if (isError) primary else settings.removeGroupSeparators(primary)

    private companion object {
        const val PROGRAMMER_PRECISION = 64
    }

    /** The engine's display callbacks as plain fields. */
    private inner class Sink : CalcDisplay {
        var primary = "0"
        var isError = false
        var expressionTokens = ""
        var parentheses = 0

        override fun setPrimaryDisplay(text: String, isError: Boolean) {
            primary = text
            this.isError = isError
        }

        override fun setIsInError(isInError: Boolean) {
            isError = isInError
        }

        override fun setExpressionDisplay(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>) {
            expressionTokens = tokens.joinToString("") { it.first }
        }

        override fun setParenthesisNumber(count: Int) {
            parentheses = count
        }

        override fun onNoRightParenAdded() {}
        override fun maxDigitsReached() {
            maxDigits = true
        }

        override fun binaryOperatorReceived() {}
        override fun onHistoryItemAdded(addedItemIndex: Int) {}
        override fun setMemorizedNumbers(memorizedNumbers: List<String>) {
            memory = memorizedNumbers.toList()
        }

        override fun memoryItemChanged(indexOfMemory: Int) {}
        override fun inputChanged() {}
    }
}
