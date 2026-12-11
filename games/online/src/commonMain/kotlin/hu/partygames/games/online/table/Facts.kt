@file:Suppress("MatchingDeclarationName")

package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText

/** A question of the optional profile card that players fill in before joining. */
data class ProfileQuestion(
    val key: String,
    val ask: LocalizedText,
    /** "What is Anna's …?"; the name replaces "{name}". */
    val about: LocalizedText,
    /** A bingo square built from somebody's answer; the answer replaces "{answer}". */
    val find: LocalizedText,
)

val ProfileQuestions: List<ProfileQuestion> = listOf(
    ProfileQuestion(
        "food",
        text("Kedvenc ételed", "Your favourite food"),
        text("Mi {name} kedvenc étele?", "What is {name}'s favourite food?"),
        text("Akinek ez a kedvenc étele: {answer}", "Whose favourite food is {answer}"),
    ),
    ProfileQuestion(
        "place",
        text("A legmesszebbi hely, ahol jártál", "The farthest place you have been"),
        text("Hol járt {name} a legmesszebb?", "What is the farthest place {name} has been?"),
        text("Aki eljutott ide: {answer}", "Who has been to {answer}"),
    ),
    ProfileQuestion(
        "skill",
        text("Amiben meglepően jó vagy", "Something you are surprisingly good at"),
        text("Miben meglepően jó {name}?", "What is {name} surprisingly good at?"),
        text("Aki ebben meglepően jó: {answer}", "Who is surprisingly good at {answer}"),
    ),
    ProfileQuestion(
        "job",
        text("Az első munkád", "Your first job"),
        text("Mi volt {name} első munkája?", "What was {name}'s first job?"),
        text("Akinek ez volt az első munkája: {answer}", "Whose first job was {answer}"),
    ),
    ProfileQuestion(
        "fear",
        text("Egy furcsa félelmed", "A strange fear of yours"),
        text("Mitől fél furcsán {name}?", "What strange fear does {name} have?"),
        text("Aki ettől fél: {answer}", "Who is afraid of {answer}"),
    ),
)

internal fun LocalizedText.fill(key: String, value: String) =
    LocalizedText(hu.replace("{$key}", value), en.replace("{$key}", value))
