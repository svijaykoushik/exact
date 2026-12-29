package io.github.svijaykoushik.exact

import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick

/** Opens the navigation drawer with the menu button. */
internal fun openDrawer(rule: SemanticsNodeInteractionsProvider) {
    rule.onNodeWithTag("menu").performClick()
}

/** Switches mode the way a user does: open the drawer, then pick the mode (`standard`, `scientific`, `programmer`, `converter`). */
internal fun pickMode(rule: SemanticsNodeInteractionsProvider, mode: String) {
    openDrawer(rule)
    rule.onNodeWithTag("mode-$mode").performClick()
}
