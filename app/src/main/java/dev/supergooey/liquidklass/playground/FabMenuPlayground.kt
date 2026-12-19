package dev.supergooey.liquidklass.playground

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.components.GlassFabMenu
import dev.supergooey.liquidklass.components.GlassFabMenuDefaults
import dev.supergooey.liquidklass.components.GlassFabMenuItem
import dev.supergooey.liquidklass.components.GlassFabSize
import dev.supergooey.liquidklass.scenes.Seeds
import kotlin.math.roundToInt

/**
 * Nearest the FAB first. Theme color steps through the seeds and keeps the
 * menu open, so you can flip palettes under the glass.
 */
private val MenuItems: List<Pair<ImageVector, String>> = listOf(
    Icons.Filled.Palette to "Theme color",
    Icons.Filled.Radio to "New station",
    Icons.Filled.MusicNote to "New playlist",
    Icons.Filled.Mic to "Record",
    Icons.Filled.Edit to "Edit",
    Icons.Filled.Share to "Share",
)

@Composable
fun FabMenuPlayground() {
    var fabSize by remember { mutableStateOf(GlassFabSize.Medium) }
    var count by remember { mutableIntStateOf(3) }
    var role by remember { mutableStateOf(ColorRole.Primary) }
    var travelMerge by remember { mutableStateOf(GlassFabMenuDefaults.TravelMergeRadius) }
    var pressMerge by remember { mutableStateOf(GlassFabMenuDefaults.PressMergeFactor) }
    var stagger by remember { mutableLongStateOf(GlassFabMenuDefaults.StaggerDelayMillis) }
    var speed by remember { mutableStateOf(Speed.VeryLow) }
    var expanded by remember { mutableStateOf(false) }

    ComponentPlayground(
        title = "FAB menu",
        hint = "Tap the FAB; Theme color cycles the seed.",
        defaultAppearance = GlassFabMenuDefaults.Appearance,
        defaultTintAlpha = GlassFabMenuDefaults.TintAlpha,
        alignment = StageAlignment.BottomEnd,
        controls = {
            ChipsControl("FAB size", GlassFabSize.entries, fabSize, { it.name }) { fabSize = it }
            ChipsControl("Items", (2..MenuItems.size).toList(), count, { it.toString() }) { count = it }
            RoleControl(role) { role = it }
            DpControl("Travel merge", travelMerge, 0.dp..120.dp) { travelMerge = it }
            FloatControl("Press merge", pressMerge, 0f..4f, { "%.2f×".format(it) }) { pressMerge = it }
            FloatControl("Stagger", stagger.toFloat(), 0f..120f, { "${it.roundToInt()}ms" }) {
                stagger = it.roundToInt().toLong()
            }
            SpeedControl("Expansion spring", speed) { speed = it }
        },
    ) { tweaks ->
        GlassFabMenu(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            colors = when (role) {
                ColorRole.Primary -> GlassFabMenuDefaults.primaryColors()
                ColorRole.Secondary -> GlassFabMenuDefaults.secondaryColors()
                ColorRole.Tertiary -> GlassFabMenuDefaults.tertiaryColors()
            },
            fabSize = fabSize,
            appearance = tweaks.appearance,
            travelMergeRadius = travelMerge,
            pressMergeFactor = pressMerge,
            tintAlpha = tweaks.tintAlpha,
            staggerDelayMillis = stagger,
            expansionStiffness = speed.stiffness,
        ) {
            MenuItems.take(count).forEach { (icon, label) ->
                GlassFabMenuItem(
                    onClick = {
                        if (icon == Icons.Filled.Palette) {
                            val next = (Seeds.indexOf(PlaygroundColors.seed) + 1) % Seeds.size
                            PlaygroundColors.seed = Seeds[next]
                        } else {
                            expanded = false
                        }
                    },
                    icon = { Icon(icon, contentDescription = null) },
                    text = { Text(label) },
                )
            }
        }
    }
}
