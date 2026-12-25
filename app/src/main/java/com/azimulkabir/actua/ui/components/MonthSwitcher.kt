package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.azimulkabir.actua.ui.theme.Spacing
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

/**
 * The Expressive design's month: a button that opens a picker, between the arrows to the month before and after.
 * Material has no month picker of its own, so this is a [ButtonBar]. Only the month button gives way on a
 * narrow screen.
 *
 * [detail] is a second, smaller line, such as the dates of a month that doesn't start on the 1st.
 */
@Composable
internal fun MonthSwitcher(
    label: String,
    previousLabel: String,
    nextLabel: String,
    pickerLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    previousEnabled: Boolean = true,
    nextEnabled: Boolean = true,
) {
    // In dp, because at 200% text the usual smallest size is still too wide for a narrow screen.
    val smallest = with(LocalDensity.current) { 8.dp.toSp() }
    val content = MaterialTheme.colorScheme.onSurface
    val arrowColors = IconButtonDefaults.iconButtonColors(contentColor = content, disabledContentColor = content.copy(alpha = 0.38f))
    // The bar rounds its ends, so a press fills the whole part of the bar that belongs to the button.
    val arrowShapes = IconButtonDefaults.shapes(shape = RectangleShape, pressedShape = RectangleShape)
    // The arrows are as tall as the month, which grows with the text size.
    val arrow = Modifier.width(48.dp).fillMaxHeight()
    Box(modifier, contentAlignment = Alignment.Center) {
        ButtonBar {
            IconButton(
                onClick = onPrevious, shapes = arrowShapes,
                modifier = arrow.testTag("${tag}Previous"), enabled = previousEnabled, colors = arrowColors,
            ) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = previousLabel)
            }
            ButtonBarDivider()
            TextButton(
                onClick = onOpenPicker,
                shape = RectangleShape,
                modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp).testTag("${tag}Picker")
                    .semantics { onClick(label = pickerLabel, action = null) },
                colors = ButtonDefaults.textButtonColors(contentColor = content),
                contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.xs),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ShrinkToFitText(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, minFontSize = smallest)
                    detail?.let {
                        ShrinkToFitText(
                            // Spacing in em shrinks along with the letters; the style's own is a fixed size.
                            it, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.04.em), textAlign = TextAlign.Center, minFontSize = smallest,
                            modifier = Modifier.testTag("${tag}Dates"),
                        )
                    }
                }
            }
            ButtonBarDivider()
            IconButton(
                onClick = onNext, shapes = arrowShapes,
                modifier = arrow.testTag("${tag}Next"), enabled = nextEnabled, colors = arrowColors,
            ) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = nextLabel)
            }
        }
    }
}

/**
 * The twelve months of [year], three to a row, for the Expressive design's picker dialogs. As in Material's date
 * picker, [chosen] is filled and [current] is outlined.
 */
@Composable
internal fun MonthGrid(
    year: Int,
    chosen: YearMonth?,
    current: YearMonth,
    isAvailable: (YearMonth) -> Boolean,
    onPick: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Month.entries.chunked(3).forEach { months ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                months.forEach { name ->
                    val month = YearMonth.of(year, name)
                    val isSelected = month == chosen
                    ActuaButton(
                        onClick = { onPick(month) },
                        enabled = isAvailable(month),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            .semantics { selected = isSelected },
                        colors = if (isSelected) ButtonDefaults.buttonColors() else ButtonDefaults.textButtonColors(
                            contentColor = if (month == current) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                        ),
                        elevation = null,
                        border = if (month == current && !isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        contentPadding = PaddingValues(horizontal = Spacing.xs),
                    ) {
                        ShrinkToFitText(
                            name.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
