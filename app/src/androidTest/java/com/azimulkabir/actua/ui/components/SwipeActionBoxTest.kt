package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The magnetic swipe of the Expressive design (#2408). */
class SwipeActionBoxTest {
    @get:Rule val compose = createComposeRule()

    private val swiped = mutableListOf<SwipeSide>()

    private fun show(endEnabled: Boolean = true, direction: LayoutDirection = LayoutDirection.Ltr) = compose.setContent {
        MaterialTheme {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive, LocalLayoutDirection provides direction) {
                SwipeActionBox(
                    startEnabled = true, endEnabled = endEnabled, onSwipe = { swiped += it },
                    reveal = { _, _ -> Box(Modifier.fillMaxWidth()) }, modifier = Modifier.testTag("row"),
                ) { Box(Modifier.fillMaxWidth().height(56.dp)) }
            }
        }
    }

    /** Drags by each of [steps] dp in turn, in small moves, and lets go. */
    private fun drag(vararg steps: Int) {
        compose.onNodeWithTag("row").performTouchInput {
            down(center)
            steps.forEach { step -> repeat(10) { moveBy(Offset((step / 10f).dp.toPx(), 0f)) } }
            up()
        }
        compose.waitForIdle()
    }

    @Test fun aShortPullRunsNothingAndALongOneRunsTheActionOnce() {
        show()
        drag(60)
        assertEquals(emptyList<SwipeSide>(), swiped)
        drag(130)
        assertEquals(listOf(SwipeSide.Start), swiped)
        drag(-130)
        assertEquals(listOf(SwipeSide.Start, SwipeSide.End), swiped)
    }

    @Test fun movingBackBeforeLettingGoRunsNothing() {
        show()
        drag(130, -110)
        assertEquals(emptyList<SwipeSide>(), swiped)
    }

    @Test fun aDirectionThatIsOffDoesNotSwipe() {
        show(endEnabled = false)
        drag(-130)
        assertEquals(emptyList<SwipeSide>(), swiped)
    }

    @Test fun rightToLeftMirrorsTheSides() {
        show(direction = LayoutDirection.Rtl)
        drag(130)
        assertEquals(listOf(SwipeSide.End), swiped)
    }
}
