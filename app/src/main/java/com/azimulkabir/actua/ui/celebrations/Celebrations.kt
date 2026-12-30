package com.azimulkabir.actua.ui.celebrations

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.billing.supporterPerksAvailable
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.SupporterPerks
import com.azimulkabir.actua.ui.theme.DecorativeShape
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.success
import com.azimulkabir.actua.ui.theme.systemAnimatorScale
import com.azimulkabir.actua.ui.theme.warning
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

/** Starts a celebration if the user may see one; a no-op outside [CelebrationHost]. */
val LocalCelebrate = staticCompositionLocalOf<(Celebration) -> Unit> { {} }

/** Plays an effect for the picker that chooses it; a no-op outside [CelebrationHost]. */
val LocalCelebrationPreview = staticCompositionLocalOf<(CelebrationEffect) -> Unit> { {} }

internal const val DURATION_MILLIS = 1500
private const val PARTICLES = 90
private const val SHAPE_PARTICLES = 48
private const val MORPH_STEPS = 12
/** The side, in pixels, the shapes are made at before they are scaled to each piece. */
private const val OUTLINE_SIZE = 100f

/**
 * Provides [LocalCelebrate] and draws the chosen effect over [content]. It is decoration only: it
 * never takes touches and is hidden from screen readers. Something reached while an effect still
 * plays shares it, so several at once show one effect.
 */
