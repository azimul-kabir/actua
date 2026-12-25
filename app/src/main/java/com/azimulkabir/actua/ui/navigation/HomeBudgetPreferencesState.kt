package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.azimulkabir.actua.data.budget.SyncedSettings
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.home.MonthStartSync
import com.azimulkabir.actua.data.home.Holiday
import com.azimulkabir.actua.data.home.HolidayCodec
import com.azimulkabir.actua.data.preferences.HomePreferences
import com.azimulkabir.actua.data.preferences.FavoritePreferences

/** Flow state retains its original navigation-composition lifetime and saveability. */
internal class HomeBudgetPreferencesState(
    private val homePreferences: HomePreferences,
    private val favoriteBudgetId: String,
    val homeMonthStart: MutableState<MonthStartRule>,
    val homeHolidays: MutableState<List<Holiday>>,
    val favoriteCategoryIds: MutableState<Set<String>>,
    val favoriteAccountIds: MutableState<Set<String>>,
    val favoriteReportIds: MutableState<Set<String>>,
    /** Called after the month start rule or its holidays are saved, here or by another device: widgets follow them. */
    private val onMonthStartSaved: () -> Unit,
) {
    fun setMonthStart(rule: MonthStartRule) {
        val clamped = rule.copy(day = rule.day.coerceIn(1, 31))
        homePreferences.setSummaryStartDay(favoriteBudgetId, clamped.day)
        homePreferences.setStartDayAdjustment(favoriteBudgetId, clamped.adjustment)
        homePreferences.setWeekendDays(favoriteBudgetId, clamped.weekendDays)
        homeMonthStart.value = clamped
        onMonthStartSaved()
    }

    /** Takes over a month start rule changed on another device; the holidays listed here are kept. */
    fun applySynced(applied: Map<String, String>) {
        val rule = applied[SyncedSettings.MONTH_START]?.let(MonthStartSync::decode) ?: return
        setMonthStart(rule.copy(holidays = homeMonthStart.value.holidays))
    }

    fun setHolidays(holidays: List<Holiday>) {
        val normalized = HolidayCodec.normalize(holidays)
        homePreferences.setHolidays(favoriteBudgetId, normalized)
        homeHolidays.value = normalized
        homeMonthStart.value = homeMonthStart.value.copy(holidays = normalized.mapTo(mutableSetOf()) { it.date })
        onMonthStartSaved()
    }
}

/**
 * What Dates & schedules shows and changes. One object, because AppNavigation's content lambda captures nearly as many
 * values as a JVM method can take (255), and the class fails to load past that.
 */
internal class DateSettings(
    val monthStart: MonthStartRule,
    val onMonthStartChange: (MonthStartRule) -> Unit,
    val holidays: List<Holiday>,
    val onHolidaysChange: (List<Holiday>) -> Unit,
    val budgetFollowsMonthStart: Boolean,
    /** Null without an open budget. */
    val onBudgetFollowsMonthStartChange: ((Boolean) -> Unit)?,
)

@Composable
internal fun rememberHomeBudgetPreferencesState(homePreferences: HomePreferences, favoritePreferences: FavoritePreferences, favoriteBudgetId: String, onMonthStartSaved: () -> Unit): HomeBudgetPreferencesState =
    HomeBudgetPreferencesState(
        homePreferences = homePreferences,
        favoriteBudgetId = favoriteBudgetId,
        homeMonthStart = remember(favoriteBudgetId) { mutableStateOf(homePreferences.monthStartRule(favoriteBudgetId)) },
        homeHolidays = remember(favoriteBudgetId) { mutableStateOf(homePreferences.holidays(favoriteBudgetId)) },
        favoriteCategoryIds = remember(favoriteBudgetId) {
            mutableStateOf(favoritePreferences.ids(favoriteBudgetId, FavoritePreferences.Type.CATEGORY))
        },
        favoriteAccountIds = remember(favoriteBudgetId) {
            mutableStateOf(favoritePreferences.ids(favoriteBudgetId, FavoritePreferences.Type.ACCOUNT))
        },
        favoriteReportIds = remember(favoriteBudgetId) {
            mutableStateOf(favoritePreferences.ids(favoriteBudgetId, FavoritePreferences.Type.REPORT))
        },
        onMonthStartSaved = onMonthStartSaved,
    )
