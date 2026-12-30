package com.azimulkabir.actua.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.LookParts
import com.azimulkabir.actua.data.preferences.SavedLook
import com.azimulkabir.actua.data.preferences.SavedLooks
import com.azimulkabir.actua.data.preferences.shownFor
import com.azimulkabir.actua.ui.components.ActuaAlertDialog
import com.azimulkabir.actua.ui.components.ActuaButton
import com.azimulkabir.actua.ui.components.ActuaDropdownMenu
import com.azimulkabir.actua.ui.components.ActuaDropdownMenuItem
import com.azimulkabir.actua.ui.components.ActuaTonalButton
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.headerArt
import com.azimulkabir.actua.ui.theme.layoutAwareShape
import com.azimulkabir.actua.widget.WidgetStyle
import com.azimulkabir.actua.widget.WidgetStyles

private const val SAMPLE_CENTS = 123_456L

/** The dialog that is open on the Saved looks page. */
private sealed interface LookDialog {
    data object Save : LookDialog
    data class Rename(val look: SavedLook) : LookDialog
    data class Delete(val look: SavedLook) : LookDialog
}

/** The page that saves the current look under a name and switches between saved ones. */
@Composable
internal fun SavedLooksSettings(isSupporter: Boolean, onOpenSupport: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val saved = remember { SavedLooks(context) }
    var looks by remember { mutableStateOf(saved.all()) }
    var current by remember { mutableStateOf(saved.current()) }
    var dialog by remember { mutableStateOf<LookDialog?>(null) }
    fun change(action: SavedLooks.() -> Unit) {
        saved.action()
        looks = saved.all()
        current = saved.current()
        dialog = null
    }
    SavedLooksContent(
        looks = looks,
        // What a supporter chose isn't on during a lapse, so then the page shows Actua as it looks to everyone.
        current = if (isSupporter) current else LookParts(LookChoice(materialYou = current.choice.materialYou), current.appIcon.shownFor(isSupporter = false)),
        isSupporter = isSupporter,
        onSave = { if (isSupporter) dialog = LookDialog.Save else onOpenSupport() },
        onApply = { look -> if (isSupporter) change { apply(look) } else onOpenSupport() },
        onRename = { dialog = LookDialog.Rename(it) },
        onReplace = { look -> change { replaceWithCurrent(look.id) } },
        onDelete = { dialog = LookDialog.Delete(it) },
        modifier = modifier,
    )
    when (val open = dialog) {
        null -> Unit
        LookDialog.Save -> LookNameDialog(
            stringResource(R.string.saved_looks_save), initial = "", onDismiss = { dialog = null },
        ) { name -> change { save(name) } }
        is LookDialog.Rename -> LookNameDialog(
            stringResource(R.string.saved_looks_rename), initial = open.look.name, onDismiss = { dialog = null },
        ) { name -> change { rename(open.look.id, name) } }
        is LookDialog.Delete -> ActuaAlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.saved_looks_delete_title, open.look.name)) },
            text = { Text(stringResource(R.string.saved_looks_delete_text)) },
            confirmButton = { TextButton(onClick = { change { delete(open.look.id) } }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
internal fun SavedLooksContent(
    looks: List<SavedLook>,
    current: LookParts,
    isSupporter: Boolean,
    onSave: () -> Unit,
    onApply: (SavedLook) -> Unit,
    onRename: (SavedLook) -> Unit,
    onReplace: (SavedLook) -> Unit,
    onDelete: (SavedLook) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        LookCard(current, selected = false) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.saved_looks_current), style = MaterialTheme.typography.bodyLarge)
                if (!isSupporter) LockedMarker()
            }
            ActuaButton(onClick = onSave) { Text(stringResource(R.string.save)) }
        }
        Text(
            stringResource(R.string.saved_looks_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
        val android12 = WidgetStyles.accentTintedAvailable()
        looks.forEach { look ->
            val parts = look.parts.availableOn(android12)
            val inUse = isSupporter && parts.looksLike(current)
            LookCard(parts, selected = inUse) {
                Column(Modifier.weight(1f)) {
                    Text(look.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (inUse) {
                        Text(
                            stringResource(R.string.saved_looks_in_use),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (!isSupporter) LockedMarker()
                }
                if (!inUse) {
                    ActuaTonalButton(onClick = { onApply(look) }) { Text(stringResource(R.string.saved_looks_apply)) }
                }
                LookMenu(look, canReplace = isSupporter && !inUse, onRename, onReplace, onDelete)
            }
        }
    }
}

@Composable
private fun LookMenu(
    look: SavedLook,
    canReplace: Boolean,
    onRename: (SavedLook) -> Unit,
    onReplace: (SavedLook) -> Unit,
    onDelete: (SavedLook) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.saved_looks_options, look.name))
        }
        ActuaDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ActuaDropdownMenuItem(
                text = { Text(stringResource(R.string.saved_looks_rename)) },
                onClick = { open = false; onRename(look) },
            )
            if (canReplace) {
                ActuaDropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_looks_replace)) },
                    onClick = { open = false; onReplace(look) },
                )
            }
            ActuaDropdownMenuItem(
                text = { Text(stringResource(R.string.delete)) },
                onClick = { open = false; onDelete(look) },
            )
        }
    }
}

