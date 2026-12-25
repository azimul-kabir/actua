package com.azimulkabir.actua.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/** Where [term] occurs in [text], ignoring case. */
internal fun matchRanges(text: String, term: String): List<IntRange> {
    if (term.isEmpty()) return emptyList()
    return generateSequence(text.indexOf(term, ignoreCase = true).takeIf { it >= 0 }) { last ->
        text.indexOf(term, last + term.length, ignoreCase = true).takeIf { it >= 0 }
    }.map { it until it + term.length }.toList()
}

/** [text] with every occurrence of the searched [term] marked. */
@Composable
fun highlightMatches(text: String, term: String): AnnotatedString {
    val colors = MaterialTheme.colorScheme
    val style = SpanStyle(
        color = colors.onTertiaryContainer, background = colors.tertiaryContainer, fontWeight = FontWeight.Bold,
    )
    return remember(text, term, style) {
        buildAnnotatedString {
            append(text)
            matchRanges(text, term).forEach { addStyle(style, it.first, it.last + 1) }
        }
    }
}
