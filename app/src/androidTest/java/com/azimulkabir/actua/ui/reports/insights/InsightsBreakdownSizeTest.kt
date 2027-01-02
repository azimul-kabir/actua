package com.azimulkabir.actua.ui.reports.insights

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.insights.SpendingBreakdown
import com.azimulkabir.actua.data.insights.SpendingSlice
import com.azimulkabir.actua.model.ReportCategory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InsightsBreakdownSizeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun theTenLargestCategoriesAreListedAndTheRestOpenFromOther() {
        // 13 categories from 1,300.00 down to 100.00, so Other is 300.00 + 200.00 + 100.00.
        val slices = (13 downTo 1).map { SpendingSlice("c$it", "Category $it", it * 100_00L, 0.0, listOf("tx$it")) }
        var opened: ReportCategory? = null
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SpendingCards(
                        SpendingBreakdown(slices.sumOf { it.cents }, slices, emptyList()),
                        hideDecimals = false, onDrill = { opened = it },
                    )
                }
            }
        }
        (13 downTo 4).forEach { compose.onNodeWithText("Category $it").assertExists() }
        (3 downTo 1).forEach { compose.onNodeWithText("Category $it").assertDoesNotExist() }

        compose.onNodeWithText("Other").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(600_00L, opened?.spentCents)
            assertEquals(listOf("tx3", "tx2", "tx1"), opened?.transactionIds)
        }
    }
}
