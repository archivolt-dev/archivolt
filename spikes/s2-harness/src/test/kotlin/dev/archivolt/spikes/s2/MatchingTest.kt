package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.EndpointDeclaration
import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.FactJson
import dev.archivolt.core.ir.Provenance
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The harness must measure correctly before any candidate is measured with it. */
class MatchingTest {
    private val groundTruth = File(System.getProperty("archivolt.repository")).resolve("corpus/spike-gt")

    // C1 and C3 share class names, so each source is compared on its own, as the harness does.
    private val allFacts: List<Fact> = FactJson.decode(groundTruth.resolve("c1-petclinic.json").readText())

    @Test
    fun `ground truth compared with itself scores 1 everywhere`() {
        val keys = Matching.keys(allFacts)
        assertTrue(keys.size > 50, "too few keys: ${keys.size}")
        val comparison = Matching.compare(keys, keys)
        for (rule in Rule.entries) {
            assertEquals(1.0, comparison.score { it.kind.rule == rule }.f1, "$rule")
        }
    }

    @Test
    fun `a missing fact is exactly one false negative`() {
        val keys = Matching.keys(allFacts)
        val endpoint = allFacts.filterIsInstance<EndpointDeclaration>().first()
        val comparison = Matching.compare(keys, Matching.keys(allFacts - endpoint))
        assertEquals(1, comparison.falseNegatives.size)
        assertEquals(0, comparison.falsePositives.size)
    }

    @Test
    fun `an extra fact is exactly one false positive`() {
        val keys = Matching.keys(allFacts)
        val extra = EndpointDeclaration("org.example.Extra", "extra", "GET", "/extra", Provenance("r", "Extra.java", 1, "test"))
        val comparison = Matching.compare(keys, Matching.keys(allFacts + extra))
        assertEquals(1, comparison.falsePositives.size)
        assertEquals(0, comparison.falseNegatives.size)
    }

    @Test
    fun `a path without a leading slash matches the same path with one`() {
        val provenance = Provenance("r", "A.java", 1, "test")
        val expected = Matching.keys(listOf(EndpointDeclaration("A", "list", "GET", "reports", provenance)))
        val actual = Matching.keys(listOf(EndpointDeclaration("A", "list", "GET", "/reports", provenance)))
        assertEquals(1, Matching.compare(expected, actual).truePositives.size)
    }

    @Test
    fun `facts about the application class are dropped`() {
        val provenance = Provenance("r", "App.java", 1, "test")
        val facts = listOf(
            dev.archivolt.core.ir.ComponentDeclaration("org.example.App", dev.archivolt.core.ir.ComponentKind.CONFIGURATION, listOf("SpringBootApplication"), provenance),
        )
        assertEquals(emptySet(), Matching.keys(facts))
    }
}
