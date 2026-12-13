package dev.supergooey.liquidklass.scenes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassHorizontalFloatingToolbar
import dev.supergooey.liquidklass.glass.GlassScope

/** The sample toolbars' buttons. Home toggles the FAB, the rest do nothing. */
@Composable
internal fun SampleToolbarButtons(onHomeClick: () -> Unit) {
    IconButton(onClick = onHomeClick) {
        Icon(painter = painterResource(R.drawable.ic_home), contentDescription = "Home")
    }
    IconButton(onClick = {}) {
        Icon(painter = painterResource(R.drawable.ic_person), contentDescription = "Profile")
    }
    IconButton(onClick = {}) {
        Icon(painter = painterResource(R.drawable.ic_search), contentDescription = "Search")
    }
    IconButton(onClick = {}) {
        Icon(painter = painterResource(R.drawable.ic_chat), contentDescription = "Chat")
    }
}

/** How far a scroll has to go in one direction before the FAB reacts, in px. */
private const val ScrollToggleThreshold = 24f

/**
 * The glass floating toolbar on its own, bottom-center over the scrolling
 * image grid, the way an app would use it. Scrolling down tucks the FAB into
 * the pill and scrolling up brings it back out, like M3's exit-on-scroll
 * toolbars. Tapping Home toggles it too.
 */
@Composable
fun FloatingToolbarScene() {
    var showFab by remember { mutableStateOf(true) }

    // Accumulates scroll in one direction and flips the FAB once it's past
    // the threshold, so small jitters don't toggle it back and forth.
    val scrollConnection = remember {
        object : NestedScrollConnection {
            var travel = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                travel = if (travel * dy < 0f) dy else travel + dy
                if (travel < -ScrollToggleThreshold) showFab = false
                if (travel > ScrollToggleThreshold) showFab = true
                return Offset.Zero
            }
        }
    }

    GlassScope(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollConnection),
        ) {
            ImageGrid()

            GlassHorizontalFloatingToolbar(
                showFab = showFab,
                onFabClick = {},
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp),
            ) {
                SampleToolbarButtons(onHomeClick = { showFab = !showFab })
            }
        }
    }
}
