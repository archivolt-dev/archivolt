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

/** Maps a tree-sitter-java syntax tree to the neutral model. */
internal class JavaTreeReader(private val path: String) {
    private val typeNodes = setOf("class_declaration", "interface_declaration", "enum_declaration", "record_declaration")

    fun read(root: Node) = FileModel(
        path = path,
        language = Language.JAVA,
        packageName = root.first("package_declaration")?.namedChildren?.firstOrNull()?.content.orEmpty(),
        imports = root.named("import_declaration").map { node ->
            node.content.removePrefix("import").removeSuffix(";").replace("static", "").replace(" ", "").trim()
        },
        types = root.namedChildren.flatMap(::types),
    )

    private fun types(node: Node): List<TypeModel> {
        if (node.type !in typeNodes) return emptyList()
        val body = node.field("body")
        val members = body?.namedChildren.orEmpty()
        val type = TypeModel(
            simpleName = node.field("name")?.content.orEmpty(),
            kind = when (node.type) {
                "class_declaration" -> TypeKind.CLASS
                "interface_declaration" -> TypeKind.INTERFACE
                else -> TypeKind.OTHER
            },
            annotations = annotations(node.first("modifiers")),
            superTypes = listOfNotNull(node.field("superclass")?.namedChildren?.firstOrNull()?.let(::typeUse)) +
                listOfNotNull(node.field("interfaces"), node.first("extends_interfaces"))
                    .flatMap { it.first("type_list")?.namedChildren.orEmpty() }.map(::typeUse),
            fields = members.filter { it.type == "field_declaration" }.flatMap(::fields),
            constructors = members.filter { it.type == "constructor_declaration" }.map(::method),
            methods = members.filter { it.type == "method_declaration" }.map(::method),
            line = node.field("name")?.line ?: node.line,
        )
        return listOf(type) + members.flatMap(::types)
    }

    private fun modifierKeywords(modifiers: Node?): Set<String> =
        modifiers?.children?.filter { !it.isNamed }?.map { it.type }?.toSet().orEmpty()

    private fun fields(node: Node): List<FieldModel> {
        val modifiers = node.first("modifiers")
        val keywords = modifierKeywords(modifiers)
        val type = node.field("type")?.let(::typeUse)
        return node.named("variable_declarator").map { declarator ->
            FieldModel(
                name = declarator.field("name")?.content.orEmpty(),
                type = type,
                annotations = annotations(modifiers),
                isStatic = "static" in keywords,
                isFinal = "final" in keywords,
                isTransient = "transient" in keywords,
                hasNoBackingField = false,
                line = declarator.line,
            )
        }
    }

    private fun method(node: Node) = MethodModel(
        name = node.field("name")?.content.orEmpty(),
        annotations = annotations(node.first("modifiers")),
        parameters = node.field("parameters")?.namedChildren.orEmpty()
            .filter { it.type == "formal_parameter" || it.type == "spread_parameter" }
            .map { parameter ->
                ParameterModel(
                    name = parameter.field("name")?.content ?: parameter.namedChildren.last().content,
                    type = (parameter.field("type") ?: parameter.namedChildren.firstOrNull { it.type != "modifiers" })?.let(::typeUse),
                    annotations = annotations(parameter.first("modifiers")),
                    line = parameter.line,
                )
            },
        returnType = node.field("type")?.let(::typeUse),
        line = node.field("name")?.line ?: node.line,
    )

    private fun annotations(modifiers: Node?): List<AnnotationModel> =
        modifiers?.namedChildren.orEmpty().filter { it.type == "annotation" || it.type == "marker_annotation" }.map { node ->
            val arguments = node.field("arguments")?.namedChildren.orEmpty().filter { it.type != "line_comment" && it.type != "block_comment" }
            val values = mutableMapOf<String, List<String>>()
            for (argument in arguments) {
                if (argument.type == "element_value_pair") {
                    values[argument.field("key")?.content.orEmpty()] = argument.field("value")?.let(::values).orEmpty()
                } else {
                    values["value"] = values(argument)
                }
            }
            AnnotationModel(node.field("name")?.content.orEmpty(), values)
        }

    private fun values(node: Node): List<String> = when (node.type) {
        "element_value_array_initializer" -> node.namedChildren.flatMap(::values)
        "string_literal" -> listOf(node.namedChildren.joinToString("") { if (it.type == "escape_sequence") unescape(it.content) else it.content })
        else -> listOf(node.content)
    }

    /** The character an escape sequence such as `\"` stands for; the grammar keeps the backslash in the node text. */
    private fun unescape(sequence: String): String = when (sequence) {
        "\\n" -> "\n"
        "\\t" -> "\t"
        "\\r" -> "\r"
        "\\b" -> "\b"
        else -> if (sequence.startsWith("\\u")) {
            sequence.drop(2).trimStart('u').toIntOrNull(16)?.toChar()?.toString() ?: sequence
        } else {
            sequence.drop(1)
        }
    }

    private fun typeUse(node: Node): TypeUse = when (node.type) {
        "generic_type" -> TypeUse(
            node.namedChildren.first().content,
            node.first("type_arguments")?.namedChildren.orEmpty().map(::typeUse),
        )
        else -> TypeUse(node.content)
    }
}
