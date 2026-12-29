// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/scicomm.cpp

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.AngleType
import io.github.svijaykoushik.exact.calccore.ratpack.CalcError
import io.github.svijaykoushik.exact.calccore.ratpack.NumberFormat
import io.github.svijaykoushik.exact.calccore.ratpack.RatText

/**
 * `NPrecedenceOfOp`: a virtual number for the precedence of the operator. Only binary operators are expected,
 * otherwise the lowest number, 0, is returned. The higher the number, the higher the precedence.
 */
private fun nPrecedenceOfOp(nopCode: Int): Int = when (nopCode) {
    Idc.IDC_AND, Idc.IDC_NAND, Idc.IDC_NOR -> 1
    Idc.IDC_ADD, Idc.IDC_SUB -> 2
    Idc.IDC_LSHF, Idc.IDC_RSHF, Idc.IDC_RSHFL, Idc.IDC_MOD, Idc.IDC_DIV, Idc.IDC_MUL -> 3
    Idc.IDC_PWR, Idc.IDC_ROOT, Idc.IDC_LOGBASEY -> 4
    else -> 0 // IDC_OR, IDC_XOR and the others
}

/**
 * `HandleErrorCommand`: when the state machine finds that the input is not valid at this point (e.g. "1+)"), we proceed
 * as though this input never occurred. The rest of input can then continue by ignoring this command.
 */
private fun CalcEngine.handleErrorCommand(idc: Int) {
    if (!isGuiSettingOpCode(idc)) {
        // We would have saved the prev command. Need to forget this state
        nTempCom = nLastCom
    }
}

private fun CalcEngine.handleMaxDigitsReached() {
    calcDisplay?.maxDigitsReached()
}

private fun CalcEngine.clearTemporaryValues() {
    bInv = false
    input.clear()
    bRecord = true
    checkAndAddLastBinOpToHistory()
    displayNum()
    bError = false
}

private fun CalcEngine.clearDisplay() {
    calcDisplay?.setExpressionDisplay(emptyList(), emptyList())
}

private fun CalcEngine.displayAnnounceBinaryOperator() {
    // If calcDisplay is null, this is not a high priority function and should not be the reason we crash.
    calcDisplay?.binaryOperatorReceived()
}

internal fun CalcEngine.processCommand(wParamIn: Int) {
    var wParam = wParamIn
    if (openParenCount > nOp.size || precedenceOpCount > nPrecOp.size || openParenCount > precedenceOpCount) {
        processCommandWorker(Idc.IDC_CLEAR)
        return
    }

    if (wParam == Idc.IDC_SET_RESULT) {
        wParam = Idc.IDC_RECALL
        bSetCalcState = true
    }

    // Insert multiplication before recording the new operand, preserving outer parentheses and pending operations.
    if (!bError && nTempCom == Idc.IDC_CLOSEP &&
        ((isDigitOpCode(wParam) && (wParam - Idc.IDC_0) < radix) || (wParam == Idc.IDC_PNT && !fIntegerMode))
    ) {
        processCommandWorker(Idc.IDC_MUL)
    }

    processCommandWorker(wParam)
}

