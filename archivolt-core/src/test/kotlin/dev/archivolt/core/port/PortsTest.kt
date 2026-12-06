package dev.archivolt.core.port

import dev.archivolt.core.ir.ComponentDeclaration
import dev.archivolt.core.ir.ComponentKind
import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.Language
import dev.archivolt.core.ir.Provenance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** A toy backend and adapter showing how a backend-specific tree reaches its adapters without casts. */
class PortsTest {
    private class LinesFile(
        override val source: SourceFile,
        val lines: List<String>,
        override val syntaxErrors: List<SyntaxError> = emptyList(),
    ) : ParsedFile

    private object LinesBackend : SyntaxBackend<LinesFile> {
        override val id = "lines"
        override fun supports(language: Language) = language == Language.JAVA
        override fun parse(file: SourceFile, text: String) = LinesFile(file, text.lines())
    }

    private object ServiceAdapter : FrameworkAdapter<LinesFile> {
        override val id = "toy-service"
        override fun supports(file: LinesFile) = file.lines.any { it.startsWith("@Service") }
        override fun extract(file: LinesFile): List<Fact> =
            file.lines.mapIndexedNotNull { i, line ->
                if (line.startsWith("@Service")) {
                    val name = file.lines[i + 1].removePrefix("class ").substringBefore(" ")
                    ComponentDeclaration(name, ComponentKind.SERVICE, listOf("Service"), Provenance(file.source.repositoryId, file.source.path, i + 1, "$id@1"))
                } else {
                    null
                }
            }
    }

    @Test
    fun `adapter consumes its backend's parsed file`() {
        val parsed = LinesBackend.parse(SourceFile("toy-repository", "src/A.java", Language.JAVA), "@Service\nclass OwnerService {}")
        val facts = if (ServiceAdapter.supports(parsed)) ServiceAdapter.extract(parsed) else emptyList()
        assertEquals(
            listOf(ComponentDeclaration("OwnerService", ComponentKind.SERVICE, listOf("Service"), Provenance("toy-repository", "src/A.java", 1, "toy-service@1"))),
            facts,
        )
    }

    @Test
    fun `source file with a blank repository cannot be built`() {
        assertFailsWith<IllegalArgumentException> { SourceFile(" ", "src/A.java", Language.JAVA) }
    }
}
