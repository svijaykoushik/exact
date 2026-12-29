package io.github.svijaykoushik.exact.calccore.vectors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommittedVectorsAccountingTest {
    @Test
    fun everyManagerVectorFileIsReplayedOrItsVectorsAreListed() {
        val onDisk = TestVectors.managerVectorFilesOnDisk().toSet()
        val replayed = TestVectors.vectorFileNames.toSet()
        assertEquals("manager vector files on disk that the replay does not cover", emptySet<String>(), onDisk - replayed)
        assertEquals("replayed files that do not exist", emptySet<String>(), replayed - onDisk)
    }

    @Test
    fun exclusionsNameExistingVectorsAndGiveReasons() {
        val ids = TestVectors.loadAll().map { it.id }.toSet()
        for ((id, reason) in TestVectors.replayExclusions()) {
            assertTrue("excluded id $id is not a committed vector", id in ids)
            assertTrue("exclusion $id has no reason", reason.isNotBlank())
        }
    }

    @Test
    fun engineVectorsDeclareCallbacksAndPrefixIdsAreConsistent() {
        for (name in listOf("engine-basic.tsv", "engine-scientific.tsv", "engine-programmer.tsv", "engine-long.tsv")) {
            val vs = TestVectors.load(name)
            assertTrue("$name is empty", vs.isNotEmpty())
            assertTrue("$name has a vector without callbacks", vs.all { it.callbacks != null })
        }
        // A prefix vector's commands extend the previous prefix of the same sequence by exactly one key.
        for (name in listOf("engine-basic.tsv", "engine-scientific.tsv", "engine-programmer.tsv")) {
            val bySeq = TestVectors.load(name).groupBy { EngineReplay.splitPrefixId(it.id).first }
            for ((seq, vs) in bySeq) {
                vs.forEachIndexed { i, v ->
                    assertEquals("$seq prefix ${i + 1}", i + 1, v.commands.size)
                    if (i > 0) assertEquals(vs[i - 1].commands, v.commands.dropLast(1))
                }
            }
        }
    }

    @Test
    fun memoryHistoryVectorsDeclareCallbacksAndStateAndUseOperations() {
        val vs = TestVectors.load("memory-history.tsv")
        assertTrue(vs.all { it.callbacks != null && it.state != null })
        val ops = TestVectors.operationTable()
        val used = vs.flatMap { it.commands }.mapNotNull { VectorFile.parseOperation(it, ops)?.name }.toSet()
        assertEquals("operations of manager-ops.tsv that no vector uses", emptySet<String>(), ops.keys - used)
    }
}
