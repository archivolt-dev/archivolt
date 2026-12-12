package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.FactJson
import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.lang.management.ManagementFactory
import java.lang.management.MemoryType
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.time.measureTimedValue

/** Accuracy of one candidate: per source and per rule × language, plus the named differences. */
@Serializable
data class AccuracyReport(
    val candidate: String,
    val byRuleAndLanguage: Map<String, Score>,
    val bySource: Map<String, Map<String, Score>>,
    /** Mean F1 over the 3 rules × 2 languages: the accuracy criterion of the S2 card. */
    val meanF1: Double,
    val falsePositives: Map<String, List<String>>,
    val falseNegatives: Map<String, List<String>>,
)

/** Parsing time and memory over C1 and C3, repeated as the S2 card asks; measured for all files and per language. */
@Serializable
data class PerformanceReport(
    val candidate: String,
    val warmupRuns: Int,
    val byScope: Map<String, ScopePerformance>,
    /** Peak heap over the measured runs of all files; rough, kept for reference next to the allocation figures. */
    val peakHeapMegabytes: Long,
)

@Serializable
data class ScopePerformance(
    val files: Int,
    val millisecondsPerRun: List<Long>,
    val medianMilliseconds: Long,
    /** JVM heap allocated by the measuring thread per run (median); native memory (tree-sitter) is not included. */
    val medianAllocatedMegabytes: Double,
)

/** Recall on the expected facts of the original case, per broken file of the robustness set. */
@Serializable
data class RobustnessReport(val candidate: String, val recallByFile: Map<String, Double>, val failures: Map<String, String>) {
    val meanRecall: Double get() = recallByFile.values.average()

    /** Mean recall per language (`java`, `kotlin`), so a single-language candidate is not judged on the other. */
    val meanRecallByLanguage: Map<String, Double>
        get() = recallByFile.entries.groupBy { if (it.key.endsWith(".kt")) "kotlin" else "java" }.mapValues { (_, e) -> e.map { it.value }.average() }
}

class Harness(private val corpus: Corpus = Corpus.ofRepository()) {
    private val json = Json { prettyPrint = true }

    /** Runs [candidate] on every source and compares the result with the mini ground truth. */
    fun accuracy(candidate: Candidate): Pair<AccuracyReport, Map<String, List<Fact>>> {
        val produced = mutableMapOf<String, List<Fact>>()
        val comparisons = corpus.sources().associate { source ->
            val facts = candidate.extract(source.root, source.files())
            produced[source.repositoryId] = facts
            val expected = Matching.keys(FactJson.decode(source.groundTruth.readText()))
            source.repositoryId to Matching.compare(expected, Matching.keys(facts))
        }
        val all = Comparison(
            comparisons.values.flatMap { it.truePositives },
            comparisons.values.flatMap { it.falsePositives },
            comparisons.values.flatMap { it.falseNegatives },
        )
        val byRuleAndLanguage = Rule.entries.flatMap { rule ->
            listOf("java", "kotlin").map { language ->
                "$rule/$language" to all.score { it.kind.rule == rule && it.language == language }
            }
        }.toMap()
        val report = AccuracyReport(
            candidate = candidate.name,
            byRuleAndLanguage = byRuleAndLanguage,
            bySource = comparisons.mapValues { (_, comparison) ->
                Rule.entries.associate { rule -> rule.name to comparison.score { it.kind.rule == rule } }
            },
            meanF1 = byRuleAndLanguage.values.map { it.f1 }.average(),
            falsePositives = comparisons.mapValues { (_, comparison) -> comparison.falsePositives.map(Key::toString).sorted() },
            falseNegatives = comparisons.mapValues { (_, comparison) -> comparison.falseNegatives.map(Key::toString).sorted() },
        )
        return report to produced
    }

    /** Parses C1 and C3 [runs] times after [warmupRuns] warm-up runs: all files, then Java and Kotlin files separately. */
    fun performance(candidate: Candidate, runs: Int = 10, warmupRuns: Int = 5): PerformanceReport {
        val sources = corpus.sources().filter { it.repositoryId != "spike-edge-cases" }.map { it to it.files() }
        val scopes = mapOf<String, (SourceFile) -> Boolean>(
            "all" to { true },
            "java" to { it.language == Language.JAVA },
            "kotlin" to { it.language == Language.KOTLIN },
        )
        val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        val heapPools = ManagementFactory.getMemoryPoolMXBeans().filter { it.type == MemoryType.HEAP }
        var peakHeap = 0L
        val byScope = scopes.mapValues { (scope, include) ->
            val selected = sources.map { (source, files) -> source to files.filter(include) }
            val pass = { selected.forEach { (source, files) -> candidate.extract(source.root, files) } }
            repeat(warmupRuns) { pass() }
            System.gc()
            heapPools.forEach { it.resetPeakUsage() }
            val measured = (1..runs).map {
                val before = threads.currentThreadAllocatedBytes
                val time = measureTimedValue { pass() }.duration.inWholeMilliseconds
                time to (threads.currentThreadAllocatedBytes - before)
            }
            if (scope == "all") peakHeap = heapPools.sumOf { it.peakUsage.used } / (1024 * 1024)
            val times = measured.map { it.first }
            ScopePerformance(
                files = selected.sumOf { it.second.size },
                millisecondsPerRun = times,
                medianMilliseconds = times.sorted()[times.size / 2],
                medianAllocatedMegabytes = measured.map { it.second }.sorted()[runs / 2] / (1024.0 * 1024.0),
            )
        }
        return PerformanceReport(candidate.name, warmupRuns, byScope, peakHeap)
    }

