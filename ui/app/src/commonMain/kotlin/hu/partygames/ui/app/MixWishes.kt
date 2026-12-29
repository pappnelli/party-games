package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.ui.designsystem.Segmented
import kotlin.math.abs
import kotlin.random.Random

private val Lengths = listOf(30, 45, 60, 90)

/** The kinds of game a mix is made of; the first one takes anything. */
enum class MixMood(val title: LocalizedText, private vararg val families: GameFamily) {
    ANY(LocalizedText("Vegyes", "Mixed")),
    TALK(LocalizedText("Beszélgetős", "Talking"), GameFamily.QUESTIONS, GameFamily.SOCIAL, GameFamily.WRITING),
    LIVELY(LocalizedText("Pörgős", "Lively"), GameFamily.QUICK, GameFamily.DRAWING, GameFamily.MUSIC),
    SLY(LocalizedText("Ravasz", "Sly"), GameFamily.ROLES, GameFamily.SCALE, GameFamily.WRITING),
    ;

    val kinds: Set<String> get() = families.map { it.name }.toSet()
}

/** How long the mix should be; a tap puts a new one together. */
@Composable
internal fun MixTime(controller: AppController, onChange: () -> Unit) {
    val minutes = LocalizedText("perc", "min")[controller.language]
    Segmented(Lengths.map { "$it $minutes" }, Lengths.indexOf(controller.evening.mixMinutes)) {
        controller.evening.mixMinutes = Lengths[it]
        onChange()
    }
}

@Composable
internal fun MixMoods(controller: AppController, onChange: () -> Unit) {
    val moods = MixMood.entries
    Segmented(moods.map { it.title[controller.language] }, controller.evening.mixMood.ordinal) {
        controller.evening.mixMood = moods[it]
        onChange()
    }
}

/** Another game of about the same length and of the wished mood, so that the evening still builds up. */
internal fun AppController.swapInMix(index: Int) {
    val plan = evening.plan
    val out = plan[index]
    val wish = evening.wish(tastes.habits)
    val others = mixCandidates(games, company.size, profile).filter { it !in plan }
    val inMood = others.filter { wish.mood.isEmpty() || it.family in wish.mood }.ifEmpty { others }
    // The luck is drawn once for each game: a comparison must always give the same answer.
    val distance = inMood.associateWith { abs(it.minutes - out.minutes) - wish.taste(it.id) + Random.nextInt(LUCK) }
    val best = inMood.minByOrNull { distance.getValue(it) } ?: return
    evening.swap(index, best)
}

/** How many minutes of difference luck may bring in, so that tapping again brings yet another game. */
private const val LUCK = 4
