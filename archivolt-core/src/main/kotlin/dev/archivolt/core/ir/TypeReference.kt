package dev.archivolt.core.ir

import dev.archivolt.core.ExperimentalArchivoltApi
import kotlinx.serialization.Serializable

/**
 * A reference to a type as it appears in source, e.g. a constructor parameter or a repository's
 * entity type in `JpaRepository<Owner, Integer>`. Filled in by the adapter that reads the declaration.
 *
 * @property name the type name as written, without type arguments (`Owner`, `java.util.List`).
 * @property qualifiedName fully qualified name if the backend resolved it, `null` otherwise
 *   (syntax-only backends such as Tree-sitter cannot resolve types; the resolver does it later).
 * @property typeArguments type arguments in source order.
 */
@ExperimentalArchivoltApi
@Serializable
data class TypeReference(
    val name: String,
    val qualifiedName: String? = null,
    val typeArguments: List<TypeReference> = emptyList(),
)
