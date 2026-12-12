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
import dev.archivolt.spikes.s2.antlr.generated.KotlinParser
import org.antlr.v4.runtime.ParserRuleContext

/** Maps a grammars-v4 Kotlin parse tree to the neutral model. */
internal class KotlinContextReader(private val path: String) {
    fun read(file: KotlinParser.KotlinFileContext) = FileModel(
        path = path,
        language = Language.KOTLIN,
        packageName = file.preamble().packageHeader().identifier()?.text.orEmpty(),
        imports = file.preamble().importList().importHeader().map { header ->
            header.identifier().text + if (header.MULT() != null) ".*" else ""
        },
        types = file.topLevelObject().flatMap { it.classDeclaration()?.let(::types).orEmpty() },
    )

    private fun types(declaration: KotlinParser.ClassDeclarationContext): List<TypeModel> {
        val members = declaration.classBody()?.classMemberDeclaration().orEmpty()
        // Grammar bug: in `class A : B() { … }` the body is parsed as a trailing lambda of the constructor call `B()`
        // and the class gets no body. Its members are then declarations among the lambda's statements.
        val lambdaMembers = if (declaration.classBody() != null) {
            emptyList()
        } else {
            declaration.delegationSpecifiers()?.delegationSpecifier().orEmpty()
                .mapNotNull { it.constructorInvocation()?.callSuffix()?.annotatedLambda()?.functionLiteral()?.statements() }
                .flatMap { it.statement() }
                .mapNotNull { it.declaration() }
        }
        val properties = members.mapNotNull { it.propertyDeclaration() } + lambdaMembers.mapNotNull { it.propertyDeclaration() }
        val functions = members.mapNotNull { it.functionDeclaration() } + lambdaMembers.mapNotNull { it.functionDeclaration() }
        val nestedClasses = members.mapNotNull { it.classDeclaration() } + lambdaMembers.mapNotNull { it.classDeclaration() }
        val primary = declaration.primaryConstructor()
        val classParameters = primary?.classParameters()?.classParameter().orEmpty()
        val type = TypeModel(
            simpleName = declaration.simpleIdentifier().text,
            kind = if (declaration.INTERFACE() != null) TypeKind.INTERFACE else TypeKind.CLASS,
            annotations = annotations(declaration.classDeclarationModifierList()?.annotations() ?: declaration.modifierList()?.annotations().orEmpty()),
            superTypes = declaration.delegationSpecifiers()?.delegationSpecifier().orEmpty().mapNotNull { specifier ->
                (specifier.userType() ?: specifier.constructorInvocation()?.userType())?.let(::typeUse)
            },
            fields = classParameters.filter { it.VAL() != null || it.VAR() != null }.map { parameter ->
                FieldModel(
                    name = parameter.simpleIdentifier().text,
                    type = typeUse(parameter.type()),
                    annotations = annotations(parameter.modifierList()?.annotations().orEmpty()),
                    isStatic = false,
                    isFinal = parameter.VAL() != null,
                    isTransient = false,
                    hasNoBackingField = false,
                    line = parameter.simpleIdentifier().line,
                )
            } + properties.map(::property),
            constructors = listOfNotNull(
                primary?.let {
                    MethodModel(
                        name = "<init>",
                        annotations = annotations(it.modifierList()?.annotations().orEmpty()),
                        parameters = classParameters.map { parameter ->
                            ParameterModel(parameter.simpleIdentifier().text, typeUse(parameter.type()), annotations(parameter.modifierList()?.annotations().orEmpty()), parameter.simpleIdentifier().line)
                        },
                        returnType = null,
                        line = it.line,
                        isPrimary = true,
                    )
                },
            ) + members.mapNotNull { member ->
                member.secondaryConstructor()?.let { constructor ->
                    MethodModel("<init>", annotations(constructor.modifierList()?.annotations().orEmpty()), parameters(constructor.functionValueParameters()), null, constructor.line)
                }
            },
            methods = functions.map { function ->
                MethodModel(
                    name = function.simpleIdentifier().text,
                    annotations = annotations(function.functionModifierList()?.annotations().orEmpty()),
                    parameters = parameters(function.functionValueParameters()),
                    returnType = function.type()?.let(::typeUse),
                    line = function.simpleIdentifier().line,
                )
            },
            line = declaration.simpleIdentifier().line,
        )
        return listOf(type) + nestedClasses.flatMap(::types)
    }

