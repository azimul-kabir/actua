package com.azimulkabir.actua.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion

/** The layout whose screens share elements; null in Classic, and wherever no screen change is drawn. */
internal val LocalSharedScreens = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** The arrival and departure of the screen being drawn; null outside the main navigation. */
internal val LocalScreenVisibility = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** The account whose register is open beside the list of accounts, on windows with room for both. */
internal val LocalAccountInPane = compositionLocalOf<String?> { null }

internal val LocalOpenedElements = staticCompositionLocalOf { OpenedElements() }

/**
 * The rows the open screens came from. They are remembered after a screen closes, so it can shrink back into its
 * row, and forgotten at the next change between screens that no row opens, such as two tabs. Only these take part in a screen change: a row that is on both of two unrelated screens stays put.
 */
@Stable
internal class OpenedElements {
    var transaction by mutableStateOf<String?>(null)
    var account by mutableStateOf<String?>(null)

    /** The card or button that [openedScreen] came from. */
    private var element by mutableStateOf<String?>(null)
    private var openedScreen by mutableStateOf<Any?>(null)
    private var origin: Any? = null
    private var shown: Any? = null
    private var shownFromRow = false
    private var opening: String? = null

    /** Call when a card or button opens a screen, just before the screen changes. */
    fun open(element: String) { opening = element }

    /**
     * Call with every [screen] the navigation shows. A screen opened by [open] belongs to its element until it is
     * left for anything but the screen it came from, so that opening it from the tab bar doesn't grow it again.
     * [fromRow] says that rows open it: an account's register or a transaction.
     */
    fun show(screen: Any, fromRow: Boolean = false) {
        if (screen == shown) return
        val from = shown
        if (!fromRow && !shownFromRow) {
            transaction = null
            account = null
        }
        shown = screen
        shownFromRow = fromRow
        val opener = opening
        opening = null
        if (opener != null) {
            element = opener
            openedScreen = screen
            origin = from
        } else if (screen != origin || from != openedScreen) {
            element = null
            openedScreen = null
            origin = null
        }
    }

    /** What [screen] grew out of, or null. */
    fun elementOf(screen: Any?): String? = element.takeIf { screen != null && screen == openedScreen }

    fun isOpened(key: Any): Boolean =
        transaction?.let { key == transactionElement(it) } == true || account?.let { key == accountElement(it) } == true ||
            key == element
}

internal const val SEARCH_ELEMENT = "search"

internal fun transactionElement(id: String) = "transaction-$id"
internal fun accountElement(id: String) = "account-$id"
internal fun homeCardElement(section: String) = "home-$section"

/**
 * Marks a row, and the screen it opens, as the same element, so that one grows into the other. A null [key] leaves
 * the content alone, and so does Classic. Never use it in a dialog or sheet, which is a window of its own.
 *
 * Two elements with one [key] on the same screen hide each other while it changes, so at most one of them may
 * return true from [takesPart].
 */
@Composable
internal fun Modifier.sharedContainer(key: String?, shape: Shape, takesPart: () -> Boolean = { true }): Modifier {
    val screens = LocalSharedScreens.current
    val visibility = LocalScreenVisibility.current
    if (key == null || screens == null || visibility == null) return this
    val opened = LocalOpenedElements.current
    val motion = actuaMotion()
    val bounds = remember(motion) { BoundsTransform { _, _ -> motion.spatial(0, MotionSpeed.Slow) } }
    val currentTakesPart by rememberUpdatedState(takesPart)
    val config = remember(opened) {
        object : SharedTransitionScope.SharedContentConfig {
            override val SharedTransitionScope.SharedContentState.isEnabled: Boolean
                get() = currentTakesPart() && opened.isOpened(this.key)
        }
    }
    return with(screens) {
        this@sharedContainer.sharedBounds(
            rememberSharedContentState(key, config),
            visibility,
            enter = fadeIn(motion.effects(0)),
            exit = fadeOut(motion.effects(0)),
            boundsTransform = bounds,
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}
