package dev.archivolt.core.port

import dev.archivolt.core.ExperimentalArchivoltApi
import dev.archivolt.core.ir.Language

/**
 * A parsing backend (Tree-sitter, JavaParser, Kotlin PSI, …) that turns source text into its own tree.
 *
 * Parsing must not fail on code that does not compile: syntax errors are reported in
 * [ParsedFile.syntaxErrors] and the backend returns as much of the tree as it can.
 *
 * @param F the backend's parsed-file type, consumed by adapters written for this backend.
 */
@ExperimentalArchivoltApi
interface SyntaxBackend<out F : ParsedFile> {
    /** Stable backend id, e.g. `tree-sitter`. */
    val id: String

    /** Whether this backend can parse files in [language]. */
    fun supports(language: Language): Boolean

    /** Parses [text], the content of [file]. */
    fun parse(file: SourceFile, text: String): F
}
