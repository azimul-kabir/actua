package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Buttons side by side on one neutral, rounded background, for the top of a screen in the Expressive design. The
 * buttons have no background of their own; put a [ButtonBarDivider] between them.
 */
@Composable
internal fun ButtonBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        // As tall as the tallest button, so the dividers and the other buttons can fill it.
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** The bar between two buttons of a [ButtonBar]. */
@Composable
internal fun ButtonBarDivider() {
    VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}
