// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/scicomm.cpp, src/CalcManager/CEngine/calc.cpp, src/CalcManager/Header Files/CalcEngine.h, src/Calculator.ViewModels/Common/EngineResourceProvider.cs

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.AngleType

/** `IResourceProvider`: where the engine gets its localized strings. */
internal fun interface ResourceProvider {
    /** The string for a resource id, or empty when there is none. */
    fun getCEngineString(id: String): String
}

/** The en-US provider: what the oracle's resource provider answers. */
internal object DefaultResourceProvider : ResourceProvider {
    override fun getCEngineString(id: String): String = EngineStrings.table[id] ?: ""
}

/** `FunctionNameElement`: the names a function has per angle type, inverted or not. */
private class FunctionNameElement(
    val degreeString: String,
    val inverseDegreeString: String = "",
    val radString: String = "",
    val inverseRadString: String = "",
    val gradString: String = "",
    val inverseGradString: String = "",
    val programmerModeString: String = "",
) {
    val hasAngleStrings = radString.isNotEmpty() || inverseRadString.isNotEmpty() || gradString.isNotEmpty() || inverseGradString.isNotEmpty()
}

/** The table of engine strings (`s_engineStrings`) and the operator-name lookups built on it. One per calculator manager. */
internal class EngineText(provider: ResourceProvider) {
    private val strings = HashMap<String, String>()

    init {
        for (sid in G_SIDS) {
            val s = provider.getCEngineString(sid)
            if (s.isNotEmpty()) strings[sid] = s
        }
    }

    /** `GetString`: empty for an unknown id, as upstream's map lookup yields. */
    fun getString(ids: String): String = strings[ids] ?: ""

    fun getString(ids: Int): String = getString(ids.toString())

    fun set(ids: String, value: String) {
        strings[ids] = value
    }

    fun opCodeToString(opCode: Int): String = getString(idStrFromCmdId(opCode))

    fun opCodeToUnaryString(opCode: Int, inv: Boolean, angleType: AngleType): String {
        var ids = ""
        val element = OPERATOR_STRING_TABLE[opCode]
        if (element != null) {
            if (!element.hasAngleStrings || angleType == AngleType.Degrees) {
                if (inv) ids = element.inverseDegreeString
                if (ids.isEmpty()) ids = element.degreeString
            } else if (angleType == AngleType.Radians) {
                if (inv) ids = element.inverseRadString
                if (ids.isEmpty()) ids = element.radString
            } else if (angleType == AngleType.Gradians) {
                if (inv) ids = element.inverseGradString
                if (ids.isEmpty()) ids = element.gradString
            }
        }
        if (ids.isNotEmpty()) return getString(ids)
        // If we didn't find an ID in the table, use the op code.
        return opCodeToString(opCode)
    }

    fun opCodeToBinaryString(opCode: Int, isIntegerMode: Boolean): String {
        var ids = ""
        val element = OPERATOR_STRING_TABLE[opCode]
        if (element != null) {
            ids = if (isIntegerMode && element.programmerModeString.isNotEmpty()) element.programmerModeString else element.degreeString
        }
        if (ids.isNotEmpty()) return getString(ids)
        return opCodeToString(opCode)
    }

