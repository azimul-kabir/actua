package com.azimulkabir.actua.ui.reports.charts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.actuaMotion

/**
 * A chart's breakdown list (every slice or node with its share and amount), collapsed under the chart
 * behind a "Show breakdown" control so a long list doesn't stretch its card. Styled like the custom
 * report's "Show summary" control.
 */
@Composable
internal fun CollapsibleBreakdown(content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    // A quiet control rather than the theme's accent colour, so it doesn't compete with the chart.
    TextButton(
        onClick = { expanded = !expanded },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        // No side padding, so the label lines up with the card's text.
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
        modifier = Modifier.testTag("chartBreakdownToggle"),
    ) {
        Text(if (expanded) "Hide breakdown" else "Show breakdown")
    }
    // Slides down like a Budget group's rows (same fades, slides and timings), while the card grows
    // from the top to make room; growing sideways too would show the rows cut off at the left.
    val motion = actuaMotion()
    AnimatedVisibility(
        visible = expanded,
        enter = motion.expandAndReveal(),
        exit = motion.collapseAndConceal(),
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}
