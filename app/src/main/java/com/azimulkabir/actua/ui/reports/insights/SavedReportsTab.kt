package com.azimulkabir.actua.ui.reports.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MoreVert
import com.azimulkabir.actua.ui.components.ActuaButton as Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import com.azimulkabir.actua.ui.components.ActuaTonalButton as FilledTonalButton
import androidx.compose.material3.Icon
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import com.azimulkabir.actua.ui.components.ActuaTextField as OutlinedTextField
import androidx.compose.material3.RadioButton
import com.azimulkabir.actua.ui.components.ActuaSwitch as Switch
import androidx.compose.material3.Text
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.insights.CashFlow
import com.azimulkabir.actua.data.insights.CategoryTrend
import com.azimulkabir.actua.data.insights.DaySpend
import com.azimulkabir.actua.data.insights.Forecast
import com.azimulkabir.actua.data.insights.InsightsData
import com.azimulkabir.actua.data.insights.InsightsEngine
import com.azimulkabir.actua.data.insights.InsightsGroupBy
import com.azimulkabir.actua.data.insights.InsightsOverview
import com.azimulkabir.actua.data.insights.InsightsPeriod
import com.azimulkabir.actua.data.insights.MonthFlow
import com.azimulkabir.actua.data.insights.NetWorth
import com.azimulkabir.actua.data.insights.SavedReport
import com.azimulkabir.actua.data.insights.SavedReportList
import com.azimulkabir.actua.data.insights.SavedReportPeriod
import com.azimulkabir.actua.data.insights.SavedReportRange
import com.azimulkabir.actua.data.insights.SavedReportType
import com.azimulkabir.actua.data.insights.SpendingBreakdown
import com.azimulkabir.actua.data.insights.SpendingSlice
import com.azimulkabir.actua.model.ReportCategory
import com.azimulkabir.actua.ui.components.listItemMotion
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.components.ActuaAlertDialog as AlertDialog
import com.azimulkabir.actua.ui.components.ActuaDropdownMenu as DropdownMenu
import com.azimulkabir.actua.ui.components.ActuaDropdownMenuItem as DropdownMenuItem
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import com.azimulkabir.actua.ui.components.ActuaModalBottomSheet as ModalBottomSheet
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

/** What the Saved tab can change. Every change is written to the budget, so it reaches other devices. */
class SavedReportActions(
    val save: (SavedReport) -> Unit = {},
    val delete: (id: String) -> Unit = {},
    val move: (id: String, up: Boolean) -> Unit = { _, _ -> },
)

/** [onEdit] gets the report's id, or "" to add one. */
internal fun LazyListScope.savedReportItems(
    data: InsightsData,
    monthStart: MonthStartRule,
    saved: SavedReportList,
    actions: SavedReportActions,
    hideDecimals: Boolean,
    onEdit: (String) -> Unit,
    onDrill: (ReportCategory) -> Unit,
) {
    if (saved.reports.isEmpty()) item(key = "savedEmpty") {
        ActuaEmptyState(Icons.Outlined.BarChart, stringResource(R.string.insights_saved_empty)) {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    itemsIndexed(saved.reports, key = { _, report -> "saved_${report.id}" }) { index, report ->
        Column(listItemMotion().testTag("savedReport_${report.id}"), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            SavedReportHeader(
                report = report,
                data = data,
                canMoveUp = saved.canReorder && index > 0,
                canMoveDown = saved.canReorder && index < saved.reports.lastIndex,
                actions = actions,
                onEdit = { onEdit(report.id) },
            )
            SavedReportContent(report, data, monthStart, hideDecimals, onDrill)
        }
    }
    item(key = "savedAdd") {
        FilledTonalButton(onClick = { onEdit("") }, modifier = Modifier.testTag("savedReportAdd")) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(Spacing.sm))
            Text(stringResource(R.string.insights_saved_add))
        }
    }
}

