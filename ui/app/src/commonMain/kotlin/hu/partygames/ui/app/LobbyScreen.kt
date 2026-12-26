package hu.partygames.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.ProfilePreset
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.ServerMessage
import hu.partygames.core.net.joinLink
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.games.online.OnlineGame
import hu.partygames.games.online.OnlineGroups
import hu.partygames.games.online.table.BoardRules
import hu.partygames.games.online.table.PhotoRules
import hu.partygames.games.online.table.QuizRules
import hu.partygames.games.online.table.ShadeRules
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

/** Labels of the house rules the online games have, by rule key. */
private val NetRuleLabels = mapOf(
    "rounds" to LocalizedText("Körök száma", "Number of rounds"),
    "seconds" to LocalizedText("Idő (másodperc)", "Time (seconds)"),
    "lines" to LocalizedText("Vonalak száma", "Number of lines"),
    "team" to LocalizedText("Csapatlétszám", "Team size"),
    "ruleLength" to LocalizedText("Szabályok hossza (kör)", "Rules last (rounds)"),
    "rows" to LocalizedText("Piramis sorai", "Pyramid rows"),
    PhotoRules.EACH to LocalizedText("Kép fejenként", "Pictures each"),
    "bus" to LocalizedText("Busz hossza", "Bus length"),
    "final" to LocalizedText("Döntő a végén", "A final at the end"),
    "narrated" to LocalizedText("A telefon / TV narrál", "The phone / TV narrates"),
    "extras" to LocalizedText("Vadász és Szabadkőművesek", "Hunter and Masons"),
    "seer" to LocalizedText("Látó és orgyilkos", "Seer and assassin"),
    "mode" to LocalizedText("Feladvány", "What to say"),
    "fuse" to LocalizedText("Kanóc", "Fuse"),
    BoardRules.LENGTH to LocalizedText("A tábla hossza (mező)", "Board length (squares)"),
    BoardRules.GAMES to LocalizedText("Mini-játékok a táblán", "Mini games on the board"),
    BoardRules.BOARD to LocalizedText("Saját tábla", "Your own board"),
    "lives" to LocalizedText("Életek", "Lives"),
    "cards" to LocalizedText("Pakli", "Deck"),
    "call" to LocalizedText("Kötelező a Makaó!", "\"Makaó!\" must be called"),
    "multi" to LocalizedText("Több azonos lap egyszerre", "Equal cards together"),
    "escape" to LocalizedText("Hetesre nyolcas vagy király", "Eight or king against a seven"),
    "catch" to LocalizedText("A felejtést a többiek kapják el", "Others catch a forgotten call"),
    "revolution" to LocalizedText("Forradalom (négy egyforma)", "Revolution (four of a kind)"),
    "eightStop" to LocalizedText("A nyolcas viszi az asztalt", "An eight clears the table"),
    "equalSkips" to LocalizedText("Azonos értékre kimaradás", "An equal rank skips the next player"),
    "doubleDeck" to LocalizedText("Dupla pakli (nagy társaságnak)", "Two decks (for big groups)"),
    "laps" to LocalizedText("Körök a rajzon", "Lines per player"),
    "brave" to LocalizedText("Nevek is látszanak", "Show names"),
    "length" to LocalizedText("Pálya hossza", "Track length"),
    "questions" to LocalizedText("Kérdések száma", "Number of questions"),
    "tolerance" to LocalizedText("Megengedett eltérés", "Allowed mismatches"),
    ShadeRules.LABELS to LocalizedText("Mezőkódok (színtévesztőknek)", "Cell codes (colour blindness)"),
    QuizRules.OWN to LocalizedText("Saját kérdések", "Players write the questions"),
)

/** Settings whose numbers stand for something. */
private val NetOptionLabels = mapOf(
    // Looked up by value: only 0, "until the next rule", needs words.
    "ruleLength" to listOf(LocalizedText("a következő szabályig", "until the next rule")),
    "mode" to listOf(LocalizedText("kategória", "category"), LocalizedText("szótag", "syllable")),
    "fuse" to
        listOf(LocalizedText("rövid", "short"), LocalizedText("közepes", "medium"), LocalizedText("hosszú", "long")),
    "cards" to listOf(
        LocalizedText("magyar", "Hungarian"),
        LocalizedText("francia", "French"),
        LocalizedText("színes", "colours"),
    ),
)

/** These hinge on players typing the same words. */
private val LanguageSensitive =
    setOf("out-of-context", "just-one", "herd", "country-city", "doodle-duel", "telephone", "quick-sketch", "air-draw")

/** House rules of the online variants are stored apart from the single-phone ones. */
private fun key(game: String) = "net:$game"

