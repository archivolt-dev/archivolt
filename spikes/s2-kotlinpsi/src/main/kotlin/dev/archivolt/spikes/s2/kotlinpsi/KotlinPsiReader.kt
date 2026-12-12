package dev.archivolt.spikes.s2.kotlinpsi

import dev.archivolt.core.ir.Language
import dev.archivolt.spikes.s2.AnnotationModel
import dev.archivolt.spikes.s2.FieldModel
import dev.archivolt.spikes.s2.FileModel
import dev.archivolt.spikes.s2.MethodModel
import dev.archivolt.spikes.s2.ParameterModel
import dev.archivolt.spikes.s2.TypeKind
import dev.archivolt.spikes.s2.TypeModel
import dev.archivolt.spikes.s2.TypeUse
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtCollectionLiteralExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtFunction
import org.jetbrains.kotlin.psi.KtNullableType
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtTypeReference
import org.jetbrains.kotlin.psi.KtUserType

/** Maps Kotlin compiler PSI to the neutral model. */
internal class KotlinPsiReader(private val path: String, private val text: String) {
    fun read(file: KtFile) = FileModel(
        path = path,
        language = Language.KOTLIN,
        packageName = file.packageFqName.asString(),
        imports = file.importDirectives.mapNotNull { directive ->
            directive.importedFqName?.asString()?.let { if (directive.isAllUnder) "$it.*" else it }
        },
        types = file.declarations.filterIsInstance<KtClassOrObject>().flatMap(::types),
    )

    private fun line(element: PsiElement?) = element?.let { lineOf(text, it.textOffset) } ?: 0

    private fun types(declaration: KtClassOrObject): List<TypeModel> {
        val primary = declaration.primaryConstructor
        val model = TypeModel(
            simpleName = declaration.name.orEmpty(),
            kind = when {
                declaration !is KtClass -> TypeKind.OTHER
                declaration.isInterface() -> TypeKind.INTERFACE
                declaration.isEnum() -> TypeKind.OTHER
                else -> TypeKind.CLASS
            },
            annotations = annotations(declaration.annotationEntries),
            superTypes = declaration.superTypeListEntries.mapNotNull { it.typeReference?.let(::typeUse) },
            fields = primary?.valueParameters.orEmpty().filter { it.hasValOrVar() }.map(::parameterAsField) +
                declaration.body?.properties.orEmpty().map(::property),
            constructors = listOfNotNull(primary?.let { function(it, isPrimary = true) }) + declaration.secondaryConstructors.map { function(it) },
            methods = declaration.body?.functions.orEmpty().map { function(it) },
            line = line(declaration.nameIdentifier),
        )
        return listOf(model) + declaration.declarations.filterIsInstance<KtClassOrObject>().flatMap(::types)
    }

    private fun parameterAsField(parameter: KtParameter) = FieldModel(
        name = parameter.name.orEmpty(),
        type = parameter.typeReference?.let(::typeUse),
        annotations = annotations(parameter.annotationEntries),
        isStatic = false,
        isFinal = !parameter.isMutable,
        isTransient = false,
        hasNoBackingField = false,
        line = line(parameter.nameIdentifier),
    )

    private fun property(property: KtProperty) = FieldModel(
        name = property.name.orEmpty(),
        type = property.typeReference?.let(::typeUse) ?: property.initializer?.let(::inferredType),
        annotations = annotations(property.annotationEntries),
        isStatic = false,
        isFinal = !property.isVar,
        isTransient = false,
        // a custom getter without an initializer and without an explicit backing field (`field = …`) stores nothing
        hasNoBackingField = property.getter != null && property.initializer == null && property.fieldDeclaration == null,
        line = line(property.nameIdentifier),
    )

    private fun inferredType(expression: KtExpression): TypeUse? = when {
        expression is KtStringTemplateExpression -> TypeUse("String")
        expression is KtConstantExpression && expression.node.elementType.toString() == "INTEGER_CONSTANT" -> TypeUse("Int")
        expression is KtConstantExpression && expression.node.elementType.toString() == "BOOLEAN_CONSTANT" -> TypeUse("Boolean")
        else -> null
    }

    private fun function(function: KtFunction, isPrimary: Boolean = false) = MethodModel(
        name = if (isPrimary) "<init>" else function.name ?: "<init>",
        annotations = annotations(function.annotationEntries),
        parameters = function.valueParameters.map { parameter ->
            ParameterModel(parameter.name.orEmpty(), parameter.typeReference?.let(::typeUse), annotations(parameter.annotationEntries), line(parameter.nameIdentifier))
        },
        returnType = function.typeReference?.let(::typeUse),
        line = line(function.nameIdentifier ?: function),
        isPrimary = isPrimary,
    )

    private fun annotations(entries: List<KtAnnotationEntry>): List<AnnotationModel> = entries.map { entry ->
        val arguments = mutableMapOf<String, List<String>>()
        entry.valueArguments.forEach { argument ->
            val key = argument.getArgumentName()?.asName?.asString() ?: "value"
            arguments[key] = argument.getArgumentExpression()?.let(::values).orEmpty()
        }
        AnnotationModel(entry.typeReference?.text ?: entry.shortName?.asString().orEmpty(), arguments)
    }

    private fun values(expression: KtExpression): List<String> = when (expression) {
        is KtCollectionLiteralExpression -> expression.innerExpressions.flatMap(::values)
        is KtStringTemplateExpression -> listOf(expression.entries.joinToString("") { it.text })
        else -> listOf(expression.text)
    }

    private fun typeUse(reference: KtTypeReference): TypeUse {
        var element = reference.typeElement
        while (element is KtNullableType) element = element.innerType
        return if (element is KtUserType) {
            TypeUse(
                generateSequence(element) { it.qualifier }.toList().reversed().joinToString(".") { it.referencedName.orEmpty() },
                element.typeArguments.mapNotNull { it.typeReference?.let(::typeUse) },
            )
        } else {
            TypeUse(reference.text)
        }
    }
}
