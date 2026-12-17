package smoke

import kotlinx.serialization.*
import kotlinx.serialization.json.*

@Serializable
enum class Kind { MOVIE, @SerialName("tv") SHOW }

@Serializable
data class Episode(val number: Int, val title: String? = null, val watched: Boolean = false)

@Serializable
data class Show(
    val id: Long,
    val name: String,
    val kind: Kind,
    val overview: String? = null,
    val rating: Double = 0.0,
    val tags: List<String> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val progress: Map<String, Int> = emptyMap(),
)

@Serializable
sealed class Event {
    @Serializable @SerialName("play")
    data class Play(val showId: Long, val position: Long) : Event()

    @Serializable @SerialName("stop")
    data class Stop(val reason: String?) : Event()

    @Serializable @SerialName("idle")
    data object Idle : Event()
}

@Serializable
data class Envelope(val events: List<Event>, val meta: Map<String, String?> = emptyMap())

private var failures = 0

private fun check(name: String, ok: Boolean, detail: () -> String = { "" }) {
    if (ok) println("ok $name") else { failures++; println("FAIL $name ${detail()}") }
}

fun main() {
    val json = Json { ignoreUnknownKeys = true }

    val show = Show(
        id = 7, name = "Quay", kind = Kind.SHOW, tags = listOf("a", "b"),
        episodes = listOf(Episode(1, "Pilot", watched = true), Episode(2)),
        progress = mapOf("s1e1" to 100, "s1e2" to 0),
    )
    // Explicit, plugin-generated serializer.
    val text = json.encodeToString(Show.serializer(), show)
    println(text)
    check("show round trip (explicit)", json.decodeFromString(Show.serializer(), text) == show) { text }
    check("defaults omitted", !text.contains("rating") && !text.contains("overview")) { text }
    check("enum serial name", text.contains("\"kind\":\"tv\"")) { text }
    check("boolean literal", text.contains("\"watched\":true")) { text }

    // Booleans and numbers through the JsonElement API (DotKt prints Boolean.toString() as "True").
    check("JsonPrimitive(true)", JsonPrimitive(true).content == "true" && JsonPrimitive(true).boolean) { JsonPrimitive(true).content }
    val tree = json.encodeToJsonElement(Episode.serializer(), Episode(1, watched = true)).jsonObject
    check("tree boolean", tree["watched"]?.jsonPrimitive?.content == "true") { tree.toString() }
    check("tree round trip", json.decodeFromJsonElement(Episode.serializer(), tree) == Episode(1, watched = true)) { tree.toString() }
    val rated = show.copy(rating = 4.0, overview = "o")
    val ratedText = json.encodeToString(Show.serializer(), rated)
    println(ratedText)
    check("double round trip", json.decodeFromString(Show.serializer(), ratedText) == rated) { ratedText }
    check("strict boolean parse", runCatching { json.decodeFromString(Episode.serializer(), """{"number":1,"watched":True}""") }.isFailure)

    // Reified lookup through serializer<T>() (KType -> companion serializer via .NET reflection).
    val reified = json.encodeToString(show)
    check("reified encode", reified == text) { reified }
    check("reified decode", json.decodeFromString<Show>(reified) == show)
    check("reified list", json.decodeFromString<List<Episode>>(json.encodeToString(show.episodes)) == show.episodes)

    // Unknown keys and nulls.
    val withExtras = """{"id":1,"name":"X","kind":"MOVIE","unknown":{"deep":[1,2]},"overview":null,"episodes":[{"number":3,"extra":true}]}"""
    val decoded = json.decodeFromString(Show.serializer(), withExtras)
    check("ignoreUnknownKeys", decoded == Show(1, "X", Kind.MOVIE, episodes = listOf(Episode(3)))) { decoded.toString() }

    // Sealed polymorphism.
    val envelope = Envelope(listOf(Event.Play(7, 1234), Event.Stop(null), Event.Idle), mapOf("k" to "v", "n" to null))
    val envText = json.encodeToString(Envelope.serializer(), envelope)
    println(envText)
    check("sealed discriminator", envText.contains("\"type\":\"play\"") && envText.contains("\"type\":\"idle\"")) { envText }
    check("sealed round trip", json.decodeFromString(Envelope.serializer(), envText) == envelope) { envText }
    check("sealed reified", json.decodeFromString<Event>(json.encodeToString<Event>(Event.Idle)) == Event.Idle)

    // JsonElement API.
    val element = json.parseToJsonElement(text).jsonObject
    check("json element", element["name"]?.jsonPrimitive?.content == "Quay" && element["episodes"]!!.jsonArray.size == 2)

    // Missing required field.
    val error = runCatching { json.decodeFromString(Show.serializer(), """{"id":1}""") }.exceptionOrNull()
    check("missing field error", error is SerializationException) { error.toString() }

    println(if (failures == 0) "SMOKE PASSED" else "SMOKE FAILED: $failures")
    if (failures != 0) throw IllegalStateException("$failures checks failed")
}
