package com.azimulkabir.actua.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.azimulkabir.actua.R

/**
 * The font the app is written in. The bundled ones cover Latin and Cyrillic; Android draws any other character, such
 * as Japanese, Chinese or ৳, with the system font. Sources and licenses are in NOTICE.md.
 *
 * [scale] brings a font with wide letters to the width of the others. The files' own line heights are set so that,
 * after [scale], a line is as tall as in Roboto: rows keep their height, and text that fits in Roboto isn't cut off.
 */
enum class AppFont(val key: String, @param:FontRes private val file: Int?, internal val scale: Float = 1f) {
    System("system", null),
    Rounded("rounded", R.font.nunito, scale = 0.98f),
    Serif("serif", R.font.literata, scale = 0.95f),
    ClearDigits("clear_digits", R.font.inter, scale = 0.92f),
    ;

    val family: FontFamily by lazy { if (file == null) FontFamily.Default else bundledFamily(file) }

    private val classic by lazy { com.azimulkabir.actua.ui.theme.Typography.map(this::styled) }
    private val expressive by lazy { ExpressiveTypography.map(this::styled) }

    internal fun typography(design: DesignStyle): Typography = if (design == DesignStyle.Expressive) expressive else classic

    /** [style] in this font. The system font's figures are all one width already; the others need asking. */
    internal fun styled(style: TextStyle): TextStyle =
        if (this == System) style
        else style.copy(
            fontFamily = family, fontSize = style.fontSize * scale, fontFeatureSettings = TABULAR_FIGURES,
        )

    companion object {
        internal const val TABULAR_FIGURES = "tnum"

        fun fromKey(key: String?): AppFont = entries.firstOrNull { it.key == key } ?: System
    }
}

/** The font in use, for [AmountTypography]; everything else gets it from the theme's typography. */
internal val LocalAppFont = staticCompositionLocalOf { AppFont.System }

/** One variable font file, cut to the weights the type scale uses. */
@OptIn(ExperimentalTextApi::class)
private fun bundledFamily(@FontRes file: Int): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map { weight ->
        Font(file, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

/** Every style of the scale through [change]. */
private fun Typography.map(change: (TextStyle) -> TextStyle): Typography = copy(
    displayLarge = change(displayLarge),
    displayMedium = change(displayMedium),
    displaySmall = change(displaySmall),
    headlineLarge = change(headlineLarge),
    headlineMedium = change(headlineMedium),
    headlineSmall = change(headlineSmall),
    titleLarge = change(titleLarge),
    titleMedium = change(titleMedium),
    titleSmall = change(titleSmall),
    bodyLarge = change(bodyLarge),
    bodyMedium = change(bodyMedium),
    bodySmall = change(bodySmall),
    labelLarge = change(labelLarge),
    labelMedium = change(labelMedium),
    labelSmall = change(labelSmall),
    displayLargeEmphasized = change(displayLargeEmphasized),
    displayMediumEmphasized = change(displayMediumEmphasized),
    displaySmallEmphasized = change(displaySmallEmphasized),
    headlineLargeEmphasized = change(headlineLargeEmphasized),
    headlineMediumEmphasized = change(headlineMediumEmphasized),
    headlineSmallEmphasized = change(headlineSmallEmphasized),
    titleLargeEmphasized = change(titleLargeEmphasized),
    titleMediumEmphasized = change(titleMediumEmphasized),
    titleSmallEmphasized = change(titleSmallEmphasized),
    bodyLargeEmphasized = change(bodyLargeEmphasized),
    bodyMediumEmphasized = change(bodyMediumEmphasized),
    bodySmallEmphasized = change(bodySmallEmphasized),
    labelLargeEmphasized = change(labelLargeEmphasized),
    labelMediumEmphasized = change(labelMediumEmphasized),
    labelSmallEmphasized = change(labelSmallEmphasized),
)
