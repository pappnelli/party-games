package hu.partygames.app

import hu.partygames.ui.app.PartyPlatform

/**
 * For screenshots: the new style has animations that never end (the sheen on the big button), and a capture
 * waits until the screen comes to rest.
 */
internal object StillPlatform : PartyPlatform {
    override val systemReducedMotion = true
}
