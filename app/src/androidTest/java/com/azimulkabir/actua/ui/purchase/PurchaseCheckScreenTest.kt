package com.azimulkabir.actua.ui.purchase

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.insights.MonthOutlook
import com.azimulkabir.actua.data.purchase.PurchaseBill
import com.azimulkabir.actua.data.purchase.PurchaseBudget
import com.azimulkabir.actua.data.purchase.PurchaseCategory
import com.azimulkabir.actua.model.PickerChoice
import com.azimulkabir.actua.model.PickerChoices
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PurchaseCheckScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val choices = PickerChoices(
        listOf(PickerChoice("clothes", "Clothes", "Clothes"), PickerChoice("food", "Food", "Food")),
    )
    private val added = mutableListOf<Long>()
    private val covered = mutableListOf<Pair<String?, Long>>()

    private fun text(id: Int, vararg args: Any) = rule.activity.getString(id, *args)

    private fun show(clothes: Long, bills: List<PurchaseBill> = emptyList(), toBudget: Long? = 5_000) {
        val budget = PurchaseBudget(
            categories = listOf(PurchaseCategory("clothes", "Clothes", clothes), PurchaseCategory("food", "Food", 90_000)),
            bills = bills,
            toBudgetCents = toBudget,
            outlook = MonthOutlook(0, 0, 15, 31, emptyList(), 0),
            monthEnd = LocalDate.of(2026, 12, 31),
            nextMonthStart = LocalDate.of(2027, 1, 1),
        )
        rule.setContent {
            MaterialTheme {
                PurchaseCheckScreen(
                    budget = budget, categoryChoices = choices, lastCategoryId = "clothes", hideDecimalPlaces = false,
                    conventionalAmountEntry = false, scanner = null, onBack = {}, onCategoryPicked = {},
                    onAdd = { added += it.priceCents },
                    onCoverAndAdd = { check, source -> covered += source.categoryId to check.shortCents },
                )
            }
        }
    }

    /** Types 20.00 on the keypad, which opens by itself when there is no scanner. */
    private fun typePrice() {
        rule.onNodeWithText("2").performClick()
        repeat(3) { rule.onNodeWithText("0").performClick() }
        rule.onNodeWithContentDescription("Done").performClick()
        rule.waitForIdle()
    }

    @Test fun aPriceThatFitsIsReadAsOneSentenceAndAdded() {
        show(clothes = 5_000, bills = listOf(PurchaseBill("clothes", "Tailor", LocalDate.of(2026, 12, 20), 1_000)))
        typePrice()
        rule.onNodeWithTag("purchaseResult").assertContentDescriptionContains(text(R.string.purchase_fits), substring = true)
        rule.onNodeWithTag("purchaseResult").assertContentDescriptionContains("20.00", substring = true)
        rule.onNodeWithText("Tailor").performScrollTo()
        rule.onNodeWithText(text(R.string.purchase_add)).performClick()
        rule.runOnIdle { assertEquals(listOf(2_000L), added) }
    }

    @Test fun aShortfallIsCoveredFromTheChosenPlace() {
        show(clothes = 500)
        typePrice()
        rule.onNodeWithTag("purchaseResult").assertContentDescriptionContains("15.00", substring = true)
        rule.onNodeWithText(text(R.string.purchase_to_budget)).performScrollTo()
        rule.onNodeWithText("Food").performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.purchase_cover_and_add)).performClick()
        rule.runOnIdle {
            assertEquals(listOf<Pair<String?, Long>>("food" to 1_500L), covered)
            assertTrue(added.isEmpty())
        }
    }

    @Test fun aTrackingBudgetShowsTheResultOnly() {
        show(clothes = 500, toBudget = null)
        typePrice()
        rule.onNodeWithTag("purchaseResult").assertExists()
        rule.onNodeWithText(text(R.string.purchase_cover_from)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.purchase_no_cover)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.purchase_cover_and_add)).assertDoesNotExist()
    }
}
