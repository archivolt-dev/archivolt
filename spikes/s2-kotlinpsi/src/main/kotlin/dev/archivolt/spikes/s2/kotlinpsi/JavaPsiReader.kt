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
import org.jetbrains.kotlin.com.intellij.psi.PsiAnnotation
import org.jetbrains.kotlin.com.intellij.psi.PsiAnnotationMemberValue
import org.jetbrains.kotlin.com.intellij.psi.PsiArrayInitializerMemberValue
import org.jetbrains.kotlin.com.intellij.psi.PsiClass
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiJavaCodeReferenceElement
import org.jetbrains.kotlin.com.intellij.psi.PsiJavaFile
import org.jetbrains.kotlin.com.intellij.psi.PsiLiteralExpression
import org.jetbrains.kotlin.com.intellij.psi.PsiMethod
import org.jetbrains.kotlin.com.intellij.psi.PsiModifier
import org.jetbrains.kotlin.com.intellij.psi.PsiModifierListOwner
import org.jetbrains.kotlin.com.intellij.psi.PsiTypeElement

/** Maps the IntelliJ Java PSI bundled with the Kotlin compiler to the neutral model, without resolution. */
internal class JavaPsiReader(private val path: String, private val text: String) {
    fun read(file: PsiJavaFile) = FileModel(
        path = path,
        language = Language.JAVA,
        packageName = file.packageName,
        imports = file.importList?.allImportStatements.orEmpty().mapNotNull { statement ->
            statement.importReference?.qualifiedName?.let { if (statement.isOnDemand) "$it.*" else it }
        },
        types = file.classes.flatMap(::types),
    )

    private fun line(element: PsiElement?) = element?.let { lineOf(text, it.textOffset) } ?: 0

    private fun types(type: PsiClass): List<TypeModel> {
        val model = TypeModel(
            simpleName = type.name.orEmpty(),
            kind = when {
                type.isInterface && !type.isAnnotationType -> TypeKind.INTERFACE
                type.isEnum || type.isRecord || type.isAnnotationType -> TypeKind.OTHER
                else -> TypeKind.CLASS
            },
            annotations = annotations(type),
            superTypes = listOfNotNull(type.extendsList, type.implementsList).flatMap { it.referenceElements.toList() }.map { typeUse(it) },
            fields = type.fields.map { field ->
                FieldModel(
                    name = field.name,
                    type = field.typeElement?.let(::typeUse),
                    annotations = annotations(field),
                    isStatic = field.hasModifierProperty(PsiModifier.STATIC),
                    isFinal = field.hasModifierProperty(PsiModifier.FINAL),
                    isTransient = field.hasModifierProperty(PsiModifier.TRANSIENT),
                    hasNoBackingField = false,
                    line = line(field.nameIdentifier),
                )
            },
            constructors = type.constructors.map(::method),
            methods = type.methods.filterNot { it.isConstructor }.map(::method),
            line = line(type.nameIdentifier),
        )
        return listOf(model) + type.innerClasses.flatMap(::types)
    }

    private fun method(method: PsiMethod) = MethodModel(
        name = method.name,
        annotations = annotations(method),
        parameters = method.parameterList.parameters.map { parameter ->
            ParameterModel(parameter.name, parameter.typeElement?.let(::typeUse), annotations(parameter), line(parameter.nameIdentifier))
        },
        returnType = method.returnTypeElement?.let(::typeUse),
        line = line(method.nameIdentifier),
    )

    private fun annotations(owner: PsiModifierListOwner): List<AnnotationModel> = owner.modifierList?.annotations.orEmpty().map(::annotation)

    private fun annotation(annotation: PsiAnnotation) = AnnotationModel(
        annotation.nameReferenceElement?.qualifiedName ?: annotation.nameReferenceElement?.referenceName.orEmpty(),
        annotation.parameterList.attributes.associate { pair -> (pair.name ?: "value") to pair.value?.let(::values).orEmpty() },
    )

    private fun values(value: PsiAnnotationMemberValue): List<String> = when (value) {
        is PsiArrayInitializerMemberValue -> value.initializers.flatMap(::values)
        is PsiLiteralExpression -> listOf(value.value?.toString() ?: value.text)
        else -> listOf(value.text)
    }

    private fun typeUse(element: PsiTypeElement): TypeUse =
        element.innermostComponentReferenceElement?.let(::typeUse) ?: TypeUse(element.text)

    private fun typeUse(reference: PsiJavaCodeReferenceElement): TypeUse = TypeUse(
        reference.qualifiedName ?: reference.referenceName.orEmpty(),
        reference.parameterList?.typeParameterElements.orEmpty().map(::typeUse),
    )
}
