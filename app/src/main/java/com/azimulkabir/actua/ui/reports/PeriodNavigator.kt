package com.azimulkabir.actua.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.reports.DashboardPeriod
import com.azimulkabir.actua.ui.components.ActuaAlertDialog as AlertDialog
import com.azimulkabir.actua.ui.components.ActuaChoiceGroup
import com.azimulkabir.actua.ui.components.ActuaFilterChip as FilterChip
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import com.azimulkabir.actua.ui.components.MonthGrid
import com.azimulkabir.actua.ui.components.MonthSwitcher
import com.azimulkabir.actua.ui.components.monthPickerUnderline
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.isExpressive
import java.time.YearMonth
import java.time.format.TextStyle

/** What the arrows of a [PeriodNavigator] move by, as TalkBack reads them. */
internal enum class PeriodUnit(val previous: Int, val next: Int) {
    MONTH(R.string.budget_previous_month, R.string.budget_next_month),
    THREE_MONTHS(R.string.reports_previous_period, R.string.reports_next_period),
    YEAR(R.string.budget_previous_year, R.string.budget_next_year),
}

/** The shown period between arrows to the one before and after; tapping it opens a picker. */
@Composable
internal fun PeriodNavigator(
    label: String,
    unit: PeriodUnit,
    isCurrent: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "dashboardPeriod",
) {
    if (isExpressive()) {
        MonthSwitcher(
            label = label,
            previousLabel = stringResource(unit.previous),
            nextLabel = stringResource(unit.next),
            pickerLabel = stringResource(R.string.reports_choose_period),
            onPrevious = onPrevious,
            onNext = onNext,
            onOpenPicker = onOpenPicker,
            tag = tag,
            modifier = modifier.testTag("${tag}Navigator"),
            nextEnabled = !isCurrent,
        )
        return
    }
    Row(
        modifier.testTag("${tag}Navigator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.testTag("${tag}Previous")) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(unit.previous))
        }
        TextButton(
            onClick = onOpenPicker,
            modifier = Modifier.weight(1f, fill = false).testTag("${tag}Picker"),
            contentPadding = PaddingValues(horizontal = Spacing.xs),
        ) {
            Text(
                label,
                modifier = Modifier.monthPickerUnderline(MaterialTheme.colorScheme.onSurface),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        IconButton(onClick = onNext, enabled = !isCurrent, modifier = Modifier.testTag("${tag}Next")) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(unit.next))
        }
    }
}

/** Picks any month or year up to [latest]. */
@Composable
internal fun PeriodPickerDialog(
    period: DashboardPeriod,
    latest: YearMonth,
    onPick: (DashboardPeriod) -> Unit,
    onDismiss: () -> Unit,
) {
    var yearly by remember { mutableStateOf(period.yearly) }
    var year by remember { mutableStateOf(period.month.year) }
    val locale = LocalConfiguration.current.locales[0]
    val monthLabel = stringResource(R.string.reports_period_month)
    val yearLabel = stringResource(R.string.reports_period_year)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reports_choose_period)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (isExpressive()) {
                    ActuaChoiceGroup(listOf(false to monthLabel, true to yearLabel), yearly, { yearly = it })
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !yearly, onClick = { yearly = false }, label = { Text(monthLabel) })
                    FilterChip(selected = yearly, onClick = { yearly = true }, label = { Text(yearLabel) })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    IconButton(onClick = { year -= 1 }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(R.string.budget_previous_year))
                    }
                    Text(year.toString(), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { year += 1 }, enabled = year < latest.year) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(R.string.budget_next_year))
                    }
                }
                if (!yearly && isExpressive()) {
                    MonthGrid(
                        year = year,
                        chosen = period.month.takeUnless { period.yearly },
                        current = latest,
                        isAvailable = { !it.isAfter(latest) },
                        onPick = { onPick(DashboardPeriod(it, false)) },
                    )
                } else if (!yearly) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..12).forEach { m ->
                            val candidate = YearMonth.of(year, m)
                            FilterChip(
                                selected = candidate == period.month && !period.yearly,
                                enabled = !candidate.isAfter(latest),
                                onClick = { onPick(DashboardPeriod(candidate, false)) },
                                label = { Text(candidate.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale)) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (yearly) TextButton(onClick = { onPick(DashboardPeriod(minOf(YearMonth.of(year, 12), latest), true)) }) {
                Text(stringResource(R.string.reports_show_year, year.toString()))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}
