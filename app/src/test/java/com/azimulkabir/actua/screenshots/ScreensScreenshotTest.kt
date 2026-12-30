package com.azimulkabir.actua.screenshots

import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.home.HomeLayout
import com.azimulkabir.actua.data.home.HomeLayoutPlanner
import com.azimulkabir.actua.data.home.HomeSection
import com.azimulkabir.actua.data.insights.CategoryWarning
import com.azimulkabir.actua.data.insights.InsightAccount
import com.azimulkabir.actua.data.insights.InsightsData
import com.azimulkabir.actua.data.insights.MonthOutlook
import com.azimulkabir.actua.data.insights.PaceLine
import com.azimulkabir.actua.data.preferences.BudgetDisplayOptions
import com.azimulkabir.actua.ui.accounts.AccountsScreen
import com.azimulkabir.actua.ui.budget.BudgetScreen
import com.azimulkabir.actua.ui.home.CustomizeHomeScreen
import com.azimulkabir.actua.ui.home.HomeDashboardProjection
import com.azimulkabir.actua.ui.home.HomeScreen
import com.azimulkabir.actua.ui.home.SpendingPace
import com.azimulkabir.actua.ui.home.TopSpending
import com.azimulkabir.actua.ui.lock.AppLockScreen
import com.azimulkabir.actua.ui.navigation.OnboardingScreen
import com.azimulkabir.actua.ui.reports.ReportsScreen
import com.azimulkabir.actua.ui.reports.insights.InsightsScreen
import com.azimulkabir.actua.data.search.SearchItem
import com.azimulkabir.actua.data.search.SearchKind
import com.azimulkabir.actua.ui.search.GlobalSearchScreen
import com.azimulkabir.actua.ui.settings.SettingsScreen
import com.azimulkabir.actua.ui.transactions.AddTransactionScreen
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.transactions.TransactionsScreen
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every main screen with [SampleBudget], in every [ScreenshotLook]. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = SCREENSHOT_DEVICE)
class ScreensScreenshotTest(private val look: ScreenshotLook) {
    @get:Rule val screen = ScreenshotRule(look)

    private fun text(id: Int) = screen.compose.activity.getString(id)

    @Test fun home() {
        val categories = SampleBudget.groups.flatMap { it.categories }
        screen.setContent {
            HomeScreen(
                projection = HomeDashboardProjection.empty().copy(
                    budgetOverview = SampleBudget.overview,
                    budgetMonth = YearMonth.parse(SampleBudget.MONTH),
                    favoriteCategories = categories.filter { it.id in setOf("groceries", "dining") },
                    favoriteAccounts = SampleBudget.accounts.take(2),
                    upcomingSchedules = SampleBudget.upcoming,
                    monthTransactions = SampleBudget.transactions,
                    recentTransactions = SampleBudget.transactions.take(3),
                    topSpending = TopSpending(categories.filter { it.id in setOf("rent", "groceries") }, 221_600),
                    spendingPace = SpendingPace(31, (1..18L).map { it * 9_000 }, (1..28L).map { it * 7_500 }),
                    outlook = MonthOutlook(
                        everydayLeftCents = 81_200, everydayCount = 3, dayOfMonth = 18, daysInMonth = 31,
                        warnings = listOf(
                            CategoryWarning(PaceLine("fun", "Fun", 13_200, 12_000, -1_200, 4), null),
                            CategoryWarning(PaceLine("dining", "Dining", 40_500, 42_000, 1_500, 9), LocalDate.of(2026, 3, 19)),
                        ),
                        onTrackCount = 9,
                    ),
                ),
                sections = HomeSection.entries.filter {
                    it in HomeLayoutPlanner.offered(supporter = false, expressive = look.design == DesignStyle.Expressive)
                },
            )
        }
        screen.capture("home")
    }

    /** Classic has no preview of the page. */
    @Test fun customizeHome() {
        assumeTrue(look.design == DesignStyle.Expressive)
        screen.setContent {
            CustomizeHomeScreen(
                layout = HomeLayout(HomeSection.entries.toList(), setOf(HomeSection.FAVORITE_ACCOUNTS)),
                onBack = {}, onLayoutChange = {}, isSupporter = true, showSupporterExtras = true,
            )
        }
        screen.capture("customize-home")
    }

