package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.FactJson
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

/** Parsing time and memory over the whole of C1 and C3, repeated as the S2 card asks. */
@Serializable
data class PerformanceReport(
    val candidate: String,
    val files: Int,
    val warmupRuns: Int,
    val millisecondsPerRun: List<Long>,
    val medianMilliseconds: Long,
    val peakHeapMegabytes: Long,
)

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

    /** Parses all of C1 and C3 [runs] times after [warmupRuns] warm-up runs; reports wall time and peak heap. */
    fun performance(candidate: Candidate, runs: Int = 10, warmupRuns: Int = 2): PerformanceReport {
        val sources = corpus.sources().filter { it.repositoryId != "spike-edge-cases" }.map { it to it.files() }
        repeat(warmupRuns) { sources.forEach { (source, files) -> candidate.extract(source.root, files) } }
        val heapPools = ManagementFactory.getMemoryPoolMXBeans().filter { it.type == MemoryType.HEAP }
        System.gc()
        heapPools.forEach { it.resetPeakUsage() }
        val times = (1..runs).map {
            measureTimedValue { sources.forEach { (source, files) -> candidate.extract(source.root, files) } }.duration.inWholeMilliseconds
        }
        val peakHeap = heapPools.sumOf { it.peakUsage.used } / (1024 * 1024)
        return PerformanceReport(
            candidate = candidate.name,
            files = sources.sumOf { it.second.size },
            warmupRuns = warmupRuns,
            millisecondsPerRun = times,
            medianMilliseconds = times.sorted()[times.size / 2],
            peakHeapMegabytes = peakHeap,
        )
    }

    /** Runs accuracy and performance and writes everything to [output]. */
    fun runAndWrite(candidate: Candidate, output: Path) {
        output.createDirectories()
        val (accuracy, produced) = accuracy(candidate)
        produced.forEach { (repositoryId, facts) -> output.resolve("facts-$repositoryId.json").writeText(FactJson.encode(facts)) }
        output.resolve("accuracy.json").writeText(json.encodeToString(AccuracyReport.serializer(), accuracy))
        val performance = performance(candidate)
        output.resolve("performance.json").writeText(json.encodeToString(PerformanceReport.serializer(), performance))
        output.resolve("summary.md").writeText(summary(accuracy, performance))
        System.err.println(summary(accuracy, performance))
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
        appendLine("Performance: ${performance.files} files, median ${performance.medianMilliseconds} ms per run (${performance.millisecondsPerRun}), peak heap ${performance.peakHeapMegabytes} MB")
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
