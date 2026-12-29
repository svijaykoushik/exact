// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/CalcUtils.cpp

package io.github.svijaykoushik.exact.calccore.engine

internal fun isOpInRange(op: Int, x: Int, y: Int): Boolean = op >= x && op <= y

internal fun isBinOpCode(opCode: Int): Boolean =
    isOpInRange(opCode, Idc.IDC_AND, Idc.IDC_PWR) || isOpInRange(opCode, Idc.IDC_BINARYEXTENDEDFIRST, Idc.IDC_BINARYEXTENDEDLAST)

internal fun isUnaryOpCode(opCode: Int): Boolean =
    isOpInRange(opCode, Idc.IDC_UNARYFIRST, Idc.IDC_UNARYLAST) || isOpInRange(opCode, Idc.IDC_UNARYEXTENDEDFIRST, Idc.IDC_UNARYEXTENDEDLAST)

internal fun isDigitOpCode(opCode: Int): Boolean = isOpInRange(opCode, Idc.IDC_0, Idc.IDC_F)

internal fun isGuiSettingOpCode(opCode: Int): Boolean {
    if (isOpInRange(opCode, Idc.IDM_HEX, Idc.IDM_BIN) || isOpInRange(opCode, Idc.IDM_QWORD, Idc.IDM_BYTE) ||
        isOpInRange(opCode, Idc.IDM_DEG, Idc.IDM_GRAD)
    ) {
        return true
    }
    return when (opCode) {
        Idc.IDC_INV, Idc.IDC_FE, Idc.IDC_MCLEAR, Idc.IDC_BACK, Idc.IDC_EXP, Idc.IDC_STORE, Idc.IDC_MPLUS, Idc.IDC_MMINUS -> true
        else -> false
    }
}
