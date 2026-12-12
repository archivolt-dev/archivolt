package dev.archivolt.eval

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.FactJson
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Consistency of the spike S2 mini ground truth: every edge case is described in `CASES.md`, and every expected-facts
 * file is valid IR that points at existing edge-case files and covers every case.
 */
class SpikeGroundTruthTest {
    private val corpus = File(System.getProperty("archivolt.corpus"))
    private val edgeCases = corpus.resolve("spike-edge-cases")
    private val groundTruth = corpus.resolve("spike-gt")

    private data class Case(val id: String, val file: String, val rule: String, val description: String)

    private val cases: List<Case> by lazy {
        edgeCases.resolve("CASES.md").readLines()
            .filter { it.startsWith("| E") }
            .map { row ->
                val cells = row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }
                assertEquals(5, cells.size, "a case row needs 5 cells: $row")
                Case(id = cells[0], file = cells[1].removeSurrounding("`"), rule = cells[2], description = cells[3])
            }
    }

    private fun sourceFiles(): Set<String> = edgeCases.walkTopDown()
        .filter { it.isFile && it.extension in setOf("java", "kt") }
        .map { it.relativeTo(edgeCases).invariantSeparatorsPath }
        .toSet()

    private fun expectedFacts(name: String): List<Fact>? =
        groundTruth.resolve(name).takeIf { it.isFile }?.let { FactJson.decode(it.readText()) }

    @Test
    fun `every edge-case file is described in CASES md and every description points at a file`() {
        assertTrue(cases.isNotEmpty(), "no cases read from CASES.md")
        assertEquals(sourceFiles(), cases.map { it.file }.toSet())
        assertEquals(cases.size, cases.map { it.id }.toSet().size, "duplicate case id")
    }

    @Test
    fun `every case says what it tests and which rule it belongs to`() {
        for (case in cases) {
            assertTrue(case.description.isNotBlank(), "${case.id} has no description")
            assertTrue(case.rule in setOf("R1", "R2", "R3"), "${case.id} has unknown rule '${case.rule}'")
            val firstLine = edgeCases.resolve(case.file).useLines { it.first() }
            assertTrue(firstLine.startsWith("// ${case.id}:"), "${case.file} must start with a '// ${case.id}:' comment")
        }
    }

    @Test
    fun `expected-facts files are valid IR`() {
        val files = groundTruth.listFiles { file -> file.extension == "json" }.orEmpty()
        for (file in files) {
            val facts = runCatching { FactJson.decode(file.readText()) }.getOrElse { fail("${file.name}: ${it.message}") }
            assertTrue(facts.isNotEmpty(), "${file.name} is empty")
        }
    }

    @Test
    fun `each expected-facts file belongs to one source repository`() {
        val repositoryOf = mapOf(
            "c1-petclinic.json" to "spring-petclinic",
            "c3-petclinic-kotlin.json" to "spring-petclinic-kotlin",
            "edge-cases.json" to "spike-edge-cases",
        )
        for ((name, repositoryId) in repositoryOf) {
            val facts = expectedFacts(name) ?: continue
            assertEquals(setOf(repositoryId), facts.map { it.provenance.repositoryId }.toSet(), name)
        }
        val unknown = groundTruth.listFiles { file -> file.extension == "json" }.orEmpty().map { it.name } - repositoryOf.keys
        assertEquals(emptyList(), unknown, "expected-facts files missing from the repository map")
    }

    @Test
    fun `edge-case facts point at existing files and cover every case`() {
        val facts = expectedFacts("edge-cases.json") ?: return
        val referenced = facts.map { it.provenance.file }.toSet()
        assertEquals(emptySet(), referenced - sourceFiles(), "facts point at files that do not exist")
        assertEquals(emptySet(), cases.map { it.file }.toSet() - referenced, "cases without expected facts")
    }
}
