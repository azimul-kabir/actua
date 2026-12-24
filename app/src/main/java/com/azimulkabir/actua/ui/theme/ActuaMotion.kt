package com.azimulkabir.actua.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.TransformOrigin

/** How far a movement goes: small controls are [Fast], cards and expanding content [Default], whole screens [Slow]. */
enum class MotionSpeed { Fast, Default, Slow }

/**
 * The motion of the design in effect, from [actuaMotion]. In Expressive every spec is a spring from the theme's
 * motion scheme; in Classic ([scheme] is null) it is the timed animation the screen had before, whose length each
 * call passes along. Screens use this instead of `tween`, so both designs stay in one place.
 *
 * Springs jump to their end when the system's "remove animations" setting is on, as timed animations do. Only
 * code that waits or repeats needs [systemAnimationsEnabled].
 */
@Immutable
class ActuaMotion internal constructor(private val scheme: MotionScheme?) {

    /** For position, size, rotation and shape, which may pass their target slightly before settling. */
    fun <T> spatial(
        classicMillis: Int,
        speed: MotionSpeed = MotionSpeed.Default,
        classicDelayMillis: Int = 0,
    ): FiniteAnimationSpec<T> = when {
        scheme == null -> tween(classicMillis, classicDelayMillis)
        speed == MotionSpeed.Fast -> scheme.fastSpatialSpec()
        speed == MotionSpeed.Slow -> scheme.slowSpatialSpec()
        else -> scheme.defaultSpatialSpec()
    }

    /** For colour and transparency, and for sizes shrinking to nothing: it never passes its target. */
    fun <T> effects(
        classicMillis: Int,
        speed: MotionSpeed = MotionSpeed.Default,
        classicDelayMillis: Int = 0,
    ): FiniteAnimationSpec<T> = when {
        scheme == null -> tween(classicMillis, classicDelayMillis)
        speed == MotionSpeed.Fast -> scheme.fastEffectsSpec()
        speed == MotionSpeed.Slow -> scheme.slowEffectsSpec()
        else -> scheme.defaultEffectsSpec()
    }

    /** For a 0 to 1 progress that draws something in, such as a chart: slow, and it never passes 1. */
    fun <T> progress(classicMillis: Int): FiniteAnimationSpec<T> =
        if (scheme == null) tween(classicMillis, easing = FastOutSlowInEasing)
        else spring(Spring.DampingRatioNoBouncy, Spring.StiffnessLow)

    /** A row, bar or banner arriving from just above its place. In Expressive it opens the space it needs too. */
    fun reveal(): EnterTransition =
        if (scheme != null) expandAndReveal()
        else fadeIn(effects(180)) + slideInVertically(spatial(220)) { -it / 3 }

    /** The reverse of [reveal]. */
    fun conceal(): ExitTransition =
        if (scheme != null) collapseAndConceal()
        else fadeOut(effects(120)) + slideOutVertically(spatial(180)) { -it / 3 }

    /** Content opening downwards, pushing what is below it. */
    fun expand(classicFadeMillis: Int, classicSizeMillis: Int): EnterTransition =
        fadeIn(effects(classicFadeMillis)) + expandVertically(spatial(classicSizeMillis))

    /** The reverse of [expand]. */
    fun collapse(classicFadeMillis: Int, classicSizeMillis: Int): ExitTransition =
        fadeOut(effects(classicFadeMillis)) + shrinkVertically(effects(classicSizeMillis))

    /** [reveal] that also opens the space it needs, keeping the top edge still. */
    fun expandAndReveal(): EnterTransition =
        fadeIn(effects(180)) + expandVertically(spatial(220), expandFrom = Alignment.Top) +
            slideInVertically(spatial(220)) { -it / 3 }

    /** The reverse of [expandAndReveal]. */
    fun collapseAndConceal(): ExitTransition =
        fadeOut(effects(120)) + shrinkVertically(effects(180), shrinkTowards = Alignment.Top) +
            slideOutVertically(spatial(180)) { -it / 3 }