@Composable
private fun LockedMarker() {
    Text(
        stringResource(R.string.settings_supporter_extras_marker),
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun LookNameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    ActuaAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(SavedLooks.MAX_NAME_LENGTH) },
                label = { Text(stringResource(R.string.saved_looks_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LookCard(parts: LookParts, selected: Boolean, actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val shape = layoutAwareShape(24.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column {
            LookPreview(parts)
            Row(
                Modifier.padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                content = actions,
            )
        }
    }
}

/** The look in small: its icon, Home's main card in its colors and font, and a widget. Decoration to a screen reader. */
@Composable
private fun LookPreview(parts: LookParts) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = lookColors(parts.choice, dark)
    val small = layoutAwareShape(16.dp)
    val amount = MaterialTheme.typography.titleLarge.let { style ->
        if (parts.choice.font == AppFont.System) style.copy(fontFamily = FontFamily.Default) else parts.choice.font.styled(style)
    }
    Row(
        Modifier.fillMaxWidth().background(colors.background).padding(Spacing.md).clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        AppIconPreview(parts.appIcon, Modifier.size(48.dp))
        Box(
            Modifier.weight(1f).heightIn(min = 64.dp).clip(small).background(colors.primaryContainer)
                .headerArt(parts.headerArt, colors.primaryContainer, colors.onPrimaryContainer, colors.primary)
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(formatMoneyCents(SAMPLE_CENTS, hideDecimalPlaces = false, respectBalanceVisibility = false), style = amount, color = colors.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Gradient accent always starts from the light scheme's primary, in both device themes.
        WidgetSample(parts, lookColors(parts.choice, dark && parts.widget.style != WidgetStyle.GradientAccent), dark)
    }
}

/** A widget as three bars, since the real one takes its colors from the look that is on, not from [parts]. */
@Composable
private fun WidgetSample(parts: LookParts, colors: ColorScheme, dark: Boolean) {
    val style = remember(parts, colors, dark) {
        parts.widget.style.colors(dark, colors, parts.choice.appLook().theme?.statusColors(dark))
    }
    val background = style?.let { Color(it.background) } ?: colorResource(R.color.widget_background)
    val text = style?.let { Color(it.onBackground) } ?: colorResource(R.color.widget_on_background)
    val accent = style?.let { Color(it.primary) } ?: colorResource(R.color.widget_primary)
    val bar = layoutAwareShape(4.dp)
    Column(
        Modifier.size(64.dp).clip(layoutAwareShape(12.dp)).background(background).padding(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically),
    ) {
        Box(Modifier.width(28.dp).heightIn(min = 6.dp).clip(bar).background(text))
        Box(Modifier.fillMaxWidth().heightIn(min = 10.dp).clip(bar).background(accent))
        Box(Modifier.width(36.dp).heightIn(min = 6.dp).clip(bar).background(text))
    }
}

@Composable
private fun lookColors(choice: LookChoice, dark: Boolean): ColorScheme {
    val context = LocalContext.current
    return if (choice.materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        remember(choice, dark) { choice.appLook().colorScheme(dark) }
    }
}
