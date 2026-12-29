package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvTest {
    @Test
    fun replayOfGeneratedConversionVectorsHasNoDifferences() {
        val vectors = TestRpVectors.load("ratpack-conv.tsv")
        val mismatches = RpReplay.replay(vectors, RpKotlinEngine())
        assertTrue(
            "${mismatches.size} of ${vectors.size} differ; first: ${mismatches.take(10).joinToString("\n")}",
            mismatches.isEmpty(),
        )
    }

    @Test
    fun integerLimits() {
        // INT_MIN keeps its own sign flip (upstream multiplies by -1 and wraps), UINT_MAX is positive.
        assertEquals("-:0:0,1", Num.i32tonum(Int.MIN_VALUE, BASEX).toString())
        assertEquals("+:0:7fffffff,1", Num.Ui32tonum(-1, BASEX).toString())
        assertEquals("+:0:7fffffff", Num.i32tonum(Int.MAX_VALUE, BASEX).toString())
    }

    @Test
    fun smallConversions() {
        assertEquals("+:0:7|+:0:1", Conv.i32torat(7).toString())
        assertEquals(255, Conv.numtoi32(RawCodec.number("+:0:f,f"), 16))
        assertEquals("+:0:0,2,1", Conv.i32factnum(5, 10).toString()) // 120, least significant digit first
        assertEquals("+:0:8,7", Conv.i32factnum(5, 16).toString()) // 0x78
    }
}
