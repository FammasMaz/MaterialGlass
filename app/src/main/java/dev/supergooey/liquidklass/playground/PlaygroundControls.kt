package dev.supergooey.liquidklass.playground

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.scenes.ChipRow
import dev.supergooey.liquidklass.scenes.LabeledSlider
import kotlin.math.roundToInt

// The tweaks sheet's controls, shared by every component page.

/** M3's named spring stiffnesses, for the springs' speed chips. */
internal enum class Speed(val label: String, val stiffness: Float) {
    VeryLow("Very low", Spring.StiffnessVeryLow),
    Low("Low", Spring.StiffnessLow),
    MediumLow("Medium low", Spring.StiffnessMediumLow),
    Medium("Medium", Spring.StiffnessMedium),
}

/** A labeled row of filter chips, one of [options] selected. */
@Composable
internal fun <T> ChipsControl(
    label: String?,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) Text(text = label, style = MaterialTheme.typography.titleMedium)
        ChipRow(options, selected, optionLabel, onSelect)
    }
}

@Composable
internal fun FloatControl(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onValueChange: (Float) -> Unit,
) {
    LabeledSlider(label, format(value), value, onValueChange, range)
}

@Composable
internal fun DpControl(
    label: String,
    value: Dp,
    range: ClosedRange<Dp>,
    decimals: Int = 0,
    onValueChange: (Dp) -> Unit,
) {
    LabeledSlider(
        label = label,
        valueLabel = if (decimals == 0) "${value.value.roundToInt()}dp" else "%.${decimals}fdp".format(value.value),
        value = value.value,
        onValueChange = { onValueChange(it.dp) },
        range = range.start.value..range.endInclusive.value,
    )
}

@Composable
internal fun SpeedControl(label: String, speed: Speed, onSpeedChange: (Speed) -> Unit) {
    ChipsControl(label, Speed.entries, speed, { it.label }, onSpeedChange)
}

@Composable
internal fun RoleControl(role: ColorRole, onRoleChange: (ColorRole) -> Unit) {
    ChipsControl("Color", ColorRole.entries, role, { it.name }, onRoleChange)
}
