package dev.archivolt.spikes.s2.treesitter

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import dev.archivolt.spikes.s2.Candidate
import dev.archivolt.spikes.s2.SpringRules
import dev.archivolt.spikes.s2.SyntaxCheck
import io.github.treesitter.jtreesitter.Node
import io.github.treesitter.jtreesitter.Parser
import java.nio.file.Path
import kotlin.io.path.readText

/** Tree-sitter (jtreesitter + tree-sitter-java/kotlin grammars): syntax only, both languages with one mechanism. */
class TreeSitterCandidate(private val grammars: Grammars, override val name: String = "treesitter") : Candidate, SyntaxCheck {

    override fun extract(root: Path, files: List<SourceFile>): List<Fact> {
        val models = Parser(grammars.java).use { javaParser ->
            Parser(grammars.kotlin).use { kotlinParser ->
                files.map { file ->
                    val text = root.resolve(file.path).readText()
                    when (file.language) {
                        Language.JAVA -> javaParser.parse(text).orElseThrow().use { JavaTreeReader(file.path).read(it.rootNode) }
                        Language.KOTLIN -> kotlinParser.parse(text).orElseThrow().use { KotlinTreeReader(file.path).read(it.rootNode) }
                    }
                }
            }
        }
        val repositoryId = files.firstOrNull()?.repositoryId ?: return emptyList()
        return SpringRules(repositoryId, name, models).facts()
    }

    override fun syntaxErrors(root: Path, files: List<SourceFile>): Map<String, String> =
        Parser(grammars.java).use { javaParser ->
            Parser(grammars.kotlin).use { kotlinParser ->
                files.mapNotNull { file ->
                    val parser = if (file.language == Language.KOTLIN) kotlinParser else javaParser
                    parser.parse(root.resolve(file.path).readText()).orElseThrow().use<_, Pair<String, String>?> { tree ->
                        val rootNode = tree.rootNode
                        if (!rootNode.hasError()) return@use null
                        val node = firstError(rootNode)
                        val reason = node?.let { (if (it.isMissing) "missing ${it.type}" else "error") + " at line ${it.line}: " + it.content.take(80).replace('\n', ' ') }
                        file.path to (reason ?: "error")
                    }
                }.toMap()
            }
        }

    private fun firstError(node: Node): Node? {
        if (node.isError || node.isMissing) return node
        return node.children.filter { it.hasError() || it.isMissing }.firstNotNullOfOrNull(::firstError)
    }
}

internal val Node.line: Int get() = startPoint.row + 1
internal val Node.content: String get() = text.orEmpty()
internal fun Node.named(type: String): List<Node> = namedChildren.filter { it.type == type }
internal fun Node.first(type: String): Node? = namedChildren.firstOrNull { it.type == type }
internal fun Node.field(name: String): Node? = getChildByFieldName(name).orElse(null)
