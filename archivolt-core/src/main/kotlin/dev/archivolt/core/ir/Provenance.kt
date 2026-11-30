package dev.archivolt.core.ir

import dev.archivolt.core.ExperimentalArchivoltApi
import kotlinx.serialization.Serializable

/**
 * Where a fact comes from. Every fact carries one, so every graph node can point back to source.
 *
 * @property file path relative to the repository root, always with `/` separators.
 * @property line 1-based line of the declaration the fact describes.
 * @property source how the fact was obtained.
 * @property confidence certainty in `0.0..1.0`; static extraction yields `1.0`.
 * @property adapter id and version of the extractor, e.g. `spring-web@1`.
 */
@ExperimentalArchivoltApi
@Serializable
data class Provenance(
    val file: String,
    val line: Int,
    val adapter: String,
    val source: Source = Source.STATIC,
    val confidence: Double = 1.0,
)

/** How a fact was obtained. */
@ExperimentalArchivoltApi
@Serializable
enum class Source {
    /** Deterministic static analysis of the source code. */
    STATIC,

    /** Inferred by an LLM where static rules could not decide. */
    AI_FALLBACK,

    /** Written by hand, e.g. in a ground-truth file. */
    MANUAL,
}
