package dev.archivolt.core.port

import dev.archivolt.core.ExperimentalArchivoltApi

/**
 * The result of parsing one [SourceFile]. Each [SyntaxBackend] defines its own subtype that carries the
 * backend's tree, which only adapters written for that backend understand.
 */
@ExperimentalArchivoltApi
interface ParsedFile {
    /** The file that was parsed. */
    val source: SourceFile

    /** Syntax errors found while parsing. A file with errors still yields a (partial) tree. */
    val syntaxErrors: List<SyntaxError>
}

/**
 * A syntax error reported by a parsing backend.
 *
 * @property line 1-based line of the error.
 * @property message backend-specific description.
 */
@ExperimentalArchivoltApi
data class SyntaxError(
    val line: Int,
    val message: String,
)
