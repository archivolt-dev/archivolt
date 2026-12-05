package dev.archivolt.core

/**
 * Marks API that may still change without notice.
 *
 * The fact IR and the parsing ports are a draft until spike S2 compares parsing backends on them;
 * the spike may add, rename or remove fields. Callers must opt in explicitly
 * (`@OptIn(ExperimentalArchivoltApi::class)` or the `-opt-in` compiler option).
 */
@RequiresOptIn(
    message = "Archivolt IR and parsing ports are experimental until spike S2 is finished.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.TYPEALIAS)
annotation class ExperimentalArchivoltApi
