package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.EveningStage
import hu.partygames.core.model.PastNight
import hu.partygames.core.model.awards
import hu.partygames.core.model.standings
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.EmptyState
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.LocalScene
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.TextLink
import kotlin.time.Instant
import kotlinx.coroutines.launch

/** The evening's own page: how they stand while it goes on, and the awards once it has been wound up. */
@Composable
internal fun AwardsScreen(controller: AppController) {
    if (controller.evening.stage == EveningStage.CLOSED) {
        val evening = controller.evening
        Ceremony(
            controller,
            PastNight(evening.lastPlayed, evening.night, evening.together, evening.teams),
            onBack = null,
        )
    } else {
        Standings(controller)
    }
}

@Composable
private fun Standings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val evening = controller.evening
    val tabs = homeTabs(controller, HomeTab.EVENING)
    PartyScreen(
        tabs = tabs,
        title = t("Állás", "Standings"),
        heading = Heading(
            code = t("${evening.played.size} játék", plural(evening.played.size, "game")),
            onBack = if (tabs == null || controller.awardsAfterGame) ({ controller.back() }) else null,
            backLabel = strings(language).back,
        ),
        bottomBar = {
            if (evening.night.isNotEmpty()) {
                BigButton(t("Buli lezárása, díjátadó", "End the party, awards"), { evening.close() }, icon = "trophy")
            } else {
                BigButton(t("Mi jöjjön?", "What next?"), { controller.goTo(Screen.NEXT) }, icon = "magic-wand")
            }
        },
    ) {
        MixStandings(controller)
        if (evening.night.isEmpty()) {
            EmptyState(
                "trophy",
                t("Még minden nyitott", "All still open"),
                t("Az első játék után itt látszik, ki hogy áll.", "After the first game you see who leads."),
                Accents.gold,
            )
        } else {
            TeamTable(controller, evening.night, evening.teams)
            People(controller)
        }
        LinkRow(
            t("Névsor és hangulat", "Names and mood"),
            { controller.goTo(Screen.PARTY) },
            t("${controller.company.size} fő", "${controller.company.size} people"),
        )
        EveningLinks(controller)
        NightTrivia(controller)
        TogetherLine(controller)
    }
}

@Composable
private fun People(controller: AppController) {
    val s = strings(controller.language)
    val evening = controller.evening
    SettingGroup {
        val ranking = evening.night.standings()
        ranking.forEachIndexed { index, (name, record) ->
            ScoreRow(
                place = index + 1,
                name = name,
                points = "${record.points}",
                light = controller.lightOf(name),
                leader = index == 0 && record.points > 0,
                note = if (record.lostPoints >
                    0
                ) {
                    "${record.lostPoints} ${s.pointsLost}"
                } else {
                    "${record.sips} ${s.sips}"
                },
            )
        }
    }
}

/** The awards of an evening that is over: tonight's, or with [onBack] an earlier one. */
@Composable
private fun Ceremony(controller: AppController, evening: PastNight, onBack: (() -> Unit)?) {
    val night = evening.night
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val nicknames = remember(night) { nicknames(night) }
    // An award that everybody shares says nothing.
    val awards = night.awards().filter { night.size == 1 || it.names.size < night.size }
    val platform = LocalPlatform.current
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val tabs = if (onBack == null) homeTabs(controller, HomeTab.EVENING) else null
    PartyScreen(
        tabs = tabs,
        title = t("Díjátadó", "The awards"),
        heading = Heading(
            onBack = onBack ?: if (tabs == null) ({ controller.back() }) else null,
            backLabel = strings(language).back,
            scene = LocalScene.current.copy(festive = true),
        ),
        bottomBar = {
            BigButton(t("Kép megosztása", "Share the picture"), icon = "share-network", onClick = {
                scope.launch { platform.share(layer.toImageBitmap()) }
            })
            if (onBack == null) {
                LinkPair(
                    t("Mégis folytatjuk", "Let's go on") to { controller.evening.begin() },
                    t("Új buli", "A new party") to { controller.newEvening() },
                )
            }
        },
    ) {
        val profiles = (controller.online.seats + controller.drafts).filter { it.facts.isNotEmpty() }
            .associate { it.name.trim() to it.facts }
        AwardCard(awards, nicknames, profiles, language, layer)
        TeamTable(controller, night, evening.teams)
        Nicknames(controller, night, nicknames)
        NightTrivia(controller, t("Furcsa, de igaz", "Odd but true"), night)
        TogetherLine(controller, evening.together)
        if (onBack == null) EveningLinks(controller)
    }
}

@Composable
private fun LinkPair(first: Pair<String, () -> Unit>, second: Pair<String, () -> Unit>) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.SpaceBetween,
    ) {
        TextLink(first.first, first.second, icon = "fast-forward")
        TextLink(second.first, second.second, icon = "confetti")
    }
}

/** Every evening the app remembers; a tap brings back its awards. */
@Composable
internal fun PastScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var opened by remember { mutableStateOf<PastNight?>(null) }
    opened?.let {
        Ceremony(controller, it) { opened = null }
        return
    }
    PartyScreen(
        title = t("Korábbi bulik", "Earlier parties"),
        heading = Heading(onBack = { controller.back() }, backLabel = strings(language).back),
    ) {
        controller.evening.past.forEach { night ->
            val day = Instant.fromEpochMilliseconds(night.at).toString().substringBefore('T').replace('-', '.')
            val games = t("${night.games} játék", plural(night.games, "game"))
            LinkRow(day, { opened = night }, listOfNotNull(games, night.leader).joinToString(" · "))
        }
    }
}
