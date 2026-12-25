package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.data.budget.BudgetMonths
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.preferences.FavoritePreferences
import com.azimulkabir.actua.data.preferences.HomePreferences
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import com.azimulkabir.actua.data.budget.SyncedSettings
import com.azimulkabir.actua.data.home.Holiday
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.home.StartDayAdjustment
import java.time.DayOfWeek
import java.time.LocalDate

class BudgetHomeStateTest {
    @get:Rule val compose = createComposeRule()

    @Test fun budget_month_and_category_return_state_survive_recreation() {
        lateinit var state: BudgetSelectionState
        val restoration = StateRestorationTester(compose)
        restoration.setContent { state = rememberBudgetSelectionState() }
        compose.runOnIdle {
            state.budgetMonth.value = "2026-02"
            state.activeBudgetCategory.value = "category-1"
            state.reopenBudgetCategory.value = "category-2"
            state.transactionsReturnCategory.value = "category-3"
            state.editingAutomationCategory.value = "category-4"
        }
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle {
            assertEquals("2026-02", state.budgetMonth.value)
            assertEquals("category-1", state.activeBudgetCategory.value)
            assertEquals("category-2", state.reopenBudgetCategory.value)
            assertEquals("category-3", state.transactionsReturnCategory.value)
            assertEquals("category-4", state.editingAutomationCategory.value)
        }
    }

    @Test fun the_budget_stays_on_the_month_under_way_when_its_months_change_but_a_browsed_month_stays() {
        val payday = BudgetMonths(MonthStartRule(day = 1 + LocalDate.now().dayOfMonth.coerceAtMost(27)))
        val month = mutableStateOf(BudgetMonths.CALENDAR.current().toString())
        var months by mutableStateOf<BudgetMonths?>(null)
        compose.setContent { KeepCurrentBudgetMonthEffect(month, months) }
        compose.runOnIdle { months = payday }
        compose.runOnIdle { assertEquals(payday.current().toString(), month.value) }
        compose.runOnIdle { month.value = "2026-02"; months = BudgetMonths.CALENDAR }
        compose.runOnIdle { assertEquals("2026-02", month.value) }
    }

    @Test fun a_synced_month_start_is_saved_for_this_budget_and_keeps_its_holidays() {
        val home = HomePreferences(InstrumentationRegistry.getInstrumentation().targetContext)
        val favorites = FavoritePreferences(InstrumentationRegistry.getInstrumentation().targetContext)
        val id = "navigation-state-test-synced"
        val holiday = Holiday(LocalDate.of(2026, 12, 25), "Christmas")
        home.setHolidays(id, listOf(holiday))
        lateinit var state: HomeBudgetPreferencesState
        var savedDay: Int? = null
        try {
            compose.setContent {
                state = rememberHomeBudgetPreferencesState(home, favorites, id) { savedDay = home.monthStartRule(id).day }
            }
            compose.runOnIdle {
                state.applySynced(mapOf(SyncedSettings.MONTH_START to
                    """{"day":25,"adjustment":"nextWorkingDay","weekend":["fri","sat"]}"""))
                val expected = MonthStartRule(25, StartDayAdjustment.NEXT_WORKING_DAY,
                    setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), setOf(holiday.date))
                assertEquals(expected, state.homeMonthStart.value)
                assertEquals(expected, home.monthStartRule(id))
                assertEquals(MonthStartRule(), home.monthStartRule("$id-other"))
                // Widgets are told once the new rule can be read, and again when only the holidays change.
                assertEquals(25, savedDay)
                savedDay = null
                state.setHolidays(emptyList())
                assertEquals(25, savedDay)
            }
        } finally {
            home.setHolidays(id, emptyList())
            home.setSummaryStartDay(id, 1)
            home.setStartDayAdjustment(id, StartDayAdjustment.NONE)
            home.setWeekendDays(id, MonthStartRule.DEFAULT_WEEKEND_DAYS)
        }
    }

    @Test fun switching_budgets_reloads_month_start_and_all_favorite_types() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val home = HomePreferences(context)
        val favorites = FavoritePreferences(context)
        val ids = listOf("navigation-state-test-a", "navigation-state-test-b")
        ids.forEachIndexed { index, id ->
            home.setSummaryStartDay(id, 10 + index)
            FavoritePreferences.Type.entries.forEach { type -> favorites.replace(id, type, setOf("$id-${type.name}")) }
        }
        val budget = mutableStateOf(ids.first())
        lateinit var state: HomeBudgetPreferencesState
        try {
            compose.setContent { state = rememberHomeBudgetPreferencesState(home, favorites, budget.value) {} }
            compose.runOnIdle {
                assertEquals(10, state.homeMonthStart.value.day)
                budget.value = ids.last()
            }
            compose.runOnIdle {
                assertEquals(11, state.homeMonthStart.value.day)
                assertEquals(setOf("${ids.last()}-CATEGORY"), state.favoriteCategoryIds.value)
                assertEquals(setOf("${ids.last()}-ACCOUNT"), state.favoriteAccountIds.value)
                assertEquals(setOf("${ids.last()}-REPORT"), state.favoriteReportIds.value)
            }
        } finally {
            ids.forEach { id ->
                home.setSummaryStartDay(id, 1)
                FavoritePreferences.Type.entries.forEach { type -> favorites.replace(id, type, emptySet()) }
            }
        }
    }
}
