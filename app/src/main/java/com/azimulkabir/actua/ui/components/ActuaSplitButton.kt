package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.azimulkabir.actua.ui.theme.Sizes
import com.azimulkabir.actua.ui.theme.chevronRotation

/**
 * A page's main button with its less common variants in a menu at the end, for the Expressive design. [menuLabel] is
 * what the arrow is called to a screen reader. [menu] gets a function that closes it.
 */
@Composable
internal fun ActuaSplitButton(
    onClick: () -> Unit,
    menuLabel: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Whether the menu opens above the button, as it does for a button at the bottom of the screen. */
    opensUp: Boolean = false,
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    // The arrow points to where the menu opens, and turns over while it is open.
    val chevron by chevronRotation(
        menuOpen,
        collapsedDegrees = if (opensUp) 180f else 0f,
        expandedDegrees = if (opensUp) 0f else 180f,
    )
    val height = Sizes.primaryButtonHeight
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing)) {
        SplitButtonDefaults.LeadingButton(
            onClick = onClick,
            modifier = Modifier.weight(1f).height(height),
            enabled = enabled,
            shapes = SplitButtonDefaults.leadingButtonShapesFor(height),
            contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height),
            content = content,
        )
        Box {
            SplitButtonDefaults.TrailingButton(
                checked = menuOpen,
                onCheckedChange = { menuOpen = it },
                modifier = Modifier.height(height).semantics { contentDescription = menuLabel },
                enabled = enabled,
                shapes = SplitButtonDefaults.trailingButtonShapesFor(height),
                contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(height),
            ) {
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.rotate(chevron))
            }
            ActuaDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) { menu { menuOpen = false } }
        }
    }
}
