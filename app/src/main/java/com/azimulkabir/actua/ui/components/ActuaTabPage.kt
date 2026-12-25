package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.isExpressive

/** A header with 48dp buttons, so that a tab without any is as tall as the others. */
private val TabHeaderHeight = 48.dp + Spacing.sm * 2

/**
 * A screen under its title, which sits in one row with the [actions]. The row stays in place while [content] scrolls.
 * [subtitle] is a line below it, and in Expressive [titleContent] can take the title's place. The status bar is already cleared by the app's scaffold.
 */
@Composable
fun ActuaTabPage(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    titleEmoji: String? = null,
    subtitle: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val expressive = isExpressive()
    Column(modifier.fillMaxSize()) {
        if (expressive && titleContent != null) Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { titleContent() }
            Row(horizontalArrangement = topBarButtonSpacing(), verticalAlignment = Alignment.CenterVertically, content = actions)
        } else ActuaScreenHeader(
            title = title,
            modifier = if (expressive) Modifier.heightIn(min = TabHeaderHeight) else Modifier,
            onBack = onBack,
            titleEmoji = titleEmoji,
            titleMaxLines = if (expressive && onBack == null) 1 else Int.MAX_VALUE,
        ) {
            if (expressive) Row(
                // The buttons' backgrounds end where the page's content ends: the header itself already leaves 8dp.
                Modifier.padding(end = Spacing.screenHorizontal - Spacing.sm),
                horizontalArrangement = topBarButtonSpacing(),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            ) else actions()
        }
        if (subtitle != null) {
            Box(Modifier.padding(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, bottom = Spacing.sm)) { subtitle() }
        }
        content()
    }
}
