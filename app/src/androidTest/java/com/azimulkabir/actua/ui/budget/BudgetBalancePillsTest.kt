package com.azimulkabir.actua.ui.budget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.preferences.BudgetDisplayOptions
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetGroup
import com.azimulkabir.actua.model.BudgetOverview
import com.azimulkabir.actua.ui.components.CurrencyDisplay
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * #1090: with "Show balance pills" off, balances in both budget views (and the table overview's
 * Balance) are drawn without a pill fill but in the same place; the To budget chip keeps its fill.
 * In the new design the overview's Balance never has a pill.
 */
@RunWith(AndroidJUnit4::class)
class BudgetBalancePillsTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousCurrency = CurrencyDisplay.code
    private val showPills = mutableStateOf(true)

    @Before fun useUsd() {
        previousCurrency = CurrencyDisplay.code
        CurrencyDisplay.code = "USD"
    }

    @After fun restoreCurrency() {
        CurrencyDisplay.code = previousCurrency
    }

    private val groups = listOf(
        BudgetGroup(
            name = "Bills",
            categories = listOf(
                BudgetCategory(name = "Rent", assigned = 1_100, spent = 1_000),
                BudgetCategory(name = "Dining", assigned = 50, spent = 120),
            ),
        ),
    )
    private val overview = BudgetOverview(
        toBudgetCents = 4_321_00L,
        budgetedCents = 1_150_00L,
        spentCents = -1_120_00L,
        availableCents = 9_876_54L,
    )
    private val shortOverview = overview.copy(availableCents = -66_265_50L)
    // Getters, not initializers: these must format after useUsd() sets the currency.
    private val positiveBalance get() = formatMoneyCents(100_00L, false)
    private val negativeBalance get() = formatMoneyCents(-70_00L, false)
    private val overviewBalance get() = formatMoneyCents(9_876_54L, false)
    private val shortBalance get() = formatMoneyCents(-66_265_50L, false)
    private val toBudget get() = formatMoneyCents(4_321_00L, false)

    private fun setBudget(
        view: String,
        overview: BudgetOverview = this.overview,
        design: DesignStyle = DesignStyle.Classic,
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides design) { MaterialTheme {
                // Wide enough that every row keeps one line (none stack).
                Box(Modifier.width(600.dp)) {
                    BudgetScreen(
                        groups = groups,
                        overview = overview,
                        budgetView = view,
                        displayOptions = BudgetDisplayOptions(
                            showSpent = false,
                            showGroupTotals = false,
                            showBalancePills = showPills.value,
                            // The overspent banner repeats "−$70.00" on its own tinted background.
                            showBudgetStatusBanners = false,
                        ),
                    )
                }
            } }
        }
        compose.waitForIdle()
    }

    private fun bounds(amount: String): Rect =
        compose.onAllNodesWithText(amount, useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot

    /** The color in a pill's bottom padding (2–3dp), just under [amount]'s text. */
    private fun insidePill(amount: String): Int = pixelBelow(amount, 1)

    /**
     * The row's (or card's) own background just under [amount]'s pill. Sampled below rather than
     * beside it, since a neighbouring column's digits can sit anywhere to its side. The compact
     * table overview has less padding below its pill than the category rows do.
     */
    private fun besidePill(amount: String): Int = pixelBelow(amount, if (amount in listOf(overviewBalance, shortBalance)) 5 else 7)

    private fun pixelBelow(amount: String, dp: Int): Int {
        val box = bounds(amount)
        val px = with(compose.density) { dp.dp.toPx() }
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        return pixels[box.center.x.toInt(), (box.bottom + px).toInt()].toArgb()
    }

    /** How far below the middle of its pill [amount]'s digits sit, in pixels (negative is above). */
    private fun digitsBelowPillCenter(amount: String): Float {
        val box = bounds(amount)
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        // Just inside the pill's left padding, clear of the digits and the rounded corners.
        val edge = (box.left - with(compose.density) { 1.dp.toPx() }).toInt()
        val fill = pixels[edge, box.center.y.toInt()]
        var top = box.center.y.toInt()
        while (pixels[edge, top - 1] == fill) top--
        var bottom = box.center.y.toInt()
        while (pixels[edge, bottom + 1] == fill) bottom++
        // The last digit before the currency sign: only digits, whose ink stands on the baseline.
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onAllNodesWithText(amount, useUnmergedTree = true)[0]
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val digit = layouts.single().getBoundingBox(amount.indexOfLast { it.isDigit() })
        val inked = (top..bottom).filter { y ->
            ((box.left + digit.left).toInt() + 1 until (box.left + digit.right).toInt()).any { x -> pixels[x, y] != fill }
        }
        return (inked.first() + inked.last()) / 2f - (top + bottom) / 2f
    }

    private fun assertPillsFollowTheOption(balances: List<String>) {
        val positions = balances.map { bounds(it) }
        balances.forEach { assertNotEquals("$it should sit on a pill", besidePill(it), insidePill(it)) }

        compose.runOnIdle { showPills.value = false }
        compose.waitForIdle()

        balances.forEach { assertEquals("$it should have no pill", besidePill(it), insidePill(it)) }
        assertEquals("amounts should stay aligned", positions, balances.map { bounds(it) })
    }

    @Test fun tableViewDropsBalancePills() {
        setBudget("Table")
        val toBudgetChip = insidePill(toBudget)
        assertPillsFollowTheOption(listOf(positiveBalance, negativeBalance, overviewBalance))
        assertEquals("To budget keeps its chip", toBudgetChip, insidePill(toBudget))
    }

    @Test fun tableOverviewOverspentBalanceHasNoPillInTheNewDesign() {
        setBudget("Table", shortOverview, DesignStyle.Expressive)
        assertEquals(besidePill(shortBalance), insidePill(shortBalance))
    }

    /** The taka sign comes from a fallback font with a taller line than the digits' own. */
    @Test fun digitsAreCenteredInTheirPillsWithAFallbackCurrencySign() {
        CurrencyDisplay.code = "BDT"
        setBudget("Table", shortOverview, DesignStyle.Expressive)
        listOf(positiveBalance, negativeBalance).forEach {
            assertEquals("$it is off center", 0f, digitsBelowPillCenter(it), with(compose.density) { 1.dp.toPx() })
        }
    }

    @Test fun planViewDropsBalancePills() {
        setBudget("Plan")
        assertPillsFollowTheOption(listOf(positiveBalance, negativeBalance))
    }
}
