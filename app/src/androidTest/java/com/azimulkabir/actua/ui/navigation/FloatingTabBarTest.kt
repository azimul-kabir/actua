package com.azimulkabir.actua.ui.navigation

import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.settings.SettingsScreen
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.util.UUID
import org.junit.Rule
import org.junit.Test

class FloatingTabBarTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun setBar(showLabels: Boolean, selected: () -> Int, onSelect: (Int) -> Unit) {
        composeRule.setContent {
            MaterialTheme {
                FloatingNavigationBar(showLabels = showLabels) {
                    listOf("Home" to Icons.Outlined.Home, "Add" to Icons.Outlined.Add).forEachIndexed { index, (name, icon) ->
                        FloatingNavigationBarItem(
                            selected = selected() == index,
                            onClick = { onSelect(index) },
                            icon = { Icon(icon, contentDescription = name) },
                            label = if (showLabels) ({ Text(name) }) else null,
                        )
                    }
                }
            }
        }
    }

    @Test fun selectedTabIsExposedAsSelectedAndClickSelectsTheOther() {
        var selected by mutableStateOf(0)
        setBar(showLabels = true, selected = { selected }, onSelect = { selected = it })

        composeRule.onNodeWithContentDescription("Home").assertIsSelected()
        composeRule.onNodeWithContentDescription("Add").assertIsNotSelected().performClick()
        composeRule.runOnIdle { assertEquals(1, selected) }
        composeRule.onNodeWithContentDescription("Add").assertIsSelected()
    }

    @Test fun iconOnlyBarKeepsAccessibilityNames() {
        setBar(showLabels = false, selected = { 0 }, onSelect = {})

        composeRule.onNodeWithContentDescription("Home").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add").assertIsDisplayed()
    }

    @Test fun regularStyleKeepsTabSelectionAndUsesNoOverlayClearance() {
        var selected by mutableStateOf(0)
        var regular by mutableStateOf(false)
        var showLabels by mutableStateOf(true)
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalFloatingTabBar provides !regular) {
                    val clearance = floatingBarClearance()
                    Text("Clearance: ${clearance.value.toInt()}")
                    BottomTabBar(
                        regular = regular,
                        showLabels = showLabels,
                        backdrop = null,
                        modifier = Modifier.testTag("bottomTabBar"),
                    ) {
                        BottomTabBarItem(
                            regular = regular,
                            selected = selected == 0,
                            onClick = { selected = 0 },
                            icon = { Icon(Icons.Outlined.Home, contentDescription = "Home") },
                            label = if (showLabels) ({ Text("Home") }) else null,
                        )
                        BottomTabBarItem(
                            regular = regular,
                            selected = selected == 1,
                            onClick = { selected = 1 },
                            icon = { Icon(Icons.Outlined.Add, contentDescription = "Add") },
                            label = if (showLabels) ({ Text("Add") }) else null,
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Clearance: 0").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Home").assertIsSelected()
        composeRule.runOnIdle { regular = true }
        composeRule.onNodeWithText("Clearance: 0").assertExists()
        val bar = composeRule.onNodeWithTag("bottomTabBar")
        val labeledHeight = bar.getUnclippedBoundsInRoot().let { it.bottom - it.top }
        composeRule.runOnIdle { showLabels = false }
        val iconOnlyHeight = bar.getUnclippedBoundsInRoot().let { it.bottom - it.top }
        // Without labels the bar drops from Material's 80 dp to 56 dp.
        assertEquals(24f, (labeledHeight - iconOnlyHeight).value, 1f)
        composeRule.onNodeWithContentDescription("Home").assertIsSelected()
        composeRule.onNodeWithContentDescription("Add").assertIsNotSelected().performClick().assertIsSelected()
        composeRule.runOnIdle { regular = false }
        composeRule.onNodeWithContentDescription("Add").assertIsSelected()
    }

    @Test fun expressiveBarFitsFiveTabsAndTheButtonOnANarrowScreenWithLargeText() {
        val names = listOf("Home", "Budget", "Transactions", "Accounts", "Manage")
        var selected by mutableStateOf(0)
        var added = 0
        val menu = AddMenuState()
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDesignStyle provides DesignStyle.Expressive,
                LocalDensity provides Density(density.density, fontScale = 2f),
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("screen")) {
                        BottomTabBar(
                            regular = false, showLabels = true, backdrop = null,
                            selectedIndex = selected, tabCount = names.size,
                            button = { ExpressiveAddButton(menu, onQuickAdd = { added++ }) },
                        ) {
                            names.forEachIndexed { index, name ->
                                BottomTabBarItem(
                                    regular = false, selected = selected == index, index = index, onClick = { selected = index },
                                    icon = { Icon(Icons.Outlined.Home, contentDescription = name) },
                                    label = { Text(name, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }
        }

        val screen = composeRule.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        names.forEach { name ->
            val tab = composeRule.onNodeWithContentDescription(name).getUnclippedBoundsInRoot()
            assertTrue("$name is ${tab.right - tab.left} wide", tab.right - tab.left >= 47.5.dp)
            assertTrue("$name is on the screen", tab.left >= screen.left && tab.right <= screen.right)
        }
        composeRule.onNodeWithText("Budget", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Budget").performClick().assertIsSelected()
        composeRule.onNodeWithText("Budget", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Home", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Add transaction").performTouchInput { longClick() }
        composeRule.runOnIdle { assertEquals(1, added); assertFalse(menu.open) }
        composeRule.onNodeWithContentDescription("Add transaction").performClick()
        composeRule.runOnIdle { assertEquals(1, added); assertTrue(menu.open) }
    }

    @Test fun regularStylePersistsAndKeepsTheBarVisibleWhileScrolling() {
        val base = composeRule.activity
        val prefix = "regular_bottom_bar_test_${UUID.randomUUID()}"
        val context = object : ContextWrapper(base) {
            override fun getSharedPreferences(name: String, mode: Int) =
                base.getSharedPreferences("${prefix}_$name", mode)
            override fun getApplicationContext() = this
        }
        try {
            val preferences = DisplayPreferences(context).apply {
                useRegularBottomBar = false
                hideTabBarOnScroll = true
            }
            val state = TabBarScrollState(preferences)
            assertFalse(state.useRegularBar)
            state.onScroll(-4f)
            assertFalse(state.visible)

            composeRule.setContent {
                MaterialTheme {
                    CompositionLocalProvider(LocalContext provides context) {
                        SettingsScreen(tabBarDisplay = state)
                    }
                }
            }
            composeRule.onNodeWithText(base.getString(R.string.settings_appearance)).performScrollTo().performClick()
            val style = composeRule.onNodeWithText(base.getString(R.string.settings_bottom_bar_style))
            style.performScrollTo().performClick()
            composeRule.onNodeWithText(base.getString(R.string.settings_bottom_bar_regular)).performClick()

            composeRule.runOnIdle {
                assertTrue(state.visible)
                val restored = TabBarScrollState(DisplayPreferences(context))
                assertTrue(restored.useRegularBar)
                restored.onScroll(-4f)
                assertTrue(restored.visible)
            }

            style.performScrollTo().performClick()
            composeRule.onNodeWithText(base.getString(R.string.settings_bottom_bar_floating)).performClick()
            composeRule.runOnIdle {
                assertFalse(DisplayPreferences(context).useRegularBottomBar)
                state.onScroll(-4f)
                assertFalse(state.visible)
            }
        } finally {
            base.deleteSharedPreferences("${prefix}_display_preferences")
        }
    }
}