    /**
     * Runs [candidate] on each broken file of `spikes/s2-harness/robustness/` alone and measures recall on the
     * expected facts of the case it was copied from. A crash counts as recall 0 and is recorded.
     */
    fun robustness(candidate: Candidate): RobustnessReport {
        val root = corpus.repository.resolve("spikes/s2-harness/robustness")
        val source = CorpusSource("spike-edge-cases", root, listOf("java", "kotlin"), corpus.repository.resolve("corpus/spike-gt/edge-cases.json"))
        val expectedFacts = FactJson.decode(source.groundTruth.readText())
        val recall = mutableMapOf<String, Double>()
        val failures = mutableMapOf<String, String>()
        for (file in source.files()) {
            val case = file.path.substringAfterLast('/').substringBefore('_')
            val expected = Matching.keys(expectedFacts.filter { it.provenance.file.substringAfterLast('/').startsWith(case + "_") })
            val actual = runCatching { Matching.keys(candidate.extract(root, listOf(file))) }
                .onFailure { failures[file.path] = it.toString() }
                .getOrDefault(emptySet())
            recall[file.path] = Matching.compare(expected, actual).score { true }.recall
        }
        return RobustnessReport(candidate.name, recall, failures)
    }

    /** Runs accuracy, robustness and performance and writes everything to [output]. */
    fun runAndWrite(candidate: Candidate, output: Path) {
        output.createDirectories()
        val (accuracy, produced) = accuracy(candidate)
        produced.forEach { (repositoryId, facts) -> output.resolve("facts-$repositoryId.json").writeText(FactJson.encode(facts)) }
        output.resolve("accuracy.json").writeText(json.encodeToString(AccuracyReport.serializer(), accuracy))
        val robustness = robustness(candidate)
        output.resolve("robustness.json").writeText(json.encodeToString(RobustnessReport.serializer(), robustness))
        val performance = performance(candidate)
        output.resolve("performance.json").writeText(json.encodeToString(PerformanceReport.serializer(), performance))
        val summary = summary(accuracy, performance) + robustnessSummary(robustness)
        output.resolve("summary.md").writeText(summary)
        System.err.println(summary)
    }

    private fun robustnessSummary(report: RobustnessReport) = buildString {
        appendLine()
        appendLine("## Robustness (recall on the original case)")
        appendLine("Mean: ${"%.3f".format(report.meanRecall)}; by language: " + report.meanRecallByLanguage.entries.joinToString { "${it.key} ${"%.3f".format(it.value)}" })
        report.recallByFile.forEach { (file, recall) -> appendLine("- $file: ${"%.3f".format(recall)}") }
        report.failures.forEach { (file, failure) -> appendLine("- failure in $file: $failure") }
    }

    private fun summary(accuracy: AccuracyReport, performance: PerformanceReport) = buildString {
        appendLine("# ${accuracy.candidate}")
        appendLine()
        appendLine("Mean F1 (3 rules x 2 languages): ${"%.3f".format(accuracy.meanF1)}")
        appendLine()
        appendLine("| Rule / language | TP | FP | FN | P | R | F1 |")
        appendLine("|---|---|---|---|---|---|---|")
        accuracy.byRuleAndLanguage.forEach { (cell, s) ->
            appendLine("| $cell | ${s.truePositives} | ${s.falsePositives} | ${s.falseNegatives} | ${"%.3f".format(s.precision)} | ${"%.3f".format(s.recall)} | ${"%.3f".format(s.f1)} |")
        }
        appendLine()
        performance.byScope.forEach { (scope, p) ->
            appendLine("Performance [$scope]: ${p.files} files, median ${p.medianMilliseconds} ms, allocated ${"%.1f".format(p.medianAllocatedMegabytes)} MB per run ${p.millisecondsPerRun}")
        }
        appendLine("Peak heap (all files): ${performance.peakHeapMegabytes} MB")
        for (source in accuracy.falseNegatives.keys) {
            appendLine()
            appendLine("## $source")
            appendLine("False negatives:")
            accuracy.falseNegatives.getValue(source).forEach { appendLine("- $it") }
            appendLine("False positives:")
            accuracy.falsePositives.getValue(source).forEach { appendLine("- $it") }
        }
    }
}
