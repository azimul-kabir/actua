package com.azimulkabir.actua.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Rule
import org.junit.Test

/** The change from loading to content in the Expressive design (#2236). */
class ActuaLoadingFadeTest {
    @get:Rule val compose = createComposeRule()

    private val value = mutableStateOf<String?>(null)

    private fun show(design: DesignStyle) = compose.setContent {
        MaterialTheme {
            CompositionLocalProvider(LocalDesignStyle provides design) {
                ActuaLoadingFade(value.value, loading = { Text("Loading") }) { Text(it) }
            }
        }
    }

    private fun loadingGivesWayToContentAndBack() {
        compose.onNodeWithText("Loading").assertExists()

        compose.runOnIdle { value.value = "First" }
        compose.onNodeWithText("First").assertExists()
        compose.onNodeWithText("Loading").assertDoesNotExist()

        compose.runOnIdle { value.value = "Second" }
        compose.onNodeWithText("Second").assertExists()
        compose.onNodeWithText("First").assertDoesNotExist()

        compose.runOnIdle { value.value = null }
        compose.onNodeWithText("Loading").assertExists()
        compose.onNodeWithText("Second").assertDoesNotExist()
    }

    @Test fun expressive() { show(DesignStyle.Expressive); loadingGivesWayToContentAndBack() }

    @Test fun classic() { show(DesignStyle.Classic); loadingGivesWayToContentAndBack() }
}
