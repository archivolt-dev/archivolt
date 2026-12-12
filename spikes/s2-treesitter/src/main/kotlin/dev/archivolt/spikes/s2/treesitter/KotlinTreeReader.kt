package dev.archivolt.spikes.s2.treesitter

import dev.archivolt.core.ir.Language
import dev.archivolt.spikes.s2.AnnotationModel
import dev.archivolt.spikes.s2.FieldModel
import dev.archivolt.spikes.s2.FileModel
import dev.archivolt.spikes.s2.MethodModel
import dev.archivolt.spikes.s2.ParameterModel
import dev.archivolt.spikes.s2.TypeKind
import dev.archivolt.spikes.s2.TypeModel
import dev.archivolt.spikes.s2.TypeUse
import io.github.treesitter.jtreesitter.Node

/** Maps a tree-sitter-kotlin syntax tree (fwcd grammar, no field names) to the neutral model. */
internal class KotlinTreeReader(private val path: String) {
    fun read(root: Node) = FileModel(
        path = path,
        language = Language.KOTLIN,
        packageName = root.first("package_header")?.first("identifier")?.content.orEmpty(),
        imports = root.first("import_list")?.named("import_header").orEmpty().map { header ->
            header.first("identifier")?.content.orEmpty() + if (header.first("wildcard_import") != null) ".*" else ""
        },
        types = typesWithDetachedAnnotations(root.namedChildren),
    )

    /**
     * Grammar bug: after a top-level property, annotations of the next class are parsed as a prefix expression
     * (`@Controller @RequestMapping("/x")` → `prefix_expression(annotation, prefix_expression(annotation, parenthesized))`)
     * and the class gets no modifiers. Re-attach them.
     */
    private fun typesWithDetachedAnnotations(nodes: List<Node>): List<TypeModel> = nodes.flatMapIndexed { index, node ->
        val detached = nodes.getOrNull(index - 1)?.takeIf { it.type == "prefix_expression" && node.first("modifiers") == null }
        types(node, detached?.let(::detachedAnnotations).orEmpty())
    }

    private fun detachedAnnotations(expression: Node): List<AnnotationModel> {
        val result = mutableListOf<AnnotationModel>()
        var current: Node? = expression
        while (current != null && current.type == "prefix_expression") {
            val annotation = current.first("annotation") ?: break
            val name = annotation.first("user_type")?.named("type_identifier")?.joinToString(".") { it.content }.orEmpty()
            val next = current.namedChildren.lastOrNull()?.takeIf { it != annotation }
            if (next?.type == "parenthesized_expression") {
                result += AnnotationModel(name, mapOf("value" to next.namedChildren.flatMap(::values)))
                break
            }
            result += AnnotationModel(name)
            current = next
        }
        return result
    }

    private fun types(node: Node, detached: List<AnnotationModel> = emptyList()): List<TypeModel> {
        if (node.type != "class_declaration" && node.type != "object_declaration") return emptyList()
        val body = node.first("class_body")
        val members = body?.namedChildren.orEmpty()
        val primary = node.first("primary_constructor")?.let(::primaryConstructor)
        val propertyParameters = node.first("primary_constructor")?.named("class_parameter").orEmpty()
            .filter { it.first("binding_pattern_kind") != null }
            .map(::parameterAsField)
        val type = TypeModel(
            simpleName = node.first("type_identifier")?.content.orEmpty(),
            kind = when {
                node.type == "object_declaration" -> TypeKind.OTHER
                node.children.any { !it.isNamed && it.type == "interface" } -> TypeKind.INTERFACE
                else -> TypeKind.CLASS
            },
            annotations = detached + annotations(node.first("modifiers")),
            superTypes = node.named("delegation_specifier").mapNotNull { specifier ->
                (specifier.first("user_type") ?: specifier.first("constructor_invocation")?.first("user_type"))?.let(::typeUse)
            },
            fields = propertyParameters + members.mapIndexedNotNull { index, member ->
                // the grammar puts a custom getter next to its property, not inside it
                if (member.type == "property_declaration") property(member, members.getOrNull(index + 1)?.type == "getter") else null
            },
            constructors = listOfNotNull(primary) + members.filter { it.type == "secondary_constructor" }.map(::function),
            methods = members.filter { it.type == "function_declaration" }.map(::function),
            line = node.first("type_identifier")?.line ?: node.line,
        )
        return listOf(type) + members.flatMap(::types)
    }

