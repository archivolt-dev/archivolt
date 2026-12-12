package dev.archivolt.spikes.s2.kotlinpsi

import dev.archivolt.spikes.s2.Harness
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.time.measureTimedValue

/** Measures the candidate; the start-up of the compiler environment is reported separately from parsing. */
fun main(args: Array<String>) {
    val results = Path(args.single()).createDirectories()
    val (candidate, startup) = measureTimedValue { KotlinPsiCandidate() }
    results.resolve("startup.txt").writeText("environment start-up: ${startup.inWholeMilliseconds} ms\n")
    Harness().runAndWrite(candidate, results)
    System.err.println("environment start-up: ${startup.inWholeMilliseconds} ms")
}
