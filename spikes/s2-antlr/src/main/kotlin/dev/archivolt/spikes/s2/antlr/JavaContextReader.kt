package dev.archivolt.spikes.s2.antlr

import dev.archivolt.core.ir.Language
import dev.archivolt.spikes.s2.AnnotationModel
import dev.archivolt.spikes.s2.FieldModel
import dev.archivolt.spikes.s2.FileModel
import dev.archivolt.spikes.s2.MethodModel
import dev.archivolt.spikes.s2.ParameterModel
import dev.archivolt.spikes.s2.TypeKind
import dev.archivolt.spikes.s2.TypeModel
import dev.archivolt.spikes.s2.TypeUse
import dev.archivolt.spikes.s2.antlr.generated.JavaParser

/** Maps a grammars-v4 Java parse tree to the neutral model. */
internal class JavaContextReader(private val path: String) {
    fun read(unit: JavaParser.CompilationunitContext) = FileModel(
        path = path,
        language = Language.JAVA,
        packageName = unit.packageDeclaration()?.qualifiedName()?.text.orEmpty(),
        imports = unit.importDeclaration().map { import ->
            import.qualifiedName().text + if (import.text.contains(".*")) ".*" else ""
        },
        types = unit.typeDeclaration().flatMap { declaration ->
            val modifiers = declaration.classOrInterfaceModifier()
            types(modifiers.mapNotNull { it.annotation() }, declaration.classDeclaration(), declaration.interfaceDeclaration())
        },
    )

    private fun types(
        annotations: List<JavaParser.AnnotationContext>,
        classDeclaration: JavaParser.ClassDeclarationContext?,
        interfaceDeclaration: JavaParser.InterfaceDeclarationContext?,
    ): List<TypeModel> = when {
        classDeclaration != null -> classType(annotations, classDeclaration)
        interfaceDeclaration != null -> interfaceType(annotations, interfaceDeclaration)
        else -> emptyList() // enums, records and annotation types carry no S2 facts
    }

    private fun classType(annotations: List<JavaParser.AnnotationContext>, declaration: JavaParser.ClassDeclarationContext): List<TypeModel> {
        val members = declaration.classBody().classBodyDeclaration().filter { it.memberDeclaration() != null }
        val fields = mutableListOf<FieldModel>()
        val constructors = mutableListOf<MethodModel>()
        val methods = mutableListOf<MethodModel>()
        val nested = mutableListOf<TypeModel>()
        for (member in members) {
            val modifiers = member.modifier()
            val memberAnnotations = modifiers.mapNotNull { it.classOrInterfaceModifier()?.annotation() }.map(::annotation)
            val declarationContext = member.memberDeclaration()
            declarationContext.fieldDeclaration()?.let { field ->
                val keywords = modifiers.map { it.text }.toSet()
                field.variableDeclarators().variableDeclarator().forEach { variable ->
                    fields += FieldModel(
                        name = variable.variableDeclaratorId().identifier().text,
                        type = typeUse(field.typeType()),
                        annotations = memberAnnotations,
                        isStatic = "static" in keywords,
                        isFinal = "final" in keywords,
                        isTransient = "transient" in keywords,
                        hasNoBackingField = false,
                        line = variable.line,
                    )
                }
            }
            (declarationContext.constructorDeclaration() ?: declarationContext.genericConstructorDeclaration()?.constructorDeclaration())?.let { constructor ->
                constructors += MethodModel(constructor.identifier().text, memberAnnotations, parameters(constructor.formalParameters()), null, constructor.identifier().line)
            }
            (declarationContext.methodDeclaration() ?: declarationContext.genericMethodDeclaration()?.methodDeclaration())?.let { method ->
                methods += MethodModel(method.identifier().text, memberAnnotations, parameters(method.formalParameters()), method.typeTypeOrVoid().typeType()?.let(::typeUse), method.identifier().line)
            }
            nested += types(
                modifiers.mapNotNull { it.classOrInterfaceModifier()?.annotation() },
                declarationContext.classDeclaration(),
                declarationContext.interfaceDeclaration(),
            )
        }
        val superTypes = listOfNotNull(declaration.typeType()?.let(::typeUse)) +
            (if (declaration.IMPLEMENTS() != null) declaration.typeList().firstOrNull()?.typeType().orEmpty().map(::typeUse) else emptyList())
        return listOf(
            TypeModel(declaration.identifier().text, TypeKind.CLASS, annotations.map(::annotation), superTypes, fields, constructors, methods, declaration.identifier().line),
        ) + nested
    }