private fun CalcEngine.processCommandWorker(wParamIn: Int) {
    var wParam = wParamIn
    // Save the last command. Some commands are not saved in this manner: Inv, Deg, Rad, Grad, Stat, FE, MClear, Back and
    // Exp. The excluded commands are not really mathematical operations, rather they are GUI mode settings.
    if (!isGuiSettingOpCode(wParam)) {
        nLastCom = nTempCom
        nTempCom = wParam
    }

    // Clear expression shown after = sign, when user do any action.
    if (!bNoPrevEqu) clearDisplay()

    if (bError) {
        if (wParam == Idc.IDC_CLEAR) {
            // handle "C" normally
        } else if (wParam == Idc.IDC_CENTR) {
            // treat "CE" as "C"
            wParam = Idc.IDC_CLEAR
        } else {
            handleErrorCommand(wParam)
            return
        }
    }

    // Toggle Record/Display mode if appropriate.
    if (bRecord) {
        if (isBinOpCode(wParam) || isUnaryOpCode(wParam) || isOpInRange(wParam, Idc.IDC_FE, Idc.IDC_MMINUS) ||
            isOpInRange(wParam, Idc.IDC_OPENP, Idc.IDC_CLOSEP) || isOpInRange(wParam, Idc.IDM_HEX, Idc.IDM_BIN) ||
            isOpInRange(wParam, Idc.IDM_QWORD, Idc.IDM_BYTE) || isOpInRange(wParam, Idc.IDM_DEG, Idc.IDM_GRAD) ||
            isOpInRange(wParam, Idc.IDC_BINEDITSTART, Idc.IDC_BINEDITEND) || Idc.IDC_INV == wParam ||
            (Idc.IDC_SIGN == wParam && 10 != radix) || Idc.IDC_RAND == wParam || Idc.IDC_EULER == wParam
        ) {
            bRecord = false
            currentVal = input.toRational(shared.ctx, radix, precision)
            displayNum() // Causes 3.000 to shrink to 3. on first op.
        }
    } else if (isDigitOpCode(wParam) || wParam == Idc.IDC_PNT) {
        bRecord = true
        input.clear()
        checkAndAddLastBinOpToHistory()
    }

    // Interpret digit keys.
    if (isDigitOpCode(wParam)) {
        val iValue = wParam - Idc.IDC_0

        // this is redundant, illegal keys are disabled
        if (iValue >= radix) {
            handleErrorCommand(wParam)
            return
        }

        if (!input.tryAddDigit(iValue, radix, fIntegerMode, getMaxDecimalValueString(), dwWordBitWidth, cIntDigitsSav)) {
            handleErrorCommand(wParam)
            handleMaxDigitsReached()
            return
        }

        displayNum()
        return
    }

    // BINARY OPERATORS:
    if (isBinOpCode(wParam)) {
        // Change the operation if last input was operation.
        if (isBinOpCode(nLastCom)) {
            var fPrecInvToHigher = false // Is Precedence Inversion from lower to higher precedence happening?

            nOpCode = wParam

            // Check to see if by changing this binop, a Precedence inversion is happening. E.g. 1 * 2 + and + is getting
            // changed to ^. The previous precedence rules would have already computed 1*2, so we put additional brackets
            // to cover for precedence inversion and it becomes (1 * 2) ^.
            // Here * is nPrevOpCode, currentVal is 2 (by 1*2), nLastCom is +, nOpCode is ^
            if (fPrecedence && 0 != nPrevOpCode) {
                val nPrev = nPrecedenceOfOp(nPrevOpCode)
                val nx = nPrecedenceOfOp(nLastCom)
                val ni = nPrecedenceOfOp(nOpCode)
                if (nx <= nPrev && ni > nPrev) { // condition for Precedence Inversion
                    fPrecInvToHigher = true
                    nPrevOpCode = 0 // Once the precedence inversion has put additional brackets, it's no longer required
                }
            }
            historyCollector.changeLastBinOp(nOpCode, fPrecInvToHigher, fIntegerMode)
            displayAnnounceBinaryOperator()
            return
        }

        if (!historyCollector.fOpndAddedToHistory()) {
            // if the prev command was ) or unop then it is already in history as an operand form (...)
            historyCollector.addOpndToHistory(numberString, currentVal)
        }

        // bChangeOp is true if there was an operation done and the current currentVal is the result of that operation.
        // This is so entering 3+4+5= gives 7 after the first + and 12 after the =. The rest attempts to do precedence in
        // Scientific mode.
        if (bChangeOp) {
            while (true) { // `DoPrecedenceCheckAgain`
                val nx0 = nPrecedenceOfOp(wParam)
                val ni = nPrecedenceOfOp(nOpCode)

                if (nx0 > ni && fPrecedence) {
                    if (precedenceOpCount < MAXPRECDEPTH) {
                        precedenceVals[precedenceOpCount] = lastVal
                        nPrecOp[precedenceOpCount] = nOpCode
                        historyCollector.pushLastOpndStart() // E.g. 1 + 2 *: remember the start of 2 for a Precedence inversion
                    } else {
                        handleErrorCommand(wParam)
                        return
                    }
                    precedenceOpCount++
                    break
                }

                // do the last operation and then if the precedence array is not empty or the top is not the '(' demarcator
                // then pop the top of the array and recheck precedence against the new operator
                currentVal = doOperation(nOpCode, currentVal, lastVal)
                nPrevOpCode = nOpCode

                if (!bError) {
                    displayNum()
                    if (!fPrecedence) {
                        val groupedString = groupDigitsPerRadix(numberString, radix)
                        historyCollector.completeEquation(groupedString)
                        historyCollector.addOpndToHistory(numberString, currentVal)
                    }
                }

                if (precedenceOpCount != 0 && nPrecOp[precedenceOpCount - 1] != 0) {
                    precedenceOpCount--
                    nOpCode = nPrecOp[precedenceOpCount]
                    lastVal = precedenceVals[precedenceOpCount]
                    val nx = nPrecedenceOfOp(nOpCode)

                    // Precedence Inversion Higher to lower can happen which needs explicit enclosure of brackets.
                    // E.g. 1 + 2 * Or 3 Or. We would have pushed 1+ before, and now the last Or forces 2 Or 3 to be
                    // evaluated because the last Or is less or equal to the first + (after 1). We evaluated 2 Or 3, and the
                    // inversion happened because the operator changed in between. We put extra brackets: 1 + (2 Or 3)
                    if (ni <= nx) historyCollector.enclosePrecInversionBrackets()
                    historyCollector.popLastOpndStart()
                    continue
                }
                break
            }
        }

        displayAnnounceBinaryOperator()
        lastVal = currentVal
        nOpCode = wParam
        historyCollector.addBinOpToHistory(nOpCode, fIntegerMode)
        bChangeOp = true
        bNoPrevEqu = true
        return
    }

    // UNARY OPERATORS:
    if (isUnaryOpCode(wParam) || wParam == Idc.IDC_DEGREES) {
        // Functions are unary operations. If the last thing done was an operator, currentVal was cleared. In that case we
        // better use the number before the operator was entered, otherwise things like 5+ 1/x give Divide By zero. This
        // way 5+= gives 10 like most calculators do.
        if (isBinOpCode(nLastCom)) currentVal = lastVal

        // we do not add percent sign to history or to two line display. Instead, we add the result of applying %.
        if (wParam != Idc.IDC_PERCENT) {
            if (!historyCollector.fOpndAddedToHistory()) historyCollector.addOpndToHistory(numberString, currentVal)
            historyCollector.addUnaryOpToHistory(wParam, bInv, angleType)
        }

        if (wParam == Idc.IDC_SIN || wParam == Idc.IDC_COS || wParam == Idc.IDC_TAN || wParam == Idc.IDC_SINH ||
            wParam == Idc.IDC_COSH || wParam == Idc.IDC_TANH || wParam == Idc.IDC_SEC || wParam == Idc.IDC_CSC ||
            wParam == Idc.IDC_COT || wParam == Idc.IDC_SECH || wParam == Idc.IDC_CSCH || wParam == Idc.IDC_COTH
        ) {
            if (isCurrentTooBigForTrig()) {
                currentVal = Rational.of(0)
                displayError(CalcError.DOMAIN)
                return
            }
        }

        currentVal = sciCalcFunctions(currentVal, wParam)

        if (bError) return

        // Display the result, reset flags, and reset indicators.
        displayNum()

        if (wParam == Idc.IDC_PERCENT) {
            checkAndAddLastBinOpToHistory()
            historyCollector.addOpndToHistory(numberString, currentVal, true /* Add to primary and secondary display */)
        }

        // reset the bInv flag and indicators if it is set and have been used
        if (bInv &&
            (wParam == Idc.IDC_CHOP || wParam == Idc.IDC_SIN || wParam == Idc.IDC_COS || wParam == Idc.IDC_TAN ||
                wParam == Idc.IDC_LN || wParam == Idc.IDC_DMS || wParam == Idc.IDC_DEGREES || wParam == Idc.IDC_SINH ||
                wParam == Idc.IDC_COSH || wParam == Idc.IDC_TANH || wParam == Idc.IDC_SEC || wParam == Idc.IDC_CSC ||
                wParam == Idc.IDC_COT || wParam == Idc.IDC_SECH || wParam == Idc.IDC_CSCH || wParam == Idc.IDC_COTH)
        ) {
            bInv = false
        }
        return
    }

    // Tiny binary edit windows clicked. Toggle that bit and update display
    if (isOpInRange(wParam, Idc.IDC_BINEDITSTART, Idc.IDC_BINEDITEND)) {
        // Same reasoning as for unary operators. We need to seed it previous number
        if (isBinOpCode(nLastCom)) currentVal = lastVal

        checkAndAddLastBinOpToHistory()

        val toggled = tryToggleBit(currentVal, wParam - Idc.IDC_BINEDITSTART)
        if (toggled != null) {
            currentVal = toggled
            displayNum()
        }
        return
    }

    // Now branch off to do other commands and functions.
    when (wParam) {
        Idc.IDC_CLEAR -> { // Total clear.
            if (!bChangeOp) {
                // Preserve history, if everything done before was a series of unary operations.
                checkAndAddLastBinOpToHistory(false)
            }

            lastVal = Rational.of(0)

            bChangeOp = false
            openParenCount = 0
            precedenceOpCount = 0
            nTempCom = 0
            nLastCom = 0
            nOpCode = 0
            nPrevOpCode = 0
            bNoPrevEqu = true
            carryBit = 0L

            // clear the parenthesis status box indicator, this will not be cleared for CENTR
            if (calcDisplay != null) {
                calcDisplay.setParenthesisNumber(0)
                clearDisplay()
            }

            historyCollector.clearHistoryLine("")
            clearTemporaryValues()
        }

        Idc.IDC_CENTR -> { // Clear only temporary values.
            // Clear the INV & leave (=xx indicator active
            clearTemporaryValues()
        }

        Idc.IDC_BACK -> {
            // Divide number by the current radix and truncate. Only allow backspace if we're recording.
            if (bRecord) {
                input.backspace()
                displayNum()
            } else {
                handleErrorCommand(wParam)
            }
        }

        // EQU enables the user to press it multiple times after an operation to enable repeats of the last operation.
        Idc.IDC_EQU -> {
            while (openParenCount > 0) {
                // when bError is set and the paren count is non-zero it goes into an infinite loop
                if (bError) break

                // automatic closing of all the parentheses to get a meaningful result as well as ensure data integrity
                nTempCom = nLastCom // Put back this last saved command to the prev state so ) can be handled properly
                processCommand(Idc.IDC_CLOSEP)
                nLastCom = nTempCom // Actually this is IDC_CLOSEP
                nTempCom = wParam // put back in the state where last op seen was IDC_CLOSEP, and current op is IDC_EQU
            }

            if (!bNoPrevEqu) {
                // It is possible now unary op changed the num in screen, but still lastVal hasn't changed.
                lastVal = currentVal
            }

            // Last thing keyed in was an operator. Let's do the op on a duplicate of the last entry.
            if (isBinOpCode(nLastCom)) currentVal = lastVal

            if (!historyCollector.fOpndAddedToHistory()) historyCollector.addOpndToHistory(numberString, currentVal)

            // Evaluate the precedence stack.
            resolveHighestPrecedenceOperation()
            while (fPrecedence && precedenceOpCount > 0) {
                precedenceOpCount--
                nOpCode = nPrecOp[precedenceOpCount]
                lastVal = precedenceVals[precedenceOpCount]

                // Precedence Inversion check
                val ni = nPrecedenceOfOp(nPrevOpCode)
                val nx = nPrecedenceOfOp(nOpCode)
                if (ni <= nx) historyCollector.enclosePrecInversionBrackets()
                historyCollector.popLastOpndStart()

                bNoPrevEqu = true

                resolveHighestPrecedenceOperation()
            }

            if (!bError) {
                val groupedString = groupDigitsPerRadix(numberString, radix)
                historyCollector.completeEquation(groupedString)

                lastVal = currentVal
                nPrevOpCode = 0
                precedenceOpCount = 0
            }
            bChangeOp = false
        }

        Idc.IDC_OPENP, Idc.IDC_CLOSEP -> processParenthesis(wParam)

        // BASE CHANGES:
        Idc.IDM_HEX, Idc.IDM_DEC, Idc.IDM_OCT, Idc.IDM_BIN -> {
            setRadixTypeAndNumWidth(RadixType.entries[wParam - Idc.IDM_HEX], null)
            historyCollector.updateHistoryExpression(math, radix, precision)
        }

        Idc.IDM_QWORD, Idc.IDM_DWORD, Idc.IDM_WORD, Idc.IDM_BYTE -> {
            if (bRecord) {
                currentVal = input.toRational(shared.ctx, radix, precision)
                bRecord = false
            }

            // Compat. mode BaseX: Qword, Dword, Word, Byte
            setRadixTypeAndNumWidth(null, NumWidth.entries[wParam - Idc.IDM_QWORD])
        }

        Idc.IDM_DEG, Idc.IDM_RAD, Idc.IDM_GRAD -> angleType = AngleType.entries[wParam - Idc.IDM_DEG]

        Idc.IDC_SIGN -> {
            if (bRecord) {
                if (input.tryToggleSign(fIntegerMode, getMaxDecimalValueString())) {
                    displayNum()
                } else {
                    handleErrorCommand(wParam)
                }
                return
            }

            // Doing +/- while in Record mode is not a unary operation
            if (isBinOpCode(nLastCom)) currentVal = lastVal

            if (!historyCollector.fOpndAddedToHistory()) historyCollector.addOpndToHistory(numberString, currentVal)

            currentVal = -currentVal

            displayNum()
            historyCollector.addUnaryOpToHistory(Idc.IDC_SIGN, bInv, angleType)
        }

        Idc.IDC_RECALL -> {
            if (bSetCalcState) {
                // Not a Memory recall. set the result
                bSetCalcState = false
            } else {
                // Recall immediate memory value.
                currentVal = memoryValue
            }
            checkAndAddLastBinOpToHistory()
            displayNum()
        }

        Idc.IDC_MPLUS -> {
            // MPLUS adds currentVal to immediate memory and kills the "mem" indicator if the result is zero.
            val result = with(math) { memoryValue + currentVal }
            memoryValue = truncateNumForIntMath(result) // Memory should follow the current int mode
        }

        Idc.IDC_MMINUS -> {
            // MMINUS subtracts currentVal from immediate memory and kills the "mem" indicator if the result is zero.
            val result = with(math) { memoryValue - currentVal }
            memoryValue = truncateNumForIntMath(result)
        }

        Idc.IDC_STORE, Idc.IDC_MCLEAR ->
            memoryValue = if (wParam == Idc.IDC_STORE) truncateNumForIntMath(currentVal) else Rational.of(0)

        Idc.IDC_PI -> {
            if (!fIntegerMode) {
                checkAndAddLastBinOpToHistory() // pi is like entering the number
                currentVal = Rational(shared.ctx.rat(if (bInv) "two_pi" else "pi"))

                displayNum()
                bInv = false
            } else {
                handleErrorCommand(wParam)
            }
        }

        Idc.IDC_RAND -> {
            if (!fIntegerMode) {
                checkAndAddLastBinOpToHistory() // rand is like entering the number

                val str = fixedDecimalText(generateRandomNumber(), precision)

                val rat = RatText.stringToRat(shared.ctx, false, str, false, "", radix.toLong(), precision)
                currentVal = if (rat != null) Rational(rat) else Rational.of(0)

                displayNum()
                bInv = false
            } else {
                handleErrorCommand(wParam)
            }
        }

        Idc.IDC_EULER -> {
            if (!fIntegerMode) {
                checkAndAddLastBinOpToHistory() // e is like entering the number
                currentVal = Rational(shared.ctx.rat("rat_exp"))

                displayNum()
                bInv = false
            } else {
                handleErrorCommand(wParam)
            }
        }

        Idc.IDC_FE -> {
            // Toggle exponential notation display.
            nFE = if (nFE == NumberFormat.Float) NumberFormat.Scientific else NumberFormat.Float
            displayNum()
        }

        Idc.IDC_EXP -> {
            if (bRecord && !fIntegerMode && input.tryBeginExponent()) {
                displayNum()
            } else {
                handleErrorCommand(wParam)
            }
        }

        Idc.IDC_PNT -> {
            if (bRecord && !fIntegerMode && input.tryAddDecimalPt()) {
                displayNum()
            } else {
                handleErrorCommand(wParam)
            }
        }

        Idc.IDC_INV -> bInv = !bInv
    }
}

