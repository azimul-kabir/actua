package com.azimulkabir.actua.ui.home

import androidx.compose.foundation.shape.RoundedCornerShape
import com.azimulkabir.actua.ui.components.sharedContainer
import com.azimulkabir.actua.ui.components.accountElement
import com.azimulkabir.actua.ui.components.homeCardElement
import com.azimulkabir.actua.ui.components.LocalOpenedElements
import com.azimulkabir.actua.ui.components.ActuaProgressBar
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaTabPage
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.actuaPillShape
import com.azimulkabir.actua.ui.navigation.RootRequestEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.azimulkabir.actua.data.preferences.BudgetDisplayOptions
import com.azimulkabir.actua.model.BudgetScheduleFunding
import com.azimulkabir.actua.ui.budget.BalancePill
import com.azimulkabir.actua.ui.budget.CategoryProgressBar
import com.azimulkabir.actua.ui.budget.LocalShowBalancePills
import com.azimulkabir.actua.ui.budget.LocalShowGoalIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import com.azimulkabir.actua.ui.components.ActuaTopBarButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.home.HomeSection
import com.azimulkabir.actua.data.home.HomeSummaryPeriod
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.data.schedules.ScheduleStatus
import com.azimulkabir.actua.model.Account
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetOverview
import com.azimulkabir.actua.model.ReportDashboardPage
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.model.categoryKey
import com.azimulkabir.actua.ui.accounts.AccountMonthlySummaryCalculator
import com.azimulkabir.actua.ui.accounts.AccountIconGlyph
import com.azimulkabir.actua.ui.accounts.LocalAccountEmojis
import com.azimulkabir.actua.ui.accounts.accountBalanceColor
import com.azimulkabir.actua.ui.components.CategoryIconLabel
import com.azimulkabir.actua.ui.components.LocalCategoryEmojis
import com.azimulkabir.actua.ui.accounts.accountIconSize
import com.azimulkabir.actua.ui.accounts.resolveAccountIcon
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaFormRow
import com.azimulkabir.actua.ui.components.ActuaGroupLabel
import com.azimulkabir.actua.ui.components.ActuaHeroAmount
import com.azimulkabir.actua.ui.components.ActuaHeroSize
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.formatDate
import com.azimulkabir.actua.ui.components.CategoryStatusDot
import com.azimulkabir.actua.ui.components.categoryIconSlotWidth
import com.azimulkabir.actua.ui.components.categoryStatusDotsShown
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.Sizes
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.year.YearInMoneyOffer
import com.azimulkabir.actua.ui.year.YearInMoneyRow
import com.azimulkabir.actua.ui.theme.categoryStatusColor
import com.azimulkabir.actua.ui.theme.chevronRotation
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.success
import com.azimulkabir.actua.ui.theme.warning
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.round
import com.azimulkabir.actua.ui.navigation.bottomContentInset
import com.azimulkabir.actua.ui.theme.HERO_CAPTION_ALPHA
import com.azimulkabir.actua.ui.theme.headerArt
import com.azimulkabir.actua.ui.theme.rememberHeaderArt

