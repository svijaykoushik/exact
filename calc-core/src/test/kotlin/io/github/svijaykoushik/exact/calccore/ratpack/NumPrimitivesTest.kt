package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NumPrimitivesTest {
    @Test
    fun replayOfGeneratedNumberPrimitiveVectorsHasNoDifferences() {
        val vectors = TestRpVectors.load("ratpack-numprim.tsv")
        val started = System.nanoTime()
        val mismatches = RpReplay.replay(vectors, RpKotlinEngine())
        val ms = (System.nanoTime() - started) / 1_000_000
        println("replayed ${vectors.size} number-primitive vectors in $ms ms, ${mismatches.size} differences")
        assertTrue(
            "${mismatches.size} of ${vectors.size} differ; first: ${mismatches.take(10).joinToString("\n")}",
            mismatches.isEmpty(),
        )
    }

    @Test
    fun smallHandCheckedCases() {
        val n = { s: String -> RawCodec.number(s) }
        assertEquals("+:0:7", Num.addnum(n("+:0:3"), n("+:0:4"), 10).toString())
        assertEquals("+:0:4,1", Num.addnum(n("+:0:7"), n("+:0:7"), 10).toString()) // 14 = 4 + 1*10
        assertEquals("+:0:2", Num.addnum(n("+:0:5"), n("-:0:3"), 10).toString())
        assertEquals("-:0:2", Num.addnum(n("+:0:3"), n("-:0:5"), 10).toString())
        assertEquals("+:0:3,6", Num.mulnum(n("+:0:7"), n("+:0:9"), 10).toString()) // 63 = 3 + 6*10, least significant limb first
        assertEquals("+:0:1", Num.remnum(n("+:0:7"), n("+:0:3"), 10).toString())
        assertEquals("+:0:3", Num.gcd(n("+:0:9"), n("+:0:6")).toString())
        assertTrue(Num.lessnum(n("+:0:3"), n("-:0:5")))
        assertTrue(Num.equnum(n("+:0:5"), n("-:0:5"))) // comparisons ignore sign
        assertEquals("+:0:a", Num.i32tonum(10, BASEX).toString())
        assertEquals("-:0:1,1", Num.i32tonum(-3, 2).toString())
    }

    @Test
    fun remainderByZeroRaisesInsteadOfLooping() {
        try {
            Num.remnum(RawCodec.number("+:0:5"), RawCodec.number("+:0:0"), 10)
            org.junit.Assert.fail("expected CalcException")
        } catch (e: CalcException) {
            assertEquals(CalcError.INVALIDRANGE, e.code)
        }
    }
}
