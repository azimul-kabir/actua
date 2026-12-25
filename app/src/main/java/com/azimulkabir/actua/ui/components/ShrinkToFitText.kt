package com.azimulkabir.actua.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.azimulkabir.actua.ui.budget.fontSizePx

private val MinShrinkFontSize = 9.sp

/** Single-line text that steps its font size down (to [minFontSize]) until it fits its width. */
@Composable
internal fun ShrinkToFitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = MinShrinkFontSize,
    /** For an amount: keep its digits in the middle; see [DigitCentering]. */
    centerDigits: Boolean = false,
    /** Called with the size the text is drawn at, in pixels. */
    onFontSize: ((Float) -> Unit)? = null,
) {
    val centering = if (centerDigits) rememberDigitCentering(text) else null
    val baseSize = style.fontSize
    var fontSize by remember(text, baseSize) { mutableStateOf(baseSize) }
    Text(
        text = text,
        style = style,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        modifier = if (centering != null) modifier.then(centering.modifier) else modifier,
        onTextLayout = { result ->
            centering?.onTextLayout?.invoke(result)
            onFontSize?.invoke(result.fontSizePx)
            if (result.didOverflowWidth && fontSize.value > minFontSize.value) {
                fontSize = (fontSize.value - 0.5f).coerceAtLeast(minFontSize.value).sp
            }
        },
    )
}
