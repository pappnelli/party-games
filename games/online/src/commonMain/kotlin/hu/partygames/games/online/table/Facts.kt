package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.PlayerId
import kotlin.random.Random

/** A quick question everybody answers about themselves; the games then make cards of the answers. */
data class ProfileQuestion(
    val key: String,
    val ask: LocalizedText,
    /** The same about somebody else; the name replaces "{name}". */
    val about: LocalizedText,
    /** The answer as a statement to argue about; it replaces "{answer}". Only where that makes sense. */
    val claim: LocalizedText? = null,
    val spice: Int = 0,
) {
    /** Everybody guesses whose answer it is. */
    fun find(answer: String) = text("Ki válaszolta? ${ask.hu} „$answer”", "Who said it? ${ask.en} “$answer”")
}

/** How far the questions go; the numbers are those of the party's own setting. */
internal enum class ProfileLevel { EASY, CHEEKY, BOLD, WILD }

internal fun ProfileLevel.questions(vararg asked: ProfileQuestion) = asked.map { it.copy(spice = ordinal) }

internal fun question(key: String, ask: LocalizedText, about: LocalizedText, claim: LocalizedText? = null) =
    ProfileQuestion(key, ask, about, claim)

val ProfileQuestions: List<ProfileQuestion> = EasyQuestions + CheekyQuestions + BoldQuestions + WildQuestions

private const val LIGHT_ONES = 2
private const val BOLD_ONES = 2

/**
 * The four questions of one evening: two easy ones, then two as bold as the party likes. The same [day] gives the
 * same ones on every phone, because the answers are only good to guess from when all were asked the same.
 */
fun questionsOf(day: Long, spice: Int): List<ProfileQuestion> {
    val easy = EasyQuestions.shuffled(Random(day))
    val bold = ProfileQuestions.filter { it.spice in 1..spice }.groupBy { it.spice }.values
        .map { it.shuffled(Random(day)) }.takeLast(BOLD_ONES)
    val daring = when (bold.size) {
        0 -> easy.drop(LIGHT_ONES).take(BOLD_ONES)
        1 -> bold.single().take(BOLD_ONES)
        else -> bold.map { it.first() }
    }
    return easy.take(LIGHT_ONES) + daring
}

/** The answers that suit tonight's company: a bold one from another evening stays out of a tame one. */
internal fun SetupContext.answers(): Map<PlayerId, Map<String, String>> {
    val fitting = ProfileQuestions.filter { it.spice <= profile.spice }.map { it.key }.toSet()
    return facts.mapValues { (_, given) -> given.filter { it.key in fitting && it.value.isNotBlank() } }
}

internal fun LocalizedText.fill(key: String, value: String) =
    LocalizedText(hu.replace("{$key}", value), en.replace("{$key}", value))
