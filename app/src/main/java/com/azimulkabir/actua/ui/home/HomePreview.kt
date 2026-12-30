package com.azimulkabir.actua.ui.home

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.data.home.HomeSection
import com.azimulkabir.actua.ui.components.listItemMotion
import com.azimulkabir.actua.ui.theme.actuaMotion

private val PagePadding = 6.dp
private val CardGap = 3.dp

/** How tall [HomePreview] is with these [sections], in pixels. Each part is rounded, as the list lays it out. */
internal fun Density.homePreviewHeight(sections: List<HomeSection>): Int =
    PagePadding.roundToPx() * 2 + sections.sumOf { it.sketchHeight.roundToPx() } +
        CardGap.roundToPx() * (sections.size - 1).coerceAtLeast(0)

/**
 * Home in small, with a sketch of each of its [sections] in order. The sketches move to their new place, and fade in and
 * out, as the sections change. The rows of the list say the same to a screen reader, so it skips this.
 */
@Composable
internal fun HomePreview(sections: List<HomeSection>, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val height by animateIntAsState(density.homePreviewHeight(sections), actuaMotion().spatial(0), label = "homePreview")
    Surface(
        modifier = modifier.width(112.dp).height(with(density) { height.coerceAtLeast(0).toDp() }).clearAndSetSemantics {},
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(PagePadding),
            verticalArrangement = Arrangement.spacedBy(CardGap),
            userScrollEnabled = false,
        ) {
            items(sections, key = { it.name }) { section -> SectionSketch(section, listItemMotion()) }
        }
    }
}

private val HomeSection.sketchHeight: Dp
    get() = when (this) {
        HomeSection.READY_TO_BUDGET -> 24.dp
        HomeSection.GREETING -> 8.dp
        HomeSection.SAFE_TO_SPEND, HomeSection.SPENDING_PACE, HomeSection.TOP_SPENDING, HomeSection.REPORTS -> 16.dp
        else -> 13.dp
    }

@Composable
private fun SectionSketch(section: HomeSection, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, ink) = when (section) {
        HomeSection.READY_TO_BUDGET -> colors.primaryContainer to colors.onPrimaryContainer
        HomeSection.SAFE_TO_SPEND -> colors.tertiaryContainer to colors.onTertiaryContainer
        HomeSection.FAVORITE_CATEGORIES, HomeSection.FAVORITE_ACCOUNTS -> Color.Transparent to colors.secondary
        HomeSection.GREETING -> Color.Transparent to colors.primary
        else -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    val accent = colors.primary
    val tile = colors.secondaryContainer
    Surface(modifier.fillMaxWidth().height(section.sketchHeight), RoundedCornerShape(5.dp), color = container) {
        val inset = if (container == Color.Transparent) 0.dp else 4.dp
        Canvas(Modifier.fillMaxSize().padding(horizontal = inset, vertical = if (inset > 0.dp) 3.dp else 0.dp)) {
            sketch(section, ink, accent, tile)
        }
    }
}

/** The shape that [section]'s card has on Home, in a few strokes. */
private fun DrawScope.sketch(section: HomeSection, ink: Color, accent: Color, tile: Color) {
    val faint = ink.copy(alpha = 0.45f)
    val thin = 2.dp.toPx()
    when (section) {
        HomeSection.READY_TO_BUDGET -> {
            bar(ink, 0.3f, 0f, 0.4f, thin)
            bar(ink, 0.2f, size.height * 0.35f, 0.6f, 5.dp.toPx())
            bar(faint, 0.35f, size.height - thin, 0.3f, thin)
        }
        HomeSection.GREETING -> bar(ink, 0f, (size.height - 3.dp.toPx()) / 2, 0.55f, 3.dp.toPx())
        HomeSection.SAFE_TO_SPEND -> {
            bar(faint, 0f, 0f, 0.35f, thin)
            bar(ink, 0f, size.height - 5.dp.toPx(), 0.45f, 5.dp.toPx())
        }
        HomeSection.FAVORITE_CATEGORIES, HomeSection.FAVORITE_ACCOUNTS -> {
            // Three tiles side by side.
            val gap = 3.dp.toPx()
            val width = (size.width - gap * 2) / 3
            repeat(3) { index ->
                val left = index * (width + gap)
                drawRoundRect(tile, Offset(left, 0f), Size(width, size.height), CornerRadius(4.dp.toPx()))
                line(ink, left + gap, size.height * 0.35f, width * 0.45f, thin)
                line(faint, left + gap, size.height * 0.7f, width * 0.65f, thin)
            }
        }
        HomeSection.NEEDS_A_LOOK, HomeSection.UPCOMING, HomeSection.RECENT_ACTIVITY -> {
            // Rows with a mark at the start and an amount at the end.
            listOf(size.height * 0.2f, size.height * 0.8f).forEach { y ->
                drawCircle(accent, 1.5.dp.toPx(), Offset(1.5.dp.toPx(), y))
                bar(faint, 0.12f, y - thin / 2, 0.4f, thin)
                bar(ink, 0.82f, y - thin / 2, 0.18f, thin)
            }
        }
        HomeSection.THIS_MONTH -> {
            // Income and spending.
            bar(accent, 0f, size.height * 0.2f - thin / 2, 0.9f, thin)
            bar(faint, 0f, size.height * 0.8f - thin / 2, 0.6f, thin)
        }
        HomeSection.TOP_SPENDING -> listOf(1f, 0.65f, 0.35f).forEachIndexed { index, share ->
            bar(accent, 0f, (size.height - thin) * index / 2, share, thin)
        }
        HomeSection.SPENDING_PACE -> {
            val path = Path().apply {
                moveTo(0f, size.height)
                cubicTo(size.width * 0.35f, size.height * 0.9f, size.width * 0.45f, size.height * 0.2f, size.width, 0f)
            }
            drawPath(path, accent, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
            drawLine(faint, Offset(0f, size.height), Offset(size.width, size.height * 0.35f), 1.dp.toPx())
        }
        HomeSection.REPORTS -> {
            val shares = listOf(0.45f, 0.8f, 0.6f, 1f, 0.7f, 0.35f)
            val step = size.width / shares.size
            shares.forEachIndexed { index, share ->
                drawRoundRect(
                    accent,
                    Offset(index * step + step * 0.2f, size.height * (1 - share)),
                    Size(step * 0.6f, size.height * share),
                    CornerRadius(1.dp.toPx()),
                )
            }
        }
    }
}

/** A round-ended bar, with [start] and [length] as shares of the width. */
private fun DrawScope.bar(color: Color, start: Float, top: Float, length: Float, thickness: Float) =
    line(color, size.width * start, top + thickness / 2, size.width * length, thickness)

private fun DrawScope.line(color: Color, left: Float, centerY: Float, length: Float, thickness: Float) =
    drawRoundRect(color, Offset(left, centerY - thickness / 2), Size(length, thickness), CornerRadius(thickness / 2))
