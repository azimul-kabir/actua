package com.azimulkabir.actua.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.roundToInt

/**
 * Keeps a one-line amount's digits in the middle of its box. A currency sign the app's font lacks, such as ৳,
 * comes from a fallback font whose taller line would push the digits off center. This gives the text the height
 * of a line of digits alone, so an amount sits the same way whatever its currency.
 *
 * Pass [onTextLayout] to the text and put [modifier] last in its modifiers, inside any padding.
 */
@Stable
internal class DigitCentering(private val measurer: TextMeasurer) {
    private var result by mutableStateOf<TextLayoutResult?>(null)

    val onTextLayout: (TextLayoutResult) -> Unit = { result = it }

    val modifier: Modifier = Modifier.layout { measurable, constraints ->
        val text = measurable.measure(constraints)
        val shown = result
        if (shown == null) {
            layout(text.width, text.height) { text.place(0, 0) }
        } else {
            // The style in the result has the size the text was shrunk to.
            val digits = measurer.measure("0", shown.layoutInput.style, maxLines = 1, softWrap = false, density = this)
            val height = digits.size.height.coerceIn(constraints.minHeight, constraints.maxHeight)
            val top = (digits.firstBaseline - shown.firstBaseline).roundToInt() + (height - digits.size.height) / 2
            layout(text.width, height) { text.place(0, top) }
        }
    }
}

/** A [DigitCentering] for [amount], or null when it has no character that could need a fallback font. */
@Composable
internal fun rememberDigitCentering(amount: String): DigitCentering? {
    if (!mayUseFallbackFont(amount)) return null
    val measurer = rememberTextMeasurer(cacheSize = 1)
    return remember(measurer) { DigitCentering(measurer) }
}

/** Android's own font covers Latin, Greek and Cyrillic, the minus sign and the euro sign; the rest is measured. */
internal fun mayUseFallbackFont(amount: String): Boolean = amount.any { it.code >= 0x0530 && it != '\u2212' && it != '€' }
