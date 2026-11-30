package dev.archivolt.core.port

import dev.archivolt.core.ExperimentalArchivoltApi
import dev.archivolt.core.ir.Language

/**
 * A source file selected for analysis, produced by the file scanner (first pipeline phase).
 *
 * @property path path relative to the repository root, with `/` separators.
 * @property language language detected from the file extension.
 */
@ExperimentalArchivoltApi
data class SourceFile(
    val path: String,
    val language: Language,
)
