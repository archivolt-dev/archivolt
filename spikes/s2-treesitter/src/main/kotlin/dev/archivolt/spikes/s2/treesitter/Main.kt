package dev.archivolt.spikes.s2.treesitter

import dev.archivolt.spikes.s2.Harness
import dev.archivolt.spikes.s2.Survey
import io.github.treesitter.jtreesitter.Parser
import kotlin.io.path.Path
import kotlin.io.path.extension
import kotlin.io.path.readText

/**
 * `run <results dir>` measures the candidate; `dump <file>...` prints syntax trees while writing the adapter;
 * `survey <output> <id=path>...` runs it on arbitrary projects; `compare <survey a> <survey b> <report>` diffs two surveys.
 */
fun main(args: Array<String>) {
    if (args.firstOrNull() == "dump") {
        val grammars = Grammars.load(System.getProperty("archivolt.kotlinGrammar", "tree-sitter-kotlin"))
        args.drop(1).map(::Path).filter { it.extension in setOf("java", "kt") }.forEach { file ->
            val language = if (file.extension == "kt") grammars.kotlin else grammars.java
            Parser(language).use { println("== $file\n" + it.parse(file.readText()).orElseThrow().rootNode.toSexp()) }
        }
        return
    }
    when (args.firstOrNull()) {
        "survey" -> {
            val output = Path(args[1])
            Survey.projects(args.drop(2)).forEach { (id, root) -> Survey.run(TreeSitterCandidate(Grammars.load("tree-sitter-kotlin-main")), id, root, output.resolve(id).resolve("treesitter")) }
            return
        }
        "compare" -> {
            Survey.compare(Path(args[1]), Path(args[2]), Path(args[3]))
            return
        }
    }
    val results = Path(args.single())
    Harness().runAndWrite(TreeSitterCandidate(Grammars.load()), results)
    Harness().runAndWrite(TreeSitterCandidate(Grammars.load("tree-sitter-kotlin-main"), "treesitter-main"), results.resolve("kotlin-grammar-main"))
}
