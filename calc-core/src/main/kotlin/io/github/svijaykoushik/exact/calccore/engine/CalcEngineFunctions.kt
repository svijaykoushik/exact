// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/scifunc.cpp, src/CalcManager/CEngine/scioper.cpp

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.CalcError
import io.github.svijaykoushik.exact.calccore.ratpack.CalcException

/** Routines for the more complex mathematical functions and their error checking. */
internal fun CalcEngine.sciCalcFunctions(ratArgument: Rational, op: Int): Rational {
    // Upstream takes `rat` by reference and its only caller passes currentVal, so a command processed inside this function
    // that changes currentVal (IDC_DEGREES processes IDC_INV, which can load the typed number) changes `rat` too.
    var rat = ratArgument
    var result = Rational()
    try {
        with(math) {
            when (op) {
                Idc.IDC_CHOP -> result = if (bInv) frac(rat) else integer(rat)

                // Return complement.
                Idc.IDC_COM -> result = if (radix == 10 && !fIntegerMode) {
                    -(integer(rat) + Rational.of(1))
                } else {
                    rat xor getChopNumber()
                }

                Idc.IDC_ROL, Idc.IDC_ROLC -> if (fIntegerMode) {
                    result = integer(rat)
                    var w64Bits = toUInt64(result)
                    val msb = (w64Bits ushr (dwWordBitWidth - 1)) and 1L
                    w64Bits = w64Bits shl 1 // LShift by 1
                    if (op == Idc.IDC_ROL) {
                        w64Bits = w64Bits or msb // Set the prev Msb as the current Lsb
                    } else {
                        w64Bits = w64Bits or carryBit // Set the carry bit as the LSB
                        carryBit = msb // Store the msb as the next carry bit
                    }
                    result = ofUnsigned64(w64Bits)
                }

                Idc.IDC_ROR, Idc.IDC_RORC -> if (fIntegerMode) {
                    result = integer(rat)
                    var w64Bits = toUInt64(result)
                    val lsb = if ((w64Bits and 0x01L) == 1L) 1L else 0L
                    w64Bits = w64Bits ushr 1 // RShift by 1
                    if (op == Idc.IDC_ROR) {
                        w64Bits = w64Bits or (lsb shl (dwWordBitWidth - 1))
                    } else {
                        w64Bits = w64Bits or (carryBit shl (dwWordBitWidth - 1))
                        carryBit = lsb
                    }
                    result = ofUnsigned64(w64Bits)
                }

                Idc.IDC_PERCENT -> {
                    // If the operator is multiply/divide, we evaluate this as "X [op] (Y%)"
                    // Otherwise, we evaluate it as "X [op] (X * Y%)"
                    result = if (nOpCode == Idc.IDC_MUL || nOpCode == Idc.IDC_DIV) {
                        rat / Rational.of(100)
                    } else {
                        rat * (lastVal / Rational.of(100))
                    }
                }

                Idc.IDC_SIN -> if (!fIntegerMode) result = if (bInv) asin(rat, angleType) else sin(rat, angleType)
                Idc.IDC_SINH -> if (!fIntegerMode) result = if (bInv) asinh(rat) else sinh(rat)
                Idc.IDC_COS -> if (!fIntegerMode) result = if (bInv) acos(rat, angleType) else cos(rat, angleType)
                Idc.IDC_COSH -> if (!fIntegerMode) result = if (bInv) acosh(rat) else cosh(rat)
                Idc.IDC_TAN -> if (!fIntegerMode) result = if (bInv) atan(rat, angleType) else tan(rat, angleType)
                Idc.IDC_TANH -> if (!fIntegerMode) result = if (bInv) atanh(rat) else tanh(rat)
                Idc.IDC_SEC -> if (!fIntegerMode) result = if (bInv) acos(invert(rat), angleType) else invert(cos(rat, angleType))
                Idc.IDC_CSC -> if (!fIntegerMode) result = if (bInv) asin(invert(rat), angleType) else invert(sin(rat, angleType))
                Idc.IDC_COT -> if (!fIntegerMode) result = if (bInv) atan(invert(rat), angleType) else invert(tan(rat, angleType))
                Idc.IDC_SECH -> if (!fIntegerMode) result = if (bInv) acosh(invert(rat)) else invert(cosh(rat))
                Idc.IDC_CSCH -> if (!fIntegerMode) result = if (bInv) asinh(invert(rat)) else invert(sinh(rat))
                Idc.IDC_COTH -> if (!fIntegerMode) result = if (bInv) atanh(invert(rat)) else invert(tanh(rat))

                Idc.IDC_REC -> result = invert(rat) // Reciprocal.
                Idc.IDC_SQR -> result = pow(rat, Rational.of(2)) // Square
                Idc.IDC_SQRT -> result = root(rat, Rational.of(2)) // Square Root
                Idc.IDC_CUBEROOT, Idc.IDC_CUB -> // Cubing and cube root functions.
                    result = if (Idc.IDC_CUBEROOT == op) root(rat, Rational.of(3)) else pow(rat, Rational.of(3))
                Idc.IDC_LOG -> result = log10(rat) // Functions for common log.
                Idc.IDC_POW10 -> result = pow(Rational.of(10), rat)
                Idc.IDC_POW2 -> result = pow(Rational.of(2), rat)
                Idc.IDC_LN -> result = if (bInv) exp(rat) else log(rat) // Functions for natural log.
                Idc.IDC_FAC -> result = fact(rat) // Calculate factorial. Inverse is ineffective.

                Idc.IDC_DEGREES, Idc.IDC_DMS -> {
                    if (op == Idc.IDC_DEGREES) {
                        // In the old Win32 Calc, the degrees functionality was achieved as 'Inv' of the 'dms' operation, so
                        // setting the IDC_INV command first and then performing the 'dms' operation as global variables
                        // bInv and bRecord are set properly through processCommand(IDC_INV).
                        processCommand(Idc.IDC_INV)
                        rat = currentVal // `rat` aliases currentVal upstream
                    }
                    if (!fIntegerMode) {
                        var shftRat = if (bInv) 100 else 60
                        val degreeRat = integer(rat)
                        var minuteRat = (rat - degreeRat) * Rational.of(shftRat)
                        var secondRat = minuteRat
                        minuteRat = integer(minuteRat)
                        secondRat = (secondRat - minuteRat) * Rational.of(shftRat)
                        // degreeRat == degrees, minuteRat == minutes, secondRat == seconds
                        shftRat = if (bInv) 60 else 100
                        secondRat = secondRat / Rational.of(shftRat)
                        minuteRat = (minuteRat + secondRat) / Rational.of(shftRat)
                        result = degreeRat + minuteRat
                    }
                }

                Idc.IDC_CEIL -> result = if (gt(frac(rat), Rational.of(0))) integer(rat + Rational.of(1)) else integer(rat)
                Idc.IDC_FLOOR -> result = if (lt(frac(rat), Rational.of(0))) integer(rat - Rational.of(1)) else integer(rat)
                Idc.IDC_ABS -> result = abs(rat)
            }
        }
    } catch (e: CalcException) {
        displayError(e.code)
        result = rat
    }
    return result
}

