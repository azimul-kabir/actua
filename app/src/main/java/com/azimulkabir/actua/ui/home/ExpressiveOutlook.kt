package com.azimulkabir.actua.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.insights.CategoryWarning
import com.azimulkabir.actua.data.insights.MonthOutlook
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaProgressBar
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.RollingAmountText
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.PillShape
import com.azimulkabir.actua.ui.theme.SharpCorner
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.success
import com.azimulkabir.actua.ui.theme.tileShape
import com.azimulkabir.actua.ui.theme.warning
import java.time.format.DateTimeFormatter

private const val MAX_WARNINGS = 3
private val BarHeight = 10.dp
private val MarkerWidth = 3.dp
private val MarkerHeight = 18.dp

/** What the everyday categories allow for each day left in the month. */
@Composable
internal fun SafeToSpendCard(outlook: MonthOutlook, hideDecimals: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = tileShape(SharpCorner.TopStart)
    Surface(
        Modifier.padding(horizontal = Spacing.screenHorizontal).fillMaxWidth().clip(shape)
            .clickable(onClickLabel = stringResource(R.string.home_open_budget), onClick = onClick).testTag("safeToSpendCard"),
        shape = shape,
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(R.string.home_safe_to_spend), style = MaterialTheme.typography.labelLarge)
            if (outlook.everydayCount == 0) {
                Text(stringResource(R.string.home_safe_to_spend_empty), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            RollingAmountText(
                formatMoneyCents(outlook.safePerDayCents, hideDecimals),
                color = colors.onTertiaryContainer,
                style = MaterialTheme.typography.headlineLargeEmphasized,
            )
            Text(
                pluralStringResource(R.plurals.home_safe_to_spend_days, outlook.daysLeft, outlook.daysLeft),
                style = MaterialTheme.typography.titleSmallEmphasized,
            )
            Text(
                stringResource(R.string.home_safe_to_spend_detail, formatMoneyCents(outlook.everydayLeftCents, hideDecimals)),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** The categories that won't last the month, each with a mark for today on its bar. */
@Composable
internal fun NeedsALookCard(
    outlook: MonthOutlook,
    hideDecimals: Boolean,
    onViewBudgetClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
) {
    val shown = outlook.warnings.take(MAX_WARNINGS)
    ActuaSectionCard {
        shown.forEach { warning ->
            WarningRow(warning, outlook.dayOfMonth.toFloat() / outlook.daysInMonth, hideDecimals) {
                onCategoryClick(warning.line.categoryId)
            }
            ActuaCardDivider(inset = Spacing.lg)
        }
        val more = outlook.warnings.size - shown.size
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onViewBudgetClick)
                .padding(horizontal = Spacing.lg, vertical = Spacing.md).testTag("needsALookSummary"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (more == 0) {
                Icon(Icons.Outlined.CheckCircle, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.success)
                Spacer(Modifier.width(Spacing.sm))
            }
            Text(
                when {
                    more > 0 -> pluralStringResource(R.plurals.home_needs_a_look_more, more, more)
                    outlook.onTrackCount == 0 && shown.isEmpty() -> stringResource(R.string.home_needs_a_look_empty)
                    else -> pluralStringResource(R.plurals.home_needs_a_look_on_track, outlook.onTrackCount, outlook.onTrackCount)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WarningRow(warning: CategoryWarning, today: Float, hideDecimals: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val line = warning.line
    val locale = LocalConfiguration.current.locales[0]
    val dates = remember(locale) {
        DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val (container, content) =
        if (line.isOver) colors.errorContainer to colors.onErrorContainer
        else colors.secondaryContainer to colors.onSecondaryContainer
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md).testTag("needsALookRow"),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                line.name, Modifier.weight(1f).padding(end = Spacing.sm),
                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(
                    R.string.home_spent_of, formatMoneyCents(line.spentCents, hideDecimals),
                    formatMoneyCents(line.fundsCents.coerceAtLeast(0), hideDecimals),
                ),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1,
            )
        }
        PaceBar(
            spent = if (line.fundsCents > 0) (line.spentCents.toFloat() / line.fundsCents).coerceIn(0f, 1f) else 1f,
            today = today,
            color = if (line.isOver) colors.error else colors.warning,
        )
        Surface(shape = PillShape, color = container, contentColor = content) {
            Text(
                when {
                    warning.isUsedUp -> stringResource(R.string.home_all_spent)
                    warning.runsOut != null -> stringResource(R.string.home_runs_out, warning.runsOut.format(dates))
                    else -> stringResource(R.string.home_over_by, formatMoneyCents(-line.availableCents, hideDecimals))
                },
                Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** How much of the money is [spent], with a mark where the month is [today]. The text beside it says the same. */
@Composable
private fun PaceBar(spent: Float, today: Float, color: Color) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(MarkerHeight), contentAlignment = Alignment.CenterStart) {
        ActuaProgressBar(
            progress = spent, color = color, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth().height(BarHeight),
        )
        Box(
            Modifier.offset(x = (maxWidth - MarkerWidth) * today).size(MarkerWidth, MarkerHeight)
                .background(MaterialTheme.colorScheme.onSurface, PillShape),
        )
    }
}