    /** Moving into a page ([forward]) or back out of it. [direction] is 1 left to right and -1 right to left. */
    fun pageChange(forward: Boolean, direction: Int = 1): ContentTransform {
        val from = if (forward) direction else -direction
        return (fadeIn(effects(220)) + slideInHorizontally(spatial(300, MotionSpeed.Slow)) { from * it / 5 }) togetherWith
            (fadeOut(effects(140)) + slideOutHorizontally(spatial(220, MotionSpeed.Slow)) { -from * it / 10 })
    }

    /** A screen opening out of what was tapped at [origin], and [closeTo] it again. It starts at [scale] of its size. */
    fun openFrom(origin: TransformOrigin, scale: Float = 0.4f): ContentTransform =
        (fadeIn(effects(220)) + scaleIn(spatial(300, MotionSpeed.Slow), initialScale = scale, transformOrigin = origin)) togetherWith
            fadeOut(effects(140))

    /** The reverse of [openFrom]. */
    fun closeTo(origin: TransformOrigin, scale: Float = 0.4f): ContentTransform =
        fadeIn(effects(220)) togetherWith
            (fadeOut(effects(140)) + scaleOut(effects(220), targetScale = scale, transformOrigin = origin))

    /** Switching between two top-level screens, neither of which is deeper than the other. */
    fun screenSwitch(): ContentTransform =
        (fadeIn(effects(220)) + scaleIn(spatial(260, MotionSpeed.Slow), initialScale = 0.985f)) togetherWith
            (fadeOut(effects(140)) + scaleOut(spatial(180, MotionSpeed.Slow), targetScale = 1.015f))

    /** Swapping one form for another inside a sheet: the new one rises as the old one fades. */
    fun formSwap(): ContentTransform =
        (fadeIn(effects(200)) + slideInVertically(spatial(220)) { it / 6 }) togetherWith fadeOut(effects(120))

    /** An amount changing in place: the old value leaves upwards as the new one arrives from below, or the reverse. */
    fun amountChange(classicMillis: Int, upwards: Boolean = true): ContentTransform {
        val from = if (upwards) 1 else -1
        return (slideInVertically(spatial(classicMillis)) { from * it } + fadeIn(effects(classicMillis))) togetherWith
            (slideOutVertically(spatial(classicMillis)) { -from * it } + fadeOut(effects(classicMillis)))
    }
}

/** The motion of the design in effect. Read it in composition and use it inside transition lambdas. */
@Composable
fun actuaMotion(): ActuaMotion {
    val scheme = if (isExpressive()) MaterialTheme.motionScheme else null
    return remember(scheme) { ActuaMotion(scheme) }
}

/** The angle of a chevron that turns as its section opens and closes. */
@Composable
fun chevronRotation(
    expanded: Boolean,
    collapsedDegrees: Float = -90f,
    expandedDegrees: Float = 0f,
    classicMillis: Int = 220,
): State<Float> = animateFloatAsState(
    targetValue = if (expanded) expandedDegrees else collapsedDegrees,
    animationSpec = actuaMotion().spatial(classicMillis, MotionSpeed.Fast),
    label = "chevron",
)

/** [chevronRotation] for a menu row that folds its items away; Classic keeps Compose's own spring there. */
@Composable
fun menuChevronRotation(expanded: Boolean): State<Float> = animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = if (isExpressive()) MaterialTheme.motionScheme.fastSpatialSpec() else spring(),
    label = "menuChevron",
)

/** The system's animation duration scale; 0 when animations are removed. */
fun systemAnimatorScale(context: Context): Float =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

/** Whether animations run at all at a duration [scale] from [systemAnimatorScale]. */
fun animationsEnabled(scale: Float): Boolean = scale > 0f

/** Whether the system lets the app animate ("remove animations" is off). */
fun systemAnimationsEnabled(context: Context): Boolean = animationsEnabled(systemAnimatorScale(context))
