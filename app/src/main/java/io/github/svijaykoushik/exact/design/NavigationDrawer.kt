package io.github.svijaykoushik.exact.design

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.exact.shell.AppMode
import io.github.svijaykoushik.exact.sounds.KeySounds
import com.even.designsystem.theme.EvenTheme
import kotlinx.coroutines.launch

/** The display name of a mode, as shown in the top bar and the drawer. */
@Composable
internal fun AppMode.label(): String = stringResource(
    when (this) {
        AppMode.Standard -> R.string.mode_standard
        AppMode.Scientific -> R.string.mode_scientific
        AppMode.Programmer -> R.string.mode_programmer
        AppMode.Converter -> R.string.mode_converter
    },
)

/**
 * The left modal drawer around [content]: Standard, Scientific and Programmer under a Calculator heading, Converter under its
 * own heading, the key sound choices, and the open-source licenses below a divider. It never docks, whatever the window width (as in upstream), and
 * can be opened only by the menu button; a swipe or the scrim closes it. Picking a mode or the licenses closes it.
 */
@Composable
internal fun CalcNavigationDrawer(
    mode: AppMode,
    onMode: (AppMode) -> Unit,
    keySounds: KeySounds,
    onKeySounds: (KeySounds) -> Unit,
    onOpenLicenses: () -> Unit,
    drawerState: DrawerState,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
    val ink = EvenTheme.colors.ink
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedContainerColor = Color.Transparent,
        unselectedTextColor = ink,
    )
    val pick: (() -> Unit) -> Unit = { action -> scope.launch { drawerState.close() }; action() }
    ModalNavigationDrawer(
        drawerState = drawerState,
        // the drawer opens by the menu button only: an edge swipe would fight the function-group swipe and the sheets
        gesturesEnabled = drawerState.isOpen,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f),
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = EvenTheme.colors.card, drawerContentColor = ink) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    DrawerHeading(stringResource(R.string.drawer_group_calculator))
                    listOf(AppMode.Standard, AppMode.Scientific, AppMode.Programmer).forEach { DrawerMode(it, mode, itemColors, onMode, pick) }
                    DrawerHeading(stringResource(R.string.drawer_group_converter))
                    DrawerMode(AppMode.Converter, mode, itemColors, onMode, pick)
                    DrawerHeading(stringResource(R.string.drawer_group_key_sounds))
                    // the drawer stays open, so that the new choice is seen
                    KeySounds.entries.forEach { choice ->
                        NavigationDrawerItem(
                            label = { Text(choice.label()) },
                            selected = choice == keySounds,
                            onClick = { onKeySounds(choice) },
                            modifier = Modifier.testTag("sounds-${choice.name.lowercase()}"),
                            colors = itemColors,
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = EvenTheme.colors.outline)
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.menu_licenses)) },
                        selected = false,
                        onClick = { pick(onOpenLicenses) },
                        modifier = Modifier.testTag("drawer-licenses"),
                        colors = itemColors,
                    )
                }
            }
        },
        content = content,
    )
}

@Composable
private fun KeySounds.label(): String = stringResource(
    when (this) {
        KeySounds.Off -> R.string.key_sounds_off
        KeySounds.Beep -> R.string.key_sounds_beep
        KeySounds.Music -> R.string.key_sounds_music
    },
)

@Composable
private fun DrawerHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = EvenTheme.colors.inkMuted,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
    )
}

@Composable
private fun DrawerMode(
    m: AppMode,
    current: AppMode,
    colors: androidx.compose.material3.NavigationDrawerItemColors,
    onMode: (AppMode) -> Unit,
    pick: (() -> Unit) -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(m.label()) },
        selected = m == current,
        onClick = { pick { onMode(m) } },
        modifier = Modifier.testTag("mode-${m.name.lowercase()}"),
        colors = colors,
    )
}
