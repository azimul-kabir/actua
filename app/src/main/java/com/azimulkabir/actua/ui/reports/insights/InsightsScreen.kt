package com.azimulkabir.actua.ui.reports.insights

import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.screenTitleStyle
import com.azimulkabir.actua.ui.components.ActuaChoiceGroup
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SpaceDashboard
import com.azimulkabir.actua.ui.components.ActuaFilterChip as FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import com.azimulkabir.actua.ui.components.ActuaTopBarButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.insights.CashFlow
import com.azimulkabir.actua.data.insights.CategoryTrend
import com.azimulkabir.actua.data.insights.DaySpend
import com.azimulkabir.actua.data.insights.Forecast
import com.azimulkabir.actua.data.insights.Insight
import com.azimulkabir.actua.data.insights.InsightsData
import com.azimulkabir.actua.data.insights.InsightsEngine
import com.azimulkabir.actua.data.home.HomeSummaryPeriod
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.insights.InsightsGroupBy
import com.azimulkabir.actua.data.insights.InsightsOverview
import com.azimulkabir.actua.data.insights.InsightsPeriod
import com.azimulkabir.actua.data.insights.YearInMoney
import com.azimulkabir.actua.data.insights.InsightsWindow
import com.azimulkabir.actua.data.insights.MonthFlow
import com.azimulkabir.actua.data.insights.NetWorth
import com.azimulkabir.actua.data.insights.NetWorthGroup
import com.azimulkabir.actua.data.insights.SavedReportList
import com.azimulkabir.actua.data.insights.SpendingBreakdown
import com.azimulkabir.actua.data.insights.SpendingSlice
import com.azimulkabir.actua.data.reports.DashboardPeriod
import com.azimulkabir.actua.model.ReportCategory
import com.azimulkabir.actua.model.ReportPoint
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaFormCard
import com.azimulkabir.actua.ui.components.ActuaLoadingFade
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.navigation.RootRequestEffect
import com.azimulkabir.actua.ui.navigation.bottomContentInset
import com.azimulkabir.actua.ui.reports.DrillDownSheet
import com.azimulkabir.actua.ui.reports.PeriodNavigator
import com.azimulkabir.actua.ui.reports.PeriodPickerDialog
import com.azimulkabir.actua.ui.reports.PeriodUnit
import com.azimulkabir.actua.ui.reports.charts.ChartCard
import com.azimulkabir.actua.ui.reports.charts.ChartTrend
import com.azimulkabir.actua.ui.reports.charts.ChartTrendDirection
import com.azimulkabir.actua.ui.reports.charts.DonutChart
import com.azimulkabir.actua.ui.reports.charts.GroupedBarChart
import com.azimulkabir.actua.ui.reports.charts.LineChart
import com.azimulkabir.actua.ui.reports.charts.LineChartSeries
import com.azimulkabir.actua.ui.reports.charts.formatCompactMoney
import com.azimulkabir.actua.ui.reports.charts.groupSmallCategories
import com.azimulkabir.actua.ui.reports.charts.rememberChartPalette
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.year.YearInMoneyRow
import com.azimulkabir.actua.ui.year.YearInMoneyOffer
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import com.azimulkabir.actua.ui.components.ActuaDropdownMenu as DropdownMenu
import com.azimulkabir.actua.ui.components.ActuaGroupedDropdownMenu
import com.azimulkabir.actua.ui.components.ActuaDropdownMenuItem as DropdownMenuItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlin.math.sqrt

private enum class InsightsTab(val label: Int) {
    OVERVIEW(R.string.insights_tab_overview),
    SPENDING(R.string.insights_tab_spending),
    TRENDS(R.string.insights_tab_trends),
    NET_WORTH(R.string.insights_tab_net_worth),
    SAVED(R.string.insights_tab_saved),
}

private const val ALL_ACCOUNTS = "all"
private const val PIE_SLICES = 6

/**
 * Insights: the Reports tab's on-device mode. Four fixed views worked out from transactions, budgets,
 * accounts and schedules, and the budget's saved reports; nothing is read from or written to Actual's
 * dashboards.
 */
