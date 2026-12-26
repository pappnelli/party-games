package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hu.partygames.ui.designsystem.Palette

/** The slider of a number guess: a thin track filled up to a round neon knob. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuessSlider(value: Float, range: ClosedFloatingPointRange<Float>, glow: Color, pick: (Float) -> Unit) {
    val state = remember(range) { SliderState(value = value, trackRange = range) }
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            pick(it)
        },
        thumb = { Box(Modifier.size(28.dp).background(glow, CircleShape).border(3.dp, Palette.tx, CircleShape)) },
        track = {
            val share = (value - range.start) / (range.endInclusive - range.start)
            Box(Modifier.fillMaxWidth().height(10.dp).background(Palette.surf3, CircleShape)) {
                Box(Modifier.fillMaxWidth(share.coerceIn(0f, 1f)).height(10.dp).background(glow, CircleShape))
            }
        },
    )
}
