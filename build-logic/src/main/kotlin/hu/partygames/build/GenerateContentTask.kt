package hu.partygames.build

import groovy.json.JsonOutput
import java.security.MessageDigest
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.yaml.snakeyaml.Yaml

/** Validates the bilingual YAML decks and converts them to the JSON bundled into the app. */
@CacheableTask
abstract class GenerateContentTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val out = outputDir.get().asFile.resolve("decks")
        out.deleteRecursively()
        out.mkdirs()
        val errors = mutableListOf<String>()
        val seenIds = mutableSetOf<String>()
        val hashes = sortedMapOf<String, String>()
        val files = sourceDir.get().asFile.listFiles { f -> f.extension == "yaml" }.orEmpty().sortedBy { it.name }
        if (files.isEmpty()) throw GradleException("No decks found in ${sourceDir.get()}")

        for (file in files) {
            val cards = Yaml().load<Any>(file.readText(Charsets.UTF_8)) as? List<*>
                ?: throw GradleException("${file.name}: the deck must be a list of cards")
            cards.forEachIndexed { index, raw ->
                val card = raw as? Map<*, *> ?: return@forEachIndexed run { errors += "${file.name}#$index: not a card" }
                val id = card["id"] as? String
                val where = "${file.name}: ${id ?: "card #$index"}"
                if (id.isNullOrBlank()) errors += "$where: missing id"
                else if (!seenIds.add(id)) errors += "$where: duplicate id"
                val text = card["text"] as? Map<*, *>
                for (lang in listOf("hu", "en")) {
                    val value = text?.get(lang) as? String
                    if (value.isNullOrBlank()) errors += "$where: missing '$lang' text"
                    else if (value.length > MAX_LENGTH) errors += "$where: '$lang' text longer than $MAX_LENGTH characters"
                }
                for (key in listOf("spice", "intimacy")) {
                    if (card[key] !in 0..3) errors += "$where: '$key' must be 0..3"
                }
                if ("level" in card && card["level"] !in 1..3) errors += "$where: 'level' must be 1..3"
            }
            checkShape(file.nameWithoutExtension, cards, errors)
            val json = JsonOutput.toJson(cards).toByteArray(Charsets.UTF_8)
            out.resolve("${file.nameWithoutExtension}.json").writeBytes(json)
            hashes[file.nameWithoutExtension] = MessageDigest.getInstance("SHA-256").digest(json)
                .joinToString("") { "%02x".format(it) }
        }
        if (errors.isNotEmpty()) throw GradleException("Invalid content:\n" + errors.joinToString("\n"))
        // What apps compare their own decks with, to fetch only the changed ones.
        out.resolve("index.json").writeText(JsonOutput.toJson(hashes), Charsets.UTF_8)
    }

    /** Some games read structure out of the text; catch broken cards at build time. */
    private fun checkShape(deck: String, cards: List<*>, errors: MutableList<String>) {
        for (card in cards.filterIsInstance<Map<*, *>>()) {
            val text = card["text"] as? Map<*, *> ?: continue
            val values = listOf("hu", "en").map { text[it] as? String ?: "" }
            val broken = when (deck) {
                "frequency", "would-you-rather", "emoji", "bluff" -> values.any { it.split("|").size != 2 }
                "know-me" -> values.any { it.split("|").size != 4 }
                "quiz" -> values.any { it.split("|").size != 5 }
                "chameleon", "spy", "fake-artist" -> values.map { it.substringAfter(':', "").split(",").size }.distinct().size != 1 ||
                    values.any { ':' !in it }
                else -> false
            }
            if (broken) errors += "$deck: ${card["id"]}: wrong text format for this deck"
        }
    }

    private companion object {
        const val MAX_LENGTH = 160
    }
}