@Composable
internal fun LobbyScreen(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var chosen by remember { mutableStateOf<String?>(null) }
    val players = room.members.map { it.player }
    LaunchedEffect(Unit) { online.recorded = false }

    PartyScreen(
        title = "${t("Szoba", "Room")}: ${state.welcome?.code}",
        bottomBar = {
            chosen?.let { id ->
                val game = OnlineCatalog.first { it.id == id }
                BigButton("${t("Indítás", "Start")}: ${game.name[language]}", onClick = {
                    val rules = controller.houseRules.numbersOf(key(id))
                    val texts = controller.houseRules.textsOf(key(id))
                    val packs = controller.library.playing
                    val bad = controller.badCards.texts.toList()
                    online.client.send(ClientMessage.Start(id, controller.profile, rules, texts, packs, bad))
                })
            }
            TextButton(onClick = { online.leave() }) { Text(t("Kilépés a szobából", "Leave the room")) }
        },
    ) {
        state.error?.let { Text(it.text()[language], color = MaterialTheme.colorScheme.error) }
        if (!state.online) Note(t("Megszakadt a kapcsolat, újracsatlakozás…", "Connection lost, reconnecting…"))
        val link = joinLink(online.address, state.welcome?.code.orEmpty())
        val waiting = LocalizedText("A házigazda választ játékot…", "The host is choosing a game…")
        if (online.screenOnly) {
            BigScreenLobby(link, players, shared(players, language) { waiting[it] }, language)
            return@PartyScreen
        }
        Invitation(link, players, language)
        Members(controller, state, room)
        if (!room.host) {
            Headline(shared(players, language) { waiting[it] })
            return@PartyScreen
        }
        Presets(controller)
        RoomMix(controller, players)
        OnlineGroups.forEach { (group, games) ->
            Text(group[language], style = MaterialTheme.typography.titleLarge)
            games.forEach { game ->
                GameRow(controller, game, players, game.id == chosen) {
                    chosen = if (chosen == game.id) null else game.id
                }
            }
        }
    }
}

/** Nobody can scroll a TV, so the code and the names stand side by side. */
@Composable
private fun BigScreenLobby(link: String, players: List<Player>, waiting: String, language: Language) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.width(220.dp)) { Invitation(link, players, language, 160.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(players.joinToString("  ·  ") { it.name }, style = MaterialTheme.typography.headlineSmall)
            Note(waiting)
        }
    }
}

@Composable
private fun Members(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    SectionCard {
        room.members.forEach { member ->
            val here = member.player.id in state.welcome?.seats.orEmpty()
            val mine = if (here) " · ${t("ez a készülék", "this device")}" else ""
            val away = if (member.connected) "" else " (${t("nincs itt", "away")})"
            Text("${member.player.name} · ${member.player.language.name}$mine$away")
        }
    }
}

/** The mood of the evening decides which cards may come up. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Presets(controller: AppController) {
    val s = strings(controller.language)
    Text(s.tonight, style = MaterialTheme.typography.titleLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfilePreset.entries.forEach { preset ->
            FilterChip(
                selected = controller.profile == preset.profile,
                onClick = { controller.profile = preset.profile },
                label = { Text(s.presets.getValue(preset)) },
            )
        }
    }
}

/** One game of the list; once chosen it shows its house rules. */
@Composable
private fun GameRow(
    controller: AppController,
    game: OnlineGame,
    players: List<Player>,
    open: Boolean,
    onClick: () -> Unit,
) {
    val language = controller.language
    // Only the rules are needed here, so no deck has to be loaded.
    val definition = remember(game.id) { game.create { emptyList() }.definition }
    val meta = definition.meta
    val fits = players.size in meta.minPlayers..meta.maxPlayers
    SectionCard(
        accent = if (open) MaterialTheme.colorScheme.primary else null,
        onClick = if (fits) onClick else null,
    ) {
        Text(game.name[language], style = MaterialTheme.typography.titleMedium)
        if (!fits) {
            val range = "${meta.minPlayers}–${meta.maxPlayers}"
            Note(LocalizedText("$range játékos kell", "Needs $range players")[language])
        }
        if (game.id in LanguageSensitive && players.map { it.language }.distinct().size > 1) {
            Note(LocalizedText("Egy nyelven érdemes játszani.", "Best played in one language.")[language])
        }
        if (open &&
            fits
        ) {
            definition.rules.settings.filter {
                it.key in NetRuleLabels
            }.forEach { RuleChips(controller, game.id, it, language) }
            if (definition.rules.settings.isNotEmpty()) RuleSets(controller, game.id, key(game.id))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleChips(controller: AppController, game: String, setting: RuleSetting, language: Language) {
    val rules = controller.houseRules
    val label = NetRuleLabels[setting.key]?.get(language) ?: setting.key
    val value = rules.value(key(game), setting)
    if (setting.key == BoardRules.BOARD) {
        BoardEditor(rules.text(key(game), setting.key), language) { rules.setText(key(game), setting.key, it) }
        return
    }
    when (setting) {
        is RuleSetting.Toggle -> FilterChip(
            selected = value != 0,
            onClick = { rules.set(key(game), setting.key, if (value != 0) 0 else 1) },
            label = { Text(label) },
        )

        is RuleSetting.Choice -> Column {
            Text(label)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                setting.options.forEach { option ->
                    FilterChip(
                        selected = value == option,
                        onClick = { rules.set(key(game), setting.key, option) },
                        label = { Text(NetOptionLabels[setting.key]?.get(option)?.get(language) ?: "$option") },
                    )
                }
            }
        }
    }
}

/** Scanning this with any phone camera opens the room in the browser. */
@Composable
private fun Invitation(link: String, players: List<Player>, language: Language, code: Dp = 200.dp) {
    val scan = LocalizedText("Olvasd be a kamerával:", "Scan with the camera:")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = rememberQrCodePainter(link),
            contentDescription = link,
            modifier = Modifier.background(Color.White).padding(12.dp).size(code),
        )
        Note(shared(players, language) { scan[it] })
        Note(link)
        if ("//localhost" in link || "//127." in link) {
            Text(
                LocalizedText(
                    "Telefonok így nem érik el: a gépen is a hálózati (192.168…) címmel nyisd meg az oldalt.",
                    "Phones cannot reach this: open the page with the network (192.168…) address instead.",
                )[language],
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
