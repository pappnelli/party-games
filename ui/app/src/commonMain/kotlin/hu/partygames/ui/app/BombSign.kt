package hu.partygames.ui.app

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.ui.designsystem.Fuse
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Spacing

/** The lit bomb on a TV. Like on the phone, the fuse never shrinks: it must not tell when the bang comes. */
@Composable
internal fun BombSign() {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Box(Modifier.size(200.dp).border(3.dp, Palette.orange, CircleShape), contentAlignment = Alignment.Center) {
            PartyIcon("bomb", grad = IconGrad.ORANGE, size = 120.dp, glow = true)
        }
        Box(Modifier.width(360.dp)) { Fuse(FUSE_SHOWN) }
    }
}