    private fun property(property: KotlinParser.PropertyDeclarationContext): FieldModel {
        val variable = property.variableDeclaration()
        val initializer = if (property.ASSIGNMENT() != null) property.expression() else null
        return FieldModel(
            name = variable?.simpleIdentifier()?.text.orEmpty(),
            type = variable?.type()?.let(::typeUse) ?: initializer?.let(::inferredType),
            annotations = annotations(property.propertyModifierList()?.annotations().orEmpty()),
            isStatic = false,
            isFinal = property.VAL() != null,
            isTransient = false,
            hasNoBackingField = property.getter() != null && initializer == null && property.explicitBackingField() == null,
            line = variable?.line ?: property.line,
        )
    }

    private fun inferredType(expression: ParserRuleContext): TypeUse? {
        val text = expression.text
        return when {
            text.startsWith("\"") -> TypeUse("String")
            text.matches(Regex("-?\\d+")) -> TypeUse("Int")
            text == "true" || text == "false" -> TypeUse("Boolean")
            else -> null
        }
    }

    private fun parameters(parameters: KotlinParser.FunctionValueParametersContext): List<ParameterModel> =
        parameters.functionValueParameter().map { value ->
            val parameter = value.parameter()
            ParameterModel(parameter.simpleIdentifier().text, typeUse(parameter.type()), annotations(value.modifierList()?.annotations().orEmpty()), parameter.line)
        }

    private fun annotations(groups: List<KotlinParser.AnnotationsContext>): List<AnnotationModel> = groups.flatMap { group ->
        val single = group.annotation()
        when {
            single?.unescapedAnnotation() != null -> listOf(unescaped(single.unescapedAnnotation()))
            single != null -> listOf(
                AnnotationModel(
                    (listOf(single.annotationName().text.removePrefix("@")) + single.simpleIdentifier().map { it.text }).joinToString("."),
                    arguments(single.valueArguments()),
                ),
            )
            else -> group.annotationList()?.unescapedAnnotation().orEmpty().map(::unescaped)
        }
    }

    private fun unescaped(annotation: KotlinParser.UnescapedAnnotationContext) =
        AnnotationModel(annotation.identifier().text, arguments(annotation.valueArguments()))

    private fun arguments(arguments: KotlinParser.ValueArgumentsContext?): Map<String, List<String>> =
        arguments?.valueArgument().orEmpty().associate { argument ->
            (argument.simpleIdentifier()?.text ?: "value") to values(argument.expression())
        }

    private fun values(expression: ParserRuleContext): List<String> {
        val text = expression.text
        return if (text.startsWith("[") && text.endsWith("]")) {
            text.removeSurrounding("[", "]").split(',').filter { it.isNotBlank() }.map(::unquote)
        } else {
            listOf(unquote(text))
        }
    }

    private fun typeUse(type: KotlinParser.TypeContext): TypeUse {
        val user = type.typeReference()?.userType() ?: type.nullableType()?.typeReference()?.userType() ?: return TypeUse(type.text)
        return typeUse(user)
    }

    private fun typeUse(user: KotlinParser.UserTypeContext): TypeUse {
        val parts = user.simpleUserType()
        return TypeUse(
            parts.joinToString(".") { it.simpleIdentifier().text },
            parts.last().typeArguments()?.typeProjection().orEmpty().mapNotNull { projection -> projection.type()?.let(::typeUse) },
        )
    }
}
