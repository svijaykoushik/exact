package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatContextTest {
    private val constVectors by lazy { TestRpVectors.load("ratpack-const.tsv") }

    private fun dump(history: String, name: String): String =
        constVectors.single { it.history == parseHistory(history) && it.operands == listOf(name) }.expected

    private fun parseHistory(h: String) = if (h.isEmpty()) emptyList() else h.split(",").map { it.substringBefore("/").toInt() to it.substringAfter("/").toInt() }

    @Test
    fun ratioMatchesTheOracleForTheEngineRadixes() {
        for ((history, radix) in listOf("10/32" to 10, "8/32" to 8, "2/32" to 2, "16/16" to 16, "16/64" to 16)) {
            assertEquals("radix $radix", dump(history, "g_ratio").toInt(), RatContext.ratioFor(radix))
        }
    }

    @Test
    fun tableConstantsEqualTheOracleAfterTableBranchHistories() {
        // These histories take the table branch of ChangeConstants: the constants are the precomputed table,
        // except rat_smallest / rat_negsmallest / rat_nRadix, which depend on the arguments.
        val argumentDependent = setOf("rat_smallest", "rat_negsmallest", "rat_nRadix")
        for (history in listOf("10/32", "8/32", "2/32", "16/16", "10/128,10/32")) {
            val ctx = RatContext().also { it.loadPrecomputedConstants() }
            for (name in ctx.constantNames()) {
                if (name in argumentDependent) continue
                val actual = (ctx.numOrNull(name) ?: ctx.rat(name)).toString()
                assertEquals("$name after $history", dump(history, name), actual)
            }
        }
    }

    @Test
    fun everyNonNullConstantAfterATableHistoryIsInTheTableOrArgumentDependent() {
        val ctx = RatContext().also { it.loadPrecomputedConstants() }
        val known = ctx.constantNames().toSet() + setOf("rat_smallest", "rat_negsmallest", "rat_nRadix", "g_ratio")
        for (name in constVectors.filter { it.history == parseHistory("10/32") }.map { it.operands.single() }) {
            if (dump("10/32", name) != "null") assertTrue("$name is not in the table", name in known)
        }
    }

    @Test
    fun beforeTheFirstConfigurationNothingIsSet() {
        assertEquals("0", dump("", "g_ratio"))
        assertEquals("null", dump("", "pi"))
        val ctx = RatContext()
        assertTrue(ctx.constantNames().isEmpty())
        assertNull(ctx.ratOrNull("pi"))
    }

    @Test
    fun growthBranchIsPredictedByTheOraclesConstants() {
        // The growth branch never sets rat_byte, so after a single growth call it is null.
        for ((radix, precision) in listOf(10 to 32, 8 to 32, 2 to 32, 16 to 16, 10 to 128, 16 to 64)) {
            val ctx = RatContext()
            val growth = ctx.needsGrowth(radix, precision)
            assertEquals("$radix/$precision", growth, dump("$radix/$precision", "rat_byte") == "null")
        }
        assertFalse(RatContext().needsGrowth(10, 32))
    }

    @Test
    fun contextsDoNotShareState() {
        val a = RatContext()
        val b = RatContext()
        a.loadPrecomputedConstants()
        a.decimalSeparator = ','
        assertTrue(b.constantNames().isEmpty())
        assertEquals('.', b.decimalSeparator)
        assertEquals("+:0:1", a.num("num_one").toString())
        assertEquals(2880, b.bitsOfPrecision)
    }
}