/** The `IDC_OPENP` and `IDC_CLOSEP` cases of the command switch. */
private fun CalcEngine.processParenthesis(wParam: Int) {
    if (wParam == Idc.IDC_CLOSEP && openParenCount == 0) {
        calcDisplay?.onNoRightParenAdded()
        handleErrorCommand(wParam)
        return
    }

    if (wParam == Idc.IDC_OPENP) {
        if (openParenCount == nOp.size || precedenceOpCount == nPrecOp.size) {
            handleErrorCommand(wParam)
            return
        }

        // if there's an omitted multiplication sign
        if (isDigitOpCode(nLastCom) || isUnaryOpCode(nLastCom) || nLastCom == Idc.IDC_PNT || nLastCom == Idc.IDC_CLOSEP) {
            processCommand(Idc.IDC_MUL)
        }

        if (bError || precedenceOpCount == nPrecOp.size) {
            handleErrorCommand(wParam)
            return
        }

        checkAndAddLastBinOpToHistory()
        historyCollector.addOpenBraceToHistory()

        // Open level of parentheses, save number and operation.
        parenVals[openParenCount] = lastVal

        nOp[openParenCount++] = if (bChangeOp) nOpCode else 0

        // save a special marker on the precedence array
        nPrecOp[precedenceOpCount++] = 0

        lastVal = Rational.of(0)
        if (isBinOpCode(nLastCom)) {
            // We want 1 + ( to start as 1 + (0. Any number you type replaces 0. But if it is 1 + 3 (, it is treated as 1 + (3
            currentVal = Rational.of(0)
        }
        nTempCom = 0
        nOpCode = 0
        bChangeOp = false // a ( is like starting a fresh sub equation
    } else {
        var markerFound = false
        for (i in 0 until precedenceOpCount) {
            if (nPrecOp[i] == 0) {
                markerFound = true
                break
            }
        }
        if (!markerFound) {
            processCommand(Idc.IDC_CLEAR)
            return
        }

        // Last thing keyed in was an operator. Let's do the op on a duplicate of the last entry.
        if (isBinOpCode(nLastCom)) currentVal = lastVal

        if (!historyCollector.fOpndAddedToHistory()) historyCollector.addOpndToHistory(numberString, currentVal)

        // Get the operation and number and return result.
        currentVal = doOperation(nOpCode, currentVal, lastVal)
        nPrevOpCode = nOpCode

        // Now process the precedence stack till we get to an opcode which is zero.
        while (precedenceOpCount > 0) {
            nOpCode = nPrecOp[--precedenceOpCount]
            if (nOpCode == 0) break

            // Precedence Inversion check
            val ni = nPrecedenceOfOp(nPrevOpCode)
            val nx = nPrecedenceOfOp(nOpCode)
            if (ni <= nx) historyCollector.enclosePrecInversionBrackets()
            historyCollector.popLastOpndStart()

            lastVal = precedenceVals[precedenceOpCount]

            currentVal = doOperation(nOpCode, currentVal, lastVal)
            nPrevOpCode = nOpCode
        }

        historyCollector.addCloseBraceToHistory()

        // Now get back the operation and opcode at the beginning of this parenthesis pair
        openParenCount -= 1
        lastVal = parenVals[openParenCount]
        nOpCode = nOp[openParenCount]

        // bChangeOp should be true if nOpCode is valid
        bChangeOp = nOpCode != 0
    }

    // Set the "(=xx" indicator.
    calcDisplay?.setParenthesisNumber(openParenCount)

    if (!bError) displayNum()
}

