package com.azimulkabir.actua.ui.budget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.model.BudgetProgressState
import com.azimulkabir.actua.model.TargetFunding
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A goal icon is as tall as the font size of the amount beside it, in every view and design. */
@RunWith(AndroidJUnit4::class)
class GoalIconSizeTest {
    @get:Rule val compose = createComposeRule()

    private data class Case(
        val name: String, val design: DesignStyle, val size: Int, val table: Boolean,
        val ring: Boolean = false, val fontScale: Float = 1f, val width: Dp? = null,
    )

    private val amount = 1_234_567_89L
    private var case by mutableStateOf(Case("", DesignStyle.Classic, 14, table = false))

    private fun setContent() = compose.setContent {
        CompositionLocalProvider(
            LocalDesignStyle provides case.design,
            LocalDensity provides Density(density = 4f, fontScale = case.fontScale),
        ) {
            MaterialTheme {
                Box(case.width?.let { Modifier.width(it) } ?: Modifier) {
                    BalancePill(
                        amount, false,
                        if (case.ring) BudgetProgressState.GOAL_IN_PROGRESS else BudgetProgressState.GOAL_REACHED,
                        textStyle = TextStyle(fontSize = case.size.sp), tableAmount = case.table,
                        targetFunding = if (case.ring) TargetFunding.PARTIAL else TargetFunding.REACHED,
                        goalFraction = if (case.ring) 0.4f else null,
                    )
                }
            }
        }
    }

    private fun show(next: Case) {
        compose.runOnIdle { case = next }
        compose.waitForIdle()
    }

    private fun icon() = compose.onNodeWithContentDescription(if (case.ring) "40% funded" else "Goal reached", useUnmergedTree = true)

    private fun iconSize() = icon().fetchSemanticsNode().size.height.toFloat()

    private fun fontSize(): Float {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(formatMoneyCents(amount, false), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return with(results.single().layoutInput) { with(density) { style.fontSize.toPx() } }
    }

    /** Home, the Plan view and the table view. */
    private val views = listOf(Triple("Home", 16, false), Triple("Plan", 14, false), Triple("Table", 13, true))

    private fun cases(fontScale: Float = 1f, width: (Int) -> Dp? = { null }) = DesignStyle.entries.flatMap { design ->
        views.flatMap { (name, size, table) ->
            listOf(false, true).map { Case("$name $design ring=$it", design, size, table, it, fontScale, width(size)) }
        }
    }

    @Test fun theIconIsAsTallAsTheAmountsFontSize() {
        setContent()
        cases().forEach {
            show(it)
            assertEquals(it.name, it.size * 4f, iconSize(), 1f)
            assertEquals(it.name, fontSize(), iconSize(), 1f)
        }
    }

    @Test fun theIconGrowsWithLargeText() {
        setContent()
        cases(fontScale = 2f).forEach {
            show(it)
            assertTrue("${it.name} did not grow", iconSize() > it.size * 4f * 1.3f)
            assertEquals(it.name, fontSize(), iconSize(), 1f)
        }
    }

    @Test fun theIconShrinksWithAnAmountThatHasToFit() {
        setContent()
        cases(width = { (it * 5.5f + 16).dp }).forEach {
            show(it)
            assertTrue("${it.name} did not shrink", fontSize() < it.size * 4f * 0.95f)
            // The amount shrinks in steps, so the two can be a step apart.
            assertEquals(it.name, fontSize(), iconSize(), 3f)
        }
    }

    @Test fun theRingAndTheCheckMarkLookTheSameSize() {
        setContent()
        fun drawnWidth(ring: Boolean): Int {
            show(Case("", DesignStyle.Expressive, 16, table = false, ring = ring))
            val pixels = icon().captureToImage().toPixelMap()
            val background = pixels[0, 0]
            val columns = (0 until pixels.width).filter { x -> (0 until pixels.height).any { y -> pixels[x, y] != background } }
            return columns.last() - columns.first() + 1
        }
        assertEquals(drawnWidth(ring = false).toFloat(), drawnWidth(ring = true).toFloat(), 2f)
    }
}
