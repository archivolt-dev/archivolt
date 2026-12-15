package dev.archivolt.spikes.s2.javaparser

import dev.archivolt.spikes.s2.Harness
import dev.archivolt.spikes.s2.Survey
import kotlin.io.path.Path

/** Measures the candidate with the symbol solver (the S2 variant) and, for its cost, without it. */
fun main(args: Array<String>) {
    if (args.firstOrNull() == "survey") {
        val output = Path(args[1])
        val resolve = System.getProperty("archivolt.resolveSymbols") == "true"
        Survey.projects(args.drop(2)).forEach { (id, root) ->
            val candidate = JavaParserCandidate(resolveSymbols = resolve)
            Survey.run(candidate, id, root, output.resolve(id).resolve(candidate.name), warmRuns = if (resolve) 1 else 3)
        }
        return
    }
    val results = Path(args.single())
    val harness = Harness()
    harness.runAndWrite(JavaParserCandidate(resolveSymbols = true), results)
    val parseOnly = JavaParserCandidate(resolveSymbols = false)
    harness.runAndWrite(parseOnly, results.resolve("parse-only"))
}
