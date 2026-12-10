package hu.partygames.core.model

import kotlinx.serialization.Serializable

/** "What is tonight about?" */
@Serializable
data class PartyProfile(
    val drinking: Int = 1,
    val intimacy: Int = 1,
    val spice: Int = 1,
    val competition: Int = 1,
) {
    init {
        require(drinking in 0..3 && intimacy in 0..3 && spice in 0..3) { "Levels must be 0..3" }
        require(competition in 0..2) { "Competition must be 0..2" }
    }
}

enum class ProfilePreset(val profile: PartyProfile) {
    FIRST_MEETING(PartyProfile(drinking = 1, intimacy = 2, spice = 1, competition = 0)),
    FRIENDS_NIGHT(PartyProfile(drinking = 2, intimacy = 1, spice = 2, competition = 1)),
    COUPLES(PartyProfile(drinking = 1, intimacy = 3, spice = 2, competition = 1)),
    FAMILY(PartyProfile(drinking = 0, intimacy = 1, spice = 0, competition = 1)),
    CHAOS(PartyProfile(drinking = 3, intimacy = 3, spice = 3, competition = 2)),
}