    companion object {
        fun idStrFromCmdId(id: Int): Int = id - Idc.IDC_FIRSTCONTROL + Idc.IDS_ENGINESTR_FIRST

        /** `g_sids`: the ids `LoadEngineStrings` asks the provider for. */
        private val G_SIDS: List<String> = EngineStrings.loadedIds

        private val OPERATOR_STRING_TABLE: Map<Int, FunctionNameElement> = mapOf(
            Idc.IDC_CHOP to FunctionNameElement("", Sids.SIDS_FRAC),
            Idc.IDC_SIN to FunctionNameElement(Sids.SIDS_SIND, Sids.SIDS_ASIND, Sids.SIDS_SINR, Sids.SIDS_ASINR, Sids.SIDS_SING, Sids.SIDS_ASING),
            Idc.IDC_COS to FunctionNameElement(Sids.SIDS_COSD, Sids.SIDS_ACOSD, Sids.SIDS_COSR, Sids.SIDS_ACOSR, Sids.SIDS_COSG, Sids.SIDS_ACOSG),
            Idc.IDC_TAN to FunctionNameElement(Sids.SIDS_TAND, Sids.SIDS_ATAND, Sids.SIDS_TANR, Sids.SIDS_ATANR, Sids.SIDS_TANG, Sids.SIDS_ATANG),
            Idc.IDC_SINH to FunctionNameElement("", Sids.SIDS_ASINH),
            Idc.IDC_COSH to FunctionNameElement("", Sids.SIDS_ACOSH),
            Idc.IDC_TANH to FunctionNameElement("", Sids.SIDS_ATANH),
            Idc.IDC_SEC to FunctionNameElement(Sids.SIDS_SECD, Sids.SIDS_ASECD, Sids.SIDS_SECR, Sids.SIDS_ASECR, Sids.SIDS_SECG, Sids.SIDS_ASECG),
            Idc.IDC_CSC to FunctionNameElement(Sids.SIDS_CSCD, Sids.SIDS_ACSCD, Sids.SIDS_CSCR, Sids.SIDS_ACSCR, Sids.SIDS_CSCG, Sids.SIDS_ACSCG),
            Idc.IDC_COT to FunctionNameElement(Sids.SIDS_COTD, Sids.SIDS_ACOTD, Sids.SIDS_COTR, Sids.SIDS_ACOTR, Sids.SIDS_COTG, Sids.SIDS_ACOTG),
            Idc.IDC_SECH to FunctionNameElement(Sids.SIDS_SECH, Sids.SIDS_ASECH),
            Idc.IDC_CSCH to FunctionNameElement(Sids.SIDS_CSCH, Sids.SIDS_ACSCH),
            Idc.IDC_COTH to FunctionNameElement(Sids.SIDS_COTH, Sids.SIDS_ACOTH),
            Idc.IDC_LN to FunctionNameElement("", Sids.SIDS_POWE),
            Idc.IDC_SQR to FunctionNameElement(Sids.SIDS_SQR),
            Idc.IDC_CUB to FunctionNameElement(Sids.SIDS_CUBE),
            Idc.IDC_FAC to FunctionNameElement(Sids.SIDS_FACT),
            Idc.IDC_REC to FunctionNameElement(Sids.SIDS_RECIPROC),
            Idc.IDC_DMS to FunctionNameElement("", Sids.SIDS_DEGREES),
            Idc.IDC_SIGN to FunctionNameElement(Sids.SIDS_NEGATE),
            Idc.IDC_DEGREES to FunctionNameElement(Sids.SIDS_DEGREES),
            Idc.IDC_POW2 to FunctionNameElement(Sids.SIDS_TWOPOWX),
            Idc.IDC_LOGBASEY to FunctionNameElement(Sids.SIDS_LOGBASEY),
            Idc.IDC_ABS to FunctionNameElement(Sids.SIDS_ABS),
            Idc.IDC_CEIL to FunctionNameElement(Sids.SIDS_CEIL),
            Idc.IDC_FLOOR to FunctionNameElement(Sids.SIDS_FLOOR),
            Idc.IDC_NAND to FunctionNameElement(Sids.SIDS_NAND),
            Idc.IDC_NOR to FunctionNameElement(Sids.SIDS_NOR),
            Idc.IDC_RSHFL to FunctionNameElement(Sids.SIDS_RSH),
            Idc.IDC_RORC to FunctionNameElement(Sids.SIDS_ROR),
            Idc.IDC_ROLC to FunctionNameElement(Sids.SIDS_ROL),
            Idc.IDC_CUBEROOT to FunctionNameElement(Sids.SIDS_CUBEROOT),
            Idc.IDC_MOD to FunctionNameElement(Sids.SIDS_MOD, "", "", "", "", "", Sids.SIDS_PROGRAMMER_MOD),
        )
    }
}

/**
 * `EngineResourceProvider` (Calculator.ViewModels): answers `sDecimal`, `sThousand` and `sGrouping` from the locale
 * settings and every other id from the engine string table.
 */
internal class LocaleResourceProvider(private val settings: io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings) : ResourceProvider {
    override fun getCEngineString(id: String): String = when (id) {
        "sDecimal" -> settings.getDecimalSeparatorStr()
        "sThousand" -> settings.getNumberGroupingSeparatorStr()
        "sGrouping" -> settings.getNumberGroupingStr()
        else -> DefaultResourceProvider.getCEngineString(id)
    }
}
