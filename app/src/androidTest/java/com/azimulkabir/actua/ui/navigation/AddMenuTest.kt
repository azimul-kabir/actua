package com.azimulkabir.actua.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.model.Type
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddMenuTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val menu = AddMenuState()
    private val added = mutableListOf<Type>()

    private fun text(id: Int) = composeRule.activity.getString(id)

    private fun open(canScan: Boolean = true, canAddAccount: Boolean = false, onCheckPrice: (() -> Unit)? = null) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        ExpressiveAddButton(
                            menu, onQuickAdd = {}, modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                        )
                        AddMenuOverlay(menu, canScan, canAddAccount, onAdd = { added += it }, onCheckPrice = onCheckPrice)
                    }
                }
            }
        }
        composeRule.onNodeWithTag("transactionFab").performClick()
        composeRule.waitForIdle()
    }

    @Test fun anItemClosesTheMenuAndAddsThatKind() {
        open()
        composeRule.onNodeWithText(text(R.string.add_menu_new_account)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.transaction_type_income)).performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(Type.INCOME), added)
            assertFalse(menu.open)
            assertFalse(menu.scanRequested)
        }
    }

    @Test fun scanAndNewAccountAskTheirScreens() {
        open(canAddAccount = true)
        composeRule.onNodeWithText(text(R.string.add_menu_new_account)).performClick()
        composeRule.runOnIdle { assertTrue(menu.newAccountRequested); assertTrue(added.isEmpty()); assertFalse(menu.open) }
        composeRule.onNodeWithTag("transactionFab").performClick()
        composeRule.onNodeWithText(text(R.string.scan_receipt)).performClick()
        composeRule.runOnIdle { assertTrue(menu.scanRequested); assertEquals(listOf(Type.EXPENSE), added) }
    }

    @Test fun canIBuyThisOpensItsPageWithoutTheEditor() {
        var checks = 0
        open(onCheckPrice = { checks++ })
        composeRule.onNodeWithText(text(R.string.purchase_menu)).performClick()
        composeRule.runOnIdle { assertEquals(1, checks); assertTrue(added.isEmpty()); assertFalse(menu.open) }
    }

    @Test fun backAndTappingOutsideCloseTheMenu() {
        open()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.runOnIdle { assertFalse(menu.open) }
        composeRule.onNodeWithTag("transactionFab").performClick()
        composeRule.onNodeWithTag("addMenu").performTouchInput { click(Offset(20f, height / 3f)) }
        composeRule.runOnIdle { assertFalse(menu.open); assertTrue(added.isEmpty()) }
    }

    @Test fun theCloseButtonLandsOnTheAddButton() {
        open()
        val add = composeRule.onNodeWithTag("transactionFab").getUnclippedBoundsInRoot()
        val close = composeRule.onNodeWithTag("addMenuButton").getUnclippedBoundsInRoot()
        assertEquals(add.left.value, close.left.value, 1f)
        assertEquals(add.top.value, close.top.value, 1f)
    }
}
