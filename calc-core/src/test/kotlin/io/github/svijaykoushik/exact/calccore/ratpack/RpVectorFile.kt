package io.github.svijaykoushik.exact.calccore.ratpack

import io.github.svijaykoushik.exact.calccore.vectors.VectorFile
import io.github.svijaykoushik.exact.calccore.vectors.VectorFormatException

/** One Ratpack operation vector (see testdata/README.md, "Ratpack operation vectors"). */
data class RpVector(
    val id: String,
    val history: List<Pair<Int, Int>>,
    val op: String,
    val radix: Long,
    val precision: Int,
    val operands: List<String>,
    val expected: String,
    val provenance: String,
)

enum class Kind { NUM, RAT, INT, TEXT, BOOL, NAME }

/** Operand kinds per operation: used to validate vectors and to decode operands. */
object RpOps {
    private val numNum = listOf(Kind.NUM, Kind.NUM)
    private val ratRat = listOf(Kind.RAT, Kind.RAT)
    private val ratOnly = listOf(Kind.RAT)
    private val ratAngle = listOf(Kind.RAT, Kind.INT)
    val kinds: Map<String, List<Kind>> = mapOf(
        "const" to listOf(Kind.NAME),
        "addnum" to numNum, "mulnum" to numNum, "remnum" to numNum, "divnum" to numNum,
        "mulnumx" to numNum, "divnumx" to numNum, "gcd" to numNum, "equnum" to numNum, "lessnum" to numNum,
        "numpowi32" to listOf(Kind.NUM, Kind.INT), "numpowi32x" to listOf(Kind.NUM, Kind.INT),
        "zernum" to listOf(Kind.NUM),
        "i32tonum" to listOf(Kind.INT), "Ui32tonum" to listOf(Kind.INT),
        "i32torat" to listOf(Kind.INT), "Ui32torat" to listOf(Kind.INT),
        "numtorat" to listOf(Kind.NUM), "nRadixxtonum" to listOf(Kind.NUM), "numtonRadixx" to listOf(Kind.NUM),
        "numtoi32" to listOf(Kind.NUM), "i32factnum" to listOf(Kind.INT), "i32prodnum" to listOf(Kind.INT, Kind.INT),
        "rattoi32" to listOf(Kind.RAT), "rattoUi32" to listOf(Kind.RAT), "rattoUi64" to listOf(Kind.RAT),
        "addrat" to ratRat, "subrat" to ratRat, "_addrat" to ratRat, "_subrat" to ratRat, "mulrat" to ratRat, "divrat" to ratRat,
        "rat_equ" to ratRat, "rat_neq" to ratRat, "rat_lt" to ratRat, "rat_le" to ratRat, "rat_gt" to ratRat, "rat_ge" to ratRat,
        "trimit" to listOf(Kind.RAT), "gcdrat" to listOf(Kind.RAT), "flatrat" to listOf(Kind.RAT),
        "intrat" to listOf(Kind.RAT), "fracrat" to listOf(Kind.RAT), "ratpowi32" to listOf(Kind.RAT, Kind.INT),
        "StringToNumber" to listOf(Kind.TEXT), "StringToRat" to listOf(Kind.BOOL, Kind.TEXT, Kind.BOOL, Kind.TEXT),
        "exprat" to ratOnly, "sinrat" to ratOnly, "cosrat" to ratOnly, "tanrat" to ratOnly, "asinrat" to ratOnly, "acosrat" to ratOnly,
        "atanrat" to ratOnly, "sinhrat" to ratOnly, "coshrat" to ratOnly, "tanhrat" to ratOnly, "asinhrat" to ratOnly, "acoshrat" to ratOnly,
        "factrat" to ratOnly, "_exprat" to ratOnly, "lograt" to ratOnly, "_lograt" to ratOnly, "log10rat" to ratOnly, "atanhrat" to ratOnly,
        "powrat" to ratRat, "rootrat" to ratRat, "lshrat" to ratRat, "rshrat" to ratRat, "andrat" to ratRat, "orrat" to ratRat,
        "xorrat" to ratRat, "remrat" to ratRat, "modrat" to ratRat,
        "sinanglerat" to ratAngle, "cosanglerat" to ratAngle, "tananglerat" to ratAngle,
        "asinanglerat" to ratAngle, "acosanglerat" to ratAngle, "atananglerat" to ratAngle,
        "NumberToString" to listOf(Kind.NUM, Kind.INT), "RatToString" to listOf(Kind.RAT, Kind.INT),
    )
}

