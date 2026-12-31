package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.insights.InsightsEngine
import com.azimulkabir.actua.data.insights.YearInMoney
import com.azimulkabir.actua.data.insights.YearStory
import com.azimulkabir.actua.ui.year.YearInMoneyDialog
import com.azimulkabir.actua.ui.year.YearInMoneyOffer
import com.azimulkabir.actua.ui.year.YearInMoneyPreferences
import java.time.LocalDate

/** Works out and shows the story of [year] (#2473) over the screen that opened it. */
@Composable
internal fun YearInMoneyHost(
    repository: ActuaRepository, dataVersion: Int, year: Int, monthStart: MonthStartRule, hideDecimalPlaces: Boolean, onDismiss: () -> Unit,
) {
    val loaded = rememberLoaded<Loaded?>(repository, dataVersion, monthStart, initial = null, selectionKey = year) {
        Loaded(repository.yearInMoney(year, monthStart))
    }
    YearInMoneyDialog(loaded?.story, loaded = loaded != null, hideDecimals = hideDecimalPlaces, onDismiss = onDismiss)
}

private class Loaded(val story: YearStory?)

/**
 * Home's offer of the story from late December to the end of January, until it is dismissed for that year. Shows
 * the story itself once opened. Null out of season, and while the year has too little data.
 */
@Composable
internal fun rememberHomeYearOffer(
    repository: ActuaRepository, dataVersion: Int, today: LocalDate, monthStart: MonthStartRule, hideDecimalPlaces: Boolean,
): YearInMoneyOffer? {
    val context = LocalContext.current
    val preferences = remember(context) { YearInMoneyPreferences(context) }
    var dismissed by remember { mutableStateOf(preferences.dismissedYear) }
    var open by rememberSaveable { mutableStateOf(false) }
    val year = YearInMoney.homeYear(today)?.takeIf { it > dismissed }
    // Checked once for each budget, not after every edit: a whole year's figures don't come and go.
    val checked = rememberLoaded<Boolean?>(repository, initial = null, enabled = year != null, selectionKey = year) {
        year != null && YearInMoney.hasEnough(InsightsEngine(repository.insightsData(today), monthStart = monthStart), year)
    }
    // The last answer stands in until then, so that Home's list has the same items when its scroll place is restored.
    var lastEnough by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(checked) { checked?.let { lastEnough = it } }
    if (year == null || !(checked ?: lastEnough)) return null
    if (open) YearInMoneyHost(repository, dataVersion, year, monthStart, hideDecimalPlaces, onDismiss = { open = false })
    return YearInMoneyOffer(
        year = year,
        onOpen = { open = true },
        onDismiss = {
            preferences.dismissedYear = year
            dismissed = year
        },
    )
}
