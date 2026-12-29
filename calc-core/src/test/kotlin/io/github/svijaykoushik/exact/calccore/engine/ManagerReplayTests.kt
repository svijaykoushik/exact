package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.vectors.EngineReplay
import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import io.github.svijaykoushik.exact.calccore.vectors.Vector
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Replays a committed oracle vector file through the Kotlin manager and engine. Every comparison is exact; any
 * difference fails and names the shortest failing prefix of each sequence. One class per file and order so that Gradle
 * runs them in parallel forks.
 */
/** The provider a file's `# separators:` header asks for; en-US without one. */
internal fun providerFor(file: String): ResourceProvider {
    val s = TestVectors.separators(file) ?: return DefaultResourceProvider
    return LocaleResourceProvider(
        LocalizationSettings(LocaleData(decimalSeparator = s.decimal, groupSeparator = s.thousand, grouping = s.grouping)),
    )
}

abstract class ManagerReplayBase(private val file: String, private val reversed: Boolean) {
    /** In reversed order a vector that leaks state into the next one is caught; a new manager per vector keeps it clean. */
    @Test
    fun replay() {
        val exclusions = TestVectors.replayExclusions()
        val loaded: List<Vector> = TestVectors.load(file).filter { it.id !in exclusions }
        val vectors = if (reversed) loaded.asReversed() else loaded
        val report = EngineReplay.replay(vectors, ManagerVectorEngine(provider = providerFor(file)))
        assertTrue("$file${if (reversed) " (reversed)" else ""}: $report", report.ok)
    }
}

class UpstreamManagerReplayTest : ManagerReplayBase("upstream-manager.tsv", false)
class UpstreamManagerReversedReplayTest : ManagerReplayBase("upstream-manager.tsv", true)
class OracleGeneratedReplayTest : ManagerReplayBase("oracle-generated.tsv", false)
class OracleGeneratedReversedReplayTest : ManagerReplayBase("oracle-generated.tsv", true)
class EngineBasicReplayTest : ManagerReplayBase("engine-basic.tsv", false)
class EngineBasicReversedReplayTest : ManagerReplayBase("engine-basic.tsv", true)
class EngineScientificReplayTest : ManagerReplayBase("engine-scientific.tsv", false)
class EngineScientificReversedReplayTest : ManagerReplayBase("engine-scientific.tsv", true)
class EngineProgrammerReplayTest : ManagerReplayBase("engine-programmer.tsv", false)
class EngineProgrammerReversedReplayTest : ManagerReplayBase("engine-programmer.tsv", true)
class EngineLongReplayTest : ManagerReplayBase("engine-long.tsv", false)
class EngineLongReversedReplayTest : ManagerReplayBase("engine-long.tsv", true)
class MemoryHistoryReplayTest : ManagerReplayBase("memory-history.tsv", false)
class MemoryHistoryReversedReplayTest : ManagerReplayBase("memory-history.tsv", true)
class EngineLocaleCommaReplayTest : ManagerReplayBase("engine-locale-comma.tsv", false)
class EngineLocaleCommaReversedReplayTest : ManagerReplayBase("engine-locale-comma.tsv", true)
class EngineLocaleDotReplayTest : ManagerReplayBase("engine-locale-dot.tsv", false)
class EngineLocaleDotReversedReplayTest : ManagerReplayBase("engine-locale-dot.tsv", true)
class EngineLocaleIndianReplayTest : ManagerReplayBase("engine-locale-indian.tsv", false)
class EngineLocaleIndianReversedReplayTest : ManagerReplayBase("engine-locale-indian.tsv", true)
class EngineLocaleNoGroupReplayTest : ManagerReplayBase("engine-locale-nogroup.tsv", false)
class EngineLocaleNoGroupReversedReplayTest : ManagerReplayBase("engine-locale-nogroup.tsv", true)
class SessionVectorsManagerReplayTest : ManagerReplayBase("session-vectors.tsv", false)
class SessionVectorsManagerReversedReplayTest : ManagerReplayBase("session-vectors.tsv", true)