@Composable
fun InsightsScreen(
    data: InsightsData?,
    hideDecimals: Boolean,
    onShowDashboards: () -> Unit,
    loadTransactions: suspend (List<String>) -> List<Transaction>,
    modifier: Modifier = Modifier,
    monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH,
    onEditTransaction: ((Transaction) -> Unit)? = null,
    hasFab: Boolean = true,
    scrollToTopRequest: Int = 0,
    savedReports: SavedReportList? = null,
    savedReportActions: SavedReportActions = SavedReportActions(),
    /** Opens Your year in money for a year with enough data; null leaves it out. */
    onOpenYear: ((Int) -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    RootRequestEffect(scrollToTopRequest) { listState.animateScrollToItem(0) }
    var tab by rememberSaveable { mutableStateOf(InsightsTab.OVERVIEW) }
    var period by rememberSaveable { mutableStateOf(InsightsPeriod.THIS_MONTH) }
    // The last month of an earlier period, or null for the current one.
    var periodMonth by rememberSaveable { mutableStateOf<String?>(null) }
    var periodPickerOpen by rememberSaveable { mutableStateOf(false) }
    var accountChoice by rememberSaveable { mutableStateOf<String?>(null) }
    var groupBy by rememberSaveable { mutableStateOf(InsightsGroupBy.CATEGORY) }
    var showIncome by rememberSaveable { mutableStateOf(false) }
    var trendCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var drill by remember { mutableStateOf<ReportCategory?>(null) }

    // The saved report being edited: its id, "" for a new one, or null when the editor is closed.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }

    val accounts = data?.accounts.orEmpty().filterNot { it.closed }
    val accountIds: Set<String>? = when (accountChoice) {
        null -> null
        ALL_ACCOUNTS -> accounts.map { it.id }.toSet()
        else -> setOf(accountChoice!!)
    }
    val engine = remember(data, accountIds, monthStart) { data?.let { InsightsEngine(it, accountIds, monthStart) } }
    val today = data?.today?.takeIf { it != LocalDate.MIN } ?: LocalDate.now()
    val currentMonth = remember(today, monthStart) { HomeSummaryPeriod.containing(today, monthStart).anchorMonth(monthStart) }
    val window = periodMonth?.let { InsightsWindow.ending(period, YearMonth.parse(it), currentMonth) } ?: InsightsWindow(period)
    val show = { shown: InsightsWindow ->
        period = shown.period
        periodMonth = shown.month?.toString()
    }

    // Net worth always covers every account, and its forecast every budget account.
    // A saved report has its own period and accounts.
    val showsPeriod = tab != InsightsTab.NET_WORTH && tab != InsightsTab.SAVED
    val header = @Composable {
        Header(window.takeIf { showsPeriod }, currentMonth, show, onOpenPicker = { periodPickerOpen = true }, onShowDashboards)
    }
    val expressive = isExpressive()
    Column(modifier.fillMaxSize()) {
        // Expressive keeps the bar in place while the page scrolls, where the dashboards have theirs.
        if (expressive) Box(Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm)) { header() }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag("insightsList"),
            contentPadding = PaddingValues(
                start = Spacing.screenHorizontal,
                top = if (expressive) Spacing.xs else Spacing.screenHorizontal,
                end = Spacing.screenHorizontal,
                bottom = bottomContentInset(hasFab),
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (!expressive) item { header() }
            item { TabPills(tab) { tab = it } }
            if (showsPeriod) item {
                Filters(
                    window = window,
                    onWindow = show,
                    accountChoice = accountChoice,
                    accountNames = accounts.map { it.id to it.name },
                    onAccountChoice = { accountChoice = it },
                )
            }
            if (engine == null || (tab == InsightsTab.SAVED && savedReports == null)) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        ActuaLoading()
                    }
                }
            } else when (tab) {
                InsightsTab.OVERVIEW -> {
                    // On top while looking at a year, and below a month's own figures.
                    val yearly = window.period == InsightsPeriod.YEAR_TO_DATE
                    if (yearly && onOpenYear != null) yearItem(data!!, monthStart, window.months(currentMonth).endInclusive.year, onOpenYear)
                    overviewItems(engine, window, hideDecimals)
                    if (!yearly && onOpenYear != null) yearItem(data!!, monthStart, window.months(currentMonth).endInclusive.year, onOpenYear)
                }
                InsightsTab.SPENDING -> spendingItems(
                    engine, window, showIncome, { showIncome = it }, groupBy, { groupBy = it }, hideDecimals,
                ) { drill = it }
                InsightsTab.TRENDS -> trendItems(engine, window, trendCategory, { trendCategory = it }, hideDecimals) { drill = it }
                InsightsTab.NET_WORTH -> netWorthItems(data!!, monthStart, hideDecimals)
                InsightsTab.SAVED -> savedReportItems(
                    data!!, monthStart, savedReports!!, savedReportActions, hideDecimals, onEdit = { editing = it },
                ) { drill = it }
            }
        }
    }
    if (periodPickerOpen) {
        PeriodPickerDialog(
            period = DashboardPeriod(window.month ?: currentMonth, yearly = period == InsightsPeriod.YEAR_TO_DATE),
            latest = currentMonth,
            onPick = { picked ->
                val span = if (picked.yearly) InsightsPeriod.YEAR_TO_DATE else InsightsPeriod.THIS_MONTH
                show(InsightsWindow.ending(span, picked.month, currentMonth))
                periodPickerOpen = false
            },
            onDismiss = { periodPickerOpen = false },
        )
    }
    editing?.let { id ->
        val report = savedReports?.reports?.firstOrNull { it.id == id }
        // A report deleted elsewhere while it was open has nothing left to edit.
        if (data != null && savedReports != null && (id.isEmpty() || report != null)) {
            SavedReportEditor(
                report = report,
                data = data,
                onSave = { editing = null; savedReportActions.save(it) },
                onDismiss = { editing = null },
            )
        }
    }
    drill?.let { segment ->
        DrillDownSheet(
            segment = segment,
            reportName = stringResource(if (tab == InsightsTab.SPENDING && showIncome) R.string.insights_income else tab.label),
            hideDecimals = hideDecimals,
            load = loadTransactions,
            onEditTransaction = onEditTransaction,
            onDismiss = { drill = null },
        )
    }
}

/** Runs [compute] off the main thread whenever its keys change; null until the first result. */
@Composable
internal fun <T> rememberComputed(vararg keys: Any?, compute: () -> T): T? {
    val result by produceState<T?>(null, *keys) { value = withContext(Dispatchers.Default) { compute() } }
    return result
}

