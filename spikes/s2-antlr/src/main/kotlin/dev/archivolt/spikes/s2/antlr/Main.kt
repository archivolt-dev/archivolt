package dev.archivolt.spikes.s2.antlr

import dev.archivolt.spikes.s2.Harness
import dev.archivolt.spikes.s2.antlr.generated.KotlinLexer
import dev.archivolt.spikes.s2.antlr.generated.KotlinParser
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import kotlin.io.path.Path
import kotlin.io.path.readText

/** `run <results dir>` measures the candidate; `dump <file.kt>...` prints the model and syntax errors while writing the adapter. */
fun main(args: Array<String>) {
    if (args.firstOrNull() == "dump") {
        args.drop(1).filter { it.endsWith(".kt") }.forEach { file ->
            val parser = KotlinParser(CommonTokenStream(KotlinLexer(CharStreams.fromString(Path(file).readText()))))
            println(KotlinContextReader(file).read(parser.kotlinFile()).types.joinToString("\n"))
        }
        return
    }
    Harness().runAndWrite(AntlrCandidate(), Path(args.single()))
}
