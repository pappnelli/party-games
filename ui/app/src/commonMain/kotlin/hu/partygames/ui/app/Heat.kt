package hu.partygames.ui.app

import hu.partygames.core.model.PartyProfile
import hu.partygames.games.roles.FrequencyRules

/** A level picked for one game may be bolder than the party's own setting. */
internal fun PartyProfile.heated(rules: Map<String, Int>): PartyProfile = when (rules[FrequencyRules.HEAT]) {
    FrequencyRules.PERSONAL -> copy(spice = maxOf(spice, 1), intimacy = maxOf(intimacy, 1))
    FrequencyRules.SPICY -> copy(spice = maxOf(spice, 3), intimacy = maxOf(intimacy, 1))
    else -> this
}
