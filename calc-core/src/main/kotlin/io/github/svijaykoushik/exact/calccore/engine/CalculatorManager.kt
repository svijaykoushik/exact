// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CalculatorManager.cpp, src/CalcManager/CalculatorManager.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.CalcError

/** `CalculatorMode`: which history list to read. */
internal enum class CalculatorMode { Standard, Scientific }

/** `CalculatorPrecision`: the digits each mode computes with. */
internal object CalculatorPrecision {
    const val STANDARD_MODE_PRECISION = 16
    const val SCIENTIFIC_MODE_PRECISION = 32
    const val PROGRAMMER_MODE_PRECISION = 64
}

/**
 * `CalculationManager::CalculatorManager`: drives one engine per mode, created on first use, and forwards the engines'
 * display callbacks to [displayCallback]. Besides the engines' own single memory value it keeps the memory list
 * (newest first, at most [MAXIMUM_MEMORY_SIZE] numbers) and one history list for the standard and one for the
 * scientific engine; the programmer engine has no history.
 */
internal class CalculatorManager(
    private val displayCallback: CalcDisplay,
    resourceProvider: ResourceProvider = DefaultResourceProvider,
    private val randomSource: RandomSource = RandomSource { kotlin.random.Random.nextDouble() },
) : CalcDisplay {
    /** One context and string table for all engines of this manager, as upstream's globals are shared by its engines. */
    private val shared = EngineShared(resourceProvider)
    private var currentCalculatorEngine: CalcEngine? = null
    private var standardCalculatorEngine: CalcEngine? = null
    private var scientificCalculatorEngine: CalcEngine? = null
    private var programmerCalculatorEngine: CalcEngine? = null
    private var isExponentialFormat = false
    private var currentDegreeMode = Command.CommandNULL

    private val memorizedNumbers = ArrayList<Rational>()
    private var inHistoryItemLoadMode = false
    private val stdHistory = CalculatorHistory(MAX_HISTORY_ITEMS)
    private val sciHistory = CalculatorHistory(MAX_HISTORY_ITEMS)

    /** `m_pHistory`: the list of the last standard or scientific mode selected (programmer mode leaves it as it was). */
    private var history: CalculatorHistory? = null

    private val engine: CalcEngine get() = currentCalculatorEngine!!

    // ---- the callbacks of the engines ----

    override fun setPrimaryDisplay(text: String, isError: Boolean) {
        if (!inHistoryItemLoadMode) displayCallback.setPrimaryDisplay(text, isError)
    }

    override fun setIsInError(isInError: Boolean) = displayCallback.setIsInError(isInError)

    override fun setExpressionDisplay(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>) {
        if (!inHistoryItemLoadMode) displayCallback.setExpressionDisplay(tokens, commands)
    }

    override fun setParenthesisNumber(count: Int) = displayCallback.setParenthesisNumber(count)

    override fun onNoRightParenAdded() = displayCallback.onNoRightParenAdded()

    override fun maxDigitsReached() = displayCallback.maxDigitsReached()

    override fun binaryOperatorReceived() = displayCallback.binaryOperatorReceived()

    override fun onHistoryItemAdded(addedItemIndex: Int) = displayCallback.onHistoryItemAdded(addedItemIndex)

    override fun setMemorizedNumbers(memorizedNumbers: List<String>) = displayCallback.setMemorizedNumbers(memorizedNumbers)

    override fun memoryItemChanged(indexOfMemory: Int) = displayCallback.memoryItemChanged(indexOfMemory)

    override fun inputChanged() = displayCallback.inputChanged()

    /** Displays the "Invalid input" error, for a paste that is not a number. */
    fun displayPasteError() = engine.displayError(CalcError.DOMAIN)

    /** Whether the active engine is currently recording a non-empty entry. */
    fun isRecordingEntry(): Boolean = currentCalculatorEngine?.let { it.fInRecordingState() && !it.isInputEmpty() } ?: false

    /**
     * Resets the manager: standard mode, regular degrees, no exponential format, all entries cleared and, if
     * [clearMemory], memory cleared. Memory is cleared through the current (standard) engine only, as upstream does.
     */
    fun reset(clearMemory: Boolean = true) {
        setStandardMode()
        scientificCalculatorEngine?.let {
            it.processCommand(Idc.IDC_CLEAR)
            it.processCommand(Idc.IDC_DEG)
            if (isExponentialFormat) {
                isExponentialFormat = false
                it.processCommand(Idc.IDC_FE)
            }
        }
        currentDegreeMode = Command.CommandDEG

        programmerCalculatorEngine?.let {
            it.processCommand(Idc.IDC_CLEAR)
            it.processCommand(Idc.IDC_QWORD)
        }

        if (clearMemory) memorizedNumberClearAll()
    }

    /** Changes the current calculator engine to the standard calculator engine. */
    fun setStandardMode() {
        val e = standardCalculatorEngine
            ?: CalcEngine(false, false, shared, this, stdHistory, randomSource).also { standardCalculatorEngine = it }
        currentCalculatorEngine = e
        e.processCommand(Idc.IDC_DEC)
        e.processCommand(Idc.IDC_CLEAR)
        e.changePrecision(CalculatorPrecision.STANDARD_MODE_PRECISION)
        e.updateMaxIntDigits()
        history = stdHistory
    }

    /** Changes the current calculator engine to the scientific calculator engine. */
    fun setScientificMode() {
        val e = scientificCalculatorEngine
            ?: CalcEngine(true, false, shared, this, sciHistory, randomSource).also { scientificCalculatorEngine = it }
        currentCalculatorEngine = e
        e.processCommand(Idc.IDC_DEC)
        e.processCommand(Idc.IDC_CLEAR)
        e.changePrecision(CalculatorPrecision.SCIENTIFIC_MODE_PRECISION)
        history = sciHistory
    }

    /** Changes the current calculator engine to the programmer calculator engine. */
    fun setProgrammerMode() {
        val e = programmerCalculatorEngine
            ?: CalcEngine(true, true, shared, this, null, randomSource).also { programmerCalculatorEngine = it }
        currentCalculatorEngine = e
        e.processCommand(Idc.IDC_DEC)
        e.processCommand(Idc.IDC_CLEAR)
        e.changePrecision(CalculatorPrecision.PROGRAMMER_MODE_PRECISION)
    }

    /**
     * Sends a command (a `Command` id) to the calculator engine: handles the mode changes and the combination of two
     * commands (an inverse function is the inverse toggle and then the base function).
     */
    fun sendCommand(command: Int) {
        // When the expression line is cleared, we save the current state, which includes primary display, memory and degree mode
        if (command == Command.CommandCLEAR || command == Command.CommandEQU || command == Command.ModeBasic ||
            command == Command.ModeScientific || command == Command.ModeProgrammer
        ) {
            when (command) {
                Command.ModeBasic -> setStandardMode()
                Command.ModeScientific -> setScientificMode()
                Command.ModeProgrammer -> setProgrammerMode()
                else -> engine.processCommand(command)
            }
            inputChanged()
            return
        }

        if (command == Command.CommandDEG || command == Command.CommandRAD || command == Command.CommandGRAD) {
            currentDegreeMode = command
        }

        when (command) {
            Command.CommandASIN -> inverseOf(Command.CommandSIN)
            Command.CommandACOS -> inverseOf(Command.CommandCOS)
            Command.CommandATAN -> inverseOf(Command.CommandTAN)
            Command.CommandPOWE -> inverseOf(Command.CommandLN)
            Command.CommandASINH -> inverseOf(Command.CommandSINH)
            Command.CommandACOSH -> inverseOf(Command.CommandCOSH)
            Command.CommandATANH -> inverseOf(Command.CommandTANH)
            Command.CommandASEC -> inverseOf(Command.CommandSEC)
            Command.CommandACSC -> inverseOf(Command.CommandCSC)
            Command.CommandACOT -> inverseOf(Command.CommandCOT)
            Command.CommandASECH -> inverseOf(Command.CommandSECH)
            Command.CommandACSCH -> inverseOf(Command.CommandCSCH)
            Command.CommandACOTH -> inverseOf(Command.CommandCOTH)
            Command.CommandFE -> {
                isExponentialFormat = !isExponentialFormat
                engine.processCommand(command)
            }
            else -> engine.processCommand(command)
        }
        inputChanged()
    }

    private fun inverseOf(baseCommand: Int) {
        engine.processCommand(Command.CommandINV)
        engine.processCommand(baseCommand)
    }

    // ---- memory ----

    /** `MemorizeNumber`: stores the engine's value at the front of the memory list; nothing in an error state. */
    fun memorizeNumber() {
        if (engine.fInErrorState()) return
        engine.processCommand(Idc.IDC_STORE)
        memorizedNumbers.add(0, engine.persistedMemObject())
        while (memorizedNumbers.size > MAXIMUM_MEMORY_SIZE) memorizedNumbers.removeAt(memorizedNumbers.size - 1)
        setMemorizedNumbersString()
    }

    /** `MemorizedNumberLoad`: recalls item [indexOfMemory] to the display. */
    fun memorizedNumberLoad(indexOfMemory: Int) {
        if (engine.fInErrorState()) return
        memorizedNumberSelect(indexOfMemory)
        engine.processCommand(Idc.IDC_RECALL)
        inputChanged()
    }

    /** `MemorizedNumberAdd`: adds the displayed value to item [indexOfMemory]; with an empty list it stores the value. */
    fun memorizedNumberAdd(indexOfMemory: Int) {
        if (engine.fInErrorState()) return
        if (memorizedNumbers.isEmpty()) {
            memorizeNumber()
        } else {
            memorizedNumberSelect(indexOfMemory)
            engine.processCommand(Idc.IDC_MPLUS)
            memorizedNumberChanged(indexOfMemory)
            setMemorizedNumbersString()
        }
        displayCallback.memoryItemChanged(indexOfMemory)
    }

    /** `MemorizedNumberClear`: removes item [indexOfMemory] when there is one. Reports nothing. */
    fun memorizedNumberClear(indexOfMemory: Int) {
        if (indexOfMemory >= 0 && indexOfMemory < memorizedNumbers.size) memorizedNumbers.removeAt(indexOfMemory)
    }

    /** `MemorizedNumberSubtract`: subtracts the displayed value from item [indexOfMemory]; with an empty list it stores the negated value. */
    fun memorizedNumberSubtract(indexOfMemory: Int) {
        if (engine.fInErrorState()) return
        // To add the negative of the number on display to the memory: -x = x - 2x
        if (memorizedNumbers.isEmpty()) {
            memorizeNumber()
            memorizedNumberSubtract(0)
            memorizedNumberSubtract(0)
        } else {
            memorizedNumberSelect(indexOfMemory)
            engine.processCommand(Idc.IDC_MMINUS)
            memorizedNumberChanged(indexOfMemory)
            setMemorizedNumbersString()
        }
        displayCallback.memoryItemChanged(indexOfMemory)
    }

    /** `MemorizedNumberClearAll`: the memory list is empty; the engine's memory value is cleared. */
    fun memorizedNumberClearAll() {
        memorizedNumbers.clear()
        engine.processCommand(Idc.IDC_MCLEAR)
        setMemorizedNumbersString()
    }

    /** Puts item [indexOfMemory] into the engine; throws [IndexOutOfBoundsException] before anything changes when there is none. */
    private fun memorizedNumberSelect(indexOfMemory: Int) {
        if (engine.fInErrorState()) return
        engine.persistedMemObject(memorizedNumbers[indexOfMemory])
    }

    /** Takes the engine's memory value back into item [indexOfMemory]. */
    private fun memorizedNumberChanged(indexOfMemory: Int) {
        if (engine.fInErrorState()) return
        memorizedNumbers[indexOfMemory] = engine.persistedMemObject()
    }

    /** `SetMemorizedNumbersString`: the memory list as text for the current radix, empty texts left out. */
    fun setMemorizedNumbersString() {
        val result = ArrayList<String>()
        for (memoryItem in memorizedNumbers) {
            val radix = engine.getCurrentRadix()
            val stringValue = engine.getStringForDisplay(memoryItem, radix)
            if (stringValue.isNotEmpty()) result.add(engine.groupDigitsPerRadix(stringValue, radix))
        }
        displayCallback.setMemorizedNumbers(result)
    }

    // ---- history ----

    /** `GetHistoryItems`: the current list (the last standard or scientific one selected). */
    fun getHistoryItems(): List<HistoryItem> = checkNotNull(history).getHistory()

    /** `GetHistoryItems(mode)`. */
    fun getHistoryItems(mode: CalculatorMode): List<HistoryItem> =
        (if (mode == CalculatorMode.Standard) stdHistory else sciHistory).getHistory()

    /** `SetHistoryItems`: adds each item to the current list and reports its index. */
    fun setHistoryItems(historyItems: List<HistoryItem>) {
        for (item in historyItems) onHistoryItemAdded(checkNotNull(history).addItem(item))
    }

    /** `GetHistoryItem`: throws [IndexOutOfBoundsException] when there is none. */
    fun getHistoryItem(index: Int): HistoryItem = checkNotNull(history).getHistoryItem(index)

    fun removeHistoryItem(index: Int): Boolean = checkNotNull(history).removeItem(index)

    fun clearHistory() = checkNotNull(history).clearHistory()

    fun maxHistorySize(): Int = checkNotNull(history).maxHistorySize

    /** `SetInHistoryItemLoadMode`: while on, the primary and expression displays of the engines are not forwarded. */
    fun setInHistoryItemLoadMode(isHistoryItemLoadMode: Boolean) {
        inHistoryItemLoadMode = isHistoryItemLoadMode
    }

    fun setRadix(radixType: RadixType) {
        when (radixType) {
            RadixType.Hex -> engine.processCommand(Idc.IDC_HEX)
            RadixType.Decimal -> engine.processCommand(Idc.IDC_DEC)
            RadixType.Octal -> engine.processCommand(Idc.IDC_OCT)
            RadixType.Binary -> engine.processCommand(Idc.IDC_BIN)
        }
        setMemorizedNumbersString()
    }

    fun getCurrentDegreeMode(): Int {
        if (currentDegreeMode == Command.CommandNULL) currentDegreeMode = Command.CommandDEG
        return currentDegreeMode
    }

    /** The radix of the current engine (`GetCurrentRadix`). */
    fun getCurrentRadix(): Int = engine.getCurrentRadix()

    /** The word of the current engine in bits: 64, 32, 16 or 8 (`dwWordBitWidth`). */
    fun getWordBitWidth(): Int = engine.dwWordBitWidth

    fun getResultForRadix(radix: Int, precision: Int, groupDigitsPerRadix: Boolean): String =
        currentCalculatorEngine?.getCurrentResultForRadix(radix, precision, groupDigitsPerRadix) ?: ""

    fun setPrecision(precision: Int) = engine.changePrecision(precision)

    fun updateMaxIntDigits() = engine.updateMaxIntDigits()

    /** Propagates updated localization settings to all initialized engines and refreshes the active display and memory. */
    fun settingsChanged() {
        listOfNotNull(
            standardCalculatorEngine,
            scientificCalculatorEngine,
            programmerCalculatorEngine,
        )
            .filter { it !== currentCalculatorEngine }
            .forEach { it.settingsChanged() }
        currentCalculatorEngine?.settingsChanged()
        setMemorizedNumbersString()
    }

    fun decimalSeparator(): Char = currentCalculatorEngine?.decimalSeparator
        ?: shared.provider.getCEngineString("sDecimal")[0]

    fun isEngineRecording(): Boolean = engine.fInRecordingState()

    fun isInputEmpty(): Boolean = engine.isInputEmpty()

    fun getDisplayCommandsSnapshot(): List<ExpressionCommand> = engine.getHistoryCollectorCommandsSnapshot()

    private companion object {
        const val MAXIMUM_MEMORY_SIZE = 100
        const val MAX_HISTORY_ITEMS = 20
    }
}
