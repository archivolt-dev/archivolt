package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.Language

/**
 * Backend-neutral declarations read from one source file. Every S2 candidate maps its own syntax tree to this model;
 * [SpringRules] turns the model into facts the same way for all of them, so candidates differ only in parsing.
 */
data class FileModel(
    val path: String,
    val language: Language,
    val packageName: String,
    /** Fully qualified imports as written (`org.example.Owner`, `org.example.*`). */
    val imports: List<String>,
    val types: List<TypeModel>,
)

enum class TypeKind { CLASS, INTERFACE, OTHER }

data class TypeModel(
    val simpleName: String,
    val kind: TypeKind,
    val annotations: List<AnnotationModel>,
    val superTypes: List<TypeUse>,
    val fields: List<FieldModel>,
    /** Explicit constructors; for Kotlin the primary constructor comes first and has [MethodModel.isPrimary] set. */
    val constructors: List<MethodModel>,
    val methods: List<MethodModel>,
    val line: Int,
)

/** A type as written: simple or qualified name without arguments, plus its type arguments. */
data class TypeUse(val name: String, val arguments: List<TypeUse> = emptyList())

/**
 * An annotation with its arguments. Positional arguments are stored under `value`; every value is a list of
 * source texts with string quotes removed (`"/owners"` → `/owners`, `RequestMethod.PUT` → `RequestMethod.PUT`).
 */
data class AnnotationModel(val name: String, val arguments: Map<String, List<String>> = emptyMap()) {
    /** Simple name without package (`org.springframework.stereotype.Service` → `Service`). */
    val simpleName: String get() = name.substringAfterLast('.')
}

data class FieldModel(
    val name: String,
    /** Declared type, or the type inferred from a literal initializer; `null` when unknown. */
    val type: TypeUse?,
    val annotations: List<AnnotationModel>,
    val isStatic: Boolean,
    val isFinal: Boolean,
    val isTransient: Boolean,
    /** Kotlin property without a backing field (custom getter only). */
    val hasNoBackingField: Boolean,
    val line: Int,
)

data class ParameterModel(val name: String, val type: TypeUse?, val annotations: List<AnnotationModel>, val line: Int)

data class MethodModel(
    val name: String,
    val annotations: List<AnnotationModel>,
    val parameters: List<ParameterModel>,
    val returnType: TypeUse?,
    val line: Int,
    val isPrimary: Boolean = false,
    /** Kotlin primary-constructor parameters declared with `val`/`var`, which are also fields. */
    val propertyParameters: Set<String> = emptySet(),
)