/** The bar at the top: the shown [window], or the title on a tab that has no period, and the way to the dashboards. */
@Composable
private fun Header(
    window: InsightsWindow?,
    currentMonth: YearMonth,
    onWindow: (InsightsWindow) -> Unit,
    onOpenPicker: () -> Unit,
    onShowDashboards: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (isExpressive()) Spacing.xs else 0.dp), verticalAlignment = Alignment.CenterVertically) {
        if (window != null) {
            // As wide as the menu button, so the period stays centred.
            Spacer(Modifier.width(48.dp))
            PeriodNavigator(
                label = windowLabel(window, currentMonth),
                unit = when (window.period) {
                    InsightsPeriod.THIS_MONTH -> PeriodUnit.MONTH
                    InsightsPeriod.LAST_3_MONTHS -> PeriodUnit.THREE_MONTHS
                    InsightsPeriod.YEAR_TO_DATE -> PeriodUnit.YEAR
                },
                isCurrent = window.isCurrent,
                onPrevious = { onWindow(window.shifted(-1, currentMonth)) },
                onNext = { onWindow(window.shifted(1, currentMonth)) },
                onOpenPicker = onOpenPicker,
                modifier = Modifier.weight(1f),
                tag = "insightsPeriod",
            )
        } else Text(
            stringResource(R.string.insights_title),
            style = screenTitleStyle(),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (isExpressive()) {
            ActuaTopBarButton(onClick = onShowDashboards, modifier = Modifier.testTag("insightsShowDashboards")) {
                Icon(Icons.Outlined.SpaceDashboard, contentDescription = stringResource(R.string.insights_show_dashboards))
            }
        } else Box {
            ActuaTopBarButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("insightsMenu")) {
                Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.insights_more_options))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.insights_show_dashboards)) },
                    leadingIcon = { Icon(Icons.Outlined.SpaceDashboard, contentDescription = null) },
                    onClick = { menuOpen = false; onShowDashboards() },
                    modifier = Modifier.testTag("insightsShowDashboards"),
                )
            }
        }
    }
}

@Composable
private fun TabPills(selected: InsightsTab, onSelect: (InsightsTab) -> Unit) {
    if (isExpressive()) {
        ActuaChoiceGroup(InsightsTab.entries.map { it to stringResource(it.label) }, selected, onSelect, maxLines = 1, scrolls = true)
        return
    }
    val scrollState = rememberScrollState()
    val tabWidths = remember { IntArray(InsightsTab.entries.size) }
    val edge = 4.dp
    val density = LocalDensity.current
    // Not every tab fits on a narrow screen: centre the selected one so it is never left clipped.
    LaunchedEffect(selected, scrollState.viewportSize, scrollState.maxValue) {
        if (scrollState.viewportSize == 0) return@LaunchedEffect
        val index = selected.ordinal
        val start = with(density) { edge.roundToPx() } + tabWidths.take(index).sum()
        val target = start + tabWidths[index] / 2 - scrollState.viewportSize / 2
        scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue))
    }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(edge),
            // Spreads the tabs to both ends of the bar when they all fit; no effect once it scrolls.
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            InsightsTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val background by animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, label = "tab",
                )
                Text(
                    stringResource(tab.label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier
                        .onSizeChanged { tabWidths[tab.ordinal] = it.width }
                        .clip(CircleShape)
                        .background(background)
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .semantics { this.selected = isSelected }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .testTag("insightsTab_${tab.name}"),
                )
            }
        }
    }
}

@Composable
private fun Filters(
    window: InsightsWindow,
    onWindow: (InsightsWindow) -> Unit,
    accountChoice: String?,
    accountNames: List<Pair<String, String>>,
    onAccountChoice: (String?) -> Unit,
) {
    // An earlier period is none of the choices; tapping one goes back to now.
    val period = window.period.takeIf { window.isCurrent }
    val onPeriod = { chosen: InsightsPeriod -> onWindow(InsightsWindow(chosen)) }
    if (isExpressive()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            ActuaChoiceGroup<InsightsPeriod?>(InsightsPeriod.entries.map { it to periodLabel(it) }, period, { it?.let(onPeriod) })
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                AccountsChip(accountChoice, accountNames, onAccountChoice)
                if (!window.isCurrent) BackToCurrent { onPeriod(window.period) }
            }
        }
        return
    }
    Column {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InsightsPeriod.entries.forEach { option ->
                InsightsChip(option == period, periodLabel(option)) { onPeriod(option) }
            }
            AccountsChip(accountChoice, accountNames, onAccountChoice)
        }
        if (!window.isCurrent) BackToCurrent(Modifier.align(Alignment.CenterHorizontally)) { onPeriod(window.period) }
    }
}

@Composable
private fun BackToCurrent(modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick, modifier.testTag("insightsPeriodCurrent")) { Text(stringResource(R.string.reports_back_to_current)) }
}

/** Opens a menu of which accounts the page counts. */
@Composable
private fun AccountsChip(
    accountChoice: String?,
    accountNames: List<Pair<String, String>>,
    onAccountChoice: (String?) -> Unit,
) {
    var accountsOpen by remember { mutableStateOf(false) }
    Box {
        val label = when (accountChoice) {
            null -> stringResource(R.string.insights_accounts_budget)
            ALL_ACCOUNTS -> stringResource(R.string.insights_accounts_all)
            else -> accountNames.firstOrNull { it.first == accountChoice }?.second ?: stringResource(R.string.insights_accounts_budget)
        }
        FilterChip(
            selected = false,
            onClick = { accountsOpen = true },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("insightsAccounts"),
        )
        ActuaGroupedDropdownMenu(expanded = accountsOpen, onDismissRequest = { accountsOpen = false }) {
            group {
                DropdownMenuItem(text = { Text(stringResource(R.string.insights_accounts_budget)) }, onClick = { accountsOpen = false; onAccountChoice(null) })
                DropdownMenuItem(text = { Text(stringResource(R.string.insights_accounts_all)) }, onClick = { accountsOpen = false; onAccountChoice(ALL_ACCOUNTS) })
            }
            if (accountNames.isNotEmpty()) group {
                accountNames.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = { accountsOpen = false; onAccountChoice(id) })
                }
            }
        }
    }
}

