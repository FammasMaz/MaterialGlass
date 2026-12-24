package dev.supergooey.materialglass.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.supergooey.materialglass.glass.GLASS_MENU_TINT
import dev.supergooey.materialglass.glass.GLASS_TEXT_CONTRAST
import dev.supergooey.materialglass.glass.GlassSupported
import dev.supergooey.materialglass.glass.LocalGlassControls
import dev.supergooey.materialglass.glass.glassMenu
import dev.supergooey.materialglass.glass.glassPageBehind
import dev.supergooey.materialglass.glass.rememberGlassTint

/**
 * Material's dropdown menu, made of glass that bends the page it opened over.
 * Where there is no page to bend (in a sheet or a dialog) its tint is nearly
 * solid, and with glass off or before Android 13 it is Material's own.
 *
 * @param containerColor the glass tint, made as thin as [contentColor] stays readable on.
 */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalGlassControls.current && GlassSupported
    // A menu is a window of its own, so the page is looked up here, where it opens.
    val page = glassPageBehind().takeIf { glass }
    val tint = rememberGlassTint(containerColor, contentColor, GLASS_TEXT_CONTRAST)
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = if (page != null) modifier.glassMenu(page, cornerRadius, tint) else modifier,
        shape = RoundedCornerShape(cornerRadius),
        containerColor = when {
            page != null -> Color.Transparent
            glass -> tint.copy(alpha = tint.alpha.coerceAtLeast(GLASS_MENU_TINT))
            else -> containerColor
        },
        // A shadow would show through the glass as a dark patch.
        shadowElevation = if (glass) 0.dp else MenuDefaults.ShadowElevation,
        border = if (glass && page == null) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f))
        } else {
            null
        },
        content = content,
    )
}
