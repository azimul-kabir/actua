package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.AmountTypography
import com.azimulkabir.actua.ui.theme.DecorativeShape
import com.azimulkabir.actua.ui.theme.HeaderArt
import com.azimulkabir.actua.ui.theme.SharpCorner
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.headerArt
import com.azimulkabir.actua.ui.theme.keyAmountStyle
import com.azimulkabir.actua.ui.theme.tileShape

/**
 * The one large card of an Expressive screen: a [label], its [amount] as big as fits, and [content] below. The
 * decorative shape in the corner sits behind the text and says nothing of its own; an [art] takes its place.
 */
@Composable
fun HeroCard(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    onContainer: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    accent: Color = MaterialTheme.colorScheme.primary,
    art: HeaderArt = HeaderArt.Plain,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val shape = tileShape(SharpCorner.BottomStart, round = 36.dp, small = 12.dp)
    Surface(
        modifier.fillMaxWidth().clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier),
        shape = shape,
        color = container,
        contentColor = onContainer,
    ) {
        Box(Modifier.headerArt(art, container, onContainer, accent)) {
            if (art == HeaderArt.Plain) Box(
                Modifier.align(Alignment.TopEnd).offset(x = 28.dp, y = (-28).dp).size(112.dp)
                    .background(accent.copy(alpha = 0.22f), DecorativeShape.HeroAccent.toShape()),
            )
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(label, style = MaterialTheme.typography.labelLarge)
                BoxWithConstraints {
                    val room = with(LocalDensity.current) { maxWidth.toPx() }
                    RollingAmountText(
                        amount, color = onContainer,
                        style = fittingStyle(amount, keyAmountStyle(AmountTypography.heroAmount), room),
                    )
                }
                content()
            }
        }
    }
}

/** [style], smaller where [text] would be wider than [room] pixels, but never under a third of its size. */
@Composable
private fun fittingStyle(text: String, style: TextStyle, room: Float): TextStyle {
    val measurer = rememberTextMeasurer()
    return remember(text, style, room, measurer) {
        val width = measurer.measure(text, style, softWrap = false, maxLines = 1).size.width
        // Digits roll in boxes of their own, each rounded up to a whole pixel.
        val needed = width + text.length
        if (needed <= room) style
        else {
            val scale = (room / needed).coerceAtLeast(1f / 3f)
            style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale)
        }
    }
}