    @Test fun budgetEdgeToEdgeTable() = budget("budget-table-edge-to-edge", "Table", flatTable = true)

    @Test fun budgetCardTable() = budget("budget-table-cards", "Table", flatTable = false)

    @Test fun budgetPlan() = budget("budget-plan", "Plan", flatTable = true)

    private fun budget(name: String, view: String, flatTable: Boolean) {
        screen.setContent {
            BudgetScreen(
                groups = SampleBudget.groups,
                overview = SampleBudget.overview,
                month = SampleBudget.MONTH,
                budgetView = view,
                displayOptions = BudgetDisplayOptions(flatTable = flatTable),
            )
        }
        screen.capture(name)
    }

    @Test fun transactions() {
        screen.setContent {
            TransactionsScreen(
                accountName = null, onBack = {}, onEdit = {}, showBackButton = false,
                transactions = SampleBudget.transactions,
            )
        }
        screen.capture("transactions")
    }

    @Test fun addTransaction() {
        screen.setContent {
            AddTransactionScreen(
                editing = SampleBudget.transactions.first(), onBack = {}, onSave = {},
                newTransactionDate = { LocalDate.of(2026, 3, 18) },
            )
        }
        screen.capture("edit-transaction")
    }

    @Test fun accounts() {
        // The monthly summary is headed by today's month, so it stays out of the picture.
        screen.setContent { AccountsScreen(accounts = SampleBudget.accounts, showMonthlySummary = false) }
        screen.capture("accounts")
    }

    @Test fun insights() {
        val today = LocalDate.of(2026, 3, 18)
        val data = InsightsData(
            transactions = emptyList(),
            accounts = listOf(InsightAccount("checking", "Checking", offBudget = false, closed = false, balanceCents = 412_000)),
            categories = emptyMap(), budget = emptyList(), schedules = emptyList(), today = today,
        )
        screen.setContent {
            InsightsScreen(data = data, hideDecimals = false, onShowDashboards = {}, loadTransactions = { emptyList() })
        }
        // The figures are worked out off the main thread.
        screen.compose.waitUntil(10_000) {
            screen.compose.onAllNodesWithText(text(R.string.insights_savings_rate)).fetchSemanticsNodes().isNotEmpty()
        }
        screen.capture("insights")
    }

    @Test fun reports() {
        screen.setContent { ReportsScreen(snapshot = SampleBudget.reports, hideDecimalPlaces = false) }
        screen.capture("reports")
    }

    @Test fun manage() {
        screen.setContent { SettingsScreen() }
        screen.capture("manage")
    }

    @Test fun appearance() {
        screen.setContent { SettingsScreen() }
        screen.compose.onNodeWithText(text(R.string.settings_appearance)).performScrollTo().performClick()
        screen.compose.waitForIdle()
        screen.capture("manage-appearance")
    }

    @Test fun search() {
        screen.setContent {
            GlobalSearchScreen(
                transactions = SampleBudget.transactions,
                searchTransactions = { _, _, _ -> SampleBudget.transactions.take(2) },
                items = SampleBudget.accounts.map { SearchItem(SearchKind.ACCOUNT, it.name, detail = it.type) } +
                    SearchItem(SearchKind.PAYEE, "Corner Market") + SearchItem(SearchKind.CATEGORY, "Groceries", detail = "Food"),
                onOpenItem = {},
                hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {}, onTransactionDelete = {},
                onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
            )
        }
        screen.compose.onNode(hasSetTextAction()).performTextInput("market")
        screen.compose.mainClock.advanceTimeBy(1_000)
        screen.compose.waitForIdle()
        screen.capture("search")
    }

    @Test fun appLock() {
        screen.setContent { AppLockScreen(message = null, onUnlock = {}, onOpenSecuritySettings = null) }
        screen.capture("app-lock")
    }

    @Test fun onboarding() {
        screen.setContent { OnboardingScreen(onBeforeBudgetReplacement = {}, onBudgetInstalled = {}) }
        screen.capture("onboarding")
    }

    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks() = ScreenshotLook.all()
    }
}
