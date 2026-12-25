package com.azimulkabir.actua.screenshots

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import com.azimulkabir.actua.ui.accounts.AccountsScreen
import com.azimulkabir.actua.ui.components.BackPreview
import com.azimulkabir.actua.ui.components.OpenedElements
import com.azimulkabir.actua.ui.navigation.AnimatedScreens
import com.azimulkabir.actua.ui.navigation.DetailDestination
import com.azimulkabir.actua.ui.navigation.NavigationScreen
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.DesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A favorite account has two rows on the Accounts tab. Both stay drawn while the tab fades in. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = SCREENSHOT_DEVICE)
class AccountsTabSwitchTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun bothRowsOfTheLastOpenedFavoriteAreDrawnWhileTheTabArrives() {
        val account = SampleBudget.accounts.first { !it.closed && !it.offBudget }
        val opened = OpenedElements()
        var tab by mutableStateOf("budget")
        compose.setContent {
            ActuaTheme(design = DesignStyle.Expressive) {
                val holder = rememberSaveableStateHolder()
                AnimatedScreens(
                    targetState = tab,
                    contentKey = { it },
                    transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(400)) },
                    label = "test",
                    opened = opened,
                    preview = remember { BackPreview() },
                ) { shown ->
                    NavigationScreen(shown, holder, DetailDestination.Main, opened) {
                        if (shown == "accounts") {
                            AccountsScreen(
                                accounts = SampleBudget.accounts, showMonthlySummary = false,
                                favoriteAccountIds = setOf(account.id),
                            )
                        } else {
                            Text("Budget")
                        }
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.mainClock.autoAdvance = false
        compose.runOnUiThread {
            opened.account = account.id
            tab = "accounts"
            Snapshot.sendApplyNotifications()
        }
        // One frame to notice the change, then most of the way through the 400 ms change.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(300)

        val rows = compose.onAllNodesWithText(account.name)
        assertEquals(2, rows.fetchSemanticsNodes().size)
        repeat(2) { row ->
            assertTrue("Row $row is not drawn", colorsIn(rows[row].getUnclippedBoundsInRoot()) > 8)
        }
    }

    /** How many colors the screen has in [bounds]: one where nothing is drawn, many where there is text. */
    private fun colorsIn(bounds: DpRect): Int {
        val screen = compose.onRoot().captureToImage().asAndroidBitmap()
        val density = compose.density
        return with(density) {
            (bounds.top.roundToPx() until bounds.bottom.roundToPx()).flatMap { y ->
                (bounds.left.roundToPx() until bounds.right.roundToPx()).map { x -> screen.getPixel(x, y) }
            }.distinct().size
        }
    }
}