/**
 * Stable Home root. Each keyed module has its own visual hierarchy while retaining the
 * user-configured order and the authoritative routes/calculations owned by other screens.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    projection: HomeDashboardProjection = HomeDashboardProjection.empty(),
    sections: List<HomeSection> = HomeSection.entries,
    collapsedSections: Set<HomeSection> = emptySet(),
    onToggleCollapsed: (HomeSection) -> Unit = {},
    budgetDisplay: BudgetDisplayOptions = BudgetDisplayOptions(),
    showAccountTypeLabels: Boolean = true,
    showAccountTypeIcons: Boolean = true,
    creditCardAccountIds: Set<String> = emptySet(),
    scheduleFunding: List<BudgetScheduleFunding> = emptyList(),
    greetingFigures: List<GreetingFigure> = emptyList(),
    greetingNickname: String = "",
    hideDecimalPlaces: Boolean = false,
    onBudgetClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onAccountsClick: () -> Unit = {},
    onAccountClick: (String) -> Unit = {},
    onSchedulesClick: () -> Unit = {},
    onTransactionsClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onReportClick: (String) -> Unit = {},
    onCustomizeClick: () -> Unit = {},
    returnToRootRequest: Int = 0,
    hasFab: Boolean = true,
    yearInMoney: YearInMoneyOffer? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthLabel = remember(projection.budgetMonth, locale) {
        projection.budgetMonth?.format(
            DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale),
        )
    }
    val listState = rememberLazyListState()
    val expressive = isExpressive()
    val arrival = rememberHomeArrival()
    val opened = LocalOpenedElements.current
    RootRequestEffect(returnToRootRequest) {
        listState.animateScrollToItem(0)
    }
    val offersYear = yearInMoney != null
    DisposableEffect(offersYear) {
        // The list would keep its first card in place, and leave an offer that comes later hidden above it.
        val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        if (offersYear && atTop) listState.requestScrollToItem(0)
        onDispose { }
    }
    val monthLine: (@Composable (Modifier) -> Unit)? = monthLabel?.let { month ->
        { lineModifier ->
            Text(
                stringResource(
                    if (projection.isOffCurrentMonth) R.string.home_viewing_budget_month else R.string.home_budget_month,
                    month,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (projection.isOffCurrentMonth) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = lineModifier.testTag("homeBudgetMonth"),
            )
        }
    }
    val customize: @Composable () -> Unit = {
        ActuaTopBarButton(onClick = onCustomizeClick) {
            Icon(Icons.Outlined.Tune, contentDescription = stringResource(R.string.home_customize))
        }
    }
    val list: @Composable (Modifier) -> Unit = { listModifier ->
    LazyColumn(
        modifier = listModifier.fillMaxSize().testTag("homeList"),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(bottom = bottomContentInset(hasFab)),
    ) {
        if (!expressive) {
            item(key = "home-header") {
                Column {
                    ActuaScreenHeader(title = stringResource(R.string.home_title)) { customize() }
                    monthLine?.invoke(Modifier.padding(horizontal = Spacing.screenHorizontal))
                }
            }
        }
        yearInMoney?.let { offer ->
            item(key = "year-in-money") { DashboardSurface { YearInMoneyRow(offer) } }
        }
        sections.forEachIndexed { index, section ->
            // The card grows into the screen that it opens.
            val element = homeCardElement(section.name)
            val openBudget = { opened.open(element); onBudgetClick() }
            val openCategory = { category: String -> opened.open(element); onCategoryClick(category) }
            val openAccounts = { opened.open(element); onAccountsClick() }
            val openSchedules = { opened.open(element); onSchedulesClick() }
            val openTransactions = { opened.open(element); onTransactionsClick() }
            val openReport = { id: String -> opened.open(element); onReportClick(id) }
            val openReports = { opened.open(element); onReportsClick() }
            item(key = section.name) {
                Column(
                    (arrival?.card(index) ?: Modifier)
                        .sharedContainer(element.takeIf { section in HeaderlessSections }, HomeCardShape),
                ) {
                CompositionLocalProvider(
                    LocalSectionCollapse provides SectionCollapse(section, section in collapsedSections, onToggleCollapsed),
                ) {
                when (section) {
                    HomeSection.GREETING -> GreetingCard(greetingFigures, greetingNickname)
                    HomeSection.READY_TO_BUDGET -> ReadyToBudgetHero(
                        projection.budgetOverview, hideDecimalPlaces,
                        projection.spendingPace.takeUnless { projection.isOffCurrentMonth }, openBudget)
                    HomeSection.SAFE_TO_SPEND -> projection.outlook?.let {
                        SafeToSpendCard(it, hideDecimalPlaces, openBudget)
                    }
                    HomeSection.NEEDS_A_LOOK -> projection.outlook?.let { outlook ->
                        DashboardSectionHeader(stringResource(section.titleRes))
                        CollapsibleBody { NeedsALookCard(outlook, hideDecimalPlaces, openBudget, openCategory) }
                    }
                    HomeSection.FAVORITE_CATEGORIES -> FavoriteCategoriesSection(
                        projection.favoriteCategories, hideDecimalPlaces, budgetDisplay, scheduleFunding,
                        openBudget, openCategory)
                    HomeSection.FAVORITE_ACCOUNTS -> FavoriteAccountsSection(
                        projection.favoriteAccounts, hideDecimalPlaces, showAccountTypeIcons, showAccountTypeLabels, creditCardAccountIds, openAccounts, onAccountClick)
                    HomeSection.UPCOMING -> UpcomingSection(
                        projection.upcomingBills(), hideDecimalPlaces, openSchedules, onAccountClick)
                    HomeSection.THIS_MONTH -> ThisMonthSection(
                        projection.monthTransactions, projection.offBudgetAccountNames, hideDecimalPlaces, openTransactions, projection.summaryPeriod,
                        monthLabel.takeIf { projection.isOffCurrentMonth },
                    )
                    HomeSection.TOP_SPENDING -> TopSpendingSection(
                        projection.topSpending, hideDecimalPlaces, budgetDisplay.showCategoryIcons,
                        openBudget, openCategory)
                    HomeSection.SPENDING_PACE -> SpendingPaceSection(
                        projection.spendingPace, hideDecimalPlaces, openTransactions)
                    HomeSection.REPORTS -> ReportsSection(
                        projection.favoriteReports, openReport, openReports)
                    HomeSection.RECENT_ACTIVITY -> RecentActivitySection(
                        projection.recentTransactions, hideDecimalPlaces, openTransactions)
                }
                }
                }
            }
        }
        // Budget and Accounts end with a 20dp spacer; the list's own 8dp gap makes this one match it.
        item(key = "home-end") { Spacer(Modifier.height(Spacing.md)) }
    }
    }
    if (expressive) {
        ActuaTabPage(
            title = stringResource(R.string.home_title),
            modifier = modifier,
            subtitle = monthLine?.let { line -> { line(Modifier) } },
            actions = { customize() },
        ) { list(Modifier) }
    } else {
        list(modifier)
    }
}

/** The medium hero amount from Add transaction, inside the tinted Ready to Budget container. */
@Composable
private fun ReadyToBudgetHero(overview: BudgetOverview, hideDecimals: Boolean, pace: SpendingPace?, onClick: () -> Unit) {
    val art = rememberHeaderArt()
    if (isExpressive()) {
        ExpressiveReadyToBudget(
            overview, hideDecimals, stringResource(HomeSection.READY_TO_BUDGET.titleRes),
            day = pace?.current?.size?.takeIf { it > 0 }, daysInPeriod = pace?.daysInPeriod ?: 0, onClick = onClick, art = art,
        )
        return
    }
    Column(Modifier.padding(horizontal = Spacing.screenHorizontal)) {
        ActuaGroupLabel(stringResource(HomeSection.READY_TO_BUDGET.titleRes))
        Surface(
            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                .clickable(onClickLabel = stringResource(R.string.home_open_budget), onClick = onClick).testTag("readyToBudgetHero"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            ActuaHeroAmount(
                amount = formatMoneyCents(overview.toBudgetCents ?: 0L, hideDecimals),
                modifier = Modifier.headerArt(
                    art, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer,
                    MaterialTheme.colorScheme.primary,
                ).padding(vertical = Spacing.xs),
                caption = stringResource(R.string.home_available_to_assign),
                amountColor = MaterialTheme.colorScheme.onPrimaryContainer,
                captionColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = HERO_CAPTION_ALPHA),
                size = ActuaHeroSize.Medium,
                action = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (overview.toBudgetCents == null) stringResource(R.string.home_no_budget_month)
                        else stringResource(R.string.home_open_budget),
                            style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(Spacing.xs))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
                    }
                },
            )
        }
    }
}