@Composable
internal fun InsightsChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        classicColors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    )
}

@Composable
private fun periodLabel(period: InsightsPeriod): String = stringResource(
    when (period) {
        InsightsPeriod.THIS_MONTH -> R.string.insights_period_this_month
        InsightsPeriod.LAST_3_MONTHS -> R.string.insights_period_last_3_months
        InsightsPeriod.YEAR_TO_DATE -> R.string.insights_period_year_to_date
    },
)

@Composable
internal fun groupByLabel(groupBy: InsightsGroupBy): String = stringResource(
    when (groupBy) {
        InsightsGroupBy.CATEGORY -> R.string.insights_group_category
        InsightsGroupBy.GROUP -> R.string.insights_group_group
        InsightsGroupBy.PAYEE -> R.string.insights_group_payee
        InsightsGroupBy.TAG -> R.string.insights_group_tag
        InsightsGroupBy.ACCOUNT -> R.string.insights_group_account
    },
)

/** The engine's fixed names for rows with no category, payee or tag, in the app's language. */
@Composable
internal fun sliceName(key: String, name: String): String = when (key) {
    InsightsEngine.UNCATEGORIZED -> stringResource(R.string.insights_uncategorized)
    InsightsEngine.NO_PAYEE -> stringResource(R.string.insights_no_payee)
    InsightsEngine.UNTAGGED -> stringResource(R.string.insights_untagged)
    else -> name
}

private fun monthLabel(month: YearMonth, locale: Locale): String =
    month.month.getDisplayName(TextStyle.SHORT, locale)

/** [month] with its year, in the order the language uses; [skeleton] picks a short or full month name. */
private fun monthYearLabel(month: YearMonth, locale: Locale, skeleton: String = "yMMM"): String =
    month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))

@Composable
private fun windowLabel(window: InsightsWindow, currentMonth: YearMonth): String {
    val locale = appLocale()
    val months = window.months(currentMonth)
    return when (window.period) {
        InsightsPeriod.THIS_MONTH -> monthYearLabel(months.start, locale)
        InsightsPeriod.LAST_3_MONTHS -> "${monthYearLabel(months.start, locale)} – ${monthYearLabel(months.endInclusive, locale)}"
        InsightsPeriod.YEAR_TO_DATE -> months.start.year.toString()
    }
}

/** The app's language, read so a change recomposes. */
@Composable
private fun appLocale(): Locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]

// ---------------------------------------------------------------- Overview

private fun LazyListScope.yearItem(data: InsightsData, monthStart: MonthStartRule, year: Int, onOpen: (Int) -> Unit) {
    item(key = "year") {
        // Every budget account counts, whatever the account filter shows.
        val enough = rememberComputed(data, monthStart, year) { YearInMoney.hasEnough(InsightsEngine(data, monthStart = monthStart), year) }
        if (enough == true) ActuaFormCard { YearInMoneyRow(YearInMoneyOffer(year, onOpen = { onOpen(year) })) }
    }
}

private fun LazyListScope.overviewItems(engine: InsightsEngine, window: InsightsWindow, hideDecimals: Boolean) {
    item(key = "overview") {
        val overview = rememberComputed(engine, window) { engine.overview(window) }
        LoadingFade(overview) { OverviewCards(it, window.isCurrent, hideDecimals) }
    }
}

@Composable
internal fun <T : Any> LoadingFade(value: T?, content: @Composable (T) -> Unit) {
    ActuaLoadingFade(
        value,
        loading = {
            Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) { ActuaLoading() }
        },
        content = content,
    )
}

@Composable
internal fun CashFlowCard(flow: CashFlow, months: List<MonthFlow>, hideDecimals: Boolean) {
    val locale = appLocale()
    ChartCard(
        title = stringResource(R.string.insights_cash_flow),
        headlineValue = formatMoneyCents(flow.netCents, hideDecimals, showPositiveSign = true),
        caption = stringResource(
            R.string.insights_cash_flow_caption,
            formatMoneyCents(flow.incomeCents, hideDecimals),
            formatMoneyCents(flow.spentCents, hideDecimals),
        ),
    ) {
        GroupedBarChart(
            points = months.map { ReportPoint(monthLabel(it.month, locale), it.incomeCents, it.spentCents) },
            hideDecimals = hideDecimals,
            onDrillDown = {},
            primaryLabel = stringResource(R.string.insights_income),
            secondaryLabel = stringResource(R.string.insights_spent),
            chartHeight = 140.dp,
        )
    }
}

