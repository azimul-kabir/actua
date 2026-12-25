package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveTypographyTest {
    @Test fun regularStylesMatchClassic() {
        assertEquals(Typography.titleLarge, ExpressiveTypography.titleLarge)
        assertEquals(Typography.bodyMedium, ExpressiveTypography.bodyMedium)
        assertEquals(Typography.labelSmall, ExpressiveTypography.labelSmall)
    }

    @Test fun emphasizedStylesAreHeavierAtTheSameSize() {
        val pairs = with(ExpressiveTypography) {
            listOf(
                headlineLarge to headlineLargeEmphasized,
                headlineSmall to headlineSmallEmphasized,
                titleLarge to titleLargeEmphasized,
                titleSmall to titleSmallEmphasized,
                bodyLarge to bodyLargeEmphasized,
                labelMedium to labelMediumEmphasized,
            )
        }
        pairs.forEach { (regular, emphasized) ->
            assertEquals(regular.fontSize, emphasized.fontSize)
            assertEquals(regular.lineHeight, emphasized.lineHeight)
            assertTrue(emphasized.fontWeight!! > regular.fontWeight!!)
        }
    }

    @Test fun emphasizedAmountsKeepOneWidthFigures() {
        val emphasized = AmountTypography.mediumHeroAmount.emphasizedAmount()
        assertEquals("tnum", emphasized.fontFeatureSettings)
        assertEquals(AmountTypography.mediumHeroAmount.fontSize, emphasized.fontSize)
    }
}