/**
 * Favorite categories as full rows, drawn like the Budget tab's category rows and following the same display
 * settings: status dot, balance pill and progress bar. Shows five rows; more scroll inside the card.
 */
@Composable
private fun FavoriteCategoriesSection(categories: List<BudgetCategory>, hideDecimals: Boolean,
    display: BudgetDisplayOptions, scheduleFunding: List<BudgetScheduleFunding>,
    onViewBudgetClick: () -> Unit, onCategoryClick: (String) -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.FAVORITE_CATEGORIES.titleRes))
    CollapsibleBody {
        if (categories.isEmpty()) {
            DashboardEmptyCard(stringResource(R.string.home_no_favorite_categories), onViewBudgetClick)
            return@CollapsibleBody
        }
        CompositionLocalProvider(LocalShowBalancePills provides display.showBalancePills, LocalShowGoalIcons provides display.showGoalIcons) {
            val icons = if (display.showCategoryIcons) LocalCategoryEmojis.current else emptyMap()
            val reserveIconSlot = remember(categories, icons) { categories.any { it.id in icons } }
            DashboardSurface {
                FiveRowScroller(categories.size, "favoriteCategoriesList", rowHeightSp = if (display.showSpent) 84 else ROW_HEIGHT_SP) { index, rowHeight ->
                    val category = categories[index]
                    FavoriteCategoryRow(
                        category, hideDecimals, display, scheduleFunding, rowHeight, icons[category.id], reserveIconSlot,
                    ) { onCategoryClick(category.categoryKey) }
                    if (index != categories.lastIndex) DashboardDivider()
                }
            }
        }
    }
}

