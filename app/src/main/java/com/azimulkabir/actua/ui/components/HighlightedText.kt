package com.azimulkabir.actua.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.azimulkabir.actua.data.search.SearchWords

/** Where the words of [term] occur in [text], ignoring case and accents. */
internal fun matchRanges(text: String, term: String): List<IntRange> = SearchWords.ranges(text, SearchWords.of(term))

/** [text] with every occurrence of the searched [term]'s words marked. */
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
