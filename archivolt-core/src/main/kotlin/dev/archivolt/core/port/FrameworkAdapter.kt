package dev.archivolt.core.port

import dev.archivolt.core.ExperimentalArchivoltApi
import dev.archivolt.core.ir.Fact

/**
 * Extracts framework-specific [Fact]s (Spring DI, Spring Web, Spring Data JPA, …) from a parsed file.
 *
 * An adapter only reads the tree and returns facts; it does not resolve references across files and
 * knows nothing about the graph database.
 *
 * @param F parsed-file type of the backend this adapter is written for.
 */
@ExperimentalArchivoltApi
interface FrameworkAdapter<in F : ParsedFile> {
    /** Stable adapter id, e.g. `spring-web`; recorded with a version in [dev.archivolt.core.ir.Provenance.adapter]. */
    val id: String

    /** Whether [file] can contain facts this adapter extracts (cheap pre-check, e.g. by imports). */
    fun supports(file: F): Boolean

    /** Extracts all facts this adapter recognizes in [file]. */
    fun extract(file: F): List<Fact>
}
