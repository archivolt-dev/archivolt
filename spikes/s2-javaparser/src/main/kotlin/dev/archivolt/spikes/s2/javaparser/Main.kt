package dev.archivolt.spikes.s2.javaparser

import dev.archivolt.spikes.s2.Harness
import kotlin.io.path.Path

/** Measures the candidate with the symbol solver (the S2 variant) and, for its cost, without it. */
fun main(args: Array<String>) {
    val results = Path(args.single())
    val harness = Harness()
    harness.runAndWrite(JavaParserCandidate(resolveSymbols = true), results)
    val parseOnly = JavaParserCandidate(resolveSymbols = false)
    harness.runAndWrite(parseOnly, results.resolve("parse-only"))
}