@Composable
private fun OverviewCards(o: InsightsOverview, isCurrent: Boolean, hideDecimals: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        CashFlowCard(o.cashFlow, o.months, hideDecimals)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            val rate = o.cashFlow.savingsRate
            val previousRate = o.previousCashFlow.savingsRate
            StatTile(
                title = stringResource(R.string.insights_savings_rate),
                value = rate?.let { "${(it * 100).roundToInt()}%" } ?: "—",
                trend = if (rate != null && previousRate != null) {
                    val points = ((rate - previousRate) * 100).roundToInt()
                    ChartTrend(direction(points.toLong()), stringResource(R.string.insights_points_vs_previous, points.absoluteValue.toString()), isPositiveGood = true)
                } else null,
                modifier = Modifier.weight(1f),
            )
            val change = percentChange(o.dailyAverageCents, o.previousDailyAverageCents)
            StatTile(
                title = stringResource(R.string.insights_daily_spend),
                value = formatMoneyCents(o.dailyAverageCents, hideDecimalPlaces = true),
                trend = change?.let {
                    ChartTrend(direction(it.toLong()), stringResource(R.string.insights_percent_vs_previous, it.absoluteValue.toString()), isPositiveGood = false)
                },
                modifier = Modifier.weight(1f),
            )
        }
        // Pace is about the month under way.
        if (isCurrent) BudgetPaceCard(o)
        if (isCurrent || o.insights.isNotEmpty()) InsightsCard(stringResource(R.string.insights_highlights)) {
            if (o.insights.isEmpty()) {
                Text(stringResource(R.string.insights_highlights_empty), style = MaterialTheme.typography.bodyMedium)
            }
            o.insights.forEach { insight ->
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(insightText(insight, hideDecimals), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
internal fun BudgetPaceCard(o: InsightsOverview) {
    val palette = rememberChartPalette()
    InsightsCard(stringResource(R.string.insights_budget_pace)) {
        val monthShare = o.dayOfMonth.toDouble() / o.daysInMonth
        Text(
            stringResource(R.string.insights_budget_pace_caption, o.dayOfMonth, o.daysInMonth, (monthShare * 100).roundToInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (o.pace.isEmpty()) {
            Text(stringResource(R.string.insights_budget_pace_empty), style = MaterialTheme.typography.bodyMedium)
        }
        o.pace.take(5).forEach { line ->
            val color = when {
                line.isOver -> palette.semantic.expense
                // A bill paid in full, or not yet paid, is where it should be.
                !line.isEveryday -> MaterialTheme.colorScheme.primary
                line.spentCents > line.fundsCents * monthShare * 1.1 -> palette.semantic.overspending
                else -> palette.semantic.income
            }
            PaceRow(
                name = line.name,
                amount = "${formatMoneyCents(line.spentCents, hideDecimalPlaces = true)} / ${formatMoneyCents(line.budgetedCents, hideDecimalPlaces = true)}",
                fraction = line.ratio.toFloat(),
                marker = monthShare.toFloat(),
                color = color,
            )
        }
    }
}

private fun direction(delta: Long) = when {
    delta > 0 -> ChartTrendDirection.UP
    delta < 0 -> ChartTrendDirection.DOWN
    else -> ChartTrendDirection.NEUTRAL
}

private fun percentChange(current: Long, previous: Long): Int? =
    if (previous == 0L) null else ((current - previous) * 100.0 / previous.absoluteValue).roundToInt()

@Composable
private fun insightText(insight: Insight, hideDecimals: Boolean): String {
    val locale = appLocale()
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("MMM d", locale) }
    return when (insight) {
        is Insight.OnPaceToOverspend -> stringResource(R.string.insights_on_pace_to_overspend, insight.name, insight.date.format(dateFormat))
        is Insight.Overspent -> stringResource(R.string.insights_overspent, insight.name, formatMoneyCents(insight.overCents, hideDecimals))
        is Insight.SchedulesDue -> pluralStringResource(
            R.plurals.insights_schedules_due, insight.count, insight.count, formatMoneyCents(insight.outCents, hideDecimals),
        )
        is Insight.SpendingUp -> stringResource(R.string.insights_spending_up, insight.name, formatMoneyCents(insight.deltaCents, hideDecimals))
    }
}

@Composable
internal fun InsightsCard(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun StatTile(title: String, value: String, trend: ChartTrend?, modifier: Modifier = Modifier) {
    val palette = rememberChartPalette()
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (trend != null) {
                val good = when (trend.direction) {
                    ChartTrendDirection.UP -> trend.isPositiveGood
                    ChartTrendDirection.DOWN -> !trend.isPositiveGood
                    ChartTrendDirection.NEUTRAL -> null
                }
                val color = when (good) {
                    true -> palette.semantic.income
                    false -> palette.semantic.expense
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val arrow = when (trend.direction) {
                    ChartTrendDirection.UP -> "▲ "
                    ChartTrendDirection.DOWN -> "▼ "
                    ChartTrendDirection.NEUTRAL -> ""
                }
                Text(arrow + trend.label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 2)
            }
        }
    }
}

@Composable
private fun PaceRow(name: String, amount: String, fraction: Float, marker: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(amount, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        val track = MaterialTheme.colorScheme.surfaceContainerHighest
        val markerColor = MaterialTheme.colorScheme.onSurfaceVariant
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(8.dp)) {
            val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
            drawRoundRect(track, cornerRadius = radius)
            drawRoundRect(color, size = size.copy(width = size.width * fraction.coerceIn(0f, 1f)), cornerRadius = radius)
            val x = size.width * marker.coerceIn(0f, 1f)
            drawLine(markerColor, androidx.compose.ui.geometry.Offset(x, -2f), androidx.compose.ui.geometry.Offset(x, size.height + 2f), strokeWidth = 2.dp.toPx())
        }
    }
}

// ---------------------------------------------------------------- Spending

private fun LazyListScope.spendingItems(
    engine: InsightsEngine,
    window: InsightsWindow,
    income: Boolean,
    onIncome: (Boolean) -> Unit,
    groupBy: InsightsGroupBy,
    onGroupBy: (InsightsGroupBy) -> Unit,
    hideDecimals: Boolean,
    onDrill: (ReportCategory) -> Unit,
) {
    item(key = "flow") {
        ActuaChoiceGroup(
            listOf(false to stringResource(R.string.insights_tab_spending), true to stringResource(R.string.insights_income)),
            income, onIncome, Modifier.testTag("insightsFlow"),
        )
    }
    item(key = "groupBy") {
        if (isExpressive()) {
            ActuaChoiceGroup(InsightsGroupBy.entries.map { it to groupByLabel(it) }, groupBy, onGroupBy, maxLines = 1, scrolls = true)
        } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            InsightsGroupBy.entries.forEach { option ->
                InsightsChip(option == groupBy, groupByLabel(option)) { onGroupBy(option) }
            }
        }
    }
    item(key = "spending") {
        // The result carries which one it is, so spending is never labelled as income while the other is worked out.
        val result = rememberComputed(engine, window, groupBy, income) {
            income to if (income) engine.income(window, groupBy) else engine.spending(window, groupBy)
        }
        LoadingFade(result) { (isIncome, breakdown) -> SpendingCards(breakdown, hideDecimals, onDrill, income = isIncome) }
    }
}

@Composable
internal fun SpendingCards(
    b: SpendingBreakdown,
    hideDecimals: Boolean,
    onDrill: (ReportCategory) -> Unit,
    income: Boolean = false,
) {
    val palette = rememberChartPalette()
    val otherLabel = stringResource(R.string.insights_other)
    val named = b.slices.map { it.copy(name = sliceName(it.key, it.name)) }
    val segments = remember(named, otherLabel) {
        groupSmallCategories(named.map { ReportCategory(it.name, it.cents, it.transactionIds) }, PIE_SLICES, otherLabel)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        if (b.slices.isEmpty()) {
            InsightsCard(stringResource(if (income) R.string.insights_income else R.string.insights_tab_spending)) {
                Text(stringResource(if (income) R.string.insights_no_income else R.string.insights_no_spending), style = MaterialTheme.typography.bodyMedium)
            }
            return
        }
        ChartCard(title = stringResource(if (income) R.string.insights_income else R.string.insights_spent)) {
            DonutChart(categories = segments, hideDecimals = hideDecimals, onDrillDown = onDrill, showBreakdown = false)
            Text(
                stringResource(R.string.insights_tap_slice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = Spacing.sm)) {
                val total = segments.sumOf { it.spentCents }.coerceAtLeast(1)
                segments.forEachIndexed { i, segment ->
                    val color = palette.categorical[i % palette.categorical.size]
                    SliceRow(
                        color = color,
                        name = segment.name,
                        share = "${(segment.spentCents * 100.0 / total).roundToInt()}%",
                        amount = formatMoneyCents(segment.spentCents, hideDecimals),
                        onClick = { onDrill(segment) },
                    )
                }
            }
        }
        val changes = b.changes.take(4)
        if (changes.isNotEmpty()) {
            InsightsCard(stringResource(R.string.insights_compare_title)) {
                changes.forEach { change ->
                    val up = change.deltaCents > 0
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(sliceName(change.key, change.name), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            (if (up) "▲ " else "▼ ") + formatMoneyCents(change.deltaCents.absoluteValue, hideDecimalPlaces = true),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            // More income is good; more spending isn't.
                            color = if (up == income) palette.semantic.income else palette.semantic.expense,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliceRow(color: Color, name: String, share: String?, amount: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(Spacing.md))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (share != null) {
                Spacer(Modifier.width(Spacing.sm))
                Text(share, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        Text(amount, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Trends

private fun LazyListScope.trendItems(
    engine: InsightsEngine,
    window: InsightsWindow,
    category: String?,
    onCategory: (String?) -> Unit,
    hideDecimals: Boolean,
    onDrill: (ReportCategory) -> Unit,
) {
    val last = window.month ?: engine.currentMonth
    item(key = "trend") {
        val choices = rememberComputed(engine, last) { engine.trendCategories(last) }
        val chosen = category?.takeIf { id -> choices?.any { it.first == id } != false }
        val trend = rememberComputed(engine, last, chosen, choices != null) {
            if (choices == null) null else engine.categoryTrend(chosen, last = last)
        }
        LoadingFade(trend) {
            TrendCard(it, choices.orEmpty(), onCategory, hideDecimals, monthSoFar = it.months.last().first == engine.currentMonth)
        }
    }
    item(key = "heatmap") {
        val days = rememberComputed(engine, last) { last to engine.heatmap(last) }
        if (days != null) HeatmapCard(
            days.second, hideDecimals, onDrill,
            month = days.first.takeIf { it != engine.currentMonth }?.let { monthYearLabel(it, appLocale()) },
        )
    }
    item(key = "payees") {
        val payees = rememberComputed(engine, window) { engine.topPayees(window) }
        if (payees != null) TopPayeesCard(payees, hideDecimals, onDrill)
    }
}

/** [monthSoFar] is false when the last month is over. */
@Composable
internal fun TrendCard(
    trend: CategoryTrend,
    choices: List<Pair<String, String>>,
    onCategory: (String?) -> Unit,
    hideDecimals: Boolean,
    monthSoFar: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    val locale = appLocale()
    val name = if (trend.categoryId == null) stringResource(R.string.insights_all_spending) else sliceName(trend.categoryId, trend.name)
    val palette = rememberChartPalette()
    val average = formatMoneyCents(trend.averageCents, hideDecimalPlaces = true)
    val caption = if (monthSoFar) stringResource(R.string.insights_trend_caption, average)
    else stringResource(R.string.insights_trend_caption_to, monthYearLabel(trend.months.last().first, locale), average)
    ChartCard(
        title = stringResource(R.string.insights_category_trend),
        headlineValue = name,
        caption = caption,
        // A saved report's category is part of its setup, so its card has nothing to choose.
        menuContent = if (choices.isEmpty()) null else ({
            Box {
                IconButton(onClick = { open = true }) {
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = stringResource(R.string.insights_choose_category))
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.insights_all_spending)) }, onClick = { open = false; onCategory(null) })
                    choices.forEach { (id, label) ->
                        DropdownMenuItem(text = { Text(sliceName(id, label)) }, onClick = { open = false; onCategory(id) })
                    }
                }
            }
        }),
    ) {
        LineChart(
            periods = trend.months.map { monthLabel(it.first, locale) },
            // This month isn't over, so its point is dashed rather than read as a drop.
            series = listOf(LineChartSeries(name, palette.semantic.forecast, trend.months.map { it.second }, fill = true, forecastFromIndex = trend.months.lastIndex.takeIf { monthSoFar })),
            forecastLabel = stringResource(R.string.insights_month_so_far),
            formatValue = { formatMoneyCents(it, hideDecimals) },
            formatAxis = { formatCompactMoney(it) },
            contentDescription = caption,
        )
    }
}

/** [month] names the month in the title when it isn't the current one. */
@Composable
internal fun HeatmapCard(days: List<DaySpend>, hideDecimals: Boolean, onDrill: (ReportCategory) -> Unit, month: String? = null) {
    val locale = appLocale()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val max = days.maxOfOrNull { it.cents }?.coerceAtLeast(1) ?: 1
    val today = java.time.LocalDate.now()
    val base = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val outline = MaterialTheme.colorScheme.outlineVariant
    val dayFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    var pickedDay by rememberSaveable(days.first().date) { mutableStateOf<Long?>(null) }
    val picked = days.firstOrNull { it.date.toEpochDay() == pickedDay }
    InsightsCard(listOfNotNull(stringResource(R.string.insights_heatmap), month).joinToString(" · ")) {
        Text(stringResource(R.string.insights_heatmap_caption), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0 until 7).forEach { i ->
                val dow = firstDay.plus(i.toLong())
                Text(
                    dow.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val offset = Math.floorMod(days.first().date.dayOfWeek.value - firstDay.value, 7)
        val cells: List<DaySpend?> = List(offset) { null } + days
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until 7).forEach { i ->
                    val day = week.getOrNull(i)
                    Box(Modifier.weight(1f).aspectRatio(1.25f)) {
                        if (day != null) {
                            val future = day.date.isAfter(today)
                            val intensity = if (day.cents > 0) (0.18f + 0.82f * sqrt(day.cents.toFloat() / max)) else 0f
                            val fill = when {
                                future -> Color.Transparent
                                day.cents > 0 -> base.copy(alpha = intensity)
                                else -> empty
                            }
                            val label = day.date.dayOfMonth.toString()
                            val describe = "${day.date.format(dayFormat)}: ${formatMoneyCents(day.cents, hideDecimals)}"
                            Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(fill)
                                    .then(if (future) Modifier.border(1.dp, outline, RoundedCornerShape(8.dp)) else Modifier)
                                    .then(if (day.date == picked?.date) Modifier.border(2.dp, base, RoundedCornerShape(8.dp)) else Modifier)
                                    .clickable(enabled = !future) {
                                        val epoch = day.date.toEpochDay()
                                        pickedDay = if (pickedDay == epoch) null else epoch
                                    }
                                    .semantics { contentDescription = describe }
                                    .padding(4.dp),
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (intensity > 0.55f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        picked?.let { day ->
            val ids = day.allTransactionIds
            val title = day.date.format(dayFormat)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(empty)
                    .clickable(enabled = ids.isNotEmpty()) { onDrill(ReportCategory(title, day.cents, ids)) }
                    .padding(horizontal = Spacing.md, vertical = 10.dp)
                    .testTag("insightsDaySummary"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge)
                    Text(
                        "${stringResource(R.string.insights_income)} ${formatMoneyCents(day.incomeCents, hideDecimals)} · " +
                            "${stringResource(R.string.insights_spent)} ${formatMoneyCents(day.cents, hideDecimals)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TopPayeesCard(payees: List<SpendingSlice>, hideDecimals: Boolean, onDrill: (ReportCategory) -> Unit) {
    InsightsCard(stringResource(R.string.insights_top_payees)) {
        if (payees.isEmpty()) Text(stringResource(R.string.insights_no_spending), style = MaterialTheme.typography.bodyMedium)
        val max = payees.maxOfOrNull { it.cents }?.coerceAtLeast(1) ?: 1
        val bar = MaterialTheme.colorScheme.primary
        val track = MaterialTheme.colorScheme.surfaceContainerHighest
        payees.forEach { payee ->
            val name = sliceName(payee.key, payee.name)
            Column(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                    .clickable { onDrill(ReportCategory(name, payee.cents, payee.transactionIds)) }
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatMoneyCents(payee.cents, hideDecimals), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                    val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                    drawRoundRect(track, cornerRadius = radius)
                    drawRoundRect(bar, size = size.copy(width = size.width * payee.cents.toFloat() / max), cornerRadius = radius)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Net worth

private fun LazyListScope.netWorthItems(data: InsightsData, monthStart: MonthStartRule, hideDecimals: Boolean) {
    item(key = "netWorth") {
        val engine = remember(data, monthStart) { InsightsEngine(data, monthStart = monthStart) }
        val netWorth = rememberComputed(engine) { engine.netWorth() }
        val forecast = rememberComputed(engine) { engine.forecast() }
        LoadingFade(netWorth) { NetWorthCards(it, forecast, hideDecimals) }
    }
}

@Composable
internal fun NetWorthCards(nw: NetWorth, forecast: Forecast?, hideDecimals: Boolean) {
    val palette = rememberChartPalette()
    val locale = appLocale()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        ChartCard(
            title = stringResource(R.string.insights_net_worth),
            headlineValue = formatMoneyCents(nw.totalCents, hideDecimals),
            trend = ChartTrend(
                direction(nw.quarterChangeCents),
                stringResource(R.string.insights_net_worth_change, formatMoneyCents(nw.quarterChangeCents.absoluteValue, hideDecimalPlaces = true)),
                isPositiveGood = true,
            ),
        ) {
            LineChart(
                periods = nw.months.map { monthLabel(it.first, locale) },
                series = listOf(LineChartSeries(stringResource(R.string.insights_net_worth), MaterialTheme.colorScheme.primary, nw.months.map { it.second }, fill = true)),
                formatValue = { formatMoneyCents(it, hideDecimals) },
                formatAxis = { formatCompactMoney(it) },
                contentDescription = stringResource(R.string.insights_net_worth),
            )
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = Spacing.md)) {
                Text(
                    stringResource(R.string.insights_assets_debts),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs).semantics { heading() },
                )
                TotalRow(palette.semantic.income, stringResource(R.string.insights_assets), formatMoneyCents(nw.assetsCents, hideDecimals))
                TotalRow(palette.semantic.expense, stringResource(R.string.insights_debts), formatMoneyCents(nw.debtsCents, hideDecimals))
                HorizontalDivider(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs), color = MaterialTheme.colorScheme.outlineVariant)
                var open by rememberSaveable { mutableStateOf(emptyList<String>()) }
                nw.grouped().forEach { group ->
                    val isOpen = group.key in open
                    val name = group.name ?: stringResource(
                        when (group.key) {
                            NetWorthGroup.KEY_ON_BUDGET -> R.string.insights_on_budget
                            NetWorthGroup.KEY_OFF_BUDGET -> R.string.insights_off_budget
                            else -> R.string.insights_other
                        },
                    )
                    // A group's share is of what the assets add up to, so debt groups show none.
                    val share = if (group.totalCents > 0 && nw.assetsCents > 0) group.totalCents.toDouble() / nw.assetsCents else null
                    Column(
                        Modifier.fillMaxWidth()
                            .clickable(onClickLabel = name) { open = if (isOpen) open - group.key else open + group.key }
                            .padding(horizontal = Spacing.lg, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(Spacing.sm))
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (share != null) {
                                Text("${(share * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(Spacing.sm))
                            }
                            Text(
                                formatMoneyCents(group.totalCents, hideDecimals),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (group.totalCents < 0) palette.semantic.expense else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (share != null) {
                            Box(Modifier.padding(start = 28.dp, top = 6.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                                Box(Modifier.fillMaxWidth(share.toFloat().coerceIn(0.02f, 1f)).height(4.dp).clip(CircleShape).background(palette.semantic.income))
                            }
                        }
                    }
                    if (isOpen) {
                        group.accounts.forEach { account ->
                            Row(
                                Modifier.fillMaxWidth().padding(start = 54.dp, end = Spacing.lg, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(account.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (account.offBudget) {
                                        Text(stringResource(R.string.insights_off_budget), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    formatMoneyCents(account.cents, hideDecimals),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (account.cents < 0) palette.semantic.expense else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (forecast != null) ForecastCard(forecast, hideDecimals)
    }
}

/** [budgetAccounts] is false for a forecast of chosen accounts, which the caption doesn't describe. */
@Composable
internal fun ForecastCard(forecast: Forecast, hideDecimals: Boolean, budgetAccounts: Boolean = true) {
    val palette = rememberChartPalette()
    val locale = appLocale()
    val dateText = forecast.date.format(DateTimeFormatter.ofPattern("MMM d", locale))
    InsightsCard(stringResource(R.string.insights_forecast)) {
        if (budgetAccounts || forecast.occurrences == 0) Text(
            if (forecast.occurrences > 0) {
                pluralStringResource(R.plurals.insights_forecast_caption, forecast.occurrences, forecast.occurrences)
            } else {
                stringResource(R.string.insights_forecast_none)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(formatMoneyCents(forecast.endCents, hideDecimals), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(Spacing.sm))
            Text(
                stringResource(R.string.insights_forecast_on, dateText),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        if (forecast.lowCents < forecast.startCents && forecast.lowCents < forecast.endCents) {
            Text(
                stringResource(R.string.insights_forecast_low, formatMoneyCents(forecast.lowCents, hideDecimals)),
                style = MaterialTheme.typography.bodySmall,
                color = if (forecast.lowCents < 0) palette.semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TotalRow(color: Color, label: String, amount: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(Spacing.md))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(amount, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

