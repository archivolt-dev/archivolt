package dev.archivolt.core.ir

import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.elementDescriptors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FactJsonTest {
    private val provenance = Provenance(repositoryId = "spring-petclinic", file = "src/main/java/org/example/A.java", line = 12, adapter = "test@1")

    /** One fully populated sample per fact type, including nested types and nulls. */
    private val samples: List<Fact> = listOf(
        ComponentDeclaration("org.example.OwnerController", ComponentKind.CONTROLLER, listOf("Controller", "RequestMapping"), provenance),
        InjectionPoint(
            ownerQualifiedName = "org.example.OwnerController",
            typeReference = TypeReference("OwnerRepository", "org.example.OwnerRepository"),
            via = InjectionVia.CONSTRUCTOR,
            qualifier = "primary",
            fieldName = null,
            provenance = provenance.copy(source = Source.AI_FALLBACK, confidence = 0.7),
        ),
        EndpointDeclaration("org.example.OwnerController", "showOwner", "GET", "/owners/{ownerId}", provenance),
        MemberUsage("showOwner", "org.example.OwnerController", "owners", "findById", provenance),
        RepositoryDeclaration(
            qualifiedName = "org.example.OwnerRepository",
            entityType = TypeReference("Owner"),
            idType = TypeReference("Integer", "java.lang.Integer"),
            methods = listOf("findByLastName", "findById"),
            provenance = provenance,
        ),
        EntityDeclaration(
            qualifiedName = "org.example.Owner",
            tableName = "owners",
            fields = listOf(
                EntityField("lastName", TypeReference("String"), columnName = "last_name"),
                EntityField("pets", TypeReference("Set", "java.util.Set", listOf(TypeReference("Pet"))), relation = "OneToMany"),
            ),
            provenance = provenance,
        ),
        TableDeclaration(
            name = "pets",
            schema = null,
            columns = listOf(ColumnDeclaration("id", "INTEGER", nullable = false), ColumnDeclaration("owner_id", "INTEGER")),
            foreignKeys = listOf(ForeignKey("owner_id", "owners", "id")),
            provenance = provenance.copy(file = "src/main/resources/db/schema.sql", adapter = "ddl@1"),
        ),
        QueryDeclaration("org.example.OwnerRepository", "findByLastName", QueryKind.JPQL, "SELECT o FROM Owner o", provenance),
    )

    @Test
    fun `every fact type survives a JSON round trip`() {
        for (fact in samples) {
            assertEquals(listOf(fact), FactJson.decode(FactJson.encode(listOf(fact))), "round trip of ${fact::class.simpleName}")
        }
        assertEquals(samples, FactJson.decode(FactJson.encode(samples)))
    }

    @Test
    fun `samples cover every fact subtype`() {
        val subtypes = Fact.serializer().descriptor.getElementDescriptor(1).elementDescriptors.map { it.serialName }.toSet()
        val covered = samples.map { FactJson.json.encodeToJsonElement(Fact.serializer(), it).jsonObject.getValue("type").jsonPrimitive.content }.toSet()
        assertEquals(subtypes, covered, "add a sample for each new Fact subtype")
    }

    @Test
    fun `wire format is stable`() {
        val fact = EndpointDeclaration("org.example.OwnerController", "showOwner", "GET", "/owners/{ownerId}", provenance)
        val expected = """
            [{"type":"endpoint","ownerQualifiedName":"org.example.OwnerController","handler":"showOwner","httpMethod":"GET",
              "path":"/owners/{ownerId}","provenance":{"repositoryId":"spring-petclinic","file":"src/main/java/org/example/A.java","line":12,
              "adapter":"test@1","source":"STATIC","confidence":1.0}}]
        """
        assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(FactJson.encode(listOf(fact))))
    }

    @Test
    fun `fields with defaults may be omitted when reading`() {
        val handWritten = """
            [{"type":"component","qualifiedName":"org.example.OwnerService","kind":"SERVICE","annotations":["Service"],
              "provenance":{"repositoryId":"spring-petclinic","file":"src/main/java/org/example/OwnerService.java","line":7,"adapter":"manual"}}]
        """
        val fact = FactJson.decode(handWritten).single() as ComponentDeclaration
        assertEquals(Source.STATIC, fact.provenance.source)
        assertEquals(1.0, fact.provenance.confidence)
    }

    @Test
    fun `nullable fields may be omitted when reading`() {
        val handWritten = """
            [{"type":"injection","ownerQualifiedName":"org.example.OwnerController","typeReference":{"name":"OwnerRepository"},
              "via":"CONSTRUCTOR","provenance":{"repositoryId":"spring-petclinic","file":"src/main/java/org/example/OwnerController.java","line":20,"adapter":"manual"}}]
        """
        val fact = FactJson.decode(handWritten).single() as InjectionPoint
        assertEquals(null, fact.qualifier)
        assertEquals(null, fact.fieldName)
        assertEquals(null, fact.typeReference.qualifiedName)
    }

    @Test
    fun `fact without a repository cannot be read`() {
        val withoutRepository = """
            [{"type":"component","qualifiedName":"org.example.OwnerService","kind":"SERVICE","annotations":["Service"],
              "provenance":{"file":"src/main/java/org/example/OwnerService.java","line":7,"adapter":"manual"}}]
        """
        assertFailsWith<SerializationException> { FactJson.decode(withoutRepository) }
    }

    @Test
    fun `fact with a blank repository cannot be read`() {
        val blankRepository = """
            [{"type":"component","qualifiedName":"org.example.OwnerService","kind":"SERVICE","annotations":["Service"],
              "provenance":{"repositoryId":" ","file":"src/main/java/org/example/OwnerService.java","line":7,"adapter":"manual"}}]
        """
        assertFailsWith<SerializationException> { FactJson.decode(blankRepository) }
    }

    @Test
    fun `provenance with a blank repository cannot be built`() {
        assertFailsWith<IllegalArgumentException> { Provenance(repositoryId = "", file = "a", line = 1, adapter = "x") }
    }

    @Test
    fun `unknown fact type is rejected`() {
        assertFailsWith<SerializationException> {
            FactJson.decode("""[{"type":"nope","provenance":{"repositoryId":"r","file":"a","line":1,"adapter":"x"}}]""")
        }
    }
}
