package hu.partygames.ui.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Suggestion
import hu.partygames.core.model.Why
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.GameTile
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.TextLink

private fun Why.words(minutes: Int?, players: Int) = when (this) {
    Why.LOVED -> LocalizedText("Ez nektek mindig bejön.", "You always like this one.")
    Why.OPENER -> LocalizedText("Rövid és könnyű, kezdésnek jó.", "Short and easy, good to begin with.")
    Why.CROWD -> LocalizedText("Ehhez kell sok ember, és ti $players-en vagytok.", "Needs a crowd, and you are one.")
    Why.FINALE -> LocalizedText("Bemelegedtetek, jöhet egy nagyobb.", "You are warmed up for a big one.")
    Why.CHANGE -> LocalizedText("Egészen más, mint az előző.", "Nothing like the last one.")
    Why.UNTRIED -> LocalizedText("Ezt még sosem próbáltátok.", "You have never tried this.")
    Why.FITS -> LocalizedText("Belefér ${minutes ?: 10} percbe.", "Fits into ${minutes ?: 10} minutes.")
}

/** Three games chosen for this company and this moment, each with the reason. */
@Composable
internal fun NextGameScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var waved by remember { mutableStateOf(emptySet<String>()) }
    val offered = remember(waved, controller.company.size) { controller.suggestions(waved) }
    PartyScreen(
        title = t("Mi jöjjön?", "What next?"),
        heading = Heading(onBack = { controller.back() }, backLabel = strings(language).back),
        bottomBar = {
            BigButton(t("Inkább egy buli-mix", "A party mix instead"), { controller.offerMix() }, icon = "shuffle")
            // When everything has been waved away, it starts again from the beginning.
            TextLink(t("Mást ajánlj!", "Something else!"), {
                val more = waved + offered.map { it.id }
                waved = if (controller.suggestions(more).isEmpty()) emptySet() else more
            }, icon = "arrows-clockwise")
        },
    ) {
        if (offered.isEmpty()) {
            Notice(t("Ennyi emberrel nincs ajánlatom.", "Nothing to offer for this many people."))
        }
        offered.forEach { Offered(controller, it, language) }
    }
}

@Composable
private fun Offered(controller: AppController, offer: Suggestion, language: Language) {
    val game = controller.games.firstOrNull { it.id == offer.id } ?: return
    GameTile(
        game.name[language],
        offer.why.words(Minutes[game.id], controller.company.size)[language],
        playScene(game.id).picture.orEmpty(),
        { controller.choose(game) },
        Modifier.fillMaxWidth(),
    )
}
