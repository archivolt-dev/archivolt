package dev.archivolt.spikes.s2.javaparser

import com.github.javaparser.JavaParser
import com.github.javaparser.ParserConfiguration
import com.github.javaparser.ParserConfiguration.LanguageLevel
import com.github.javaparser.ast.CompilationUnit
import com.github.javaparser.ast.Modifier
import com.github.javaparser.ast.Node
import com.github.javaparser.ast.NodeList
import com.github.javaparser.ast.body.CallableDeclaration
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration
import com.github.javaparser.ast.body.FieldDeclaration
import com.github.javaparser.ast.body.TypeDeclaration
import com.github.javaparser.ast.expr.AnnotationExpr
import com.github.javaparser.ast.expr.ArrayInitializerExpr
import com.github.javaparser.ast.expr.Expression
import com.github.javaparser.ast.expr.NormalAnnotationExpr
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr
import com.github.javaparser.ast.expr.StringLiteralExpr
import com.github.javaparser.ast.type.ClassOrInterfaceType
import com.github.javaparser.ast.type.Type
import com.github.javaparser.symbolsolver.JavaSymbolSolver
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver
import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import dev.archivolt.spikes.s2.AnnotationModel
import dev.archivolt.spikes.s2.Candidate
import dev.archivolt.spikes.s2.FieldModel
import dev.archivolt.spikes.s2.FileModel
import dev.archivolt.spikes.s2.MethodModel
import dev.archivolt.spikes.s2.ParameterModel
import dev.archivolt.spikes.s2.SpringRules
import dev.archivolt.spikes.s2.SyntaxCheck
import dev.archivolt.spikes.s2.TypeKind
import dev.archivolt.spikes.s2.TypeModel
import dev.archivolt.spikes.s2.TypeUse
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.jvm.optionals.getOrNull

/**
 * JavaParser 3.28 with JavaSymbolSolver: Java only. Without project jars the solver sees the JDK (reflection) and the
 * project's own sources, which is the "no build" scenario of S2. Kotlin files produce nothing.
 */
class JavaParserCandidate(private val resolveSymbols: Boolean) : Candidate, SyntaxCheck {
    override val name = if (resolveSymbols) "javaparser" else "javaparser-parse-only"

    /** Type uses seen and resolved to a qualified name by the solver in the last [extract] call. */
    var resolutionStatistics = 0 to 0
        private set

    override fun extract(root: Path, files: List<SourceFile>): List<Fact> {
        val javaFiles = files.filter { it.language == Language.JAVA }
        if (javaFiles.isEmpty()) return emptyList()
        val configuration = ParserConfiguration().setLanguageLevel(LanguageLevel.JAVA_25)
        val units = javaFiles.map { file -> file to JavaParser(configuration).parse(root.resolve(file.path).readText()) }
        if (resolveSymbols) {
            val solver = CombinedTypeSolver(ReflectionTypeSolver())
            sourceRoots(root, units.mapNotNull { (file, result) -> result.result.getOrNull()?.let { file to it } })
                .forEach { solver.add(JavaParserTypeSolver(it)) }
            val symbolSolver = JavaSymbolSolver(solver)
            units.forEach { (_, result) -> result.result.getOrNull()?.let(symbolSolver::inject) }
        }
        var seen = 0
        var resolved = 0
        val models = units.mapNotNull { (file, result) ->
            val unit = result.result.getOrNull() ?: return@mapNotNull null
            Reader(file.path) { type ->
                seen++
                qualifiedName(type)?.also { resolved++ }
            }.read(unit)
        }
        resolutionStatistics = seen to resolved
        return SpringRules(javaFiles.first().repositoryId, name, models).facts()
    }

    override fun syntaxErrors(root: Path, files: List<SourceFile>): Map<String, String> {
        val configuration = ParserConfiguration().setLanguageLevel(LanguageLevel.JAVA_25)
        return files.filter { it.language == Language.JAVA }.mapNotNull { file ->
            val result = JavaParser(configuration).parse(root.resolve(file.path).readText())
            if (result.isSuccessful) null else file.path to result.problems.first().verboseMessage.lines().first().take(160)
        }.toMap()
    }

