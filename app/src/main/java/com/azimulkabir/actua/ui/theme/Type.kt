package com.azimulkabir.actua.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// A full Material 3 type scale so equivalent information (titles, section
// headings, row text, supporting text, labels) uses equivalent typography
// everywhere in the app, instead of one-off fontSize/fontWeight overrides
// scattered across screens.
val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
)

/**
 * The Expressive type scale: [Typography] plus heavier, slightly tighter emphasized styles. Every emphasized
 * style is set here, so a Material update can't change them.
 *
 * Emphasized type is for the one thing a screen or card is about: the screen's title ([screenTitleStyle]) and its
 * key number ([keyAmountStyle]). Lists, labels and body text stay regular.
 */
val ExpressiveTypography = Typography.copy(
    displayLargeEmphasized = Typography.displayLarge.emphasized(FontWeight.Bold, (-1).sp),
    displayMediumEmphasized = Typography.displayMedium.emphasized(FontWeight.Bold, (-0.75).sp),
    displaySmallEmphasized = Typography.displaySmall.emphasized(FontWeight.Bold, (-0.5).sp),
    headlineLargeEmphasized = Typography.headlineLarge.emphasized(FontWeight.ExtraBold, (-0.5).sp),
    headlineMediumEmphasized = Typography.headlineMedium.emphasized(FontWeight.ExtraBold, (-0.5).sp),
    headlineSmallEmphasized = Typography.headlineSmall.emphasized(FontWeight.ExtraBold, (-0.25).sp),
    titleLargeEmphasized = Typography.titleLarge.emphasized(FontWeight.ExtraBold, (-0.25).sp),
    titleMediumEmphasized = Typography.titleMedium.emphasized(FontWeight.Bold, 0.sp),
    titleSmallEmphasized = Typography.titleSmall.emphasized(FontWeight.Bold, 0.sp),
    bodyLargeEmphasized = Typography.bodyLarge.emphasized(FontWeight.Medium),
    bodyMediumEmphasized = Typography.bodyMedium.emphasized(FontWeight.Medium),
    bodySmallEmphasized = Typography.bodySmall.emphasized(FontWeight.Medium),
    labelLargeEmphasized = Typography.labelLarge.emphasized(FontWeight.Bold),
    labelMediumEmphasized = Typography.labelMedium.emphasized(FontWeight.Bold),
    labelSmallEmphasized = Typography.labelSmall.emphasized(FontWeight.Bold),
)

private fun TextStyle.emphasized(weight: FontWeight, letterSpacing: TextUnit = this.letterSpacing) =
    copy(fontWeight = weight, letterSpacing = letterSpacing)

/** The style of a screen's title in its top bar. */
@Composable
fun screenTitleStyle(): TextStyle =
    if (isExpressive()) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleLarge

/** [style], one of [AmountTypography]'s, as the key number of a screen or card: heavier in Expressive. */
@Composable
fun keyAmountStyle(style: TextStyle): TextStyle = if (isExpressive()) style.emphasizedAmount() else style

/** Heavier, with the figures still all one width. */
internal fun TextStyle.emphasizedAmount(): TextStyle = copy(fontWeight = FontWeight.ExtraBold)

/**
 * The sizes behind [AmountTypography], in the system font.
 *
 * Monetary amounts get their own small scale on top of [Typography] so every
 * screen aligns and weights money the same way: tabular figures keep digits
 * from jittering in lists, and the two sizes cover a row amount vs. a
 * headline balance (e.g. account/category totals).
 */
internal object AmountStyles {
    val rowAmount = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    )

    /** The large, centered amount on Add/Edit transaction. */
    val heroAmount = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    )

    /** The medium, centered amount on overview screens (e.g. account and budget totals). */
    val mediumHeroAmount = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    )

    val headlineAmount = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    )
}

/** [AmountStyles] in the font the app is written in. */
object AmountTypography {
    val rowAmount: TextStyle @Composable get() = LocalAppFont.current.styled(AmountStyles.rowAmount)

    /** The large, centered amount on Add/Edit transaction. */
    val heroAmount: TextStyle @Composable get() = LocalAppFont.current.styled(AmountStyles.heroAmount)

    /** The medium, centered amount on overview screens (e.g. account and budget totals). */
    val mediumHeroAmount: TextStyle @Composable get() = LocalAppFont.current.styled(AmountStyles.mediumHeroAmount)

    val headlineAmount: TextStyle @Composable get() = LocalAppFont.current.styled(AmountStyles.headlineAmount)
}