@Composable
fun CelebrationHost(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var playId by remember { mutableIntStateOf(0) }
    var effect by remember { mutableStateOf(CelebrationEffect.Confetti) }
    var endsAt by remember { mutableLongStateOf(0L) }
    fun play(chosen: CelebrationEffect) {
        effect = chosen
        endsAt = SystemClock.uptimeMillis() + DURATION_MILLIS
        playId += 1
    }
    val celebrate = remember(context) {
        { celebration: Celebration ->
            if (shouldPlay(context, celebration) && SystemClock.uptimeMillis() >= endsAt) {
                play(CelebrationEffect.fromKey(DisplayPreferences(context).celebrationEffect))
            }
        }
    }
    val preview = remember(context) {
        { chosen: CelebrationEffect -> if (systemAnimatorScale(context) > 0f) play(chosen) }
    }
    CompositionLocalProvider(LocalCelebrate provides celebrate, LocalCelebrationPreview provides preview) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (playId > 0) {
                CelebrationEffectView(effect, playId, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun CelebrationEffectView(effect: CelebrationEffect, playId: Int, modifier: Modifier) {
    when (effect) {
        CelebrationEffect.Confetti -> if (isExpressive()) ShapeConfetti(playId, modifier) else Confetti(playId, modifier)
        CelebrationEffect.Fireworks -> Fireworks(playId, modifier)
        CelebrationEffect.Coins -> Coins(playId, modifier)
    }
}

private fun shouldPlay(context: Context, celebration: Celebration): Boolean = CelebrationPolicy.shouldPlay(
    available = supporterPerksAvailable(),
    isSupporter = SupporterPerks(context).isSupporter,
    enabled = DisplayPreferences(context).run { celebrationsEnabled && celebrates(celebration.key) },
    animationScale = systemAnimatorScale(context),
)

private class Particle(
    val angle: Float,
    val speed: Float,
    val spin: Float,
    val width: Float,
    val height: Float,
    val color: Color,
)

private class ShapeParticle(
    val angle: Float,
    val speed: Float,
    val spin: Float,
    val size: Float,
    val color: Color,
    val shape: Int,
)

/**
 * [Confetti] in Expressive: fewer, larger pieces in the app's decorative shapes, which spring open and turn into
 * circles as they fall. Each shape's steps are made once, so drawing a frame allocates no paths.
 */
@Composable
private fun ShapeConfetti(playId: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = listOf(scheme.primary, scheme.tertiary, scheme.secondaryContainer, scheme.success, scheme.warning)
    val density = LocalDensity.current
    val shapes = DecorativeShape.entries.map { shape ->
        List(MORPH_STEPS + 1) { step -> shape.morphToCircle(remember { { step / MORPH_STEPS.toFloat() } }) }
    }
    val outlines = remember(density) {
        shapes.map { steps ->
            steps.map { it.createOutline(Size(OUTLINE_SIZE, OUTLINE_SIZE), LayoutDirection.Ltr, density) }
        }
    }
    val particles = remember(playId, colors) {
        val random = Random(playId)
        List(SHAPE_PARTICLES) {
            ShapeParticle(
                angle = (PI * (0.12 + 0.76 * random.nextDouble())).toFloat(),
                speed = 0.5f + random.nextFloat() * 0.9f,
                spin = (random.nextFloat() - 0.5f) * 420f,
                size = 12f + random.nextFloat() * 16f,
                color = colors[random.nextInt(colors.size)],
                shape = random.nextInt(shapes.size),
            )
        }
    }
    val motion = actuaMotion()
    val progress = remember(playId) { Animatable(0f) }
    val opening = remember(playId) { Animatable(0f) }
    LaunchedEffect(playId) {
        launch { opening.animateTo(1f, motion.spatial(0, MotionSpeed.Slow)) }
        progress.animateTo(1f, tween(DURATION_MILLIS, easing = LinearEasing))
    }
    Canvas(modifier.clearAndSetSemantics {}) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val unit = size.width.coerceAtLeast(size.height)
        val fade = if (t > 0.75f) (1f - t) / 0.25f else 1f
        val step = (t * MORPH_STEPS).roundToInt()
        particles.forEach { p ->
            val distance = p.speed * unit * 0.6f * t
            val x = size.width / 2f + cos(p.angle) * distance
            val y = -16.dp.toPx() + sin(p.angle) * distance + 0.5f * unit * 1.1f * t * t
            val scale = p.size.dp.toPx() / OUTLINE_SIZE * opening.value
            withTransform({
                translate(x - OUTLINE_SIZE / 2f, y - OUTLINE_SIZE / 2f)
                rotate(p.spin * t, Offset(OUTLINE_SIZE / 2f, OUTLINE_SIZE / 2f))
                scale(scale, scale, Offset(OUTLINE_SIZE / 2f, OUTLINE_SIZE / 2f))
            }) { drawOutline(outlines[p.shape][step], p.color, alpha = fade) }
        }
    }
}

/** A short burst from the top centre that falls under gravity and fades out; plays once per [playId]. */
@Composable
private fun Confetti(playId: Int, modifier: Modifier = Modifier) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.success,
        MaterialTheme.colorScheme.warning,
    )
    val particles = remember(playId, colors) {
        val random = Random(playId)
        List(PARTICLES) {
            Particle(
                // Mostly downward and outward from the top centre.
                angle = (PI * (0.15 + 0.7 * random.nextDouble())).toFloat(),
                speed = 0.5f + random.nextFloat() * 0.9f,
                spin = (random.nextFloat() - 0.5f) * 720f,
                width = 6f + random.nextFloat() * 6f,
                height = 3f + random.nextFloat() * 4f,
                color = colors[random.nextInt(colors.size)],
            )
        }
    }
    val progress = remember(playId) { Animatable(0f) }
    LaunchedEffect(playId) { progress.animateTo(1f, tween(DURATION_MILLIS, easing = LinearEasing)) }
    Canvas(modifier.clearAndSetSemantics {}) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val unit = size.width.coerceAtLeast(size.height)
        val fade = if (t > 0.75f) (1f - t) / 0.25f else 1f
        particles.forEach { p ->
            // Launch speed spreads the burst; gravity pulls it down.
            val distance = p.speed * unit * 0.6f * t
            val x = size.width / 2f + cos(p.angle) * distance
            val y = -16.dp.toPx() + sin(p.angle) * distance + 0.5f * unit * 1.1f * t * t
            rotate(p.spin * t, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = fade),
                    topLeft = Offset(x - p.width.dp.toPx() / 2f, y - p.height.dp.toPx() / 2f),
                    size = Size(p.width.dp.toPx(), p.height.dp.toPx()),
                )
            }
        }
    }
}
