package hu.partygames.core.net

import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameView
import hu.partygames.core.model.PlayerId
import kotlinx.serialization.KSerializer

/** A game that can be played over the network: its rules plus how its actions and views travel. */
class NetGame<S : Any, A : Any, V : GameView>(
    val definition: GameDefinition<S, A, V>,
    val actions: KSerializer<A>,
    val views: KSerializer<V>,
    /** The player an action speaks for; null for actions only the host may send. */
    val actor: (A) -> PlayerId?,
) {
    val id: String get() = definition.meta.id
}