    private fun interfaceType(annotations: List<JavaParser.AnnotationContext>, declaration: JavaParser.InterfaceDeclarationContext): List<TypeModel> {
        val methods = declaration.interfaceBody().interfaceBodyDeclaration().mapNotNull { body ->
            val member = body.interfaceMemberDeclaration() ?: return@mapNotNull null
            val common = member.interfaceMethodDeclaration()?.interfaceCommonBodyDeclaration()
                ?: member.genericInterfaceMethodDeclaration()?.interfaceCommonBodyDeclaration()
                ?: return@mapNotNull null
            val methodAnnotations = body.modifier().mapNotNull { it.classOrInterfaceModifier()?.annotation() } + common.annotation() +
                (member.interfaceMethodDeclaration()?.interfaceMethodModifier().orEmpty().mapNotNull { it.annotation() })
            MethodModel(common.identifier().text, methodAnnotations.map(::annotation), parameters(common.formalParameters()), common.typeTypeOrVoid().typeType()?.let(::typeUse), common.identifier().line)
        }
        val superTypes = if (declaration.EXTENDS() != null) declaration.typeList().firstOrNull()?.typeType().orEmpty().map(::typeUse) else emptyList()
        return listOf(TypeModel(declaration.identifier().text, TypeKind.INTERFACE, annotations.map(::annotation), superTypes, emptyList(), emptyList(), methods, declaration.identifier().line))
    }

    private fun parameters(parameters: JavaParser.FormalParametersContext): List<ParameterModel> =
        (listOfNotNull(parameters.formalParameter()) + parameters.formalParameterList().flatMap { it.formalParameter() }).map { parameter ->
            ParameterModel(
                name = parameter.variableDeclaratorId().identifier().text,
                type = typeUse(parameter.typeType()),
                annotations = parameter.variableModifier().mapNotNull { it.annotation() }.map(::annotation),
                line = parameter.variableDeclaratorId().line,
            )
        }

    private fun annotation(annotation: JavaParser.AnnotationContext): AnnotationModel {
        val values = mutableMapOf<String, List<String>>()
        annotation.annotationFieldValues()?.annotationFieldValue().orEmpty().forEach { field ->
            values[field.identifier()?.text ?: "value"] = values(field.annotationValue())
        }
        return AnnotationModel(annotation.qualifiedName().text, values)
    }

    private fun values(value: JavaParser.AnnotationValueContext): List<String> = when {
        value.expression() != null -> listOf(unquote(value.expression().text))
        value.annotation() != null -> listOf(value.annotation().text)
        else -> value.annotationValue().flatMap(::values)
    }

    private fun typeUse(type: JavaParser.TypeTypeContext): TypeUse {
        val classType = type.classOrInterfaceType()?.classType() ?: return TypeUse(type.text)
        val arguments = classType.typeArguments().lastOrNull()?.typeArgument().orEmpty().mapNotNull { it.typeType()?.let(::typeUse) }
        // the rule interleaves package names, identifiers and type arguments; the name is the text without arguments
        return TypeUse(withoutTypeArguments(classType.text), arguments)
    }

    private fun withoutTypeArguments(text: String): String {
        val result = StringBuilder()
        var depth = 0
        for (character in text) {
            when {
                character == '<' -> depth++
                character == '>' -> depth--
                depth == 0 -> result.append(character)
            }
        }
        return result.toString()
    }
}
