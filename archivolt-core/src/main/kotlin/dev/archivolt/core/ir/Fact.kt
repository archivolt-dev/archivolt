package dev.archivolt.core.ir

import dev.archivolt.core.ExperimentalArchivoltApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A single architectural fact extracted from one source file: the intermediate representation (IR)
 * between parsing and the graph.
 *
 * Framework adapters produce facts from a parsed file without knowing about Neo4j; the resolver links
 * facts from many files into the logical graph. Every parsing backend emits the same IR, so backends
 * can be compared fact by fact.
 *
 * Conventions shared by all facts:
 * - names are written as in source: annotations without package (`GetMapping`), classes with package
 *   when known (`org.example.OwnerController`);
 * - lists keep source order;
 * - the JSON form uses the `type` discriminator with the serial names below, which are stable.
 */
@ExperimentalArchivoltApi
@Serializable
sealed interface Fact {
    /** Where the fact comes from. */
    val provenance: Provenance
}

/**
 * A Spring-managed component (class annotated with a stereotype, or a `@Bean` method).
 * Produced by the Spring DI adapter.
 *
 * @property qualifiedName fully qualified class name (for [ComponentKind.BEAN]: the bean's type).
 * @property kind role of the component.
 * @property annotations annotation names on the declaration, as written.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("component")
data class ComponentDeclaration(
    val qualifiedName: String,
    val kind: ComponentKind,
    val annotations: List<String>,
    override val provenance: Provenance,
) : Fact

/**
 * A dependency injected into a component. Produced by the Spring DI adapter from constructor
 * parameters, `@Autowired`/`@Inject` fields and setters.
 *
 * @property ownerQualifiedName the component receiving the dependency.
 * @property typeReference declared type of the dependency (often an interface; the resolver picks the implementation).
 * @property via injection mechanism.
 * @property qualifier value of `@Qualifier`, if any.
 * @property fieldName field or parameter name the dependency is stored in, if known.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("injection")
data class InjectionPoint(
    val ownerQualifiedName: String,
    val typeReference: TypeReference,
    val via: InjectionVia,
    val qualifier: String? = null,
    val fieldName: String? = null,
    override val provenance: Provenance,
) : Fact

/**
 * An HTTP endpoint exposed by a controller method. Produced by the Spring Web adapter from
 * `@RequestMapping`/`@GetMapping`/… on the class and the method.
 *
 * @property ownerQualifiedName the controller class.
 * @property handler handler method name.
 * @property httpMethod upper-case HTTP method, e.g. `GET`.
 * @property path full path including a class-level `@RequestMapping` prefix, as written (`/owners/{ownerId}`).
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("endpoint")
data class EndpointDeclaration(
    val ownerQualifiedName: String,
    val handler: String,
    val httpMethod: String,
    val path: String,
    override val provenance: Provenance,
) : Fact

/**
 * Use of an injected field inside a method, which links an endpoint handler to the components it calls.
 * Produced by the Spring Web adapter from the bodies of handler methods.
 *
 * @property inMethod the method containing the usage.
 * @property ownerQualifiedName class declaring [inMethod].
 * @property usedField name of the field that is used.
 * @property calledMethod method invoked on the field, if the usage is a call.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("member-usage")
data class MemberUsage(
    val inMethod: String,
    val ownerQualifiedName: String,
    val usedField: String,
    val calledMethod: String? = null,
    override val provenance: Provenance,
) : Fact

/**
 * A Spring Data repository interface. Produced by the Spring Data JPA adapter from interfaces that
 * extend a Spring Data repository type.
 *
 * @property qualifiedName fully qualified interface name.
 * @property entityType managed entity, from the repository's type arguments.
 * @property idType id type, from the repository's type arguments, if declared.
 * @property methods names of methods declared on the interface, in source order.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("repository")
data class RepositoryDeclaration(
    val qualifiedName: String,
    val entityType: TypeReference,
    val idType: TypeReference? = null,
    val methods: List<String>,
    override val provenance: Provenance,
) : Fact

/**
 * A JPA entity, produced by the Spring Data JPA adapter (`@Entity`, including fields inherited from a `@MappedSuperclass` when the backend sees them).
 *
 * @property qualifiedName fully qualified class name.
 * @property tableName explicit `@Table(name = …)`, `null` if the naming convention applies.
 * @property fields persistent fields in source order.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("entity")
data class EntityDeclaration(
    val qualifiedName: String,
    val tableName: String? = null,
    val fields: List<EntityField>,
    override val provenance: Provenance,
) : Fact

/**
 * A database table from the schema (DDL or migrations), produced by the schema extractor, not by code adapters.
 *
 * @property name table name as in the schema.
 * @property schema database schema, if qualified.
 * @property columns columns in definition order.
 * @property foreignKeys foreign keys in definition order.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("table")
data class TableDeclaration(
    val name: String,
    val schema: String? = null,
    val columns: List<ColumnDeclaration>,
    val foreignKeys: List<ForeignKey>,
    override val provenance: Provenance,
) : Fact

/**
 * The query behind a repository method. Produced by the Spring Data JPA adapter from `@Query` or,
 * for derived queries, from the method name.
 *
 * @property repositoryQualifiedName the repository interface.
 * @property method repository method name.
 * @property kind how the query is defined.
 * @property text query text for [QueryKind.JPQL] and [QueryKind.NATIVE]; `null` for derived queries.
 */
@ExperimentalArchivoltApi
@Serializable
@SerialName("query")
data class QueryDeclaration(
    val repositoryQualifiedName: String,
    val method: String,
    val kind: QueryKind,
    val text: String? = null,
    override val provenance: Provenance,
) : Fact
