package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.FactJson
import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.lang.management.ManagementFactory
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.io.path.writeText
import kotlin.time.measureTimedValue

/** A candidate that can tell which files its parser could not read cleanly. */
interface SyntaxCheck {
    /** Paths (relative to [root]) of [files] whose parse reported a syntax error, with a short reason. */
    fun syntaxErrors(root: Path, files: List<SourceFile>): Map<String, String>
}

/** Survey of one candidate on one project without ground truth: speed, syntax errors and what the rules found. */
@Serializable
data class SurveyReport(
    val candidate: String,
    val repositoryId: String,
    val javaFiles: Int,
    val kotlinFiles: Int,
    val lines: Long,
    val firstRunMilliseconds: Long,
    val warmRunsMilliseconds: List<Long>,
    val peakHeapMegabytes: Long,
    val filesWithSyntaxErrors: Int,
    val syntaxErrorSample: Map<String, String>,
    val factsByType: Map<String, Int>,
    val keysByKind: Map<String, Int>,
    val failure: String? = null,
)

/**
 * Runs a candidate on an arbitrary project directory (no ground truth): the whole extraction once cold and [warmRuns]
 * times warm, then counts facts. Two surveys of the same project can be compared with [compare].
 */
object Survey {
    private val json = Json { prettyPrint = true }
    private val skippedDirectories = setOf(".git", ".gradle", ".idea", "build", "target", "out", "node_modules", "bin")

    /** Java and Kotlin files under [root], skipping build output and tool directories. */
    fun files(root: Path, repositoryId: String): List<SourceFile> = root.walk()
        .filter { it.isRegularFile() && it.extension in setOf("java", "kt") }
        .filterNot { file -> file.relativeTo(root).any { it.name in skippedDirectories } }
        .map { file ->
            val language = if (file.extension == "kt") Language.KOTLIN else Language.JAVA
            SourceFile(repositoryId, file.relativeTo(root).invariantSeparatorsPathString, language)
        }
        .sortedBy { it.path }
        .toList()

    fun run(candidate: Candidate, repositoryId: String, root: Path, output: Path, warmRuns: Int = 3): SurveyReport {
        output.createDirectories()
        val files = files(root, repositoryId)
        val lines = files.sumOf { file -> root.resolve(file.path).readText().lines().size.toLong() }
        val heap = ManagementFactory.getMemoryMXBean()
        var peakHeap = 0L
        val failure = runCatching {
            val (facts, first) = measureTimedValue { candidate.extract(root, files) }
            peakHeap = maxOf(peakHeap, heap.heapMemoryUsage.used)
            val warm = (1..warmRuns).map {
                measureTimedValue { candidate.extract(root, files) }.duration.inWholeMilliseconds
                    .also { peakHeap = maxOf(peakHeap, heap.heapMemoryUsage.used) }
            }
            Triple(facts, first.inWholeMilliseconds, warm)
        }
        val (facts, first, warm) = failure.getOrDefault(Triple(emptyList<Fact>(), -1L, emptyList()))
        val syntaxErrors = (candidate as? SyntaxCheck)?.syntaxErrors(root, files).orEmpty()
        val report = SurveyReport(
            candidate = candidate.name,
            repositoryId = repositoryId,
            javaFiles = files.count { it.language == Language.JAVA },
            kotlinFiles = files.count { it.language == Language.KOTLIN },
            lines = lines,
            firstRunMilliseconds = first,
            warmRunsMilliseconds = warm,
            peakHeapMegabytes = peakHeap / (1024 * 1024),
            filesWithSyntaxErrors = syntaxErrors.size,
            syntaxErrorSample = syntaxErrors.entries.take(30).associate { it.key to it.value },
            factsByType = facts.groupingBy { it::class.simpleName.orEmpty() }.eachCount().toSortedMap(),
            keysByKind = Matching.keys(facts).groupingBy { it.kind.name }.eachCount().toSortedMap(),
            failure = failure.exceptionOrNull()?.stackTraceToString()?.lines()?.take(8)?.joinToString("\n"),
        )
        output.resolve("facts.json").writeText(FactJson.encode(facts))
        output.resolve("survey.json").writeText(json.encodeToString(SurveyReport.serializer(), report))
        System.err.println("${report.candidate} on ${report.repositoryId}: ${report.javaFiles} Java files, ${report.lines} lines, " +
            "first ${report.firstRunMilliseconds} ms, warm ${report.warmRunsMilliseconds} ms, heap ${report.peakHeapMegabytes} MB, " +
            "syntax errors in ${report.filesWithSyntaxErrors} files, keys ${report.keysByKind}" + (report.failure?.let { "\nFAILED: $it" } ?: ""))
        return report
    }

    /** Keys found by both surveys and by only one, per kind, with samples of the differences. */
    fun compare(left: Path, right: Path, output: Path) {
        val leftName = left.name
        val rightName = right.name
        val leftKeys = Matching.keys(FactJson.decode(left.resolve("facts.json").readText())).associateBy { it.kind to it.parts }
        val rightKeys = Matching.keys(FactJson.decode(right.resolve("facts.json").readText())).associateBy { it.kind to it.parts }
        val text = buildString {
            appendLine("# $leftName vs $rightName")
            appendLine()
            appendLine("| Kind | both | only $leftName | only $rightName |")
            appendLine("|---|---|---|---|")
            KeyKind.entries.forEach { kind ->
                val l = leftKeys.keys.filter { it.first == kind }.toSet()
                val r = rightKeys.keys.filter { it.first == kind }.toSet()
                appendLine("| $kind | ${(l intersect r).size} | ${(l - r).size} | ${(r - l).size} |")
            }
            KeyKind.entries.forEach { kind ->
                val l = leftKeys.keys.filter { it.first == kind }.toSet()
                val r = rightKeys.keys.filter { it.first == kind }.toSet()
                if (l == r) return@forEach
                appendLine()
                appendLine("## $kind")
                appendLine("Only $leftName (sample):")
                (l - r).take(15).forEach { appendLine("- ${leftKeys.getValue(it)} @ ${leftKeys.getValue(it).file}") }
                appendLine("Only $rightName (sample):")
                (r - l).take(15).forEach { appendLine("- ${rightKeys.getValue(it)} @ ${rightKeys.getValue(it).file}") }
            }
        }
        output.writeText(text)
        System.err.println(text)
    }

    /** Parses `id=path` arguments. */
    fun projects(arguments: List<String>): List<Pair<String, Path>> = arguments.map { argument ->
        val (id, path) = argument.split('=', limit = 2)
        id to Path(path)
    }
}
