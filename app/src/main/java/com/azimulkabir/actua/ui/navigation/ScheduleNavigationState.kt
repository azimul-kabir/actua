package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.azimulkabir.actua.data.schedules.SchedulePrefill

/** A screen as the main navigation finds it: [detail] over the tab [destination], or the tab itself. */
internal data class ScreenPlace(val detail: DetailDestination, val destination: MainDestination)

/** Flow state retains its original navigation-composition lifetime and saveability. */
internal class ScheduleNavigationState(
    val editingScheduleId: MutableState<String?>,
    val scheduleReturnsToBills: MutableState<Boolean>,
    val scheduleReturnsToTransactions: MutableState<Boolean>,
    val scheduleReturnsToTransactionsTab: MutableState<Boolean>,
    val billsCalendarReturnsToSchedules: MutableState<Boolean>,
    val scheduleRuleId: MutableState<String?>,
    /** Name of the [DetailDestination] a Reports card opened the schedule editor from; null when it didn't. */
    val scheduleReturnsToReports: MutableState<String?> = mutableStateOf(null),
    /** The rule Global Search opened, if any. Closing it shows the rules, not a schedule. */
    val ruleOpenedFromSearch: MutableState<String?> = mutableStateOf(null),
) {
    fun returnFromRule(onDetailChange: (DetailDestination) -> Unit) {
        val fromSearch = scheduleRuleId.value != null && scheduleRuleId.value == ruleOpenedFromSearch.value
        scheduleRuleId.value = null
        ruleOpenedFromSearch.value = null
        onDetailChange(if (fromSearch) DetailDestination.Rules else DetailDestination.EditSchedule)
    }

    /** Where [returnFromEditor] leads from [destination]. */
    fun editorReturn(destination: MainDestination): ScreenPlace {
        val reports = scheduleReturnsToReports.value
        return when {
            reports != null -> ScreenPlace(DetailDestination.valueOf(reports), MainDestination.Reports)
            scheduleReturnsToTransactionsTab.value -> ScreenPlace(DetailDestination.Main, MainDestination.Transactions)
            scheduleReturnsToTransactions.value -> ScreenPlace(DetailDestination.Transactions, destination)
            scheduleReturnsToBills.value -> ScreenPlace(
                if (destination == MainDestination.Bills) DetailDestination.Main else DetailDestination.BillsCalendar, destination,
            )
            else -> ScreenPlace(DetailDestination.Schedules, destination)
        }
    }

    fun returnFromEditor(
        destination: MainDestination,
        onDestinationChange: (MainDestination) -> Unit,
        onDetailChange: (DetailDestination) -> Unit,
    ) {
        val place = editorReturn(destination)
        if (place.destination != destination) onDestinationChange(place.destination)
        onDetailChange(place.detail)
        scheduleReturnsToBills.value = false
        scheduleReturnsToTransactions.value = false
        scheduleReturnsToTransactionsTab.value = false
        scheduleReturnsToReports.value = null
    }
}

@Composable
internal fun rememberScheduleNavigationState(): ScheduleNavigationState =
    ScheduleNavigationState(
        editingScheduleId = rememberSaveable { mutableStateOf<String?>(null) },
        scheduleReturnsToBills = rememberSaveable { mutableStateOf(false) },
        scheduleReturnsToTransactions = rememberSaveable { mutableStateOf(false) },
        scheduleReturnsToTransactionsTab = rememberSaveable { mutableStateOf(false) },
        billsCalendarReturnsToSchedules = rememberSaveable { mutableStateOf(false) },
        scheduleRuleId = rememberSaveable { mutableStateOf<String?>(null) },
        scheduleReturnsToReports = rememberSaveable { mutableStateOf<String?>(null) },
        ruleOpenedFromSearch = rememberSaveable { mutableStateOf<String?>(null) },
    )

/** Keeps the transaction-derived schedule draft across rotation and process death. */
internal val SchedulePrefillSaver = androidx.compose.runtime.saveable.listSaver<SchedulePrefill?, Any>(
    save = { prefill ->
        if (prefill == null) emptyList()
        else listOf(prefill.payeeName, prefill.accountName, prefill.amountCents, prefill.startDate.yyyymmdd)
    },
    restore = { saved ->
        if (saved.size != 4) null
        else com.azimulkabir.actua.data.schedules.DayDate.fromYyyymmdd(saved[3] as Int)?.let {
            SchedulePrefill(saved[0] as String, saved[1] as String, saved[2] as Long, it)
        }
    },
)
