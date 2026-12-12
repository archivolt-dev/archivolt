package dev.archivolt.spikes.s2.antlr

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import dev.archivolt.spikes.s2.Candidate
import dev.archivolt.spikes.s2.SpringRules
import dev.archivolt.spikes.s2.antlr.generated.JavaLexer
import dev.archivolt.spikes.s2.antlr.generated.JavaParser
import dev.archivolt.spikes.s2.antlr.generated.KotlinLexer
import dev.archivolt.spikes.s2.antlr.generated.KotlinParser
import org.antlr.v4.runtime.BaseErrorListener
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.antlr.v4.runtime.ParserRuleContext
import java.nio.file.Path
import kotlin.io.path.readText

/** ANTLR 4 with the grammars-v4 Java and Kotlin grammars: syntax only, both languages with one mechanism, pure JVM. */
class AntlrCandidate : Candidate {
    override val name = "antlr"

    override fun extract(root: Path, files: List<SourceFile>): List<Fact> {
        if (files.isEmpty()) return emptyList()
        val models = files.map { file ->
            val text = root.resolve(file.path).readText()
            when (file.language) {
                Language.JAVA -> {
                    val parser = JavaParser(CommonTokenStream(JavaLexer(CharStreams.fromString(text)).quiet())).quiet()
                    JavaContextReader(file.path).read(parser.compilationunit())
                }
                Language.KOTLIN -> {
                    val parser = KotlinParser(CommonTokenStream(KotlinLexer(CharStreams.fromString(text)).quiet())).quiet()
                    KotlinContextReader(file.path).read(parser.kotlinFile())
                }
            }
        }
        return SpringRules(files.first().repositoryId, name, models).facts()
    }

    /** Syntax errors are expected in the robustness set; ANTLR's default listener would print each one to stderr. */
    private fun <T : org.antlr.v4.runtime.Recognizer<*, *>> T.quiet(): T = apply {
        removeErrorListeners()
        addErrorListener(object : BaseErrorListener() {})
    }
}

internal val ParserRuleContext.line: Int get() = start.line

/** Removes the quotes of a Java/Kotlin string literal written as source text. */
internal fun unquote(text: String): String = if (text.length >= 2 && text.startsWith('"') && text.endsWith('"')) text.substring(1, text.length - 1) else text
