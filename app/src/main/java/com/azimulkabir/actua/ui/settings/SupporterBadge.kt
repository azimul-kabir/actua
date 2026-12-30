package com.azimulkabir.actua.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.billing.SupportPurchaseState
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.theme.DecorativeShape
import com.azimulkabir.actua.ui.theme.Spacing

/** The looks of the Supporter badge. Every price offers the same ones. [key] is stored, so it must not change. */
enum class SupporterBadgeDesign(val key: String, @param:StringRes val label: Int, internal val icon: ImageVector) {
    Heart("heart", R.string.settings_badge_heart, Icons.Filled.Favorite),
    Star("star", R.string.settings_badge_star, Icons.Filled.Star),
    Rosette("rosette", R.string.settings_badge_rosette, Icons.Filled.WorkspacePremium),
    Leaf("leaf", R.string.settings_badge_leaf, Icons.Filled.Spa),
    ;

    /** The badge's shape and the icon on it, a pair the theme keeps readable. */
    internal fun colors(scheme: ColorScheme): Pair<Color, Color> = when (this) {
        Heart -> scheme.primaryContainer to scheme.onPrimaryContainer
        Star -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        Rosette -> scheme.primary to scheme.onPrimary
        Leaf -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }

    companion object {
        fun fromKey(key: String?): SupporterBadgeDesign = entries.firstOrNull { it.key == key } ?: Heart
    }
}

/** The badge itself. It has no description of its own: the text or button around it says what it is. */
@Composable
internal fun SupporterBadge(design: SupporterBadgeDesign, size: Dp, modifier: Modifier = Modifier) {
    val (shape, icon) = design.colors(MaterialTheme.colorScheme)
    Box(
        modifier.size(size).background(
            shape,
            when (design) {
                SupporterBadgeDesign.Heart -> CircleShape
                SupporterBadgeDesign.Star -> DecorativeShape.BadgeStar.toShape()
                SupporterBadgeDesign.Rosette -> DecorativeShape.BadgeRosette.toShape()
                SupporterBadgeDesign.Leaf -> DecorativeShape.BadgeLeaf.toShape()
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(design.icon, contentDescription = null, tint = icon, modifier = Modifier.size(size * 0.46f))
    }
}

/**
 * The badge on the Support Actua page: a supporter's own, with the year Google Play gives for their earliest purchase
 * and the designs to choose from. Everyone else sees the designs locked.
 */
@Composable
internal fun SupporterBadgeCard(state: SupportPurchaseState, thanks: String) {
    val context = LocalContext.current
    val preferences = remember { DisplayPreferences(context) }
    var stored by remember { mutableStateOf(SupporterBadgeDesign.fromKey(preferences.supporterBadge)) }
    val isSupporter = state.isSupporter
    ActuaSectionCard {
        if (isSupporter || state.showThanks) {
            Row(
                Modifier.fillMaxWidth().padding(Spacing.lg).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                SupporterBadge(stored, 64.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_supporter_badge), style = MaterialTheme.typography.titleMedium)
                    state.supporterSinceYear()?.let { year ->
                        // As text, so no language groups its digits like an amount.
                        Text(
                            stringResource(R.string.settings_supporter_since, year.toString()),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        thanks,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_badge_design), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            if (!isSupporter) {
                Text(
                    stringResource(R.string.settings_supporter_extras_marker),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.md, vertical = Spacing.sm).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            SupporterBadgeDesign.entries.forEach { design ->
                val label = stringResource(design.label)
                val selected = isSupporter && design == stored
                Box(
                    Modifier
                        .selectable(selected = selected, enabled = isSupporter, role = Role.RadioButton) {
                            stored = design
                            preferences.supporterBadge = design.key
                        }
                        .semantics { contentDescription = label }
                        .then(
                            if (selected) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), CircleShape)
                            else Modifier,
                        )
                        .padding(Spacing.sm),
                ) { SupporterBadge(design, 48.dp, Modifier.alpha(if (isSupporter) 1f else 0.7f)) }
            }
        }
    }
}
