package com.azimulkabir.actua.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.AmountTypography
import com.azimulkabir.actua.ui.theme.HeaderArt
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.headerArt
import com.azimulkabir.actua.ui.theme.layoutAwareShape

private const val SAMPLE_CENTS = 123_456L

/** The page that chooses the background of Home's main card. Everyone sees the previews; the plain card is free. */
@Composable
internal fun HeaderArtSettings(isSupporter: Boolean, onOpenSupport: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember { DisplayPreferences(context) }
    var stored by remember { mutableStateOf(preferences.headerArt) }
    val shown = if (isSupporter) stored else HeaderArt.Plain
    Column(
        modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            HeaderArt.entries.forEach { art ->
                val locked = !isSupporter && art != HeaderArt.Plain
                HeaderArtTile(art, selected = art == shown, locked = locked) {
                    if (locked) {
                        onOpenSupport()
                    } else if (isSupporter) {
                        stored = art
                        preferences.headerArt = art
                    }
                }
            }
        }
        Text(
            stringResource(R.string.settings_home_card_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}

@Composable
private fun HeaderArtTile(art: HeaderArt, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = layoutAwareShape(24.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = colors.surfaceContainer,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Column {
            Surface(shape = shape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 104.dp)
                        .headerArt(art, colors.primaryContainer, colors.onPrimaryContainer, colors.primary)
                        .padding(Spacing.lg)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.CenterStart,
                ) { Text(formatMoneyCents(SAMPLE_CENTS, hideDecimalPlaces = false, respectBalanceVisibility = false), style = AmountTypography.headlineAmount) }
            }
            Row(
                Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                }
                Text(stringResource(headerArtLabelRes(art)), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                if (locked) {
                    Text(
                        stringResource(R.string.settings_supporter_extras_marker),
                        style = MaterialTheme.typography.labelMedium, color = colors.primary,
                    )
                }
            }
        }
    }
}

internal fun headerArtLabelRes(art: HeaderArt): Int = when (art) {
    HeaderArt.Plain -> R.string.settings_home_card_plain
    HeaderArt.Waves -> R.string.settings_home_card_waves
    HeaderArt.Dots -> R.string.settings_home_card_dots
    HeaderArt.Circles -> R.string.settings_home_card_circles
    HeaderArt.Gradient -> R.string.settings_home_card_gradient
}
