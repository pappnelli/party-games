package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.favourites
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.GameTile
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Segmented
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TabBar

/** The first shelf: what a new group is best started with. */
private val Favourites = listOf(
    "never-have-i-ever", "bomb", "spy", "song-association", "most-likely", "twenty-one",
    "spinner", "truth-or-dare", "paranoia", "heads-up", "frequency", "two-truths", "kings-cup", "five-seconds",
)

@Composable
internal fun HomeScreen(controller: AppController) {
    // A wide browser has the name and the families in its sidebar, so the page can ask the question instead.
    if (LocalShelf.current.columns > 1) WideHome(controller) else PhoneHome(controller)
}

@Composable
private fun PhoneHome(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    // Zero is the shelf of favourites, then the families in their order.
    var shelf by rememberSaveable { mutableStateOf(0) }
    PartyScreen(
        title = "",
        heading = Heading(trailing = { SettingsButton(controller) }, low = true),
        scroll = controller.homeScroll,
        tabs = homeTabs(controller, HomeTab.GAMES),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            BigTitle(strings(language).appName, NAME_SIZE, Palette.pink, TextAlign.Center)
            Text(controller.headline(), style = LocalPartyType.current.bodyL, color = Palette.tx)
        }
        EveningButtons(controller)
        val families = GameFamily.entries
        Segmented(listOf(t("Kedvencek", "Favourites")) + families.map { it.short[language] }, shelf) { shelf = it }
        val games = if (shelf == 0) {
            controller.favourites(ON_SHELF)
        } else {
            controller.games.filter { it.family == families[shelf - 1] }
        }
        Tiles(games, 2, controller)
        ToReview(controller)
    }
}

private const val NAME_SIZE = 54
private const val ON_SHELF = 16
private val ACTION_WIDTH = 340.dp

private fun AppController.favourites(most: Int) =
    tastes.habits.favourites(Favourites).take(most).mapNotNull { id -> games.firstOrNull { it.id == id } }

@Composable
private fun WideHome(controller: AppController) {
    val language = controller.language
    val shelf = LocalShelf.current
    var typed by remember { mutableStateOf("") }
    val heading = Heading(trailing = { SettingsButton(controller) })
    PartyScreen(strings(language).whatShallWePlay, heading = heading, scroll = controller.homeScroll) {
        KeyHelp(controller)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.section)) {
            Box(Modifier.weight(1f)) { SearchField(typed, { typed = it }, controller) }
            Column(Modifier.width(ACTION_WIDTH), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                EveningButtons(controller)
            }
        }
        // A search looks through every family, whichever the sidebar shows.
        val found = controller.games.filter { matches(it, typed, language) }
        if (found.isEmpty()) Notice(LocalizedText("Nincs ilyen játék.", "No such game.")[language])
        if (typed.isBlank() && shelf.family == null) {
            val loved = controller.favourites(shelf.columns * 2)
            SectionTitle(LocalizedText("Kedvencek", "Favourites")[language])
            Tiles(loved, shelf.columns, controller)
        }
        GameFamily.entries.filter {
            typed.isNotBlank() || shelf.family == null || it == shelf.family
        }.forEach { family ->
            val games = found.filter { it.family == family }
            if (games.isEmpty()) return@forEach
            SectionTitle(family.title[language])
            Tiles(games, shelf.columns, controller)
        }
        ToReview(controller)
    }
}

@Composable
private fun Tiles(games: List<GameEntry<*, *, *>>, columns: Int, controller: AppController) {
    val language = controller.language
    games.chunked(columns).forEach { row ->
        Row(
            Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            row.forEach { game ->
                GameTile(
                    game.name[language],
                    hookOf(game)[language],
                    playScene(game.id).picture.orEmpty(),
                    { controller.choose(game) },
                    Modifier.weight(1f).fillMaxHeight(),
                )
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** The cards somebody marked, once there are any. */
@Composable
private fun ToReview(controller: AppController) {
    val language = controller.language
    val bad = controller.badCards.texts.size
    if (bad == 0) return
    var listed by remember { mutableStateOf(false) }
    LinkRow(LocalizedText("Átnézendő lapok", "To review")[language], { listed = true }, "$bad")
    if (listed) BadCardList(language) { listed = false }
}

@Composable
private fun SettingsButton(controller: AppController) {
    val label = LocalizedText("Beállítások", "Settings")[controller.language]
    RoundIconButton("gear", label, onClick = { controller.goTo(Screen.SETTINGS) })
}

/** The parts of the app beside the games. */
private class HomePage(val icon: String, val name: String, val open: (AppController) -> Unit)

private fun homePages(language: Language) = listOf(
    HomePage("confetti", LocalizedText("Buli", "Party")[language]) { it.openEvening() },
)

/** The tab each main page of the app belongs to: what we play, or everything about this party. */
internal enum class HomeTab { GAMES, EVENING }

/** The bar of tabs under a main page; a wide browser has its sidebar instead. */
@Composable
internal fun homeTabs(controller: AppController, open: HomeTab): (@Composable () -> Unit)? {
    if (LocalShelf.current.columns > 1) return null
    return {
        val pages = homePages(controller.language)
        val games = LocalizedText("Játékok", "Games")[controller.language]
        TabBar(listOf("house" to games) + pages.map { it.icon to it.name }, open.ordinal) { index ->
            if (index == 0) controller.goTo(Screen.HOME) else pages[index - 1].open(controller)
        }
    }
}
