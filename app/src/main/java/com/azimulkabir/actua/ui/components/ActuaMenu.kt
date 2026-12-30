package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.menuChevronRotation

/*
 * Material's menu and menu row, imported under their usual names like the buttons in ActuaButtons.kt. In Classic
 * each one is exactly Material's.
 */

/** In Expressive the menu is rounder and its rows have corners of their own, set in from its edge. */
@Composable
fun ActuaDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    containerColor: Color? = null,
    shadowElevation: Dp = MenuDefaults.ShadowElevation,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val expressive = isExpressive()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = if (expressive) modifier.padding(horizontal = Spacing.xs) else modifier,
        shape = if (expressive) MenuDefaults.standaloneGroupShape else shape ?: MenuDefaults.shape,
        containerColor = containerColor
            ?: if (expressive) MenuDefaults.groupStandardContainerColor else MenuDefaults.containerColor,
        shadowElevation = shadowElevation,
        border = border,
        content = content,
    )
}

/**
 * Give [selected] where the menu picks one of several values. In Expressive the chosen row then fills in, changes
 * shape and shows a check mark in place of both icons; Classic shows only the icons it is given.
 */
@Composable
fun ActuaDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues? = null,
    selected: Boolean? = null,
) {
    when {
        !isExpressive() -> DropdownMenuItem(
            text = text,
            onClick = onClick,
            modifier = modifier,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            enabled = enabled,
            contentPadding = contentPadding ?: MenuDefaults.DropdownMenuItemContentPadding,
        )
        selected != null -> SelectableDropdownMenuItem(
            selected = selected,
            onClick = onClick,
            text = text,
            shapes = MenuDefaults.itemShapes(),
            modifier = modifier,
            selectedLeadingIcon = { Icon(Icons.Outlined.Check, contentDescription = null) },
            enabled = enabled,
            contentPadding = contentPadding ?: MenuDefaults.DropdownMenuSelectableItemContentPadding,
        )
        else -> DropdownMenuItem(
            onClick = onClick,
            text = if (trailingIcon == null) text else ({ TextWithTrailing(text, trailingIcon, enabled) }),
            shape = MenuDefaults.standaloneItemShape,
            modifier = modifier,
            leadingIcon = leadingIcon,
            enabled = enabled,
            contentPadding = contentPadding ?: MenuDefaults.DropdownMenuSelectableItemContentPadding,
        )
    }
}

/**
 * Material's Expressive menu row gives the text all the width it asks for, so a long label pushes [trailing] over the
 * menu's edge. Here [trailing] keeps its size and the label wraps.
 */
@Composable
private fun TextWithTrailing(text: @Composable () -> Unit, trailing: @Composable () -> Unit, enabled: Boolean) {
    val colors = MenuDefaults.itemColors()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).padding(end = Spacing.md)) { text() }
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) colors.trailingIconColor else colors.disabledTrailingIconColor,
            content = trailing,
        )
    }
}

/**
 * A toolbar dropdown in the style of the Budget menu: a raised colour, an outline and a shadow so it
 * stands apart from the list behind it. Shared by the Budget and Accounts menus.
 */
@Composable
internal fun ActuaRaisedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ActuaDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 8.dp,
        border = if (isExpressive()) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

/** The groups of rows in an [ActuaGroupedDropdownMenu], from top to bottom. */
internal class MenuGroups {
    internal val all = mutableListOf<@Composable ColumnScope.() -> Unit>()

    fun group(content: @Composable ColumnScope.() -> Unit) { all += content }
}

/**
 * A menu whose rows fall into [groups]. Classic draws a line between them. In Expressive each group is a rounded block
 * of its own with a small gap to the next, and [classicShape] and [classicBorder] don't apply.
 */
@Composable
internal fun ActuaGroupedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    classicShape: Shape? = null,
    containerColor: Color? = null,
    shadowElevation: Dp = MenuDefaults.ShadowElevation,
    classicBorder: BorderStroke? = null,
    groups: MenuGroups.() -> Unit,
) {
    val all = MenuGroups().apply(groups).all
    if (!isExpressive()) {
        ActuaDropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = classicShape,
            containerColor = containerColor,
            shadowElevation = shadowElevation,
            border = classicBorder,
        ) {
            all.forEachIndexed { index, group ->
                if (index > 0) HorizontalDivider()
                group()
            }
        }
        return
    }
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        // Unlike a plain menu, this one doesn't scroll by itself. The padding keeps the shadows inside the scrolled area.
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = Spacing.sm),
    ) {
        all.forEachIndexed { index, group ->
            if (index > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index, all.size),
                containerColor = containerColor ?: MenuDefaults.groupStandardContainerColor,
                shadowElevation = shadowElevation,
                contentPadding = PaddingValues(Spacing.xs),
                content = group,
            )
        }
    }
}

/** [ActuaRaisedDropdownMenu] with its rows in [groups]. */
@Composable
internal fun ActuaRaisedGroupedMenu(expanded: Boolean, onDismissRequest: () -> Unit, groups: MenuGroups.() -> Unit) {
    ActuaGroupedDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 8.dp,
        classicBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        groups = groups,
    )
}

/** A row that folds a group of items away; announced as expandable, with its state, by TalkBack. */
@Composable
internal fun ActuaExpandableMenuItem(label: String, icon: ImageVector, expanded: Boolean, onToggle: () -> Unit) {
    val rotation by menuChevronRotation(expanded)
    ActuaDropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(rotation)) },
        onClick = onToggle,
        modifier = Modifier.semantics {
            if (expanded) collapse { onToggle(); true } else expand { onToggle(); true }
        },
    )
}

/** A menu row with a leading icon; [indented] rows sit under an [ActuaExpandableMenuItem]. */
@Composable
internal fun ActuaMenuItem(label: String, icon: ImageVector, indented: Boolean = false, onClick: () -> Unit) {
    ActuaDropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        contentPadding = if (indented) PaddingValues(start = Spacing.xl, end = Spacing.md) else null,
    )
}
