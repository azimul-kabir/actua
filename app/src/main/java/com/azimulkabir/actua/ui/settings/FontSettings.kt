package com.azimulkabir.actua.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.theme.AmountStyles
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.ui.theme.LookTrial
import com.azimulkabir.actua.ui.theme.LookTrials
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.layoutAwareShape

/** The same digits and separators in every tile, with the currency symbols each font may or may not have. */
private const val SAMPLE_AMOUNTS = "$1,234.56   €987.60   ৳4,500"
private const val SAMPLE_DIGITS = "0123456789   £ ¥ ₹"

/** The page that chooses the app's font. Each one is shown in itself; a locked one can be tried across the app. */
@Composable
internal fun FontSettings(
    isSupporter: Boolean,
    useDynamicColor: Boolean,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember { DisplayPreferences(context) }
    var font by remember { mutableStateOf(preferences.appFont) }
    val trial by LookTrial.state.collectAsState()
    val trying = (trial as? LookTrials.State.Running)?.choice
    val shown = trying?.font ?: if (isSupporter) font else AppFont.System
    Column(
        modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            AppFont.entries.forEach { option ->
                val locked = !isSupporter && option != AppFont.System
                FontTile(
                    font = option,
                    selected = option == shown,
                    locked = locked,
                    onTry = { LookTrial.start((trying ?: LookChoice(materialYou = useDynamicColor)).copy(font = option)) },
                    onClick = {
                        if (locked) {
                            onOpenSupport()
                        } else {
                            LookTrial.stop()
                            // The system font is free, so a lapsed supporter's own pick stays for when support returns.
                            if (isSupporter) {
                                font = option
                                preferences.appFont = option
                            }
                        }
                    },
                )
            }
        }
        Text(
            stringResource(R.string.settings_font_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}

@Composable
private fun FontTile(font: AppFont, selected: Boolean, locked: Boolean, onTry: () -> Unit, onClick: () -> Unit) {
    val label = appFontLabel(font)
    val type = font.typography(DesignStyle.Classic)
    Surface(
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = layoutAwareShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Text(label, style = type.titleMedium, modifier = Modifier.weight(1f))
                if (locked) {
                    Text(
                        stringResource(R.string.settings_supporter_extras_marker),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            // Only there to be looked at, so a screen reader hears the font's name alone.
            Column(Modifier.clearAndSetSemantics {}) {
                Sample(SAMPLE_AMOUNTS, font.styled(AmountStyles.rowAmount))
                Sample(SAMPLE_DIGITS, type.bodyMedium)
                Sample(stringResource(R.string.settings_font_sample), type.bodyMedium.copy(fontWeight = FontWeight.Normal))
            }
            if (locked) TryLookButton(label, trying = selected, color = MaterialTheme.colorScheme.primary, onTry = onTry)
        }
    }
}

@Composable
private fun Sample(text: String, style: TextStyle) {
    Text(text, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun appFontLabel(font: AppFont): String = stringResource(
    when (font) {
        AppFont.System -> R.string.settings_font_system
        AppFont.Rounded -> R.string.settings_font_rounded
        AppFont.Serif -> R.string.settings_font_serif
        AppFont.ClearDigits -> R.string.settings_font_clear_digits
    },
)
