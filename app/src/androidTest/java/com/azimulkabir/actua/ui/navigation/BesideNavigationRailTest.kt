package com.azimulkabir.actua.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.width
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BesideNavigationRailTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var railVisible by mutableStateOf(true)
    private var selected by mutableIntStateOf(0)

    private fun show() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    BesideNavigationRail(
                        railVisible = railVisible,
                        tabs = {
                            listOf("Home", "Budget").forEachIndexed { index, name ->
                                BottomTabBarItem(
                                    regular = true,
                                    selected = selected == index,
                                    onClick = { selected = index },
                                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                                    label = { Text(name) },
                                )
                            }
                        },
                    ) {
                        var taps by remember { mutableIntStateOf(0) }
                        Text("Tapped $taps", Modifier.clickable { taps++ })
                    }
                }
            }
        }
    }

    @Test fun tabsOpenFromTheRailAndItsButtonWidensIt() {
        show()
        composeRule.onNodeWithText("Budget").performClick()
        composeRule.onNodeWithText("Budget").assertIsSelected()
        val collapsed = composeRule.onNodeWithTag("navigationRail").getUnclippedBoundsInRoot().width
        composeRule.onNodeWithTag("navigationRailToggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(composeRule.activity.getString(R.string.navigation_rail_collapse)).assertExists()
        assertTrue(composeRule.onNodeWithTag("navigationRail").getUnclippedBoundsInRoot().width > collapsed)
    }

    @Test fun theScreenKeepsItsStateWhenTheRailComesAndGoes() {
        show()
        composeRule.onNodeWithText("Tapped 0").performClick()
        composeRule.runOnIdle { railVisible = false }
        composeRule.onNodeWithTag("navigationRail").assertDoesNotExist()
        composeRule.onNodeWithText("Tapped 1").assertExists()
        composeRule.runOnIdle { railVisible = true }
        composeRule.onNodeWithTag("navigationRail").assertExists()
        composeRule.onNodeWithText("Tapped 1").assertExists()
    }
}
