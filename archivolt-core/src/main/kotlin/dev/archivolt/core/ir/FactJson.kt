package dev.archivolt.core.ir

import dev.archivolt.core.ExperimentalArchivoltApi
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * JSON form of the IR, used to dump facts from a backend and compare them with other backends or with
 * hand-written expected facts.
 *
 * Each fact is an object with a `type` discriminator (`component`, `injection`, …). Default values are
 * always written, so dumps are explicit; when reading, fields with defaults may be omitted, which keeps
 * hand-written files short.
 */
@ExperimentalArchivoltApi
object FactJson {
    /** The configured [Json] instance. */
    val json: Json = Json {
        classDiscriminator = "type"
        encodeDefaults = true
        prettyPrint = true
    }

    private val listSerializer = ListSerializer(Fact.serializer())

    /** Encodes [facts] as a JSON array. */
    fun encode(facts: List<Fact>): String = json.encodeToString(listSerializer, facts)

    /** Decodes a JSON array of facts. Throws [kotlinx.serialization.SerializationException] on invalid input. */
    fun decode(text: String): List<Fact> = json.decodeFromString(listSerializer, text)
}