/** Parses the raw encodings of numbers and rationals (`S:E:L0,L1,...` and `<number>|<number>`). */
object RawCodec {
    private val NUMBER = Regex("^([+-]):(-?[0-9]+):((?:[0-9a-f]{1,8}(?:,[0-9a-f]{1,8})*)?)$")

    internal fun number(raw: String): RpNumber {
        val m = NUMBER.matchEntire(raw) ?: throw IllegalArgumentException("malformed raw number '$raw'")
        val exp = m.groupValues[2].toIntOrNull() ?: throw IllegalArgumentException("exponent out of range in '$raw'")
        val limbs = if (m.groupValues[3].isEmpty()) IntArray(0) else m.groupValues[3].split(",").map { it.toLong(16).toInt() }.toIntArray()
        return RpNumber(if (m.groupValues[1] == "+") 1 else -1, exp, limbs)
    }

    internal fun rat(raw: String): RpRat {
        val parts = raw.split("|")
        if (parts.size != 2) throw IllegalArgumentException("malformed raw rational '$raw'")
        return RpRat(number(parts[0]), number(parts[1]))
    }
}

object RpVectorFile {
    val FIELDS = listOf("id", "history", "op", "radix", "precision", "operands", "expected", "provenance")

    fun parse(text: String, source: String): List<RpVector> {
        val seen = HashSet<String>()
        val out = ArrayList<RpVector>()
        text.split("\n").forEachIndexed { index, line ->
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val where = "$source:${index + 1}"
            val cells = line.split("\t")
            val id = cells[0]
            if (cells.size != FIELDS.size) {
                throw VectorFormatException("$where: vector '$id' has ${cells.size} fields, expected ${FIELDS.size}")
            }
            fun field(i: Int): String = try {
                VectorFile.unescape(cells[i])
            } catch (e: IllegalArgumentException) {
                throw VectorFormatException("$where: vector '$id' field '${FIELDS[i]}': ${e.message}")
            }
            if (id.isEmpty()) throw VectorFormatException("$where: empty vector id")
            if (!seen.add(id)) throw VectorFormatException("$where: duplicate vector id '$id'")
            val op = field(2)
            val kinds = RpOps.kinds[op] ?: throw VectorFormatException("$where: vector '$id' has unknown operation '$op'")
            val history = field(1).let { h ->
                if (h.isEmpty()) emptyList() else h.split(",").map { call ->
                    val p = call.split("/")
                    val r = p.getOrNull(0)?.toIntOrNull()
                    val pr = p.getOrNull(1)?.toIntOrNull()
                    if (p.size != 2 || r == null || pr == null) throw VectorFormatException("$where: vector '$id' has bad history '$h'")
                    r to pr
                }
            }
            val radix = field(3).toLongOrNull() ?: throw VectorFormatException("$where: vector '$id' has bad radix")
            val precision = field(4).toIntOrNull() ?: throw VectorFormatException("$where: vector '$id' has bad precision")
            val operands = field(5).let { if (it.isEmpty() && kinds.isEmpty()) emptyList() else it.split(" ") }
            if (operands.size != kinds.size) {
                throw VectorFormatException("$where: vector '$id' ($op) has ${operands.size} operands, expected ${kinds.size}")
            }
            operands.zip(kinds).forEachIndexed { i, (operand, kind) ->
                val ok = try {
                    when (kind) {
                        Kind.NUM -> { RawCodec.number(operand); true }
                        Kind.RAT -> { RawCodec.rat(operand); true }
                        Kind.INT -> operand.toLongOrNull() != null
                        Kind.BOOL -> operand == "true" || operand == "false"
                        Kind.NAME -> operand.isNotEmpty()
                        Kind.TEXT -> true
                    }
                } catch (e: IllegalArgumentException) {
                    throw VectorFormatException("$where: vector '$id' operand ${i + 1}: ${e.message}")
                }
                if (!ok) throw VectorFormatException("$where: vector '$id' operand ${i + 1} is not a valid ${kind.name.lowercase()}: '$operand'")
            }
            val provenance = field(7)
            if (!provenance.startsWith("oracle ")) throw VectorFormatException("$where: vector '$id' has unrecognised provenance '$provenance'")
            out += RpVector(id, history, op, radix, precision, operands, field(6), provenance)
        }
        return out
    }
}