/**
 * Routine to display error messages and set the error flag. Errors are called with `displayError(n)`, where n is one
 * of the `CalcError` codes.
 */
internal fun CalcEngine.displayError(nError: Int) {
    val errorString = text.getString(99 + (nError and 0xFFFF)) // IDS_ERRORS_FIRST + SCODE_CODE(nError)
    setPrimaryDisplay(errorString, true)
    bError = true // Set error flag. Only cleared with CLEAR or CENTR.
    historyCollector.clearHistoryLine(errorString)
}

/** Routines to perform the standard operations: and, or, xor, not, shifts, add, subtract, multiply, divide, modulo and power. */
internal fun CalcEngine.doOperation(operation: Int, lhs: Rational, rhs: Rational): Rational {
    with(math) {
        // Remove any variance in how 0 could be represented in rat e.g. -0, 0/n, etc.
        var result = if (ne(lhs, Rational.of(0))) lhs else Rational.of(0)
        try {
            when (operation) {
                Idc.IDC_AND -> result = result and rhs
                Idc.IDC_OR -> result = result or rhs
                Idc.IDC_XOR -> result = result xor rhs
                Idc.IDC_NAND -> result = (result and rhs) xor getChopNumber()
                Idc.IDC_NOR -> result = (result or rhs) xor getChopNumber()
                Idc.IDC_RSHF -> {
                    if (fIntegerMode && ge(result, Rational.of(dwWordBitWidth))) { // Lsh/Rsh >= than current word size is always 0
                        throw CalcException(CalcError.NORESULT)
                    }
                    val w64Bits = toUInt64(rhs)
                    val msb = ((w64Bits ushr (dwWordBitWidth - 1)) and 1L) != 0L
                    val holdVal = result
                    result = rhs shr holdVal
                    if (msb) {
                        result = integer(result)
                        var tempRat = getChopNumber() shr holdVal
                        tempRat = integer(tempRat)
                        result = result or (tempRat xor getChopNumber())
                    }
                }
                Idc.IDC_RSHFL -> {
                    if (fIntegerMode && ge(result, Rational.of(dwWordBitWidth))) throw CalcException(CalcError.NORESULT)
                    result = rhs shr result
                }
                Idc.IDC_LSHF -> {
                    if (fIntegerMode && ge(result, Rational.of(dwWordBitWidth))) throw CalcException(CalcError.NORESULT)
                    result = rhs shl result
                }
                Idc.IDC_ADD -> result = result + rhs
                Idc.IDC_SUB -> result = rhs - result
                Idc.IDC_MUL -> result = result * rhs
                Idc.IDC_DIV, Idc.IDC_MOD -> {
                    var iNumeratorSign = 1
                    var iDenominatorSign = 1
                    var temp = result
                    result = rhs
                    if (fIntegerMode) {
                        var w64Bits = toUInt64(rhs)
                        var msb = ((w64Bits ushr (dwWordBitWidth - 1)) and 1L) != 0L
                        if (msb) {
                            result = (rhs xor getChopNumber()) + Rational.of(1)
                            iNumeratorSign = -1
                        }
                        w64Bits = toUInt64(temp)
                        msb = ((w64Bits ushr (dwWordBitWidth - 1)) and 1L) != 0L
                        if (msb) {
                            temp = (temp xor getChopNumber()) + Rational.of(1)
                            iDenominatorSign = -1
                        }
                    }
                    if (operation == Idc.IDC_DIV) {
                        result = result / temp
                        if (fIntegerMode && (iNumeratorSign * iDenominatorSign) == -1) result = -(integer(result))
                    } else {
                        if (fIntegerMode) {
                            // Programmer mode, use remrat (remainder after division)
                            result = result % temp
                            if (iNumeratorSign == -1) result = -(integer(result))
                        } else {
                            // other modes, use modrat (modulus after division)
                            result = mod(result, temp)
                        }
                    }
                }
                Idc.IDC_PWR -> result = pow(rhs, result) // Calculates rhs to the result(th) power.
                Idc.IDC_ROOT -> result = root(rhs, result) // Calculates rhs to the result(th) root.
                Idc.IDC_LOGBASEY -> result = log(rhs) / log(result)
            }
        } catch (e: CalcException) {
            displayError(e.code)
            // On error, return the original value
            result = lhs
        }
        return result
    }
}
