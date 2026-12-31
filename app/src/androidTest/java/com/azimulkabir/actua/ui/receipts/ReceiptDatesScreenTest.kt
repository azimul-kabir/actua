package com.azimulkabir.actua.ui.receipts

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.receipts.ReceiptDates
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.formatDate
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiptDatesScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun transaction(id: String, payee: String) =
        Transaction(id, "2026-12-31", payee, "Shopping", "Checking", amount = -50, cleared = true)

    @Test fun receiptsShowTheirDatesAndOpen() {
        val today = LocalDate.of(2027, 1, 10)
        val opened = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                ReceiptDatesScreen(
                    receipts = listOf(
                        transaction("a", "Headphone shop") to ReceiptDates(returnBy = today.plusDays(4)),
                        transaction("b", "Shoe shop") to ReceiptDates(returnBy = today.minusDays(4)),
                    ),
                    hideDecimalPlaces = false, remindersOn = false, onOpen = { opened += it.id }, onBack = {}, today = today,
                )
            }
        }
        fun text(id: Int, vararg values: Any) = compose.activity.getString(id, *values)
        compose.onNodeWithText(text(R.string.receipt_dates_reminders_off)).assertExists()
        compose.onNodeWithText(text(R.string.receipt_dates_past)).assertExists()
        compose.onNodeWithText(text(R.string.receipt_dates_return_by, formatDate(today.plusDays(4)))).assertExists()
        compose.onNodeWithText("Headphone shop").performScrollTo().performClick()
        assertEquals(listOf("a"), opened)
    }
}
