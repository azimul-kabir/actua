package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActuaSwitchMenuItemTest {
    @get:Rule val compose = createComposeRule()

    @Test fun exposesSwitchRoleAndStateAndReportsTheToggledValue() {
        var checked by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        compose.setContent {
            MaterialTheme {
                ActuaSwitchMenuItem("Show overview", checked, { changes += it; checked = it })
            }
        }

        val isSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        compose.onNodeWithText("Show overview")
            .assert(isSwitch)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performClick()

        assertEquals(listOf(true), changes)
        compose.onNodeWithText("Show overview")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test fun aLongLabelLeavesRoomForTheTrailingContentInTheNewDesign() {
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    Box(Modifier.width(280.dp).testTag("menu")) {
                        ActuaDropdownMenuItem(
                            text = { Text("Show the current balance summary of this account") },
                            onClick = {},
                            trailingIcon = { Box(Modifier.size(52.dp, 32.dp).testTag("trailing")) },
                        )
                    }
                }
            }
        }

        val menu = compose.onNodeWithTag("menu").getUnclippedBoundsInRoot()
        val trailing = compose.onNodeWithTag("trailing", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val label = compose.onNodeWithText("Show the current", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals("trailing content is squeezed", 52f, (trailing.right - trailing.left).value, 1f)
        assertTrue("trailing content runs over the edge", trailing.right <= menu.right)
        assertTrue("label runs under the trailing content", label.right <= trailing.left)
    }
}
