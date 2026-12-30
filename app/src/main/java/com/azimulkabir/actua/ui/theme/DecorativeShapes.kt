@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.azimulkabir.actua.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/**
 * The few Material shapes Actua uses for decoration, by what they are for. They never carry meaning of their own and
 * hold no text but a day number. `MaterialShapes` is still experimental, so this file is the only one that names it.
 */
enum class DecorativeShape {
    /** Behind the icon of a hero card. */
    HeroAccent,
    /** Behind the check mark of a cleared transaction, whose color and icon say what it is. */
    Cleared,
    /** Behind the chosen day of a calendar, the one shape that holds text. */
    SelectedDay,
    /** Behind the icon of an empty state. */
    EmptyState,
    /** The welcome and lock screen artwork. */
    Welcome,
    /** The Supporter badge designs. */
    BadgeStar,
    BadgeRosette,
    BadgeLeaf;

    internal val polygon: RoundedPolygon
        get() = when (this) {
            HeroAccent -> MaterialShapes.Cookie9Sided
            Cleared -> MaterialShapes.Cookie12Sided
            SelectedDay -> MaterialShapes.Cookie7Sided
            EmptyState -> MaterialShapes.Clover4Leaf
            Welcome -> MaterialShapes.SoftBurst
            BadgeStar -> MaterialShapes.Sunny
            BadgeRosette -> MaterialShapes.Cookie12Sided
            BadgeLeaf -> MaterialShapes.Clover4Leaf
        }

    @Composable
    fun toShape(): Shape = polygon.toShape()

    /** This shape part of the way ([progress] 0 to 1) to a circle, for a pressed or selected decoration. */
    @Composable
    fun morphToCircle(progress: () -> Float): Shape {
        val morph = remember(this) { Morph(polygon, MaterialShapes.Circle) }
        return remember(morph, progress) { MorphShape(morph, progress) }
    }
}

/** Draws [morph] at [progress], read while drawing so an animation doesn't recompose. */
private class MorphShape(private val morph: Morph, private val progress: () -> Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cubics = morph.asCubics(progress().coerceIn(0f, 1f))
        cubics.forEachIndexed { index, cubic ->
            if (index == 0) path.moveTo(cubic.anchor0X, cubic.anchor0Y)
            path.cubicTo(
                cubic.control0X, cubic.control0Y, cubic.control1X, cubic.control1Y, cubic.anchor1X, cubic.anchor1Y,
            )
        }
        path.close()
        // MaterialShapes are drawn in a 1 by 1 square.
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}
