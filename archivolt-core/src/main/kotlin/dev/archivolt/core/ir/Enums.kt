package dev.archivolt.core.ir

import dev.archivolt.core.ExperimentalArchivoltApi
import kotlinx.serialization.Serializable

/** Role of a Spring-managed component, derived from its stereotype annotation or declaration. */
@ExperimentalArchivoltApi
@Serializable
enum class ComponentKind {
    /** `@Controller` or `@RestController`. */
    CONTROLLER,

    /** `@Service`. */
    SERVICE,

    /** A Spring Data repository (`@Repository` or an interface extending `Repository`). */
    DATA_REPOSITORY,

    /** `@Configuration`. */
    CONFIGURATION,

    /** A bean produced by a `@Bean` method. */
    BEAN,

    /** Plain `@Component` or another stereotype without a more specific role. */
    COMPONENT,
}

/** How a dependency is injected into a component. */
@ExperimentalArchivoltApi
@Serializable
enum class InjectionVia {
    /** Constructor parameter, including Kotlin primary constructors and Lombok-generated constructors. */
    CONSTRUCTOR,

    /** Field annotated with `@Autowired`/`@Inject`, including Kotlin `lateinit var`. */
    FIELD,

    /** Setter method annotated with `@Autowired`/`@Inject`. */
    SETTER,
}

/** How a repository method's query is defined. */
@ExperimentalArchivoltApi
@Serializable
enum class QueryKind {
    /** Derived from the method name, e.g. `findByLastName`. */
    DERIVED,

    /** JPQL in `@Query`. */
    JPQL,

    /** Native SQL in `@Query(nativeQuery = true)`. */
    NATIVE,
}

/** Source language of a file, detected from its extension. */
@ExperimentalArchivoltApi
@Serializable
enum class Language {
    JAVA,
    KOTLIN,
}
