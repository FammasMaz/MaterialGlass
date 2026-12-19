package dev.supergooey.liquidklass.playground

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonColors
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize

private enum class SplitContent(val label: String) { Label("Icon + label"), Icon("Icon") }

/** M3's button color styles, from [GlassSplitButtonDefaults]. */
private enum class SplitStyle { Primary, Tonal, Filled, Elevated, Outlined }

@Composable
private fun SplitStyle.colors(): GlassSplitButtonColors = when (this) {
    SplitStyle.Primary -> GlassSplitButtonDefaults.primaryColors()
    SplitStyle.Tonal -> GlassSplitButtonDefaults.tonalColors()
    SplitStyle.Filled -> GlassSplitButtonDefaults.filledColors()
    SplitStyle.Elevated -> GlassSplitButtonDefaults.elevatedColors()
    SplitStyle.Outlined -> GlassSplitButtonDefaults.outlinedColors()
}

private val SizeLabels = mapOf(
    GlassSplitButtonSize.ExtraSmall to "XS",
    GlassSplitButtonSize.Small to "S",
    GlassSplitButtonSize.Medium to "M",
    GlassSplitButtonSize.Large to "L",
    GlassSplitButtonSize.ExtraLarge to "XL",
)

internal val GlassSplitButtonSize.label: String get() = SizeLabels.getValue(this)

@Composable
fun SplitButtonPlayground() {
    var content by remember { mutableStateOf(SplitContent.Label) }
    var size by remember { mutableStateOf(GlassSplitButtonSize.Medium) }
    var style by remember { mutableStateOf(SplitStyle.Primary) }
    var gap by remember { mutableStateOf(GlassSplitButtonDefaults.Gap) }
    var pressMerge by remember { mutableStateOf(GlassSplitButtonDefaults.PressMergeRadius) }
    var checkedSpeed by remember { mutableStateOf(Speed.MediumLow) }
    var checked by remember { mutableStateOf(false) }

    ComponentPlayground(
        title = "Split button",
        hint = "Press either side; the trailing side toggles.",
        defaultAppearance = GlassSplitButtonDefaults.appearance(size),
        defaultTintAlpha = GlassSplitButtonDefaults.TintAlpha,
        controls = {
            ChipsControl("Content", SplitContent.entries, content, { it.label }) { content = it }
            ChipsControl("Size", GlassSplitButtonSize.entries, size, { it.label }) { size = it }
            ChipsControl("Style", SplitStyle.entries, style, { it.name }) { style = it }
            DpControl("Gap", gap, 0.dp..16.dp) { gap = it }
            DpControl("Press merge", pressMerge, 0.dp..24.dp) { pressMerge = it }
            SpeedControl("Checked spring", checkedSpeed) { checkedSpeed = it }
        },
    ) { tweaks ->
        GlassSplitButton(
            onLeadingClick = {},
            checked = checked,
            onCheckedChange = { checked = it },
            size = size,
            colors = style.colors(),
            border = if (style == SplitStyle.Outlined) GlassSplitButtonDefaults.outlinedBorder() else null,
            appearance = tweaks.appearance,
            gap = gap,
            pressMergeRadius = pressMerge,
            tintAlpha = tweaks.tintAlpha,
            checkedStiffness = checkedSpeed.stiffness,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = if (content == SplitContent.Icon) "Send" else null,
                modifier = Modifier.size(size.leadingIconSize),
            )
            if (content == SplitContent.Label) Text("Send")
        }
    }
}