    /** Source roots implied by package declarations (`src/main/java/org/x/A.java` with `package org.x` → `src/main/java`). */
    private fun sourceRoots(root: Path, units: List<Pair<SourceFile, CompilationUnit>>): Set<Path> = units.mapNotNull { (file, unit) ->
        val packagePath = unit.packageDeclaration.getOrNull()?.nameAsString?.replace('.', '/') ?: ""
        val directory = file.path.substringBeforeLast('/', "")
        if (directory.endsWith(packagePath)) root.resolve(directory.removeSuffix(packagePath).trimEnd('/').ifEmpty { "." }) else null
    }.filter { it.exists() }.toSet()

    private fun qualifiedName(type: ClassOrInterfaceType): String? = if (!resolveSymbols) {
        null
    } else {
        runCatching { type.resolve().takeIf { it.isReferenceType }?.asReferenceType()?.qualifiedName }.getOrNull()
    }

    private class Reader(private val path: String, private val resolve: (ClassOrInterfaceType) -> String?) {
        fun read(unit: CompilationUnit) = FileModel(
            path = path,
            language = Language.JAVA,
            packageName = unit.packageDeclaration.getOrNull()?.nameAsString.orEmpty(),
            imports = unit.imports.map { if (it.isAsterisk) it.nameAsString + ".*" else it.nameAsString },
            types = unit.types.flatMap(::types),
        )

        private fun types(declaration: TypeDeclaration<*>): List<TypeModel> {
            val classOrInterface = declaration as? ClassOrInterfaceDeclaration
            val model = TypeModel(
                simpleName = declaration.nameAsString,
                kind = when {
                    classOrInterface == null -> TypeKind.OTHER
                    classOrInterface.isInterface -> TypeKind.INTERFACE
                    else -> TypeKind.CLASS
                },
                annotations = annotations(declaration.annotations),
                superTypes = classOrInterface?.let { (it.extendedTypes + it.implementedTypes).map(::typeUse) }.orEmpty(),
                fields = declaration.fields.flatMap(::fields),
                constructors = declaration.constructors.map(::callable),
                methods = declaration.methods.map(::callable),
                line = line(declaration.name),
            )
            return listOf(model) + declaration.members.filterIsInstance<TypeDeclaration<*>>().flatMap(::types)
        }

        private fun fields(field: FieldDeclaration): List<FieldModel> = field.variables.map { variable ->
            FieldModel(
                name = variable.nameAsString,
                type = typeUse(variable.type),
                annotations = annotations(field.annotations),
                isStatic = field.isStatic,
                isFinal = field.isFinal,
                isTransient = field.hasModifier(Modifier.Keyword.TRANSIENT),
                hasNoBackingField = false,
                line = line(variable.name),
            )
        }

        private fun callable(declaration: CallableDeclaration<*>) = MethodModel(
            name = declaration.nameAsString,
            annotations = annotations(declaration.annotations),
            parameters = declaration.parameters.map { parameter ->
                ParameterModel(parameter.nameAsString, typeUse(parameter.type), annotations(parameter.annotations), line(parameter.name))
            },
            returnType = (declaration as? com.github.javaparser.ast.body.MethodDeclaration)?.type?.let(::typeUse),
            line = line(declaration.name),
        )

        private fun annotations(annotations: NodeList<AnnotationExpr>): List<AnnotationModel> = annotations.map { annotation ->
            val arguments = when (annotation) {
                is SingleMemberAnnotationExpr -> mapOf("value" to values(annotation.memberValue))
                is NormalAnnotationExpr -> annotation.pairs.associate { it.nameAsString to values(it.value) }
                else -> emptyMap()
            }
            AnnotationModel(annotation.nameAsString, arguments)
        }

        private fun values(expression: Expression): List<String> = when (expression) {
            is ArrayInitializerExpr -> expression.values.flatMap(::values)
            is StringLiteralExpr -> listOf(expression.asString())
            else -> listOf(expression.toString())
        }

        private fun typeUse(type: Type): TypeUse = when (type) {
            is ClassOrInterfaceType -> TypeUse(
                resolve(type) ?: type.nameWithScope,
                type.typeArguments.getOrNull().orEmpty().map(::typeUse),
            )
            else -> TypeUse(type.asString())
        }

        private fun line(node: Node) = node.begin.getOrNull()?.line ?: 0
    }
}
