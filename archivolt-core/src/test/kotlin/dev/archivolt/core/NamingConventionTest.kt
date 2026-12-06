package dev.archivolt.core

import dev.archivolt.core.ir.Fact
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.elementDescriptors
import kotlinx.serialization.descriptors.elementNames
import java.io.File
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Public names in core are written out in full (`qualifiedName`, not `fqn`; `ComponentDeclaration`,
 * not `ComponentDecl`). Only abbreviations that are obvious in the domain are allowed (SQL, HTTP, JSON,
 * JPA, id, …), and those do not match the patterns below.
 */
class NamingConventionTest {
    private val forbidden = listOf(
        Regex("(?i)fqn"),
        Regex("Decl(?!aration)"),
        Regex("Ref(?!erence)"),
    )

    private fun violations(names: Collection<String>): List<String> =
        names.filter { name -> forbidden.any { it.containsMatchIn(name) } }.sorted()

    @Test
    fun `class and member names in core contain no abbreviations`() {
        val classesRoot = File(Fact::class.java.protectionDomain.codeSource.location.toURI())
        val classes = classesRoot.walkTopDown()
            .filter { it.isFile && it.extension == "class" }
            .map { it.relativeTo(classesRoot).invariantSeparatorsPath.removeSuffix(".class").replace('/', '.') }
            .map { Class.forName(it, false, javaClass.classLoader) }
            .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic }
            .toList()
        assertTrue(classes.any { it == Fact::class.java }, "scanned the wrong directory: $classesRoot")

        val names = classes.flatMap { type ->
            listOf(type.simpleName) +
                type.declaredFields.filterNot { it.isSynthetic }.map { it.name } +
                type.declaredMethods.filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic }.map { it.name }
        }
        assertEquals(emptyList(), violations(names.toSet()))
    }

    @Test
    fun `JSON names of facts contain no abbreviations`() {
        val names = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        fun collect(descriptor: SerialDescriptor) {
            if (!visited.add(descriptor.serialName)) return
            names += descriptor.serialName
            names += descriptor.elementNames
            descriptor.elementDescriptors.forEach(::collect)
        }
        collect(Fact.serializer().descriptor)
        assertTrue("member-usage" in names, "descriptor walk did not reach the fact subtypes")
        assertEquals(emptyList(), violations(names))
    }
}
