package com.azimulkabir.actua.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * App-wide corner radii. Fields map to Material 3's shape scale so
 * `MaterialTheme.shapes.*` resolves to one of these everywhere by default:
 * text fields/buttons/chips use `small`, cards/dialogs use `medium`/`large`,
 * bottom sheets/large surfaces use `extraLarge`. Pill shapes are reserved for
 * chips and small toggle-style controls rather than cards or containers.
 */
val ActuaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * The Expressive corner scale: rounder than [ActuaShapes] at every step, with the extra steps Material 3 Expressive
 * adds. Controls take `small` and `medium`, cards `large`, hero cards `largeIncreased`, sheets and dialogs
 * `extraLarge`, and full-screen surfaces `extraExtraLarge`.
 */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
    extraLargeIncreased = RoundedCornerShape(40.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)

/** Fully rounded, pill shape reserved for chips and compact toggle controls. */
val PillShape = RoundedCornerShape(percent = 50)

/** Which corner of a tile stays sharp in [tileShape]. */
enum class SharpCorner { TopStart, TopEnd, BottomEnd, BottomStart }

/** An Expressive tile: large round corners with one small one, so neighbouring tiles read as one set. */
fun tileShape(sharp: SharpCorner, round: Dp = 28.dp, small: Dp = 8.dp): Shape = RoundedCornerShape(
    topStart = if (sharp == SharpCorner.TopStart) small else round,
    topEnd = if (sharp == SharpCorner.TopEnd) small else round,
    bottomEnd = if (sharp == SharpCorner.BottomEnd) small else round,
    bottomStart = if (sharp == SharpCorner.BottomStart) small else round,
)
