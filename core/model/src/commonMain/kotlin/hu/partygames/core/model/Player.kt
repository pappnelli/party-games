package hu.partygames.core.model

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@Serializable
enum class Language { HU, EN }

@Serializable
@JvmInline
value class PlayerId(val value: String)

/** Every player has their own language, so mixed groups can play together. */
@Serializable
data class Player(val id: PlayerId, val name: String, val language: Language)
