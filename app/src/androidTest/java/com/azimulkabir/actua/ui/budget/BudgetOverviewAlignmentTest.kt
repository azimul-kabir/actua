package com.azimulkabir.actua.ui.budget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.BudgetDisplayOptions
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetGroup
import com.azimulkabir.actua.model.BudgetOverview
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BudgetOverviewAlignmentTest {
    @get:Rule val compose = createComposeRule()

    private fun overviewLabelTop(label: String): Float =
        compose.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes().minOf { it.boundsInRoot.top }

    /** Column labels come from resources, so assertions follow the app language. */
    private fun label(resId: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(resId)

    @Test fun zeroReadyToBudgetInPlanUsesMutedText() {
        val colors = lightColorScheme()
        compose.setContent {
            MaterialTheme(colorScheme = colors) {
                BudgetScreen(
                    groups = emptyList(),
                    overview = BudgetOverview(0L, 40_000L, -10_000L, 30_000L),
                    budgetView = "Plan",
                    displayOptions = BudgetDisplayOptions(showBudgetStatusBanners = false),
                )
            }
        }

        val pixels = compose.onNodeWithText(formatMoneyCents(0L, false), useUnmergedTree = true)
            .captureToImage().toPixelMap()
        assertTrue("Ready to budget should render its zero amount in muted text",
            (0 until pixels.height).any { y ->
                (0 until pixels.width).any { x -> pixels[x, y] == colors.onSurfaceVariant }
            },
        )
    }

    @Test fun overviewLabelsShareOneLineInTheColumnsLayout() {
        compose.setContent {
            MaterialTheme {
                // requiredWidth: a small device's screen must not clamp this below the columns layout.
                Box(Modifier.requiredWidth(600.dp)) {
                    BudgetScreen(
                        groups = listOf(
                            BudgetGroup(name = "Bills", categories = listOf(BudgetCategory(name = "Rent", assigned = 1_100, spent = 1_100))),
                        ),
                        overview = BudgetOverview(
                            toBudgetCents = 0L, budgetedCents = 290_000L, spentCents = -165_456L, availableCents = 1_366_500L,
                        ),
                        budgetView = "Table",
                        displayOptions = BudgetDisplayOptions(showSpent = true, showGroupTotals = true),
                    )
                }
            }
        }
        compose.waitForIdle()
        val tops = listOf(
            label(R.string.budget_to_budget),
            label(R.string.budget_budgeted),
            label(R.string.budget_spent),
            label(R.string.budget_balance),
        ).map(::overviewLabelTop)
        tops.forEach { assertEquals("labels are on different lines: $tops", tops.first(), it, 1f) }
    }

    @Test fun theToBudgetAmountIsAStepLargerThanTheOthersInTheNewDesignOnly() {
        var design by mutableStateOf(DesignStyle.Classic)
        compose.setContent {
            // On a low-density screen the digits' widths are rounded to whole pixels, too coarse to compare sizes.
            CompositionLocalProvider(LocalDesignStyle provides design, LocalDensity provides Density(density = 4f, fontScale = 1f)) {
                MaterialTheme {
                    Box(Modifier.requiredSize(600.dp, 800.dp)) {
                        BudgetScreen(
                            groups = emptyList(),
                            overview = BudgetOverview(123_456L, 123_456L, 123_456L, 123_456L),
                            budgetView = "Table",
                            displayOptions = BudgetDisplayOptions(showSpent = true, showBudgetStatusBanners = false),
                        )
                    }
                }
            }
        }

        DesignStyle.entries.forEach { style ->
            compose.runOnIdle { design = style }
            compose.waitForIdle()
            val amounts = compose.onAllNodesWithText(formatMoneyCents(123_456L, false), useUnmergedTree = true)
            val count = amounts.fetchSemanticsNodes().size
            assertEquals("$style: To budget, Budgeted, Spent and Balance", 4, count)
            val widths = (0 until count).map { index ->
                val results = mutableListOf<TextLayoutResult>()
                amounts[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
                results.single().multiParagraph.let { it.getLineRight(0) - it.getLineLeft(0) }
            }
            // To budget comes first and Balance last; both have the same weight, so their widths compare their sizes.
            val expected = if (style == DesignStyle.Expressive) 15f / 13f else 1f
            assertEquals("$style: $widths", expected, widths.first() / widths.last(), 0.03f)
        }
    }

    @Test fun stackedOverviewUsesOneTappableSummaryLine() {
        val overview = BudgetOverview(23_000L, 45_000L, -30_000L, 15_000L)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                MaterialTheme {
                    Box(Modifier.requiredWidth(320.dp)) {
                        BudgetScreen(
                            groups = emptyList(),
                            overview = overview,
                            budgetView = "Table",
                            displayOptions = BudgetDisplayOptions(flatTable = true, showSpent = true),
                        )
                    }
                }
            }
        }

        val lead = label(R.string.budget_to_budget)
        val amount = formatMoneyCents(23_000L, false)
        val summary = compose.onNode(hasText(lead) and hasText(amount) and hasClickAction())
        val labelBounds = compose.onNodeWithText(lead, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val amountBounds = compose.onNodeWithText(amount, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("The amount should sit beside its label", labelBounds.right < amountBounds.left)
        assertTrue("The label and amount should overlap vertically", labelBounds.bottom > amountBounds.top)
        val target = summary.getUnclippedBoundsInRoot()
        assertTrue("The summary should keep a 48 dp touch target", target.bottom - target.top >= 48.dp)

        summary.performClick()
        compose.onNodeWithText(label(R.string.budget_summary)).assertIsDisplayed()
    }
}
