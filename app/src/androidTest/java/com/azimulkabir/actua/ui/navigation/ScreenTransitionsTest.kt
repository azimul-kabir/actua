package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.ui.components.BackPreview
import com.azimulkabir.actua.ui.components.ScreenBackHandler
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.ui.components.OpenedElements
import com.azimulkabir.actua.ui.components.sharedContainer
import com.azimulkabir.actua.ui.components.transactionElement
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.DesignStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenTransitionsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private var design by mutableStateOf(DesignStyle.Expressive)

    private fun showListAndEditor() {
        compose.setContent {
            ActuaTheme(design = design) {
                var detail by remember { mutableStateOf(DetailDestination.Main) }
                val opened = remember { OpenedElements() }
                val preview = remember { BackPreview() }
                val holder = rememberSaveableStateHolder()
                ScreenBackHandler(
                    preview,
                    enabled = detail != DetailDestination.Main,
                    behind = { DetailDestination.Main },
                ) { detail = DetailDestination.Main }
                AnimatedScreens(
                    targetState = detail,
                    contentKey = { it },
                    transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                    label = "test",
                    opened = opened,
                    preview = preview,
                ) { shown ->
                    NavigationScreen(shown.name, holder, shown, opened) {
                        var taps by rememberSaveable { mutableIntStateOf(0) }
                        Column(Modifier.fillMaxSize()) {
                            if (shown == DetailDestination.Main) {
                                Text("Taps $taps", Modifier.clickable { taps++ })
                                Text(
                                    "Row",
                                    Modifier.sharedContainer(transactionElement("1"), RoundedCornerShape(20.dp)).clickable {
                                        opened.transaction = "1"
                                        detail = DetailDestination.EditTransaction
                                    },
                                )
                            } else {
                                Text("Editor")
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun aRowOpensIntoItsScreenAndBackReturnsToTheList() {
        showListAndEditor()

        compose.onNodeWithText("Row").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Editor").assertIsDisplayed()
        compose.onNodeWithText("Row").assertDoesNotExist()

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Row").assertIsDisplayed()
        compose.onNodeWithText("Editor").assertDoesNotExist()
    }

    private fun back(event: OnBackPressedDispatcher.() -> Unit) {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.event() }
        compose.waitForIdle()
    }

    private fun pullBack(progress: Float) = BackEventCompat(progress * 100f, 100f, progress, BackEventCompat.EDGE_LEFT)

    /** Opens the editor over a list where something was tapped once, and pulls it halfway back. */
    private fun pullTheEditorHalfway() {
        showListAndEditor()
        compose.onNodeWithText("Taps 0").performClick()
        compose.onNodeWithText("Row").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Taps 1").assertDoesNotExist()

        back { dispatchOnBackStarted(pullBack(0f)) }
        back { dispatchOnBackProgressed(pullBack(0.5f)) }
    }

    @Test fun theListShowsBehindTheEditorWhileItIsPulledAwayAndStays() {
        pullTheEditorHalfway()
        compose.onNodeWithText("Editor").assertIsDisplayed()
        compose.onNodeWithText("Taps 1").assertExists()

        back { onBackPressed() }
        compose.onNodeWithText("Editor").assertDoesNotExist()
        compose.onNodeWithText("Taps 1").assertIsDisplayed()

        // It can be opened and pulled away again.
        compose.onNodeWithText("Row").performClick()
        compose.waitForIdle()
        back { dispatchOnBackStarted(pullBack(0f)) }
        back { dispatchOnBackProgressed(pullBack(0.5f)) }
        compose.onNodeWithText("Editor").assertIsDisplayed()
        compose.onNodeWithText("Taps 1").assertExists()
    }

    @Test fun theListGoesAgainWhenTheGestureIsLetGoEarly() {
        pullTheEditorHalfway()

        back { dispatchOnBackCancelled() }
        compose.onNodeWithText("Editor").assertIsDisplayed()
        compose.onNodeWithText("Taps 1").assertDoesNotExist()

        back { onBackPressed() }
        compose.onNodeWithText("Editor").assertDoesNotExist()
        compose.onNodeWithText("Taps 1").assertIsDisplayed()
    }

    @Test fun classicShowsNothingBehind() {
        design = DesignStyle.Classic
        pullTheEditorHalfway()

        compose.onNodeWithText("Editor").assertIsDisplayed()
        compose.onNodeWithText("Taps 1").assertDoesNotExist()
    }

    @Test fun switchingTheDesignKeepsTheOpenScreenAsItWas() {
        showListAndEditor()
        compose.onNodeWithText("Taps 0").performClick()

        design = DesignStyle.Classic
        compose.waitForIdle()
        compose.onNodeWithText("Taps 1").assertIsDisplayed()

        design = DesignStyle.Expressive
        compose.waitForIdle()
        compose.onNodeWithText("Taps 1").assertIsDisplayed()
    }

    @Test fun thePaneOpensBesideTheListAndLeavesItAsItWas() {
        var pane by mutableStateOf<String?>(null)
        compose.setContent {
            ActuaTheme(design = DesignStyle.Expressive) {
                AnimatedScreens(
                    targetState = "list",
                    contentKey = { it },
                    transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                    label = "test",
                    opened = remember { OpenedElements() },
                    preview = remember { BackPreview() },
                    pane = pane,
                ) { shown ->
                    var taps by remember { mutableIntStateOf(0) }
                    Text("$shown $taps", Modifier.fillMaxSize().clickable { taps++ })
                }
            }
        }
        compose.onNodeWithText("list 0").performClick()

        compose.runOnIdle { pane = "first" }
        compose.onNodeWithText("list 1").assertIsDisplayed()
        compose.onNodeWithText("first 0").performClick()
        compose.onNodeWithText("first 1").assertIsDisplayed()

        // Another account starts afresh, so nothing selected in the last one carries over.
        compose.runOnIdle { pane = "second" }
        compose.onNodeWithText("second 0").assertIsDisplayed()
        compose.onNodeWithText("first 1").assertDoesNotExist()

        compose.runOnIdle { pane = null }
        compose.onNodeWithText("second 0").assertDoesNotExist()
        compose.onNodeWithText("list 1").assertIsDisplayed()
    }
}
