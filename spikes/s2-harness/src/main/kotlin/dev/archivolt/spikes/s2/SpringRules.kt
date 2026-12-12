package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.ComponentDeclaration
import dev.archivolt.core.ir.ComponentKind
import dev.archivolt.core.ir.EndpointDeclaration
import dev.archivolt.core.ir.EntityDeclaration
import dev.archivolt.core.ir.EntityField
import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.InjectionPoint
import dev.archivolt.core.ir.InjectionVia
import dev.archivolt.core.ir.Language
import dev.archivolt.core.ir.Provenance
import dev.archivolt.core.ir.RepositoryDeclaration
import dev.archivolt.core.ir.TypeReference

/** The three S2 rules over [FileModel]s of one repository; identical for every candidate. */
class SpringRules(private val repositoryId: String, private val adapter: String, private val files: List<FileModel>) {
    private val stereotypes = mapOf(
        "Controller" to ComponentKind.CONTROLLER,
        "RestController" to ComponentKind.CONTROLLER,
        "Service" to ComponentKind.SERVICE,
        "Component" to ComponentKind.COMPONENT,
        "Configuration" to ComponentKind.CONFIGURATION,
        "SpringBootApplication" to ComponentKind.CONFIGURATION,
        "Repository" to ComponentKind.DATA_REPOSITORY,
    )
    private val mappings = mapOf(
        "GetMapping" to "GET", "PostMapping" to "POST", "PutMapping" to "PUT",
        "DeleteMapping" to "DELETE", "PatchMapping" to "PATCH", "RequestMapping" to null,
    )
    private val springDataBases = setOf(
        "Repository", "CrudRepository", "ListCrudRepository", "PagingAndSortingRepository",
        "ListPagingAndSortingRepository", "JpaRepository",
    )
    private val relations = setOf("OneToMany", "ManyToOne", "ManyToMany", "OneToOne")
    private val builtIns = setOf(
        "String", "Integer", "Long", "Short", "Byte", "Double", "Float", "Boolean", "Character", "Object", "Void",
        "int", "long", "short", "byte", "double", "float", "boolean", "char", "void",
        "Int", "Any", "Unit", "Nothing", "List", "MutableList", "Set", "MutableSet", "Map", "MutableMap", "Collection",
    )
    private val typesBySimpleName = files.flatMap { file -> file.types.map { it.simpleName to (file to it) } }.groupBy({ it.first }, { it.second })

    fun facts(): List<Fact> = files.flatMap { file -> file.types.flatMap { type -> factsOf(file, type) } }

    private fun factsOf(file: FileModel, type: TypeModel): List<Fact> {
        val qualifiedName = qualify(file, type.simpleName)
        val facts = mutableListOf<Fact>()
        val stereotype = type.annotations.firstNotNullOfOrNull { stereotypes[it.simpleName] }
        if (stereotype != null && type.kind == TypeKind.CLASS) {
            facts += ComponentDeclaration(qualifiedName, stereotype, type.annotations.map { it.simpleName }, provenance(file, type.line))
            facts += injections(file, type, qualifiedName)
            if (stereotype == ComponentKind.CONFIGURATION) facts += beans(file, type)
            if (stereotype == ComponentKind.CONTROLLER) facts += endpoints(file, type, qualifiedName)
        }
        if (type.annotations.any { it.simpleName == "Entity" }) facts += entity(file, type, qualifiedName)
        if (type.kind == TypeKind.INTERFACE) repository(file, type, qualifiedName)?.let { facts += it }
        return facts
    }

    private fun injections(file: FileModel, type: TypeModel, owner: String): List<Fact> {
        val result = mutableListOf<Fact>()
        val autowiredConstructors = type.constructors.filter { it.isAutowired() }
        val constructor = when {
            autowiredConstructors.size == 1 -> autowiredConstructors.single()
            type.constructors.size == 1 -> type.constructors.single()
            else -> type.constructors.firstOrNull { it.isPrimary }?.takeIf { type.constructors.size == 1 }
        }
        constructor?.parameters?.forEach { parameter ->
            result += injection(file, owner, parameter.type, InjectionVia.CONSTRUCTOR, parameter.annotations, parameter.name, parameter.line)
        }
        val lombok = type.annotations.any { it.simpleName in setOf("RequiredArgsConstructor", "AllArgsConstructor") }
        if (type.constructors.isEmpty() && lombok) {
            val all = type.annotations.any { it.simpleName == "AllArgsConstructor" }
            type.fields.filter { !it.isStatic && (all || it.isFinal) }.forEach { field ->
                result += injection(file, owner, field.type, InjectionVia.CONSTRUCTOR, field.annotations, field.name, field.line)
            }
        }
        type.fields.filter { field -> field.annotations.any { it.simpleName in setOf("Autowired", "Inject") } }.forEach { field ->
            result += injection(file, owner, field.type, InjectionVia.FIELD, field.annotations, field.name, field.line)
        }
        type.methods.filter { it.isAutowired() && it.parameters.isNotEmpty() }.forEach { method ->
            val parameter = method.parameters.first()
            result += injection(file, owner, parameter.type, InjectionVia.SETTER, method.annotations + parameter.annotations, parameter.name, method.line)
        }
        return result
    }

    private fun MethodModel.isAutowired() = annotations.any { it.simpleName in setOf("Autowired", "Inject") }

