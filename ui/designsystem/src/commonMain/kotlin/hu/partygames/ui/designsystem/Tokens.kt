package hu.partygames.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Spacing scale used across screens. */
object Spacing {
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val screen = 20.dp
}

/** Each game family gets its own accent, so players recognise it at a glance. */
object FamilyColors {
    val questionDeck = Color(0xFFFF4FA3)
    val quick = Color(0xFFFF8A3D)
    val writeAndVote = Color(0xFF38E8D0)
    val hiddenRole = Color(0xFF9D7BFF)
    val drawing = Color(0xFFFFD23F)
    val cards = Color(0xFF5CE65C)
}

private val default = Typography()

/** Heavy headlines: they must be readable at arm's length in a dim room. */
internal val PartyTypography = default.copy(
    headlineLarge = default.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = default.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = default.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = default.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

internal val PartyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)
