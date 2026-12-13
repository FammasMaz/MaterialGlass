package dev.supergooey.liquidklass.scenes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonColors
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme

/** M3's baseline purple, as in the docs' variant sheet. */
private val BaselineSeed = Color(0xFF6750A4)

private enum class Variant(val label: String) { Elevated("Elevated"), Filled("Filled"), Tonal("Tonal"), Outlined("Outlined") }

/**
 * The docs' variant sheet in glass: each M3 style (elevated, filled, tonal,
 * outlined) in a row, unchecked on the left and checked on the right, over
 * a dot grid in M3's light baseline purple. Every button is live: tap a
 * chevron to flip it. Tap any label to switch light and dark.
 */
@Composable
fun SplitButtonVariantsScene() {
    var dark by remember { mutableStateOf(false) }
    SystemBarIcons(dark = dark)
    LiquidKlassTheme(darkTheme = dark, seedColor = BaselineSeed) {
        GlassScope(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                DotGrid(dotColor = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Caption("Unchecked")
                        Caption("Checked")
                    }
                    Variant.entries.forEach { variant ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Caption(variant.label, Modifier.padding(start = 8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                VariantButton(variant, initiallyChecked = false, onLabelClick = { dark = !dark })
                                VariantButton(variant, initiallyChecked = true, onLabelClick = { dark = !dark })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassScope.VariantButton(variant: Variant, initiallyChecked: Boolean, onLabelClick: () -> Unit) {
    var checked by remember { mutableStateOf(initiallyChecked) }
    val colors: GlassSplitButtonColors = when (variant) {
        Variant.Elevated -> GlassSplitButtonDefaults.elevatedColors()
        Variant.Filled -> GlassSplitButtonDefaults.filledColors()
        Variant.Tonal -> GlassSplitButtonDefaults.tonalColors()
        Variant.Outlined -> GlassSplitButtonDefaults.outlinedColors()
    }
    val border: BorderStroke? = if (variant == Variant.Outlined) GlassSplitButtonDefaults.outlinedBorder() else null
    GlassSplitButton(
        onLeadingClick = onLabelClick,
        checked = checked,
        onCheckedChange = { checked = it },
        colors = colors,
        border = border,
    ) {
        Icon(Icons.Filled.Edit, contentDescription = null)
        Text("Label")
    }
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
