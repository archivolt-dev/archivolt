package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.ComponentDeclaration
import dev.archivolt.core.ir.EndpointDeclaration
import dev.archivolt.core.ir.EntityDeclaration
import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.InjectionPoint
import dev.archivolt.core.ir.RepositoryDeclaration
import kotlinx.serialization.Serializable

/** The three S2 rules. */
enum class Rule { R1_ENDPOINTS, R2_INJECTION, R3_ENTITY_TO_TABLE }

/** Kind of comparison key; several kinds can belong to one rule. */
enum class KeyKind(val rule: Rule) {
    ENDPOINT(Rule.R1_ENDPOINTS),
    INJECTION(Rule.R2_INJECTION),
    COMPONENT(Rule.R2_INJECTION),
    ENTITY(Rule.R3_ENTITY_TO_TABLE),
    ENTITY_FIELD(Rule.R3_ENTITY_TO_TABLE),
    REPOSITORY(Rule.R3_ENTITY_TO_TABLE),
}

/** A normalised comparison key, as defined in `corpus/spike-gt/README.md`. */
@Serializable
data class Key(val kind: KeyKind, val file: String, val parts: List<String?>) {
    /** Language of the source file the key comes from. */
    val language: String get() = if (file.endsWith(".kt")) "kotlin" else "java"

    override fun toString() = "$kind${parts.joinToString(prefix = "(", postfix = ")")}"
}

object Matching {
    /**
     * Comparison keys of [facts]. Facts outside the S2 rules are ignored, and so is the application class annotated
     * with `@SpringBootApplication` (out of scope by the README).
     */
    fun keys(facts: List<Fact>): Set<Key> {
        val applicationClasses = facts.filterIsInstance<ComponentDeclaration>()
            .filter { "SpringBootApplication" in it.annotations }
            .map { it.qualifiedName }
            .toSet()
        return facts.flatMap { fact -> keysOf(fact) }
            .filterNot { key -> key.parts.firstOrNull() in applicationClasses }
            .toSet()
    }

    private fun keysOf(fact: Fact): List<Key> {
        val file = fact.provenance.file
        return when (fact) {
            is EndpointDeclaration ->
                listOf(Key(KeyKind.ENDPOINT, file, listOf(fact.ownerQualifiedName, fact.handler, fact.httpMethod, normalisePath(fact.path))))
            is InjectionPoint ->
                listOf(Key(KeyKind.INJECTION, file, listOf(fact.ownerQualifiedName, fact.typeReference.name, fact.via.name, fact.qualifier)))
            is ComponentDeclaration -> listOf(Key(KeyKind.COMPONENT, file, listOf(fact.qualifiedName, fact.kind.name)))
            is EntityDeclaration ->
                listOf(Key(KeyKind.ENTITY, file, listOf(fact.qualifiedName, fact.tableName))) +
                    fact.fields.map { Key(KeyKind.ENTITY_FIELD, file, listOf(fact.qualifiedName, it.name, it.columnName)) }
            is RepositoryDeclaration -> listOf(Key(KeyKind.REPOSITORY, file, listOf(fact.qualifiedName, fact.entityType.name)))
            else -> emptyList()
        }
    }

    /** Adds a leading slash when missing; the only path normalisation the README allows. */
    fun normalisePath(path: String): String = if (path.startsWith("/")) path else "/$path"

    /**
     * Compares candidate keys with expected ones. Keys are matched without [Key.file], so a fact attributed to another
     * file still counts when its content is right.
     */
    fun compare(expected: Set<Key>, actual: Set<Key>): Comparison {
        val expectedByContent = expected.associateBy { it.kind to it.parts }
        val actualByContent = actual.associateBy { it.kind to it.parts }
        val truePositives = expectedByContent.keys intersect actualByContent.keys
        return Comparison(
            truePositives = truePositives.map(expectedByContent::getValue),
            falsePositives = (actualByContent.keys - truePositives).map(actualByContent::getValue),
            falseNegatives = (expectedByContent.keys - truePositives).map(expectedByContent::getValue),
        )
    }
}

/** Outcome of comparing one candidate with the ground truth. */
data class Comparison(val truePositives: List<Key>, val falsePositives: List<Key>, val falseNegatives: List<Key>) {
    /** Scores for the keys that satisfy [predicate] (a rule, a language, or both). */
    fun score(predicate: (Key) -> Boolean): Score = Score(
        truePositives = truePositives.count(predicate),
        falsePositives = falsePositives.count(predicate),
        falseNegatives = falseNegatives.count(predicate),
    )
}

/** Precision, recall and F1 from counts; an empty side counts as perfect so that empty cells do not distort averages. */
@Serializable
data class Score(val truePositives: Int, val falsePositives: Int, val falseNegatives: Int) {
    val precision: Double get() = ratio(truePositives, truePositives + falsePositives)
    val recall: Double get() = ratio(truePositives, truePositives + falseNegatives)
    val f1: Double get() = if (precision + recall == 0.0) 0.0 else 2 * precision * recall / (precision + recall)

    private fun ratio(part: Int, whole: Int) = if (whole == 0) 1.0 else part.toDouble() / whole
}
