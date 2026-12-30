package com.azimulkabir.actua.ui.celebrations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.success
import com.azimulkabir.actua.ui.theme.warning
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val BURSTS = 4
private const val SPARKS = 26
/** The part of the whole effect one burst takes, so the last one starts at the rest. */
private const val BURST_SHARE = 0.55f
private const val COINS = 26
private const val COIN_SHARE = 0.65f

/** From 0 to 1 once per [playId]. */
@Composable
private fun effectProgress(playId: Int): State<Float> {
    val progress = remember(playId) { Animatable(0f) }
    LaunchedEffect(playId) { progress.animateTo(1f, tween(DURATION_MILLIS, easing = LinearEasing)) }
    return progress.asState()
}

private class Burst(val x: Float, val y: Float, val start: Float, val radius: Float, val color: Color, val turn: Float)

/** A few bursts of sparks, one after the other, in the upper half of the screen. */
@Composable
internal fun Fireworks(playId: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = listOf(scheme.primary, scheme.tertiary, scheme.success, scheme.warning)
    val bursts = remember(playId, colors) {
        val random = Random(playId)
        List(BURSTS) { index ->
            Burst(
                // Spread over the width, so two bursts don't sit on top of each other.
                x = (index % 2) * 0.5f + 0.12f + random.nextFloat() * 0.26f,
                y = 0.14f + random.nextFloat() * 0.3f,
                start = index * (1f - BURST_SHARE) / (BURSTS - 1),
                radius = 0.16f + random.nextFloat() * 0.08f,
                color = colors[index % colors.size],
                turn = random.nextFloat() * PI.toFloat(),
            )
        }
    }
    val progress = effectProgress(playId)
    Canvas(modifier.clearAndSetSemantics {}) {
        if (progress.value >= 1f) return@Canvas
        val unit = size.width.coerceAtLeast(size.height)
        bursts.forEach { burst ->
            val t = (progress.value - burst.start) / BURST_SHARE
            if (t <= 0f || t >= 1f) return@forEach
            // Fast at first, then slowing down and sinking a little.
            val spread = 1f - (1f - t) * (1f - t) * (1f - t)
            val tail = (spread - 0.22f).coerceAtLeast(0f)
            val center = Offset(burst.x * size.width, burst.y * size.height + 0.05f * unit * t * t)
            repeat(SPARKS) { spark ->
                val angle = burst.turn + 2f * PI.toFloat() * spark / SPARKS
                val reach = burst.radius * unit * if (spark % 2 == 0) 1f else 0.62f
                val direction = Offset(cos(angle), sin(angle))
                drawLine(
                    color = burst.color,
                    start = center + direction * (reach * tail),
                    end = center + direction * (reach * spread),
                    strokeWidth = 3.dp.toPx() * (1f - 0.5f * t),
                    cap = StrokeCap.Round,
                    alpha = 1f - t * t,
                )
            }
        }
    }
}

private class Coin(val x: Float, val start: Float, val radius: Float, val spins: Float, val drift: Float)

/** Coins that drop from the top, turning as they fall. */
@Composable
internal fun Coins(playId: Int, modifier: Modifier = Modifier) {
    val face = MaterialTheme.colorScheme.warning
    val rim = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
    val coins = remember(playId) {
        val random = Random(playId)
        List(COINS) {
            Coin(
                x = 0.04f + random.nextFloat() * 0.92f,
                start = random.nextFloat() * (1f - COIN_SHARE),
                radius = 9f + random.nextFloat() * 6f,
                spins = 1.5f + random.nextFloat() * 2f,
                drift = (random.nextFloat() - 0.5f) * 0.12f,
            )
        }
    }
    val progress = effectProgress(playId)
    Canvas(modifier.clearAndSetSemantics {}) {
        if (progress.value >= 1f) return@Canvas
        coins.forEach { coin ->
            val t = (progress.value - coin.start) / COIN_SHARE
            if (t <= 0f || t >= 1f) return@forEach
            val radius = coin.radius.dp.toPx()
            val center = Offset(
                (coin.x + coin.drift * t) * size.width,
                -radius + (size.height + 2f * radius) * (0.35f * t + 0.65f * t * t),
            )
            // Seen edge on, a turning coin is a thin line.
            val half = radius * abs(cos(t * coin.spins * 2f * PI.toFloat())).coerceAtLeast(0.12f)
            val fade = if (t > 0.8f) (1f - t) / 0.2f else 1f
            drawOval(face, Offset(center.x - half, center.y - radius), Size(half * 2f, radius * 2f), alpha = fade)
            drawOval(
                rim, Offset(center.x - half * 0.68f, center.y - radius * 0.68f),
                Size(half * 1.36f, radius * 1.36f), alpha = fade,
            )
            drawOval(
                face, Offset(center.x - half * 0.52f, center.y - radius * 0.52f),
                Size(half * 1.04f, radius * 1.04f), alpha = fade,
            )
        }
    }
}
