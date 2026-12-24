package dev.supergooey.materialglass.scenes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.supergooey.materialglass.components.GlassDropdownMenu
import dev.supergooey.materialglass.glass.GLASS_TEXT_CONTRAST
import dev.supergooey.materialglass.glass.GlassAppearance
import dev.supergooey.materialglass.glass.GlassButton
import dev.supergooey.materialglass.glass.GlassScope
import dev.supergooey.materialglass.glass.GlassWave
import dev.supergooey.materialglass.glass.GlassWaves
import dev.supergooey.materialglass.glass.GlassWindows
import dev.supergooey.materialglass.glass.InlineGlass
import dev.supergooey.materialglass.glass.LocalGlassWindows
import dev.supergooey.materialglass.glass.NoGlass
import dev.supergooey.materialglass.glass.blurredBehindWindows
import dev.supergooey.materialglass.glass.glassScope
import dev.supergooey.materialglass.glass.glassSheen
import dev.supergooey.materialglass.glass.glassWindowColor
import dev.supergooey.materialglass.glass.rememberGlassTint
import dev.supergooey.materialglass.glass.sizedFor
import dev.supergooey.materialglass.ui.theme.SharedTheme
import dev.supergooey.materialglass.ui.theme.ThemeSettings

private val Messages = listOf(
    "Which of these phones should I buy?",
    "The middle one, for most people. It has the same screen and chip as the Pro, and it lasts about two hours longer.",
    "And if I take a lot of photos at night?",
    "Then the Pro is worth a look. Its main camera takes in twice the light, so you get less blur when people move. " +
        "The extra weight is something you notice every day, though.",
    "How long do they get updates?",
    "All three get seven years of updates. The battery is the part that wears out first: expect it to hold about 80% " +
        "after two years, and check what a repair costs near you before you decide.",
    "Can I trade in my old one?",
    "Yes. The shop takes it as part of the payment, but selling it yourself usually brings in more.",
)

/**
 * A chat, where almost everything behind the glass is text. Buttons with
 * lobes, a menu that bends the page under it, a sheet over a blurred page,
 * and messages that scroll with only a glass edge of their own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScene() {
    val windows = remember { GlassWindows() }
    var sheet by remember { mutableStateOf(false) }
    SharedTheme {
        CompositionLocalProvider(LocalGlassWindows provides windows) {
            GlassScope(Modifier.fillMaxSize().blurredBehindWindows(windows)) {
                Box(Modifier.fillMaxSize()) {
                    // The list scrolls under the glass, so nothing in it may be glass of the page.
                    NoGlass { MessageList() }
                    TopControls(Modifier.align(Alignment.TopCenter))
                    Composer(onAdd = { sheet = true }, modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
            if (sheet) {
                ModalBottomSheet(
                    onDismissRequest = { sheet = false },
                    containerColor = glassWindowColor(MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Add to this chat", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "The page is blurred behind this sheet, and its color is thin enough to let the page through.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageList() {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = insets.calculateTopPadding() + 72.dp,
            bottom = insets.calculateBottomPadding() + 80.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(Messages) { index, message -> Message(message, mine = index % 2 == 0) }
    }
}

@Composable
private fun Message(text: String, mine: Boolean) {
    val shape = RoundedCornerShape(24.dp)
    val touches = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .padding(start = if (mine) 48.dp else 0.dp)
                .glassSheen(shape, touches)
                .background(
                    with(MaterialTheme.colorScheme) { if (mine) primaryContainer else surfaceContainerHigh },
                    shape,
                )
                .clickable(touches, indication = null) {}
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = with(MaterialTheme.colorScheme) { if (mine) onPrimaryContainer else onSurface },
            )
        }
        if (!mine) ReplyButtons()
    }
}

/** Real glass that scrolls with its message: four small pieces on a plain page. */
@Composable
private fun ReplyButtons() = InlineGlass {
    val glass = glassScope() ?: return@InlineGlass
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val actions = listOf(
            Icons.Rounded.ContentCopy to "Copy",
            Icons.AutoMirrored.Rounded.Reply to "Reply",
            Icons.Rounded.Refresh to "Try again",
            Icons.Rounded.BookmarkBorder to "Save",
        )
        for ((icon, label) in actions) {
            glass.GlassButton(
                onClick = {},
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 40.dp,
                cornerRadius = 14.dp,
            ) { Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun GlassScope.TopControls(modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() + 8.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Pill("Phone comparison", Modifier.weight(1f))
        Box {
            GlassButton(
                onClick = { menu = true },
                containerColor = scheme.surfaceContainerLow,
                contentColor = scheme.onSurface,
            ) { Icon(Icons.Rounded.MoreVert, contentDescription = "More options") }
            GlassDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (ThemeSettings.dark) "Light theme" else "Dark theme") },
                    onClick = { ThemeSettings.dark = !ThemeSettings.dark; menu = false },
                )
                DropdownMenuItem(
                    text = { Text("Next color") },
                    onClick = { ThemeSettings.nextSeed(); menu = false },
                )
                DropdownMenuItem(text = { Text("Share this chat") }, onClick = { menu = false })
                DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false })
            }
        }
    }
}

@Composable
private fun GlassScope.Composer(onAdd: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 12.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        @Composable
        fun button(
            icon: ImageVector,
            label: String,
            wave: GlassWave,
            container: Color,
            content: Color,
            onClick: () -> Unit = {},
        ) = GlassButton(onClick = onClick, containerColor = container, contentColor = content, wave = wave) {
            Icon(icon, contentDescription = label)
        }
        button(Icons.Rounded.Add, "Add", GlassWaves.Clover.copy(angle = 45f), scheme.tertiaryContainer, scheme.onTertiaryContainer, onAdd)
        Pill("Ask anything", Modifier.weight(1f))
        button(Icons.Rounded.Lightbulb, "Think longer", GlassWaves.Puffy, scheme.primaryContainer, scheme.onPrimaryContainer)
        button(Icons.AutoMirrored.Rounded.Send, "Send", GlassWaves.Cookie.copy(angle = 45f), scheme.primary, scheme.onPrimary)
    }
}

@Composable
private fun GlassScope.Pill(text: String, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(48.dp)
            .glass(
                cornerRadius = 24.dp,
                tint = rememberGlassTint(scheme.surfaceContainerLow, scheme.onSurface, GLASS_TEXT_CONTRAST),
                appearance = GlassAppearance().sizedFor(48.dp),
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, color = scheme.onSurface, style = MaterialTheme.typography.titleMedium)
    }
}
