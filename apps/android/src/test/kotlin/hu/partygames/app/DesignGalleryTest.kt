package hu.partygames.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigCard
import hu.partygames.ui.designsystem.ChaosBar
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.CountdownRing
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Fuse
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.NoteRow
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyIconNames
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.PartySwitch
import hu.partygames.ui.designsystem.PartyTheme
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.SecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Segmented
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.Stepper
import hu.partygames.ui.designsystem.Sticker
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.VersusPicker
import hu.partygames.ui.designsystem.VoteButton
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every new component in every state, drawn without a device into build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1700dp-xhdpi")
class DesignGalleryTest {
    @Test
    fun controls() = captureRoboImage("build/screenshots/design-controls.png") {
        PartyTheme(reducedMotion = true) {
            PartyScreen(
                "Alap elemek",
                heading = Heading(subtitle = "őrült űrhajó", tag = "neon!", code = "12/40", onBack = {}),
                bottomBar = {
                    BigButton("Következő", onClick = {})
                    TextLink("Játék vége", onClick = {}, icon = "x-circle")
                },
            ) {
                BigButton("Letiltott", onClick = {}, enabled = false)
                BigButton("Hiba", onClick = {}, error = true)
                BigButton("Lapot húzok", onClick = {}, accent = Accents.green, icon = "cards")
                SecondaryButton("Másodlagos", onClick = {}, icon = "users")
                SecondaryButton("Letiltott", onClick = {}, enabled = false)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                    verticalArrangement = Arrangement.spacedBy(Spacing.small),
                ) {
                    Chip("Alap", onClick = {})
                    Chip("Kiválasztott", onClick = {}, selected = true)
                    Chip("Letiltott", onClick = {}, enabled = false)
                    Chip("Hiba", onClick = {}, error = true)
                    Chip("Csak jelzés", onClick = null, icon = "users")
                    PartySwitch(checked = true, onChange = {})
                    PartySwitch(checked = false, onChange = {})
                    Sticker("Új!")
                }
                Segmented(listOf("Rövid", "Közepes", "Hosszú"), selected = 1, onSelect = {})
                Field("", onChange = {}, label = "Név", placeholder = "Írd be")
                Field("Őzgida", onChange = {}, error = true, hint = "Ez a név már foglalt.")
                Notice("A mixhez előbb írd be a neveket.")
                Notice("A pakli nem nyitható meg.", error = true)
                SectionCard(accent = Accents.pink.from, onClick = {}) { Text("Pörgő") }
                SectionCard { Text("Sima kártya") }
                Stepper(3, onChange = {}, range = 1..10, fewer = "Kevesebb", more = "Több")
            }
        }
    }

    @Test
    fun game() = captureRoboImage("build/screenshots/design-game.png") {
        PartyTheme(reducedMotion = true) {
            PartyScreen("Játék elemek", heading = Heading(subtitle = "kérdés-pakli")) {
                ChaosBar("Szabálykártya · koppints a másikért", "Aki nevet, a jobbján ülőnek tölt.", onClick = {})
                BigCard(
                    "Dóri és Bence: aki előbb nevet, iszik kettőt.",
                    other = "Dóri and Bence: whoever laughs first, drinks two.",
                    kicker = "Pörgő · kártya 12",
                    corner = "HU / EN",
                )
                NoteRow("Lili a kocsmáros: ő tölt mindenkinek", trailing = "Még: 3 kör")
                NoteRow("Igyatok egy pohár vizet is!", icon = "drop", grad = IconGrad.TEAL)
                CountdownRing("42", left = 0.7f)
                Fuse(left = 0.6f)
                RoleReveal("detective", "A te szereped", "Nyomozó")
                VoteButton("Dóri", onClick = {}, note = "2 szavazat")
                VoteButton("Bence", onClick = {}, selected = true)
                VersusPicker("Örök nyár", "Örök tél", onPick = {}, selected = 0)
                ScoreRow(1, "Zsófi", "12")
                ScoreRow(2, "Ármin", "9")
            }
        }
    }

    @Test
    fun icons() = captureRoboImage("build/screenshots/design-icons.png") {
        PartyTheme(reducedMotion = true) {
            PartyScreen("Ikonok") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    val grads = IconGrad.entries.filter { it != IconGrad.INK }
                    PartyIconNames.sorted().forEachIndexed { index, name ->
                        PartyIcon(name, grad = grads[index % grads.size], size = 32.dp)
                    }
                }
            }
        }
    }
}
