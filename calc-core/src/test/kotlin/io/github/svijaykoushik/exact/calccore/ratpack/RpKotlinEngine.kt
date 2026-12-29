package io.github.svijaykoushik.exact.calccore.ratpack

/**
 * The Kotlin port presented to the vector replay: decodes operands, applies the history to a fresh
 * context, runs the operation and encodes the result like the oracle.
 */
class RpKotlinEngine : RpEngine {
    private val contexts = HashMap<List<Pair<Int, Int>>, RatContext>()

    private fun context(history: List<Pair<Int, Int>>): RatContext = contexts.getOrPut(history) {
        RatContext().also { ctx ->
            for ((radix, precision) in history) ctx.configure(radix, precision)
        }
    }

    override fun execute(vector: RpVector): String {
        val ctx = context(vector.history)
        val o = vector.operands
        val radix = vector.radix
        val prec = vector.precision
        fun n(i: Int) = RawCodec.number(o[i])
        fun r(i: Int) = RawCodec.rat(o[i])
        fun text(i: Int) = io.github.svijaykoushik.exact.calccore.vectors.VectorFile.unescape(o[i])
        fun int(i: Int) = o[i].toLong().toInt()
        fun bool(b: Boolean) = if (b) "true" else "false"
        return when (vector.op) {
            "const" -> constant(ctx, o[0])
            "StringToNumber" -> RatText.stringToNumber(ctx, text(0), radix, prec)?.toString() ?: "null"
            "StringToRat" -> RatText.stringToRat(ctx, o[0] == "true", text(1), o[2] == "true", text(3), radix, prec)?.toString() ?: "null"
            "NumberToString" -> escape(RatText.numberToString(ctx, n(0), NumberFormat.entries[int(1)], radix, prec))
            "RatToString" -> escape(RatText.ratToString(ctx, r(0), NumberFormat.entries[int(1)], radix, prec))
            "exprat" -> RatExp.exprat(ctx, r(0), radix, prec).toString()
            "_exprat" -> RatExp._exprat(ctx, r(0), prec).toString()
            "lograt" -> RatExp.lograt(ctx, r(0), prec).toString()
            "_lograt" -> RatExp._lograt(ctx, r(0), prec).toString()
            "log10rat" -> RatExp.log10rat(ctx, r(0), prec).toString()
            "powrat" -> RatExp.powrat(ctx, r(0), r(1), radix, prec).toString()
            "rootrat" -> RatExp.rootrat(ctx, r(0), r(1), radix, prec).toString()
            "sinrat" -> RatTrig.sinrat(ctx, r(0), radix, prec).toString()
            "cosrat" -> RatTrig.cosrat(ctx, r(0), radix, prec).toString()
            "tanrat" -> RatTrig.tanrat(ctx, r(0), radix, prec).toString()
            "asinrat" -> RatTrig.asinrat(ctx, r(0), radix, prec).toString()
            "acosrat" -> RatTrig.acosrat(ctx, r(0), radix, prec).toString()
            "atanrat" -> RatTrig.atanrat(ctx, r(0), radix, prec).toString()
            "sinanglerat" -> RatTrig.sinanglerat(ctx, r(0), AngleType.entries[int(1)], radix, prec).toString()
            "cosanglerat" -> RatTrig.cosanglerat(ctx, r(0), AngleType.entries[int(1)], radix, prec).toString()
            "tananglerat" -> RatTrig.tananglerat(ctx, r(0), AngleType.entries[int(1)], radix, prec).toString()
            "asinanglerat" -> RatTrig.asinanglerat(ctx, r(0), AngleType.entries[int(1)], radix, prec).toString()
            "acosanglerat" -> RatTrig.acosanglerat(ctx, r(0), AngleType.entries[int(1)], radix, prec).toString()
            "atananglerat" -> RatTrig.atananglerat(ctx, r(0), AngleType.entries[int(1)], radix, prec).toString()
            "sinhrat" -> RatHyp.sinhrat(ctx, r(0), radix, prec).toString()
            "coshrat" -> RatHyp.coshrat(ctx, r(0), radix, prec).toString()
            "tanhrat" -> RatHyp.tanhrat(ctx, r(0), radix, prec).toString()
            "asinhrat" -> RatHyp.asinhrat(ctx, r(0), radix, prec).toString()
            "acoshrat" -> RatHyp.acoshrat(ctx, r(0), radix, prec).toString()
            "atanhrat" -> RatHyp.atanhrat(ctx, r(0), prec).toString()
            "factrat" -> RatFact.factrat(ctx, r(0), radix, prec).toString()
            "lshrat" -> RatLogic.lshrat(ctx, r(0), r(1), radix, prec).toString()
            "rshrat" -> RatLogic.rshrat(ctx, r(0), r(1), radix, prec).toString()
            "andrat" -> RatLogic.andrat(ctx, r(0), r(1), radix, prec).toString()
            "orrat" -> RatLogic.orrat(ctx, r(0), r(1), radix, prec).toString()
            "xorrat" -> RatLogic.xorrat(ctx, r(0), r(1), radix, prec).toString()
            "remrat" -> RatArith.remrat(ctx, r(0), r(1)).toString()
            "modrat" -> RatLogic.modrat(ctx, r(0), r(1)).toString()
            "rattoUi64" -> java.lang.Long.toUnsignedString(RatLogic.rattoUi64(ctx, r(0), radix, prec))
            "addnum" -> Num.addnum(n(0), n(1), radix).toString()
            "mulnum" -> Num.mulnum(n(0), n(1), radix).toString()
            "remnum" -> Num.remnum(n(0), n(1), radix).toString()
            "divnum" -> Num.divnum(n(0), n(1), radix, prec).toString()
            "mulnumx" -> Num.mulnumx(n(0), n(1)).toString()
            "divnumx" -> Num.divnumx(ctx, n(0), n(1), prec).toString()
            "numpowi32" -> Num.numpowi32(ctx, n(0), int(1), radix, prec).toString()
            "numpowi32x" -> Num.numpowi32x(n(0), int(1)).toString()
            "gcd" -> Num.gcd(n(0), n(1)).toString()
            "equnum" -> bool(Num.equnum(n(0), n(1)))
            "lessnum" -> bool(Num.lessnum(n(0), n(1)))
            "zernum" -> bool(Num.zernum(n(0)))
            "i32tonum" -> Num.i32tonum(int(0), radix).toString()
            "Ui32tonum" -> Num.Ui32tonum(int(0), radix).toString()
            "i32torat" -> Conv.i32torat(int(0)).toString()
            "Ui32torat" -> Conv.Ui32torat(int(0)).toString()
            "numtorat" -> Conv.numtorat(n(0), radix).toString()
            "nRadixxtonum" -> Conv.nRadixxtonum(ctx, n(0), radix, prec).toString()
            "numtonRadixx" -> Conv.numtonRadixx(n(0), radix).toString()
            "numtoi32" -> Conv.numtoi32(n(0), radix).toString()
            "i32factnum" -> Conv.i32factnum(int(0), radix).toString()
            "i32prodnum" -> Conv.i32prodnum(int(0), int(1), radix).toString()
            "addrat" -> RatArith.addrat(ctx, r(0), r(1), prec).toString()
            "subrat" -> RatArith.subrat(ctx, r(0), r(1), prec).toString()
            "_addrat" -> RatArith._addrat(ctx, r(0), r(1), prec).toString()
            "_subrat" -> RatArith._subrat(ctx, r(0), r(1), prec).toString()
            "mulrat" -> RatArith.mulrat(ctx, r(0), r(1), prec).toString()
            "divrat" -> RatArith.divrat(ctx, r(0), r(1), prec).toString()
            "rat_equ" -> bool(RatArith.rat_equ(ctx, r(0), r(1), prec))
            "rat_neq" -> bool(RatArith.rat_neq(ctx, r(0), r(1), prec))
            "rat_lt" -> bool(RatArith.rat_lt(ctx, r(0), r(1), prec))
            "rat_le" -> bool(RatArith.rat_le(ctx, r(0), r(1), prec))
            "rat_gt" -> bool(RatArith.rat_gt(ctx, r(0), r(1), prec))
            "rat_ge" -> bool(RatArith.rat_ge(ctx, r(0), r(1), prec))
            "trimit" -> RatArith.trimit(ctx, r(0), prec).toString()
            "gcdrat" -> RatArith.gcdrat(r(0), prec, ctx).toString()
            "flatrat" -> RatArith.flatrat(ctx, r(0), radix, prec).toString()
            "intrat" -> RatArith.intrat(ctx, r(0), radix, prec).toString()
            "fracrat" -> RatArith.fracrat(ctx, r(0), radix, prec).toString()
            "ratpowi32" -> RatArith.ratpowi32(ctx, r(0), int(1), prec).toString()
            "rattoi32" -> RatArith.rattoi32(ctx, r(0), radix, prec).toString()
            "rattoUi32" -> Integer.toUnsignedString(RatArith.rattoUi32(ctx, r(0), radix, prec))
            else -> throw UnsupportedOperationException("operation ${vector.op} is not ported yet")
        }
    }

    private fun constant(ctx: RatContext, name: String): String = when {
        name == "g_ratio" -> ctx.ratio.toString()
        ctx.numOrNull(name) != null -> ctx.numOrNull(name).toString()
        ctx.ratOrNull(name) != null -> ctx.ratOrNull(name).toString()
        else -> "null"
    }

    private fun escape(s: String): String = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")
}
