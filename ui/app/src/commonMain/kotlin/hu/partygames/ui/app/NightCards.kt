package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Together
import hu.partygames.core.model.standings
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Orb
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.glass
import hu.partygames.ui.designsystem.hairline

/** Who was who tonight: everybody by name, with what earned it. */
@Composable
internal fun Nicknames(controller: AppController, night: Night, nicknames: Map<String, Nickname>) {
    val language = controller.language
    val type = LocalPartyType.current
    SectionTitle(LocalizedText("Ki kicsoda volt ma?", "Who was who today?")[language])
    SettingGroup {
        night.standings().forEach { (name, record) ->
            val nick = nicknames[name] ?: return@forEach
            val light = controller.lightOf(name)
            Row(
                Modifier.fillMaxWidth().hairline().padding(horizontal = Spacing.large, vertical = Spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Orb(name, light, true, 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(name, style = type.bodyM, color = Palette.tx2)
                    Text(nick.title[language], style = type.displayM.copy(fontSize = 23.sp, lineHeight = 27.sp))
                    Text(nick.why[language], style = type.bodyM, color = Palette.tx)
                }
                if (record.points > 0) Text("${record.points}", style = type.titleM.copy(fontSize = 22.sp))
            }
        }
    }
}

/** The odd things the numbers say, the name or number each is about in big letters. */
@Composable
internal fun NightTrivia(controller: AppController, title: String? = null, night: Night = controller.evening.night) {
    val language = controller.language
    val facts = remember(night, language) {
        nightFacts(night) { id -> controller.games.firstOrNull { it.id == id }?.name?.get(language) }
    }
    if (facts.isEmpty()) return
    val type = LocalPartyType.current
    title?.let { SectionTitle(it) }
    // After a game a few are enough; the wrap-up tells them all.
    facts.take(if (title == null) AFTER_A_GAME else facts.size).forEach { fact ->
        Row(
            Modifier.fillMaxWidth().glass(Radii.medium).padding(horizontal = Spacing.large, vertical = Spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PartyIcon(fact.icon, size = Spacing.section)
            Column(Modifier.weight(1f)) {
                Text(fact.title[language], style = type.bodyM, color = Palette.tx2)
                Text(fact.big, style = type.displayM.copy(fontSize = 25.sp, lineHeight = 29.sp), color = Palette.tx)
                Text(fact.text[language], style = type.bodyM, color = Palette.tx)
            }
        }
    }
}

private const val AFTER_A_GAME = 3

/** The light of somebody who may not be here any more. */
internal fun AppController.lightOf(name: String): Color = company.firstOrNull { it.name == name }?.light
    ?: Palette.lights[name.hashCode().mod(Palette.lights.size)]

/** What the company scored in the games won or lost together. */
@Composable
internal fun TogetherLine(controller: AppController, together: Together = controller.evening.together) {
    if (together.games == 0) return
    val games = plural(together.games, "game")
    val text = LocalizedText(
        "Együtt ${together.games} közös játékban ${together.points} pontot gyűjtöttetek.",
        "Together you scored ${plural(together.points, "point")} in $games.",
    )
    BodyText(text[controller.language])
}
