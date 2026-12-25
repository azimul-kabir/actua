package com.azimulkabir.actua.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.home.MonthStartRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BudgetFollowsMonthStartRowTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test fun turningItOnAsksFirstAndTurningItOffDoesNot() {
        val changes = mutableListOf<Boolean>()
        var follows by mutableStateOf(false)
        compose.setContent { BudgetFollowsMonthStartRow(MonthStartRule(25), follows) { changes += it; follows = it } }

        compose.onNodeWithTag("budgetFollowsMonthStart").performClick()
        compose.onNodeWithText(text(R.string.common_cancel)).performClick()
        compose.runOnIdle { assertEquals(emptyList<Boolean>(), changes) }

        compose.onNodeWithTag("budgetFollowsMonthStart").performClick()
        compose.onNodeWithText(text(R.string.budget_follows_month_start_confirm)).performClick()
        compose.runOnIdle { assertEquals(listOf(true), changes) }

        compose.onNodeWithTag("budgetFollowsMonthStart").performClick()
        compose.runOnIdle { assertEquals(listOf(true, false), changes) }
    }

    @Test fun itNeedsAStartDayOtherThanTheCalendarMonths() {
        compose.setContent { BudgetFollowsMonthStartRow(MonthStartRule(), false) {} }
        compose.onNodeWithTag("budgetFollowsMonthStart").assertIsOff().assertIsNotEnabled()
    }
}
