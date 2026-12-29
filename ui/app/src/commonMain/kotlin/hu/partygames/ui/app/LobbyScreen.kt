package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.Grade
import hu.partygames.core.content.Heat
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
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** Labels of the house rules the online games have, by rule key. */
private val NetRuleLabels = mapOf(
    "rounds" to LocalizedText("Körök száma", "Number of rounds"),
    "tasks" to LocalizedText("Feladatok", "Tasks"),
    "level" to LocalizedText("Nehézség", "Difficulty"),
    Grade.KEY to LevelTexts.getValue(Grade.KEY).label,
    Heat.KEY to LevelTexts.getValue(Heat.KEY).label,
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
    "tasks" to listOf(LocalizedText("vegyes", "mixed"), LocalizedText("csak piros-zöld", "red and green only")),
    "level" to
        listOf(LocalizedText("könnyű", "easy"), LocalizedText("közepes", "medium"), LocalizedText("nehéz", "hard")),
    Grade.KEY to LevelTexts.getValue(Grade.KEY).options.values.toList(),
    Heat.KEY to LevelTexts.getValue(Heat.KEY).options.values.toList(),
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
    var chosen by remember { mutableStateOf(online.wanted) }
    val players = room.members.map { it.player }
    LaunchedEffect(Unit) {
        online.recorded = false
        online.wanted = null
    }

    val code = state.welcome?.code.orEmpty()
    PartyScreen(
        title = "${t("Szoba", "Room")}: $code",
        heading = Heading(
            subtitle = when {
                online.screenOnly -> t("közös képernyő", "shared screen")
                room.host -> t("házigazda", "host")
                else -> t("vendég", "guest")
            },
            code = "${players.size}",
        ),
        bottomBar = {
            chosen?.let { id ->
                val game = OnlineCatalog.first { it.id == id }
                BigButton("${t("Indítás", "Start")}: ${game.name[language]}", onClick = {
                    val rules = controller.houseRules.numbersOf(key(id))
                    val texts = controller.houseRules.textsOf(key(id))
                    val packs = controller.library.playing
                    val seen = controller.seenForRoom()
                    online.client.send(ClientMessage.Start(id, controller.profile, rules, texts, packs, seen = seen))
                })
            }
            TextLink(t("Kilépés a szobából", "Leave the room"), { online.leave() }, icon = "sign-out")
        },
    ) {
        state.error?.let { ErrorCard(it.text()[language]) }
        if (!state.online) {
            OfflineCard(
                t("Megszakadt a kapcsolat", "Connection lost"),
                t("Újracsatlakozás… A szoba megmarad.", "Reconnecting… The room is kept."),
            )
        }
        val link = joinLink(online.address, code)
        val waiting = LocalizedText("A házigazda választ játékot…", "The host is choosing a game…")
        if (online.screenOnly) {
            BigScreenLobby(link, code, players, shared(players, language) { waiting[it] })
            return@PartyScreen
        }
        if (!room.host) RoleReveal("check-circle", t("Bent vagy", "You are in"), code, Accents.teal)
        if (!room.host) Headline(shared(players, language) { waiting[it] })
        Invitation(link, code, players, language)
        Members(controller, state, room)
        if (!room.host) return@PartyScreen
        Presets(controller)
        RoomMix(controller, players)
        OnlineGroups.forEach { (group, games) ->
            SectionTitle(group[language])
            games.forEach { game ->
                GameRow(controller, game, players, game.id == chosen) {
                    chosen = if (chosen == game.id) null else game.id
                }
                if (game.id == chosen) TwistPicker(controller, game.id)
            }
        }
    }
}

/** Nobody can scroll a TV, so the code and the names stand side by side. */
@Composable
private fun BigScreenLobby(link: String, code: String, players: List<Player>, waiting: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.section)) {
        Column(Modifier.width(290.dp)) { RoomCode(link, code, waiting, 220.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            players.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    pair.forEachIndexed { index, player ->
                        Box(Modifier.weight(1f)) {
                            MemberRow(row * 2 + index, player.name, player.language.name, false, null)
                        }
                    }
                    if (pair.size < 2) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Members(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    SectionTitle(t("Játékosok", "Players"))
    room.members.forEachIndexed { seat, member ->
        val here = member.player.id in state.welcome?.seats.orEmpty()
        val mine = if (here) " · ${t("ez a készülék", "this device")}" else ""
        val away = if (member.connected) "" else " · ${t("nincs itt", "away")}"
        val note = member.player.language.name + mine + away
        MemberRow(seat, member.player.name, note, here, if (member.connected) "check-circle" else null)
    }
}

/** The mood of the evening decides which cards may come up. */
@Composable
private fun Presets(controller: AppController) {
    val s = strings(controller.language)
    SectionTitle(s.tonight)
    ChipRow {
        ProfilePreset.entries.forEach { preset ->
            Chip(
                s.presets.getValue(preset),
                onClick = { controller.profile = preset.profile },
                selected = controller.profile == preset.profile,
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
        accent = if (open) Palette.pink else null,
        onClick = if (fits) onClick else null,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            PartyIcon(onlineIcon(game.id), grad = IconGrad.PINK, size = 28.dp)
            SectionTitle(game.name[language])
        }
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
        is RuleSetting.Toggle -> Chip(
            label,
            onClick = { rules.set(key(game), setting.key, if (value != 0) 0 else 1) },
            selected = value != 0,
            icon = if (value != 0) "check" else null,
        )

        is RuleSetting.Choice -> {
            Caption(label)
            ChipRow {
                setting.options.forEach { option ->
                    Chip(
                        NetOptionLabels[setting.key]?.getOrNull(option)?.get(language) ?: "$option",
                        onClick = { rules.set(key(game), setting.key, option) },
                        selected = value == option,
                    )
                }
            }
        }
    }
}
