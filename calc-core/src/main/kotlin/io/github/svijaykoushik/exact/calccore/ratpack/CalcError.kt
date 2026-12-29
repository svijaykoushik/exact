// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/CalcErr.h

package io.github.svijaykoushik.exact.calccore.ratpack

/** Calculation error codes raised by Ratpack (the values of `CALC_E_*`, as signed 32-bit patterns). */
internal object CalcError {
    const val DIVIDEBYZERO: Int = 0x80000000.toInt()
    const val DOMAIN: Int = 0x80000001.toInt()
    const val INDEFINITE: Int = 0x80000002.toInt()
    const val POSINFINITY: Int = 0x80000003.toInt()
    const val NEGINFINITY: Int = 0x80000004.toInt()
    const val INVALIDRANGE: Int = 0x80000006.toInt()
    const val OUTOFMEMORY: Int = 0x80000007.toInt()
    const val OVERFLOW: Int = 0x80000008.toInt()
    const val NORESULT: Int = 0x80000009.toInt()
}

/** What upstream throws as a bare integer (`throw(CALC_E_DIVIDEBYZERO)`). */
internal class CalcException(val code: Int) : RuntimeException("calculation error 0x" + Integer.toHexString(code))