@Composable
private fun SavedReportHeader(
    report: SavedReport,
    data: InsightsData,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    actions: SavedReportActions,
    onEdit: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val title = report.name ?: stringResource(report.type?.let(::typeTitle) ?: R.string.insights_saved_report)
    Row(Modifier.fillMaxWidth().padding(top = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            val summary = setupSummary(report, data)
            if (summary.isNotEmpty()) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("savedReportMenu_${report.id}")) {
                Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.insights_saved_options, title))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (report.type != null) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { menuOpen = false; onEdit() })
                }
                if (canMoveUp) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.insights_saved_move_up)) },
                        onClick = { menuOpen = false; actions.move(report.id, true) },
                    )
                }
                if (canMoveDown) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.insights_saved_move_down)) },
                        onClick = { menuOpen = false; actions.move(report.id, false) },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_delete)) },
                    onClick = { menuOpen = false; confirmDelete = true },
                )
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.insights_saved_delete_question)) },
            text = { Text(stringResource(R.string.insights_saved_delete_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; actions.delete(report.id) }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/** The report's period, accounts and categories, as far as its type uses them. */
@Composable
private fun setupSummary(report: SavedReport, data: InsightsData): String {
    val type = report.type ?: return ""
    val parts = mutableListOf<String>()
    if (type.usesRange) parts += rangeLabel(report.range)
    if (type.usesAccounts) parts += accountsLabel(type, report.accountIds, data)
    // A category trend names its category on the card.
    if (type.usesCategories && type != SavedReportType.CATEGORY_TREND && report.categoryIds.isNotEmpty()) {
        parts += categoriesLabel(report.categoryIds, data)
    }
    return parts.joinToString(" · ")
}

private sealed interface SavedResult {
    data class Flow(val flow: CashFlow, val months: List<MonthFlow>) : SavedResult
    data class Spending(val breakdown: SpendingBreakdown) : SavedResult
    data class Trend(val trend: CategoryTrend) : SavedResult
    data class Calendar(val days: List<DaySpend>) : SavedResult
    data class Payees(val payees: List<SpendingSlice>) : SavedResult
    data class Worth(val netWorth: NetWorth) : SavedResult
    data class Balance(val forecast: Forecast) : SavedResult
    data class Pace(val overview: InsightsOverview) : SavedResult
}

private fun compute(report: SavedReport, type: SavedReportType, data: InsightsData, monthStart: MonthStartRule): SavedResult {
    val accounts = report.accountIds.toSet().takeIf { it.isNotEmpty() }
    // The trend picks its category itself.
    val categories = report.categoryIds.toSet().takeIf { it.isNotEmpty() && type != SavedReportType.CATEGORY_TREND }
    val engine = InsightsEngine(data, accounts, monthStart, categories)
    val range = report.range.resolve(data.today, monthStart)
    return when (type) {
        SavedReportType.CASH_FLOW -> SavedResult.Flow(engine.cashFlow(range), engine.monthFlows(6))
        SavedReportType.SPENDING -> {
            val previous = if (report.comparePrevious) report.range.previous(data.today, monthStart) else null
            SavedResult.Spending(engine.spending(range, previous, report.groupBy))
        }
        SavedReportType.CATEGORY_TREND -> SavedResult.Trend(engine.categoryTrend(report.categoryIds.firstOrNull()))
        SavedReportType.SPENDING_CALENDAR -> SavedResult.Calendar(engine.heatmap(engine.currentMonth))
        SavedReportType.TOP_PAYEES -> SavedResult.Payees(engine.topPayees(range))
        SavedReportType.NET_WORTH -> SavedResult.Worth(engine.netWorth(accounts))
        SavedReportType.BALANCE_FORECAST -> SavedResult.Balance(engine.forecast())
        SavedReportType.BUDGET_PACE -> SavedResult.Pace(engine.overview(InsightsPeriod.THIS_MONTH))
    }
}

@Composable
private fun SavedReportContent(
    report: SavedReport,
    data: InsightsData,
    monthStart: MonthStartRule,
    hideDecimals: Boolean,
    onDrill: (ReportCategory) -> Unit,
) {
    val type = report.type
    if (type == null) {
        InsightsCard(stringResource(R.string.insights_saved_report)) {
            Text(stringResource(R.string.insights_saved_unavailable), style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    LoadingFade(rememberComputed(report, data, monthStart) { compute(report, type, data, monthStart) }) { result ->
        when (result) {
            is SavedResult.Flow -> CashFlowCard(result.flow, result.months, hideDecimals)
            is SavedResult.Spending -> SpendingCards(result.breakdown, hideDecimals, onDrill)
            is SavedResult.Trend -> TrendCard(result.trend, emptyList(), {}, hideDecimals)
            is SavedResult.Calendar -> HeatmapCard(result.days, hideDecimals, onDrill)
            is SavedResult.Payees -> TopPayeesCard(result.payees, hideDecimals, onDrill)
            is SavedResult.Worth -> NetWorthCards(result.netWorth, null, hideDecimals)
            is SavedResult.Balance -> ForecastCard(result.forecast, hideDecimals, budgetAccounts = report.accountIds.isEmpty())
            is SavedResult.Pace -> BudgetPaceCard(result.overview)
        }
    }
}

private fun typeTitle(type: SavedReportType): Int = when (type) {
    SavedReportType.CASH_FLOW -> R.string.insights_cash_flow
    SavedReportType.SPENDING -> R.string.insights_tab_spending
    SavedReportType.CATEGORY_TREND -> R.string.insights_category_trend
    SavedReportType.SPENDING_CALENDAR -> R.string.insights_heatmap
    SavedReportType.TOP_PAYEES -> R.string.insights_top_payees
    SavedReportType.NET_WORTH -> R.string.insights_net_worth
    SavedReportType.BALANCE_FORECAST -> R.string.insights_forecast
    SavedReportType.BUDGET_PACE -> R.string.insights_budget_pace
}

private fun periodTitle(period: SavedReportPeriod): Int = when (period) {
    SavedReportPeriod.THIS_MONTH -> R.string.insights_period_this_month
    SavedReportPeriod.LAST_MONTH -> R.string.insights_period_last_month
    SavedReportPeriod.LAST_3_MONTHS -> R.string.insights_period_last_3_months
    SavedReportPeriod.LAST_12_MONTHS -> R.string.insights_period_last_12_months
    SavedReportPeriod.YEAR_TO_DATE -> R.string.insights_period_year_to_date
}

@Composable
private fun rangeLabel(range: SavedReportRange): String = when (range) {
    is SavedReportRange.Relative -> stringResource(periodTitle(range.period))
    is SavedReportRange.Fixed -> {
        val format = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
        "${range.start.format(format)} – ${range.end.format(format)}"
    }
}

@Composable
private fun accountsLabel(type: SavedReportType, ids: List<String>, data: InsightsData): String {
    if (ids.isEmpty()) {
        return stringResource(if (type == SavedReportType.NET_WORTH) R.string.insights_accounts_all else R.string.insights_accounts_budget)
    }
    return shortList(ids.mapNotNull { id -> data.accounts.firstOrNull { it.id == id }?.name })
}

@Composable
private fun categoriesLabel(ids: List<String>, data: InsightsData): String =
    if (ids.isEmpty()) stringResource(R.string.insights_all_spending) else shortList(ids.mapNotNull { data.categories[it]?.name })

/** The first two names and how many more there are; a dash when none of them exist any more. */
private fun shortList(names: List<String>): String = when {
    names.isEmpty() -> "—"
    names.size <= 2 -> names.joinToString(", ")
    else -> names.take(2).joinToString(", ") + " +${names.size - 2}"
}

// ---------------------------------------------------------------- Editor

/** Adds a report, or edits [report]. A report keeps its type once it's saved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SavedReportEditor(
    report: SavedReport?,
    data: InsightsData,
    onSave: (SavedReport) -> Unit,
    onDismiss: () -> Unit,
) {
    var type by rememberSaveable { mutableStateOf(report?.type ?: SavedReportType.SPENDING) }
    var name by rememberSaveable { mutableStateOf(report?.name.orEmpty()) }
    // Null keeps a fixed range that another app set.
    var period by rememberSaveable {
        mutableStateOf(if (report == null) SavedReportPeriod.THIS_MONTH else (report.range as? SavedReportRange.Relative)?.period)
    }
    var groupBy by rememberSaveable { mutableStateOf(report?.groupBy ?: InsightsGroupBy.CATEGORY) }
    var compare by rememberSaveable { mutableStateOf(report?.comparePrevious ?: true) }
    // Only what still exists can be shown, so only that is kept.
    var accountIds by rememberSaveable {
        mutableStateOf(report?.accountIds.orEmpty().filter { id -> data.accounts.any { it.id == id } })
    }
    var categoryIds by rememberSaveable { mutableStateOf(report?.categoryIds.orEmpty().filter { it in data.categories }) }

    val accounts = remember(data) {
        data.accounts.filter { !it.closed || it.id in accountIds }.map { it.id to it.name }
    }
    val categories = remember(data) {
        data.categories.values.filter { !it.isIncome || it.id in categoryIds }.map { it.id to it.name }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal).padding(bottom = Spacing.lg)
                .testTag("savedReportEditor"),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                stringResource(if (report == null) R.string.insights_saved_add else R.string.insights_saved_edit),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            if (report == null) {
                EditorSection(stringResource(R.string.insights_saved_report)) {
                    SavedReportType.entries.forEach { option ->
                        InsightsChip(option == type, stringResource(typeTitle(option))) { type = option }
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.insights_saved_name)) },
                placeholder = { Text(stringResource(typeTitle(type))) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("savedReportName"),
            )
            if (type.usesRange) {
                EditorSection(stringResource(R.string.insights_saved_period)) {
                    (report?.range as? SavedReportRange.Fixed)?.let { fixed ->
                        InsightsChip(period == null, rangeLabel(fixed)) { period = null }
                    }
                    SavedReportPeriod.entries.forEach { option ->
                        InsightsChip(option == period, stringResource(periodTitle(option))) { period = option }
                    }
                }
            }
            if (type == SavedReportType.SPENDING) {
                EditorSection(stringResource(R.string.insights_saved_group_by)) {
                    InsightsGroupBy.entries.forEach { option ->
                        InsightsChip(option == groupBy, groupByLabel(option)) { groupBy = option }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().toggleable(compare, role = Role.Switch) { compare = it },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.insights_saved_compare),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = compare, onCheckedChange = null)
                }
            }
            if (type.usesAccounts) {
                PickList(
                    title = stringResource(R.string.insights_saved_accounts),
                    summary = accountsLabel(type, accountIds, data),
                    options = accounts,
                    selected = accountIds,
                    tag = "savedReportAccounts",
                ) { id -> accountIds = if (id in accountIds) accountIds - id else accountIds + id }
            }
            if (type == SavedReportType.CATEGORY_TREND) {
                val chosen = categoryIds.take(1)
                PickList(
                    title = stringResource(R.string.insights_group_category),
                    summary = categoriesLabel(chosen, data),
                    options = listOf("" to stringResource(R.string.insights_all_spending)) + categories,
                    selected = chosen.ifEmpty { listOf("") },
                    tag = "savedReportCategory",
                    single = true,
                ) { id -> categoryIds = if (id.isEmpty()) emptyList() else listOf(id) }
            } else if (type.usesCategories) {
                PickList(
                    title = stringResource(R.string.insights_saved_categories),
                    summary = categoriesLabel(categoryIds, data),
                    options = categories,
                    selected = categoryIds,
                    tag = "savedReportCategories",
                ) { id -> categoryIds = if (id in categoryIds) categoryIds - id else categoryIds + id }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.End)) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                Button(
                    onClick = {
                        val base = report ?: SavedReport(id = UUID.randomUUID().toString(), type = type)
                        onSave(
                            base.copy(
                                name = name.trim().ifEmpty { null },
                                range = if (type.usesRange) period?.let { SavedReportRange.Relative(it) } ?: base.range else base.range,
                                accountIds = if (type.usesAccounts) accountIds else emptyList(),
                                groupBy = if (type == SavedReportType.SPENDING) groupBy else base.groupBy,
                                categoryIds = if (type.usesCategories) categoryIds else emptyList(),
                                comparePrevious = type == SavedReportType.SPENDING && compare,
                            ),
                        )
                    },
                    modifier = Modifier.testTag("savedReportSave"),
                ) { Text(stringResource(R.string.action_save)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorSection(title: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) { chips() }
    }
}

/** A row that opens into a list of [options] (id to name) to pick from. */
@Composable
private fun PickList(
    title: String,
    summary: String,
    options: List<Pair<String, String>>,
    selected: List<String>,
    tag: String,
    single: Boolean = false,
    onPick: (String) -> Unit,
) {
    var open by rememberSaveable(tag) { mutableStateOf(false) }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { open = !open }.testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
        }
        if (open) options.forEach { (id, label) ->
            val isSelected = id in selected
            val pick = if (single) {
                Modifier.selectable(isSelected, role = Role.RadioButton) { onPick(id) }
            } else {
                Modifier.toggleable(isSelected, role = Role.Checkbox) { onPick(id) }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).then(pick), verticalAlignment = Alignment.CenterVertically) {
                if (single) RadioButton(isSelected, onClick = null) else Checkbox(isSelected, onCheckedChange = null)
                Spacer(Modifier.width(Spacing.md))
                Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
