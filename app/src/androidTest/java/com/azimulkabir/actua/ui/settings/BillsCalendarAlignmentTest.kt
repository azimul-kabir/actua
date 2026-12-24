package com.azimulkabir.actua.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.schedules.BillCalendarItem
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.data.schedules.ScheduleStatus
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillsCalendarAlignmentTest {
    @get:Rule val compose = createComposeRule()

    @Test fun amountSeparatorAndDueLabelShareABaselineInBothTabs() {
        val today = DayDate.today()
        val recurring = BillCalendarItem(
            "rent", today.addingDays(5), "Rent fixture", -1_234L, null, null, ScheduleStatus.UPCOMING,
        )
        val cardBill = BillCalendarItem(
            "card", today.addingDays(7), "Card fixture", -4_567L, null, null, ScheduleStatus.UPCOMING,
            isCreditCard = true,
        )
        compose.setContent {
            MaterialTheme {
                BillsCalendarScreen(
                    loadItems = { _, _, cardMode -> listOf(if (cardMode) cardBill else recurring) },
                    refreshKey = 0, hideDecimalPlaces = false, onBack = {},
                    onAddSchedule = {}, onConfigureCards = {}, onEditSchedule = {},
                    onPost = { _, _ -> }, onSkip = {}, onDelete = {},
                )
            }
        }

        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        for ((bill, days) in listOf(recurring to 5, cardBill to 7)) {
            if (bill.isCreditCard) {
                compose.onNodeWithText(resources.getString(R.string.fs_card_bills)).performScrollTo().performClick()
            }
            val amount = formatMoneyCents(bill.amountCents, false)
            val due = resources.getQuantityString(R.plurals.fs_due_in_days, days, days)
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(amount, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(amount, useUnmergedTree = true).performScrollTo()
            assertEquals(baseline(amount), baseline("·"), 1f)
            assertEquals(baseline(amount), baseline(due), 1f)
        }
    }

    @Test fun expressiveChoosesADayAndClearsItWithTheMonth() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val today = DayDate.today()
        val paid = BillCalendarItem("rent", today, "Paid fixture", -1_234L, null, null, ScheduleStatus.PAID)
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    BillsCalendarScreen(
                        loadItems = { _, _, _ -> listOf(paid) },
                        refreshKey = 0, hideDecimalPlaces = false, onBack = null,
                        onAddSchedule = {}, onConfigureCards = {}, onEditSchedule = {},
                        onPost = { _, _ -> }, onSkip = {}, onDelete = {},
                    )
                }
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Paid fixture").fetchSemanticsNodes().isNotEmpty() }
        // Not today, whose number is also on the bill itself.
        val day = if (today.day == 15) 16 else 15
        val chosen = resources.getString(R.string.fs_day_filter, day)

        compose.onNodeWithText("$day").performClick()
        compose.onNodeWithText("$day").assertIsSelected()
        compose.onNodeWithText(chosen).assertExists()

        compose.onNodeWithContentDescription(resources.getString(R.string.fs_next_month)).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("$day").assertIsNotSelected()
        compose.onNodeWithText(chosen).assertDoesNotExist()
    }

    private fun baseline(text: String): Float {
        val node = compose.onNodeWithText(text, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return node.fetchSemanticsNode().boundsInRoot.top + layouts.single().firstBaseline
    }
}
