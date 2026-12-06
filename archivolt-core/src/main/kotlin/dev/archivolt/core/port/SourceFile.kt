package dev.archivolt.core.port

import dev.archivolt.core.ExperimentalArchivoltApi
import dev.archivolt.core.ir.Language

/**
 * A source file selected for analysis, produced by the file scanner (first pipeline phase).
 *
 * @property repositoryId id of the repository containing the file, unique within the project; adapters copy it
 *   into [dev.archivolt.core.ir.Provenance.repositoryId].
 * @property path path relative to the root of that repository, with `/` separators.
 * @property language language detected from the file extension.
 */
@ExperimentalArchivoltApi
data class SourceFile(
    val repositoryId: String,
    val path: String,
    val language: Language,
) {
    init {
        require(repositoryId.isNotBlank()) { "repositoryId must not be blank" }
    }
}