@Composable
private fun FavoriteCategoryRow(category: BudgetCategory, hideDecimals: Boolean, display: BudgetDisplayOptions,
    scheduleFunding: List<BudgetScheduleFunding>, rowHeight: Dp, icon: String?, reserveIconSlot: Boolean,
    onClick: () -> Unit) {
    val status = category.statusState(scheduleFunding)
    val balanceGoal = category.balanceGoalProgress(scheduleFunding)
    val nameStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
    // The bar and the detail line start where the name does, past the status dot and the icon slot.
    val detailIndent = (if (categoryStatusDotsShown()) CategoryDotSize + CategoryDotGap else 0.dp) +
        if (reserveIconSlot) categoryIconSlotWidth(nameStyle) else 0.dp
    Column(Modifier.fillMaxWidth().height(rowHeight).clickable(onClick = onClick)
        .padding(horizontal = Spacing.lg, vertical = Spacing.md).testTag("favoriteCategoryRow"),
        verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryStatusDot(status, modifier = Modifier.padding(end = CategoryDotGap), size = CategoryDotSize)
                    CategoryIconLabel(
                        if (category.hidden) stringResource(R.string.budget_hidden_name, category.name) else category.name,
                        emoji = icon,
                        reserveSlot = reserveIconSlot,
                        style = nameStyle,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.sm))
            BalancePill(
                category.balanceCents, hideDecimals, status = balanceGoal?.status ?: status,
                goalFraction = balanceGoal?.unfinishedFraction,
                textStyle = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
                horizontalPadding = 8.dp, verticalPadding = 3.dp,
                targetFunding = category.targetFunding(scheduleFunding, balanceGoal),
                targetType = category.target?.type,
            )
        }
        if (display.showProgressBars && category.showsProgressBar) {
            CategoryProgressBar(category, scheduleFunding,
                Modifier.fillMaxWidth().padding(start = detailIndent, top = 8.dp).height(if (isExpressive()) 6.dp else 4.dp).testTag("favoriteCategoryProgress"))
        }
        if (display.showSpent) {
            // Budgeted and spent below the bar, as in the Budget tab's Plan view.
            Text(
                stringResource(R.string.budget_budgeted_amount, formatMoneyCents(category.assignedCents, hideDecimals)) +
                    " · " + stringResource(R.string.budget_spent_amount, formatMoneyCents(category.spentCents, hideDecimals)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = detailIndent, top = 4.dp).testTag("favoriteCategoryDetail"),
            )
        }
    }
}

@Composable
private fun FavoriteAccountsSection(accounts: List<Account>, hideDecimals: Boolean, showTypeIcon: Boolean, showTypeLabel: Boolean,
    creditCardAccountIds: Set<String>,
    onViewAccountsClick: () -> Unit,
    onAccountClick: (String) -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.FAVORITE_ACCOUNTS.titleRes))
    CollapsibleBody {
        if (accounts.isEmpty()) {
            DashboardEmptyCard(stringResource(R.string.home_no_favorite_accounts), onViewAccountsClick)
            return@CollapsibleBody
        }
        DashboardSurface {
            FiveRowScroller(accounts.size, "favoriteAccountsList") { index, rowHeight ->
                val account = accounts[index]
                AccountRow(account, hideDecimals, showTypeIcon, showTypeLabel, account.id in creditCardAccountIds, rowHeight) { onAccountClick(account.name) }
                if (index != accounts.lastIndex) DashboardDivider()
            }
        }
    }
}

