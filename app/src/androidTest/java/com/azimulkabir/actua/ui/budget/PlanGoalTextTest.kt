package com.azimulkabir.actua.ui.budget

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.preferences.BudgetDisplayOptions
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetGroup
import com.azimulkabir.actua.model.BudgetTarget
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The Plan view names a category's goal type under its name only while goal icons are off. */
@RunWith(AndroidJUnit4::class)
class PlanGoalTextTest {
    @get:Rule val compose = createComposeRule()

    private var design by mutableStateOf(DesignStyle.Classic)
    private var showIcons by mutableStateOf(true)

    @Test fun theGoalTypeIsEitherAnIconOrText() {
        val groups = listOf(
            BudgetGroup("Bills", listOf(
                BudgetCategory(name = "Rent", assigned = 100, spent = 0, target = BudgetTarget(BudgetTarget.Type.FIXED, 100_00)),
            )),
        )
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides design) {
                MaterialTheme {
                    BudgetScreen(groups = groups, budgetView = "Plan",
                        displayOptions = BudgetDisplayOptions(showGoalIcons = showIcons))
                }
            }
        }

        DesignStyle.entries.forEach { style ->
            listOf(true, false).forEach { icons ->
                compose.runOnIdle { design = style; showIcons = icons }
                compose.waitForIdle()
                compose.onAllNodesWithText("Rent", useUnmergedTree = true).assertCountEquals(1)
                compose.onAllNodesWithText("Fixed amount", useUnmergedTree = true).assertCountEquals(if (icons) 0 else 1)
                if (!icons) compose.onAllNodesWithContentDescription("Fixed amount", useUnmergedTree = true).assertCountEquals(0)
            }
        }
    }
}