/** Helper function to resolve one item on the precedence stack. */
private fun CalcEngine.resolveHighestPrecedenceOperation() {
    // Is there a valid operation around?
    if (nOpCode != 0) {
        // If this is the first EQU in a string, set holdVal=currentVal. Otherwise let currentVal=holdVal. This keeps
        // currentVal constant through all EQUs in a row.
        if (bNoPrevEqu) {
            holdVal = currentVal
        } else {
            currentVal = holdVal
            displayNum() // to update the numberString
            historyCollector.addBinOpToHistory(nOpCode, fIntegerMode, false)
            historyCollector.addOpndToHistory(numberString, currentVal) // Adding the repeated last op to history
        }

        // Do the current or last operation.
        currentVal = doOperation(nOpCode, currentVal, lastVal)
        nPrevOpCode = nOpCode
        lastVal = currentVal

        // Check for errors. If this wasn't done, displayNum would immediately overwrite any error message.
        if (!bError) displayNum()

        // No longer the first EQU.
        bNoPrevEqu = false
    } else if (!bError) {
        displayNum()
    }
}

/**
 * `CheckAndAddLastBinOpToHistory`: a very confusing helper routine to add the last entered binary operator to the
 * history. It is expected to leave the history with the state `<exp> <binop>`. It can add the last entered binary op, or
 * it can remove the last operand from history. This happens because you can 'type' or 'compute' over the last operand in
 * some cases, thereby effectively removing only it from the equation but still keeping the previous portion of the
 * equation. E.g. 1 + 4 sqrt 5: the last 5 removes sqrt(4) as it is not used anymore to participate in 1 + 5.
 */