@Composable
private fun AccountRow(account: Account, hideDecimals: Boolean, showTypeIcon: Boolean, showTypeLabel: Boolean, isCreditCard: Boolean, rowHeight: Dp, onClick: () -> Unit) {
    val nameStyle = MaterialTheme.typography.bodyLarge
    val icon = resolveAccountIcon(showTypeIcon, LocalAccountEmojis.current[account.id], account.type, isCreditCard = isCreditCard)
    DashboardRow(onClick, Modifier.height(rowHeight).sharedContainer(accountElement(account.id), HomeCardShape)) {
        if (icon != null) {
            // A bare glyph, as on the Accounts tab.
            AccountIconGlyph(icon, nameStyle, accountIconSize(nameStyle), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("homeAccountIcon"))
            Spacer(Modifier.width(Spacing.lg))
        }
        Column(Modifier.weight(1f)) {
            Text(account.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showTypeLabel) Text(accountTypeLabel(account.type), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(Spacing.sm))
        Text(formatMoneyCents(account.balanceCents, hideDecimals), style = MaterialTheme.typography.bodyLarge,
            color = accountBalanceColor(account.balanceCents), fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * A column of [count] equal-height rows that shows [VISIBLE_ROWS] of them and scrolls the rest, with half of the
 * sixth showing as a cue. The row height follows the font scale (it is in sp), so the rows stay a fixed, known
 * size and the viewport needs no measuring pass: each row is composed exactly once. A list of five or fewer
 * simply wraps its rows and doesn't scroll.
 */
@Composable
private fun FiveRowScroller(count: Int, tag: String, rowHeightSp: Int = ROW_HEIGHT_SP, row: @Composable (Int, Dp) -> Unit) {
    val scroll = rememberScrollState()
    // Who owns a drag over the card, the card or the page, is decided once per gesture.
    val owner = remember(scroll) { ScrollOwnerConnection({ scroll.canScrollBackward }, { scroll.canScrollForward }) }
    val rowHeight = with(LocalDensity.current) { rowHeightSp.sp.toDp() }
    val scrolls = count > VISIBLE_ROWS
    // The dividers between rows are 1dp each.
    val viewport = rowHeight * VISIBLE_ROWS + rowHeight / 2 + VISIBLE_ROWS.dp
    Column(Modifier.testTag(tag)
        .then(if (scrolls) Modifier.heightIn(max = viewport).nestedScroll(owner).verticalScroll(scroll) else Modifier)) {
        (0 until count).forEach { row(it, rowHeight) }
    }
}

private const val ROW_HEIGHT_SP = 64

/** The sections that are a card alone, with no header above it. */
private val HeaderlessSections = setOf(HomeSection.READY_TO_BUDGET, HomeSection.SAFE_TO_SPEND)
private val HomeCardShape = RoundedCornerShape(28.dp)
private val CategoryDotSize = 8.dp
private val CategoryDotGap = 6.dp
private const val VISIBLE_ROWS = 5

@Composable
private fun UpcomingSection(bills: List<UpcomingBill>, hideDecimals: Boolean, onClick: () -> Unit,
    onCardClick: (String) -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.UPCOMING.titleRes))
    CollapsibleBody {
        if (bills.isEmpty()) {
            DashboardEmptyCard(stringResource(R.string.home_no_upcoming), onClick)
            return@CollapsibleBody
        }
        DashboardSurface {
            bills.forEachIndexed { index, bill ->
                when (bill) {
                    is UpcomingBill.Schedule -> UpcomingRow(
                        bill.item.title, bill.dueDate, bill.item.accountName, bill.item.status,
                        bill.item.schedule.postAmount, hideDecimals, onClick = onClick)
                    is UpcomingBill.CardPayment -> UpcomingRow(
                        bill.item.title, bill.dueDate, stringResource(R.string.home_credit_card_payment), bill.item.status,
                        bill.item.amountCents, hideDecimals, bill.item.isPartlyPaid) { onCardClick(bill.item.title) }
                }
                if (index != bills.lastIndex) DashboardDivider()
            }
            DashboardFooter(stringResource(R.string.home_view_calendar), Icons.Outlined.CalendarMonth, onClick)
        }
    }
}

@Composable
private fun UpcomingRow(title: String, dueDate: DayDate?, detail: String?, status: ScheduleStatus, amountCents: Long,
    hideDecimals: Boolean, partlyPaid: Boolean = false, onClick: () -> Unit) {
    val statusColor = scheduleStatusColor(status)
    val due = if (partlyPaid) stringResource(R.string.fs_status_partly_paid) else dueLabel(dueDate)
    val shownDetail = detail?.takeIf { it.isNotBlank() }
    val expressive = isExpressive()
    DashboardRow(onClick) {
        if (!expressive) {
            Box(Modifier.size(10.dp).background(statusColor, CircleShape))
            Spacer(Modifier.width(Spacing.md))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (expressive) {
                Row(Modifier.padding(top = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    DueChip(due, status)
                    shownDetail?.let {
                        Text(it, Modifier.padding(start = Spacing.sm), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else Text(listOfNotNull(due, shownDetail).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = if (status == ScheduleStatus.MISSED) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(formatMoneyCents(amountCents, hideDecimals), style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ThisMonthSection(transactions: List<Transaction>, offBudgetAccountNames: Set<String>, hideDecimals: Boolean,
    onClick: () -> Unit, period: HomeSummaryPeriod?, offCurrentMonthLabel: String?,
) {
    val summary = homeMonthActivity(transactions, offBudgetAccountNames)
    val income = summary.incomeCents
    val spending = summary.expenseCents
    val net = income - spending
    val scale = maxOf(income, spending, 1L).toFloat()
    DashboardSectionHeader(when {
        period != null -> stringResource(R.string.home_current_pay_period)
        offCurrentMonthLabel != null -> offCurrentMonthLabel
        else -> stringResource(HomeSection.THIS_MONTH.titleRes)
    })
    CollapsibleBody {
        Surface(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal).fillMaxWidth()
            .clip(MaterialTheme.shapes.large).clickable(onClick = onClick), shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(Spacing.lg)) {
                if (period != null) {
                    Text("${formatDate(period.start)} – ${formatDate(period.endInclusive)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = Spacing.sm).testTag("homeSummaryPeriod"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    MonthMetric(stringResource(R.string.home_income), income, hideDecimals, MaterialTheme.colorScheme.success, Modifier.weight(1f))
                    MonthMetric(stringResource(R.string.home_spent), spending, hideDecimals, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MonthMetric(stringResource(R.string.home_net), net, hideDecimals,
                        if (net < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                        Modifier.weight(1f))
                }
                Spacer(Modifier.height(Spacing.lg))
                MonthBar(stringResource(R.string.home_income), income / scale, MaterialTheme.colorScheme.success)
                Spacer(Modifier.height(Spacing.sm))
                MonthBar(stringResource(R.string.home_spending), spending / scale, MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(Spacing.lg))
                Surface(shape = actuaPillShape(), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Row(Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
                        Text(stringResource(R.string.home_activity), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            "· " + pluralStringResource(R.plurals.home_transactions_count, transactions.size, transactions.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Uses the same category-aware calculation as Accounts, so only transfers that leave the budget count as spent. */
internal fun homeMonthActivity(transactions: List<Transaction>, offBudgetAccountNames: Set<String>) =
    AccountMonthlySummaryCalculator.calculate(transactions, offBudgetAccountNames)

@Composable
private fun MonthMetric(label: String, amount: Long, hideDecimals: Boolean, color: Color,
    modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatMoneyCents(amount, hideDecimals), style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MonthBar(label: String, fraction: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(58.dp))
        ActuaProgressBar(progress = fraction.coerceIn(0f, 1f), color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.weight(1f).height(if (isExpressive()) 10.dp else 6.dp))
    }
}

/** The budget month's biggest spending categories as bars scaled to the largest, each with its share of spending. */
@Composable
private fun TopSpendingSection(spending: TopSpending, hideDecimals: Boolean, showIcons: Boolean,
    onViewBudgetClick: () -> Unit, onCategoryClick: (String) -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.TOP_SPENDING.titleRes))
    CollapsibleBody {
        if (spending.categories.isEmpty()) {
            DashboardEmptyCard(stringResource(R.string.home_no_spending), onViewBudgetClick)
            return@CollapsibleBody
        }
        val icons = if (showIcons) LocalCategoryEmojis.current else emptyMap()
        val reserveIconSlot = remember(spending, icons) { spending.categories.any { it.id in icons } }
        val largest = spending.categories.first().spentCents
        DashboardSurface {
            spending.categories.forEachIndexed { index, category ->
                TopSpendingRow(category, category.spentCents, largest, spending.totalCents, hideDecimals,
                    icons[category.id], reserveIconSlot) { onCategoryClick(category.categoryKey) }
                if (index != spending.categories.lastIndex) DashboardDivider()
            }
            DashboardFooter(stringResource(R.string.home_view_all_categories), Icons.Outlined.BarChart, onViewBudgetClick)
        }
    }
}

@Composable
private fun TopSpendingRow(category: BudgetCategory, spentCents: Long, largestCents: Long, totalCents: Long,
    hideDecimals: Boolean, icon: String?, reserveIconSlot: Boolean, onClick: () -> Unit) {
    val nameStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
    val share = if (totalCents > 0) (spentCents * 100 / totalCents).toInt() else 0
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)
        .padding(horizontal = Spacing.lg, vertical = Spacing.md).testTag("topSpendingRow")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIconLabel(category.name, emoji = icon, reserveSlot = reserveIconSlot, style = nameStyle,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.sm))
            Text(formatMoneyCents(spentCents, hideDecimals), style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ActuaProgressBar(progress = (spentCents.toFloat() / largestCents.coerceAtLeast(1L)).coerceIn(0f, 1f),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.weight(1f).height(if (isExpressive()) 10.dp else 6.dp))
            val shareLabel = stringResource(R.string.home_share_of_spending, share)
            Text(remember(share) { NumberFormat.getPercentInstance().format(share / 100.0) },
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, textAlign = TextAlign.End,
                modifier = Modifier.width(48.dp).semantics { contentDescription = shareLabel })
        }
    }
}

/**
 * Cumulative spending through the This Month period as a line over the previous period's, so it is clear at a
 * glance whether this month is running ahead.
 */
@Composable
private fun SpendingPaceSection(pace: SpendingPace?, hideDecimals: Boolean, onClick: () -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.SPENDING_PACE.titleRes))
    CollapsibleBody {
        if (pace == null || !pace.hasData) {
            DashboardEmptyCard(stringResource(R.string.home_no_spending), onClick)
            return@CollapsibleBody
        }
        val current = MaterialTheme.colorScheme.primary
        val previous = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        val difference = pace.soFarCents - pace.previousByNowCents
        Surface(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal).fillMaxWidth()
            .clip(MaterialTheme.shapes.large).clickable(onClick = onClick).testTag("spendingPaceCard"),
            shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(Spacing.lg)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    MonthMetric(stringResource(R.string.home_pace_so_far), pace.soFarCents, hideDecimals, current, Modifier.weight(1f))
                    MonthMetric(stringResource(R.string.home_pace_last_month), pace.previousByNowCents, hideDecimals,
                        MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                }
                Text(
                    when {
                        difference > 0 -> stringResource(R.string.home_pace_more, formatMoneyCents(difference, hideDecimals))
                        difference < 0 -> stringResource(R.string.home_pace_less, formatMoneyCents(-difference, hideDecimals))
                        else -> stringResource(R.string.home_pace_same)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (difference > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.success,
                    modifier = Modifier.padding(top = Spacing.xs).testTag("spendingPaceDifference"),
                )
                Spacer(Modifier.height(Spacing.md))
                val description = stringResource(R.string.home_pace_chart_description,
                    formatMoneyCents(pace.soFarCents, hideDecimals), formatMoneyCents(pace.previousByNowCents, hideDecimals))
                SpendingPaceChart(pace, current, previous,
                    Modifier.fillMaxWidth().height(96.dp).semantics { contentDescription = description }
                        .testTag("spendingPaceChart"))
            }
        }
    }
}

@Composable
private fun SpendingPaceChart(pace: SpendingPace, currentColor: Color, previousColor: Color, modifier: Modifier = Modifier) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val days = maxOf(pace.daysInPeriod, pace.previous.size, 2)
        val top = maxOf(pace.current.maxOrNull() ?: 0L, pace.previous.maxOrNull() ?: 0L, 1L) * 1.08f
        fun x(dayIndex: Int) = size.width * dayIndex / (days - 1)
        fun y(cents: Long) = size.height - size.height * (cents / top)
        val stroke = 2.dp.toPx()
        drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        fun series(values: List<Long>, color: Color, width: Float, dashed: Boolean) {
            if (values.isEmpty()) return
            val path = Path().apply {
                moveTo(x(0), y(values[0]))
                values.forEachIndexed { index, cents -> if (index > 0) lineTo(x(index), y(cents)) }
            }
            drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null))
        }
        series(pace.previous, previousColor, stroke, dashed = true)
        series(pace.current, currentColor, stroke * 1.5f, dashed = false)
        pace.current.lastOrNull()?.let { last ->
            drawCircle(currentColor, radius = stroke * 2, center = Offset(x(pace.current.lastIndex), y(last)))
        }
    }
}

@Composable
private fun ReportsSection(reports: List<ReportDashboardPage>, onReportClick: (String) -> Unit,
    onViewAllClick: () -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.REPORTS.titleRes))
    CollapsibleBody {
        DashboardSurface {
            if (reports.isEmpty()) {
                InsightRow(stringResource(R.string.home_dashboards), stringResource(R.string.home_explore_trends), onViewAllClick)
            } else {
                reports.take(5).forEachIndexed { index, report ->
                    InsightRow(report.name, stringResource(R.string.home_open_dashboard)) { onReportClick(report.id) }
                    if (index != reports.take(5).lastIndex) DashboardDivider()
                }
                DashboardFooter(stringResource(R.string.home_view_all_reports), Icons.Outlined.BarChart, onViewAllClick)
            }
        }
    }
}

@Composable
private fun InsightRow(title: String, subtitle: String, onClick: () -> Unit) {
    ActuaFormRow(icon = Icons.Outlined.BarChart, label = title, value = null, caption = subtitle, onClick = onClick)
}

@Composable
private fun RecentActivitySection(transactions: List<Transaction>, hideDecimals: Boolean,
    onClick: () -> Unit) {
    DashboardSectionHeader(stringResource(HomeSection.RECENT_ACTIVITY.titleRes))
    CollapsibleBody {
        if (transactions.isEmpty()) {
            DashboardEmptyCard(stringResource(R.string.home_no_recent_activity), onClick)
            return@CollapsibleBody
        }
        DashboardSurface {
            transactions.take(5).forEachIndexed { index, transaction ->
                ActivityRow(transaction, hideDecimals, onClick)
                if (index != transactions.take(5).lastIndex) DashboardDivider()
            }
            DashboardFooter(stringResource(R.string.home_view_all_activity), Icons.AutoMirrored.Outlined.ReceiptLong, onClick)
        }
    }
}

@Composable
private fun ActivityRow(transaction: Transaction, hideDecimals: Boolean, onClick: () -> Unit) {
    DashboardRow(onClick) {
        ClearedMark(transaction)
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(transaction.payee.ifBlank { stringResource(R.string.home_transaction) }, style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(transaction.category.ifBlank { transaction.account }, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Text(formatMoneyCents(transaction.amountCents, hideDecimals), style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Which Home section is being drawn and whether it is collapsed to its header. */
private class SectionCollapse(val section: HomeSection?, val collapsed: Boolean, val onToggle: (HomeSection) -> Unit)

private val LocalSectionCollapse = compositionLocalOf { SectionCollapse(null, false) {} }

/**
 * A group label, as on Add transaction, with a collapse arrow at the right end. The whole row, arrow included,
 * is one tap target with the cards' corner radius that collapses or expands the section.
 */
@Composable
private fun DashboardSectionHeader(title: String) {
    val collapse = LocalSectionCollapse.current
    val toggle = collapse.section?.let { section -> { collapse.onToggle(section) } }
    val label = stringResource(if (collapse.collapsed) R.string.home_expand_section else R.string.home_collapse_section, title)
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm).padding(top = Spacing.md)
        .clip(MaterialTheme.shapes.large)
        .then(if (toggle != null) Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = toggle) else Modifier)
        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        if (toggle != null) {
            val rotation by chevronRotation(
                !collapse.collapsed, collapsedDegrees = 0f, expandedDegrees = 180f, classicMillis = 250,
            )
            Icon(Icons.Outlined.ExpandMore, contentDescription = null, Modifier.size(22.dp).rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A section's body: it grows and shrinks with a fade as the section is expanded or collapsed. */
@Composable
private fun CollapsibleBody(content: @Composable ColumnScope.() -> Unit) {
    val motion = actuaMotion()
    AnimatedVisibility(
        visible = !LocalSectionCollapse.current.collapsed,
        enter = motion.expand(250, 250),
        exit = motion.collapse(150, 220),
    ) {
        val card = LocalSectionCollapse.current.section?.let { homeCardElement(it.name) }
        Column(Modifier.sharedContainer(card, HomeCardShape), content = content)
    }
}

/** The shared form-card surface, inset to the screen gutter. */
@Composable
private fun DashboardSurface(content: @Composable ColumnScope.() -> Unit) {
    ActuaSectionCard(content = content)
}

/** A tappable list row inside a [DashboardSurface], at the compact row height. */
@Composable
private fun DashboardRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Sizes.compactRowMinHeight).then(modifier).clickable(onClick = onClick)
        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun DashboardEmptyCard(label: String, onClick: () -> Unit) {
    DashboardSurface {
        DashboardRow(onClick) {
            Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DashboardFooter(label: String, icon: ImageVector, onClick: () -> Unit) {
    DashboardDivider()
    DashboardRow(onClick) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(Spacing.sm))
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun DashboardDivider() {
    ActuaCardDivider(inset = Spacing.lg)
}

@Composable
private fun categoryProgressColor(category: BudgetCategory): Color =
    categoryStatusColor(category.progressBarState())

@Composable
private fun categoryProgressLabel(category: BudgetCategory, percent: Int): String =
    if (category.usesGoalProgress) stringResource(R.string.home_goal_progress, percent)
    else stringResource(R.string.home_spending_progress, stringResource(category.progressState.labelRes), percent)

/** An account type's display name; unknown tokens fall back to the capitalized token itself. */
@Composable
private fun accountTypeLabel(type: String): String = when (type) {
    "checking" -> stringResource(R.string.home_account_checking)
    "savings" -> stringResource(R.string.home_account_savings)
    "credit" -> stringResource(R.string.home_account_credit)
    "investment" -> stringResource(R.string.home_account_investment)
    "mortgage" -> stringResource(R.string.home_account_mortgage)
    "debt" -> stringResource(R.string.home_account_debt)
    else -> type.replaceFirstChar { it.uppercase() }
}

/** The row's clearing state: a lock when reconciled, a check when cleared, an empty circle when not yet. */
@Composable
private fun ClearedMark(transaction: Transaction) {
    val (icon, label, tint) = when {
        transaction.reconciled -> Triple(Icons.Outlined.Lock, R.string.transactions_filter_reconciled, MaterialTheme.colorScheme.primary)
        transaction.cleared -> Triple(Icons.Outlined.CheckCircle, R.string.transactions_filter_cleared, MaterialTheme.colorScheme.primary)
        else -> Triple(Icons.Outlined.RadioButtonUnchecked, R.string.transactions_filter_uncleared,
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
    }
    Icon(icon, contentDescription = stringResource(label), tint = tint, modifier = Modifier.size(20.dp))
}

@Composable
private fun scheduleStatusColor(status: ScheduleStatus): Color = when (status) {
    ScheduleStatus.MISSED -> MaterialTheme.colorScheme.error
    ScheduleStatus.DUE -> MaterialTheme.colorScheme.warning
    ScheduleStatus.UPCOMING -> MaterialTheme.colorScheme.primary
    ScheduleStatus.PAID, ScheduleStatus.COMPLETED -> MaterialTheme.colorScheme.success
    ScheduleStatus.SCHEDULED -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun dueLabel(dueDate: DayDate?): String =
    dueDate?.let { date ->
        when (DayDate.today().daysUntil(date)) {
            in Int.MIN_VALUE..-1 -> stringResource(R.string.home_overdue)
            0 -> stringResource(R.string.home_due_today)
            1 -> stringResource(R.string.home_due_tomorrow)
            else -> stringResource(R.string.home_due_date, date.iso)
        }
    } ?: stringResource(R.string.home_scheduled)
