package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** Gap between the rows of an Expressive group, in place of Classic's divider. */
val ExpressiveGroupGap: Dp = 2.dp

/** Corners at the outside of an Expressive group; the same as `ExpressiveShapes.large`. */
val ExpressiveGroupOuterCorner: Dp = 24.dp

/** Corners between two rows of an Expressive group. */
val ExpressiveGroupInnerCorner: Dp = 6.dp

/** The gap above the row at [position]; the first row has none. */
internal fun expressiveRowGap(position: GroupPosition): Dp = if (position.isFirst) 0.dp else ExpressiveGroupGap

/** The top and bottom corner radii of one row in a group. */
internal data class GroupCorners(val top: Dp, val bottom: Dp)

/**
 * The corners of the row at [position]: [outer] at the ends of the group and [inner] between rows. An [active]
 * (pressed, selected or dragged) row is [outer] all round, so it stands apart from its neighbours.
 */
internal fun expressiveGroupCorners(
    position: GroupPosition,
    active: Boolean = false,
    outer: Dp = ExpressiveGroupOuterCorner,
    inner: Dp = ExpressiveGroupInnerCorner,
) = GroupCorners(
    top = if (active || position.isFirst) outer else inner,
    bottom = if (active || position.isLast) outer else inner,
)

/**
 * [expressiveGroupCorners] as a shape that springs to its new corners when the row is pressed or selected, or
 * becomes the first, last or only row after a delete, reorder, filter or collapse.
 */
@Composable
internal fun expressiveGroupShape(
    position: GroupPosition,
    active: Boolean = false,
    outer: Dp = ExpressiveGroupOuterCorner,
    inner: Dp = ExpressiveGroupInnerCorner,
): Shape {
    val corners = expressiveGroupCorners(position, active, outer, inner)
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(corners.top, spec, label = "group top corners")
    val bottom by animateDpAsState(corners.bottom, spec, label = "group bottom corners")
    // The spring can swing past a small corner and below zero, which a corner size doesn't allow.
    return RoundedCornerShape(
        topStart = top.coerceAtLeast(0.dp), topEnd = top.coerceAtLeast(0.dp),
        bottomEnd = bottom.coerceAtLeast(0.dp), bottomStart = bottom.coerceAtLeast(0.dp),
    )
}
