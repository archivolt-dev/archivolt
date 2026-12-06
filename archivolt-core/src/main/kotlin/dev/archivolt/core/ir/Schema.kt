package dev.archivolt.core.ir

import dev.archivolt.core.ExperimentalArchivoltApi
import kotlinx.serialization.Serializable

/**
 * A persistent field of an [EntityDeclaration], read by the Spring Data JPA adapter from the entity class.
 *
 * @property name field name in the class.
 * @property type declared type of the field.
 * @property columnName explicit `@Column(name = …)`/`@JoinColumn(name = …)`, `null` if the naming
 *   convention applies (the resolver derives the column name).
 * @property relation JPA relation annotation (`OneToMany`, `ManyToOne`, …), `null` for basic fields.
 */
@ExperimentalArchivoltApi
@Serializable
data class EntityField(
    val name: String,
    val type: TypeReference,
    val columnName: String? = null,
    val relation: String? = null,
)

/**
 * A column of a [TableDeclaration], read by the schema extractor from DDL or migrations.
 *
 * @property name column name as in the schema.
 * @property dataType SQL type as written, e.g. `VARCHAR(30)`.
 * @property nullable whether the column accepts `NULL`.
 */
@ExperimentalArchivoltApi
@Serializable
data class ColumnDeclaration(
    val name: String,
    val dataType: String,
    val nullable: Boolean = true,
)

/**
 * A foreign key of a [TableDeclaration], read by the schema extractor from DDL or migrations.
 *
 * @property column referencing column in the owning table.
 * @property referencedTable referenced table name.
 * @property referencedColumn referenced column, usually the primary key.
 */
@ExperimentalArchivoltApi
@Serializable
data class ForeignKey(
    val column: String,
    val referencedTable: String,
    val referencedColumn: String,
)