    private fun primaryConstructor(node: Node) = MethodModel(
        name = "<init>",
        annotations = annotations(node.first("modifiers")),
        parameters = node.named("class_parameter").map { parameter ->
            ParameterModel(
                name = parameter.first("simple_identifier")?.content.orEmpty(),
                type = typeOf(parameter),
                annotations = annotations(parameter.first("modifiers")),
                line = parameter.first("simple_identifier")?.line ?: parameter.line,
            )
        },
        returnType = null,
        line = node.line,
        isPrimary = true,
    )

    private fun parameterAsField(parameter: Node) = FieldModel(
        name = parameter.first("simple_identifier")?.content.orEmpty(),
        type = typeOf(parameter),
        annotations = annotations(parameter.first("modifiers")),
        isStatic = false,
        isFinal = parameter.first("binding_pattern_kind")?.content == "val",
        isTransient = false,
        hasNoBackingField = false,
        line = parameter.line,
    )

    private fun property(node: Node, followedByGetter: Boolean): FieldModel {
        val declaration = node.first("variable_declaration")
        val initializer = node.namedChildren.firstOrNull { it.type !in setOf("modifiers", "binding_pattern_kind", "variable_declaration", "getter", "setter", "property_delegate") }
        val modifiers = node.first("modifiers")
        return FieldModel(
            name = declaration?.first("simple_identifier")?.content.orEmpty(),
            type = declaration?.let(::typeOf) ?: initializer?.let(::inferredType),
            annotations = annotations(modifiers),
            isStatic = false,
            isFinal = node.first("binding_pattern_kind")?.content == "val",
            isTransient = false,
            hasNoBackingField = (followedByGetter || node.first("getter") != null) && initializer == null,
            line = declaration?.line ?: node.line,
        )
    }

    private fun inferredType(expression: Node): TypeUse? = when (expression.type) {
        "string_literal" -> TypeUse("String")
        "integer_literal" -> TypeUse("Int")
        "long_literal" -> TypeUse("Long")
        "boolean_literal" -> TypeUse("Boolean")
        else -> null
    }

    private fun function(node: Node): MethodModel {
        val parameters = mutableListOf<ParameterModel>()
        var pending = emptyList<AnnotationModel>()
        for (child in node.first("function_value_parameters")?.namedChildren.orEmpty()) {
            when (child.type) {
                "parameter_modifiers" -> pending = annotations(child)
                "parameter" -> {
                    parameters += ParameterModel(child.first("simple_identifier")?.content.orEmpty(), typeOf(child), pending, child.line)
                    pending = emptyList()
                }
            }
        }
        val parametersNode = node.first("function_value_parameters")
        val returnType = node.namedChildren.dropWhile { it != parametersNode }.drop(1)
            .firstOrNull { it.type in setOf("user_type", "nullable_type") }?.let(::typeUse)
        return MethodModel(
            name = node.first("simple_identifier")?.content ?: "<init>",
            annotations = annotations(node.first("modifiers")),
            parameters = parameters,
            returnType = returnType,
            line = node.first("simple_identifier")?.line ?: node.line,
        )
    }

    private fun typeOf(node: Node): TypeUse? = node.namedChildren.firstOrNull { it.type in setOf("user_type", "nullable_type") }?.let(::typeUse)

    private fun typeUse(node: Node): TypeUse = when (node.type) {
        "nullable_type" -> typeUse(node.namedChildren.first())
        "user_type" -> TypeUse(
            node.named("type_identifier").joinToString(".") { it.content },
            node.first("type_arguments")?.named("type_projection").orEmpty().mapNotNull { projection ->
                projection.namedChildren.firstOrNull { it.type in setOf("user_type", "nullable_type") }?.let(::typeUse)
            },
        )
        else -> TypeUse(node.content)
    }

    private fun annotations(modifiers: Node?): List<AnnotationModel> =
        modifiers?.namedChildren.orEmpty().filter { it.type == "annotation" }.map { annotation ->
            val invocation = annotation.first("constructor_invocation")
            val name = (invocation?.first("user_type") ?: annotation.first("user_type"))?.named("type_identifier")?.joinToString(".") { it.content }.orEmpty()
            val values = mutableMapOf<String, List<String>>()
            for (argument in invocation?.first("value_arguments")?.named("value_argument").orEmpty()) {
                val isNamed = argument.children.any { !it.isNamed && it.type == "=" }
                val key = if (isNamed) argument.namedChildren.first().content else "value"
                val expression = if (isNamed) argument.namedChildren.drop(1).firstOrNull() else argument.namedChildren.firstOrNull()
                values[key] = expression?.let(::values).orEmpty()
            }
            AnnotationModel(name, values)
        }

    private fun values(node: Node): List<String> = when (node.type) {
        "collection_literal" -> node.namedChildren.flatMap(::values)
        "string_literal" -> listOf(node.named("string_content").joinToString("") { it.content })
        else -> listOf(node.content)
    }
}
