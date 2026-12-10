package hu.partygames.core.model

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class DeviceId(val value: String)

/** Who sits at which device, and whether there is a screen everyone can see (TERV 2.1). */
@Serializable
data class SeatingPlan(
    val devices: Map<DeviceId, List<PlayerId>>,
    val hasSharedScreen: Boolean,
) {
    init {
        val seated = devices.values.flatten()
        require(seated.size == seated.toSet().size) { "A player can only sit at one device" }
    }

    fun deviceOf(player: PlayerId): DeviceId? = devices.entries.firstOrNull { player in it.value }?.key

    /** Private information needs a hand-over screen when a device is shared. */
    fun needsHandOver(player: PlayerId): Boolean = (devices[deviceOf(player)]?.size ?: 0) > 1

    companion object {
        fun singleDevice(players: List<PlayerId>, device: DeviceId = DeviceId("host")) =
            SeatingPlan(mapOf(device to players), hasSharedScreen = false)
    }
}
