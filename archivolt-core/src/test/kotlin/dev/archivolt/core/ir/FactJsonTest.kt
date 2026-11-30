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
    private val prov = Provenance(file = "src/main/java/org/example/A.java", line = 12, adapter = "test@1")

    /** One fully populated sample per fact type, including nested types and nulls. */
    private val samples: List<Fact> = listOf(
        ComponentDecl("org.example.OwnerController", ComponentKind.CONTROLLER, listOf("Controller", "RequestMapping"), prov),
        InjectionPoint(
            ownerFqn = "org.example.OwnerController",
            typeRef = TypeRef("OwnerRepository", "org.example.OwnerRepository"),
            via = InjectionVia.CONSTRUCTOR,
            qualifier = "primary",
            fieldName = null,
            provenance = prov.copy(source = Source.AI_FALLBACK, confidence = 0.7),
        ),
        EndpointDecl("org.example.OwnerController", "showOwner", "GET", "/owners/{ownerId}", prov),
        MemberUsage("showOwner", "org.example.OwnerController", "owners", "findById", prov),
        RepositoryDecl(
            fqn = "org.example.OwnerRepository",
            entityType = TypeRef("Owner"),
            idType = TypeRef("Integer", "java.lang.Integer"),
            methods = listOf("findByLastName", "findById"),
            provenance = prov,
        ),
        EntityDecl(
            fqn = "org.example.Owner",
            tableName = "owners",
            fields = listOf(
                EntityField("lastName", TypeRef("String"), columnName = "last_name"),
                EntityField("pets", TypeRef("Set", "java.util.Set", listOf(TypeRef("Pet"))), relation = "OneToMany"),
            ),
            provenance = prov,
        ),
        TableDecl(
            name = "pets",
            schema = null,
            columns = listOf(ColumnDecl("id", "INTEGER", nullable = false), ColumnDecl("owner_id", "INTEGER")),
            foreignKeys = listOf(ForeignKey("owner_id", "owners", "id")),
            provenance = prov.copy(file = "src/main/resources/db/schema.sql", adapter = "ddl@1"),
        ),
        QueryDecl("org.example.OwnerRepository", "findByLastName", QueryKind.JPQL, "SELECT o FROM Owner o", prov),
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
        val fact = EndpointDecl("org.example.OwnerController", "showOwner", "GET", "/owners/{ownerId}", prov)
        val expected = """
            [{"type":"endpoint","ownerFqn":"org.example.OwnerController","handler":"showOwner","httpMethod":"GET",
              "path":"/owners/{ownerId}","provenance":{"file":"src/main/java/org/example/A.java","line":12,
              "adapter":"test@1","source":"STATIC","confidence":1.0}}]
        """
        assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(FactJson.encode(listOf(fact))))
    }

    @Test
    fun `fields with defaults may be omitted when reading`() {
        val handWritten = """
            [{"type":"component","fqn":"org.example.OwnerService","kind":"SERVICE","annotations":["Service"],
              "provenance":{"file":"src/main/java/org/example/OwnerService.java","line":7,"adapter":"manual"}}]
        """
        val fact = FactJson.decode(handWritten).single() as ComponentDecl
        assertEquals(Source.STATIC, fact.provenance.source)
        assertEquals(1.0, fact.provenance.confidence)
    }

    @Test
    fun `nullable fields may be omitted when reading`() {
        val handWritten = """
            [{"type":"injection","ownerFqn":"org.example.OwnerController","typeRef":{"name":"OwnerRepository"},
              "via":"CONSTRUCTOR","provenance":{"file":"src/main/java/org/example/OwnerController.java","line":20,"adapter":"manual"}}]
        """
        val fact = FactJson.decode(handWritten).single() as InjectionPoint
        assertEquals(null, fact.qualifier)
        assertEquals(null, fact.fieldName)
        assertEquals(null, fact.typeRef.fqn)
    }

    @Test
    fun `unknown fact type is rejected`() {
        assertFailsWith<SerializationException> {
            FactJson.decode("""[{"type":"nope","provenance":{"file":"a","line":1,"adapter":"x"}}]""")
        }
    }
}
