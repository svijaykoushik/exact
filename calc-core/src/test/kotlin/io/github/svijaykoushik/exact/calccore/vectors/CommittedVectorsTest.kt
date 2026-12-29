package io.github.svijaykoushik.exact.calccore.vectors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommittedVectorsTest {
    @Test
    fun committedVectorFilesLoadAndValidate() {
        val table = TestVectors.commandTable()
        val ops = TestVectors.operationTable()
        for (name in TestVectors.vectorFileNames) {
            VectorFile.checkAttribution(TestVectors.text(name), name)
            val vectors = TestVectors.load(name)
            assertTrue("$name is empty", vectors.isNotEmpty())
            VectorFile.checkCommands(vectors, table, ops)
        }
        val all = TestVectors.loadAll()
        assertTrue("expected the 163 extracted upstream vectors", all.count { it.id.startsWith("upstream-manager/") } == 163)
        assertTrue(all.any { it.id.startsWith("oracle/") })
    }

    @Test
    fun knownUpstreamVectorsAreExactlyAsWrittenByMicrosoft() {
        val v = TestVectors.load("upstream-manager.tsv").first { it.id == "upstream-manager/CalculatorManagerTestStandard/4" }
        assertEquals("7", v.primary)
        assertEquals("4 + 3=", v.expression)
        assertEquals(listOf("Command2", "CommandADD", "Command3", "CommandEQU", "Command4", "CommandEQU"), v.commands)
    }

    @Test
    fun commandTableMatchesUpstreamIds() {
        val t = TestVectors.commandTable()
        assertEquals(0, t["CommandNULL"])
        assertEquals(93, t["CommandADD"])
        assertEquals(121, t["CommandEQU"])
        assertEquals(130, t["Command0"])
        assertEquals(t["CommandNot"], t["CommandCOM"])
    }
}
