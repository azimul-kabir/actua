package com.azimulkabir.actua.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.schedules.ScheduleStatus
import com.azimulkabir.actua.model.BudgetOverview
import com.azimulkabir.actua.ui.components.ActuaProgress
import com.azimulkabir.actua.ui.components.HeroCard
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.HeaderArt
import com.azimulkabir.actua.ui.theme.PillShape
import com.azimulkabir.actua.ui.theme.SharpCorner
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.tileShape

/*
 * The parts of Home that only the Expressive design draws.
 */

/** Ready to Budget as Home's hero: the amount, how far the month has come, and the way to the budget. */
@Composable
internal fun ExpressiveReadyToBudget(
    overview: BudgetOverview,
    hideDecimals: Boolean,
    title: String,
    day: Int?,
    daysInPeriod: Int,
    onClick: () -> Unit,
    art: HeaderArt = HeaderArt.Plain,
) {
    val colors = MaterialTheme.colorScheme
    val amount = overview.toBudgetCents ?: 0L
    val overassigned = amount < 0
    val openBudget = stringResource(R.string.home_open_budget)
    HeroCard(
        label = title,
        amount = formatMoneyCents(amount, hideDecimals),
        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal).padding(top = Spacing.sm).testTag("readyToBudgetHero"),
        container = if (overassigned) colors.errorContainer else colors.primaryContainer,
        onContainer = if (overassigned) colors.onErrorContainer else colors.onPrimaryContainer,
        accent = if (overassigned) colors.error else colors.primary,
        art = art,
        onClickLabel = openBudget,
        onClick = onClick,
    ) {
        if (day != null && daysInPeriod > 0) {
            ActuaProgress(
                day.toFloat() / daysInPeriod,
                Modifier.fillMaxWidth().padding(vertical = Spacing.sm).testTag("homeMonthProgress"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    overview.toBudgetCents == null -> stringResource(R.string.home_no_budget_month)
                    day != null -> stringResource(R.string.home_day_of_period, day, daysInPeriod)
                    else -> stringResource(R.string.home_available_to_assign)
                },
                Modifier.weight(1f).padding(end = Spacing.sm),
                style = MaterialTheme.typography.labelLarge,
            )
            // The whole card is the button; this only shows where it goes.
            Surface(shape = PillShape, color = if (overassigned) colors.error else colors.primary) {
                Row(
                    Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(openBudget, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(Spacing.xs))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
    }
}

/** The greeting with its figures as tiles, two to a row, whose sharp corners meet in the middle. */
@Composable
internal fun ExpressiveGreeting(greeting: String, figures: List<String>, inset: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().padding(horizontal = inset).testTag("greetingCard"),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            greeting, Modifier.padding(horizontal = Spacing.xs),
            style = MaterialTheme.typography.titleLargeEmphasized, color = colors.primary,
        )
        figures.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                pair.forEachIndexed { column, figure ->
                    // The two colors swap sides from row to row.
                    val first = (row + column) % 2 == 0
                    Surface(
                        Modifier.weight(1f).fillMaxHeight(),
                        shape = tileShape(
                            when {
                                row % 2 == 0 && column == 0 -> SharpCorner.BottomEnd
                                row % 2 == 0 -> SharpCorner.BottomStart
                                column == 0 -> SharpCorner.TopEnd
                                else -> SharpCorner.TopStart
                            },
                        ),
                        color = if (first) colors.tertiaryContainer else colors.secondaryContainer,
                        contentColor = if (first) colors.onTertiaryContainer else colors.onSecondaryContainer,
                    ) {
                        Text(figure, Modifier.padding(Spacing.lg), style = MaterialTheme.typography.titleSmallEmphasized)
                    }
                }
            }
        }
    }
}

/** When a bill is due, in the color of its status. It is a label, not a button. */
@Composable
internal fun DueChip(label: String, status: ScheduleStatus) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        ScheduleStatus.MISSED -> colors.errorContainer to colors.onErrorContainer
        ScheduleStatus.DUE -> colors.tertiaryContainer to colors.onTertiaryContainer
        ScheduleStatus.UPCOMING -> colors.primaryContainer to colors.onPrimaryContainer
        ScheduleStatus.SCHEDULED, ScheduleStatus.PAID, ScheduleStatus.COMPLETED ->
            colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    Surface(shape = PillShape, color = container, contentColor = content) {
        Text(
            label, Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium, maxLines = 1,
        )
    }
}

/** Lets Home's cards arrive one after another, the first time it opens after the app starts and never again. */
@Stable
internal class HomeArrival(private val turn: Animatable<Float, *>) {
    /** The card at [index] fades in and rises to its place when its turn comes. */
    @Composable
    fun card(index: Int): Modifier {
        val arrived by remember(index) { derivedStateOf { turn.value > minOf(index, LAST_TURN) } }
        val shown by animateFloatAsState(if (arrived) 1f else 0f, actuaMotion().spatial(0), label = "homeCard")
        return Modifier.graphicsLayer {
            alpha = shown.coerceIn(0f, 1f)
            translationY = (1f - shown) * 32.dp.toPx()
        }
    }

    companion object {
        /** Cards past this one are off the screen, so they come together. */
        const val LAST_TURN = 5
    }
}

private const val TURN_MILLIS = 60
private var homeHasArrived = false

/** Null in Classic and on every visit after the first. */
@Composable
internal fun rememberHomeArrival(): HomeArrival? {
    val expressive = isExpressive()
    val turn = remember { if (expressive && !homeHasArrived) Animatable(0f) else null }
    LaunchedEffect(turn) {
        homeHasArrived = true
        val turns = HomeArrival.LAST_TURN + 1f
        turn?.animateTo(turns, tween(TURN_MILLIS * turns.toInt(), easing = LinearEasing))
    }
    return remember(turn) { turn?.let(::HomeArrival) }
}
