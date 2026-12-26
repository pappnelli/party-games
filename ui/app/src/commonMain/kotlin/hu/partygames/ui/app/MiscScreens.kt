package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.games.deck.FriendingAction
import hu.partygames.games.deck.FriendingState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.PairRow

@Composable
internal fun SpeedFriendingScreen(play: Play<FriendingAction, FriendingState>) {
    val view = play.view
    val question = view.question ?: return
    val round = "${view.round}/${view.totalRounds}"

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = FriendingAction.End,
        heading = deckHeading(play.t("ismerkedős", "getting to know"), "talk", round),
        moment = round,
        actions = {
            if (view.talking) {
                BigButton(play.t("Új párok", "New pairs"), { play.send(FriendingAction.Next) }, accent = Accents.violet)
            } else {
                BigButton(
                    play.t("Üljetek össze, indul", "Sit together, start"),
                    onClick = { play.send(FriendingAction.Start) },
                    accent = Accents.violet,
                    icon = "users",
                )
            }
        },
    ) {
        Caption(play.t("Üljetek össze", "Sit together"))
        view.groups.forEach { group -> PairRow(group.map { it.name }) }
        DeckCard(view.players, play.language, play.t("Kérdés", "Question"), accent = Accents.violet) {
            question.text[it]
        }
        if (view.talking) Countdown(view.seconds, view.round, ring = Accents.violet) {}
    }
}