internal fun CalcEngine.checkAndAddLastBinOpToHistory(addToHistory: Boolean = true) {
    if (bChangeOp) {
        if (historyCollector.fOpndAddedToHistory()) {
            // if last time operand was added but the last command was not a binary operator, then it must have come from
            // commands which add the operand, like a unary operator. So history at this point shows 1 + sqrt(4) but in
            // reality the sqrt(4) is getting replaced by the new number (maybe a unary op, or MR). So erase the last operand
            historyCollector.removeLastOpndFromHistory()
        }
    } else if (historyCollector.fOpndAddedToHistory() && !bError) {
        // Corner case, where the operand is already in history but still a new operand is starting (1 + 4 sqrt 5). This is
        // another special casing of the previous case, but this time we can do better than just removing it: make the
        // current value `=`. So in case of 4 SQRT (or an equation under braces) and then a new equation is started, we can
        // form a useful equation of sqrt(4) = 2 and continue a new equation from now on. But no point in doing this for
        // things like MR. All you get is 5 = 5.
        if ((isUnaryOpCode(nLastCom) || Idc.IDC_SIGN == nLastCom || Idc.IDC_CLOSEP == nLastCom) && 0 == openParenCount) {
            if (addToHistory) historyCollector.completeHistoryLine(groupDigitsPerRadix(numberString, radix))
        } else {
            historyCollector.removeLastOpndFromHistory()
        }
    }
}

internal fun CalcEngine.generateRandomNumber(): Double = randomNext()

/**
 * `str << fixed << setprecision(precision) << value`: the exact binary value of the double, rounded half to even to
 * [precision] decimals (the C++ runtime prints the exact value, not the shortest text that reads back as the double).
 */
internal fun fixedDecimalText(value: Double, precision: Int): String =
    java.math.BigDecimal(value).setScale(precision, java.math.RoundingMode.HALF_EVEN).toPlainString()
