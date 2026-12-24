package com.azimulkabir.actua.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/** One piece of an amount: a single digit, or a run of anything else (sign, currency, separators). */
internal data class AmountPiece(val text: String, val placeFromEnd: Int) {
    val isDigit: Boolean get() = text.length == 1 && text[0].isDigit()
}

/**
 * Splits [amount] so each digit can roll by itself. Digits and the runs between them are counted from the end, so a
 * place keeps its number when the amount gains or loses digits at the front.
 */
internal fun amountPieces(amount: String): List<AmountPiece> {
    val texts = mutableListOf<String>()
    amount.forEach { char ->
        val last = texts.lastOrNull()
        if (char.isDigit() || last == null || last.last().isDigit()) texts += char.toString()
        else texts[texts.lastIndex] = last + char
    }
    return texts.mapIndexed { index, text -> AmountPiece(text, texts.lastIndex - index) }
}

/**
 * One line of money that rolls to its new value, digit by digit, when it changes. It is a plain [Text] in Classic
 * and where [rolls] is false, such as an amount being typed. TalkBack only ever reads the whole new amount.
 */
@Composable
fun RollingAmountText(
    amount: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    rolls: Boolean = true,
) {
    if (!rolls || !isExpressive()) {
        Text(amount, modifier, color, style = style, maxLines = 1, softWrap = false, textAlign = textAlign)
        return
    }
    val motion = actuaMotion()
    // Amounts read left to right in every language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.clearAndSetSemantics { text = AnnotatedString(amount) }) {
            amountPieces(amount).forEach { piece ->
                key(piece.placeFromEnd, piece.isDigit) {
                    if (piece.isDigit) {
                        AnimatedContent(
                            targetState = piece.text,
                            transitionSpec = { motion.amountChange(0, upwards = targetState > initialState) },
                            label = "amountDigit",
                        ) { digit -> Text(digit, color = color, style = style, maxLines = 1, softWrap = false) }
                    } else {
                        Text(piece.text, color = color, style = style, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
