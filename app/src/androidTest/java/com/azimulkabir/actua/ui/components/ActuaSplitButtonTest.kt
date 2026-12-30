package com.azimulkabir.actua.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The main button with its variants in a menu (#2235). */
class ActuaSplitButtonTest {
    @get:Rule val compose = createComposeRule()

    private val chosen = mutableListOf<String>()

    private fun show(enabled: Boolean = true) = compose.setContent {
        MaterialTheme {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                ActuaSplitButton(
                    onClick = { chosen += "main" },
                    menuLabel = "More",
                    enabled = enabled,
                    menu = { close -> ActuaMenuItem("Import", Icons.Outlined.FileOpen) { close(); chosen += "import" } },
                ) { Text("Back up") }
            }
        }
    }

    @Test fun theMainPartActsAtOnce() {
        show()
        compose.onNodeWithText("Back up").performClick()
        compose.onNodeWithText("Import").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("main"), chosen) }
    }

    @Test fun theArrowOpensTheMenuAndAChoiceClosesIt() {
        show()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Import").performClick()
        compose.onNodeWithText("Import").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("import"), chosen) }
    }

    @Test fun bothPartsAreOffTogether() {
        show(enabled = false)
        compose.onNodeWithText("Back up").assertIsNotEnabled()
        compose.onNodeWithContentDescription("More").assertIsNotEnabled()
    }
}