    private fun injection(
        file: FileModel,
        owner: String,
        type: TypeUse?,
        via: InjectionVia,
        annotations: List<AnnotationModel>,
        name: String,
        line: Int,
    ) = InjectionPoint(
        ownerQualifiedName = owner,
        typeReference = reference(file, type),
        via = via,
        qualifier = annotations.firstOrNull { it.simpleName == "Qualifier" }?.arguments?.get("value")?.firstOrNull(),
        fieldName = name,
        provenance = provenance(file, line),
    )

    private fun beans(file: FileModel, type: TypeModel): List<Fact> = type.methods
        .filter { method -> method.annotations.any { it.simpleName == "Bean" } }
        .map { method ->
            val returned = method.returnType?.name ?: method.name
            ComponentDeclaration(qualify(file, returned), ComponentKind.BEAN, listOf("Bean"), provenance(file, method.line))
        }

    private fun endpoints(file: FileModel, type: TypeModel, owner: String): List<Fact> {
        val prefixes = type.annotations.firstOrNull { it.simpleName == "RequestMapping" }?.paths() ?: listOf("")
        return type.methods.flatMap { method ->
            method.annotations.filter { it.simpleName in mappings }.flatMap { mapping ->
                val httpMethods = mappings[mapping.simpleName]?.let(::listOf)
                    ?: mapping.arguments["method"]?.map { it.substringAfterLast('.') }
                    ?: listOf("GET")
                prefixes.flatMap { prefix ->
                    mapping.paths().flatMap { path ->
                        httpMethods.map { httpMethod ->
                            EndpointDeclaration(owner, method.name, httpMethod, join(prefix, path), provenance(file, method.line))
                        }
                    }
                }
            }
        }
    }

    private fun AnnotationModel.paths(): List<String> = (arguments["value"] ?: arguments["path"])?.takeIf { it.isNotEmpty() } ?: listOf("")

    private fun join(prefix: String, path: String): String = when {
        prefix.isEmpty() -> path
        path.isEmpty() -> prefix
        path.startsWith("/") || prefix.endsWith("/") -> prefix + path
        else -> "$prefix/$path"
    }

    private fun entity(file: FileModel, type: TypeModel, qualifiedName: String): Fact {
        val tableName = type.annotations.firstOrNull { it.simpleName == "Table" }?.arguments?.get("name")?.firstOrNull()
        val fields = (superclassChain(file, type).reversed() + (file to type)).flatMap { (owningFile, owner) ->
            persistentFields(owner).map { field ->
                EntityField(
                    name = field.name,
                    type = reference(owningFile, field.type),
                    columnName = field.annotations.firstOrNull { it.simpleName in setOf("Column", "JoinColumn") }?.arguments?.get("name")?.firstOrNull(),
                    relation = field.annotations.firstOrNull { it.simpleName in relations }?.simpleName,
                )
            }
        }
        return EntityDeclaration(qualifiedName, tableName, fields, provenance(file, type.line))
    }

    /** `@MappedSuperclass` ancestors from the nearest upwards, resolved by simple name within the repository. */
    private fun superclassChain(file: FileModel, type: TypeModel): List<Pair<FileModel, TypeModel>> {
        val chain = mutableListOf<Pair<FileModel, TypeModel>>()
        var current = file to type
        while (true) {
            val parent = current.second.superTypes.asSequence()
                .mapNotNull { typesBySimpleName[it.name.substringAfterLast('.')]?.firstOrNull() }
                .firstOrNull { (_, candidate) -> candidate.kind == TypeKind.CLASS && candidate.annotations.any { it.simpleName == "MappedSuperclass" } }
                ?: return chain
            chain += parent
            current = parent
        }
    }

    private fun persistentFields(type: TypeModel): List<FieldModel> = type.fields.filter { field ->
        !field.isStatic && !field.isTransient && !field.hasNoBackingField && field.annotations.none { it.simpleName == "Transient" }
    }

    private fun repository(file: FileModel, type: TypeModel, qualifiedName: String): Fact? {
        val base = type.superTypes.firstOrNull { it.name.substringAfterLast('.') in springDataBases && it.arguments.size == 2 } ?: return null
        return RepositoryDeclaration(
            qualifiedName = qualifiedName,
            entityType = reference(file, base.arguments[0]),
            idType = reference(file, base.arguments[1]),
            methods = type.methods.map { it.name },
            provenance = provenance(file, type.line),
        )
    }

    private fun reference(file: FileModel, type: TypeUse?): TypeReference {
        if (type == null) return TypeReference("?")
        val simple = type.name.substringAfterLast('.')
        val qualified = when {
            type.name.contains('.') -> type.name
            simple in builtIns -> null
            else -> resolve(file, simple)
        }
        return TypeReference(simple, qualified, type.arguments.map { reference(file, it) })
    }

    /** Fully qualified name of a type used in [file]: explicit import, then same package within the repository. */
    private fun resolve(file: FileModel, simpleName: String): String? =
        file.imports.firstOrNull { it.substringAfterLast('.') == simpleName }
            ?: typesBySimpleName[simpleName]?.map { (owner, _) -> owner.packageName }?.firstOrNull { it == file.packageName }?.let { "$it.$simpleName" }
            ?: typesBySimpleName[simpleName]?.singleOrNull()?.let { (owner, _) -> "${owner.packageName}.$simpleName" }

    private fun qualify(file: FileModel, name: String): String =
        if (name.contains('.')) name else resolve(file, name) ?: if (file.packageName.isEmpty()) name else "${file.packageName}.$name"

    private fun provenance(file: FileModel, line: Int) = Provenance(repositoryId, file.path, line, adapter)

    companion object {
        fun languageOf(path: String) = if (path.endsWith(".kt")) Language.KOTLIN else Language.JAVA
    }
}
