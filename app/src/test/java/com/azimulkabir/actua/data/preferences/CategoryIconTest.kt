package com.azimulkabir.actua.data.preferences

import com.azimulkabir.actua.ui.components.lucideIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryIconTest {
    @Test fun parsesAndRoundTripsPrefixedKeys() {
        val emoji = CategoryIcon.parse("emoji:🍕")
        assertEquals(CategoryIcon("emoji", "🍕"), emoji)
        assertEquals("emoji:🍕", emoji.toString())
        assertEquals(CategoryIcon("lucide", "pizza"), CategoryIcon.parse("lucide:pizza"))
        listOf("", "🍕", ":🍕", "emoji:", "emoji: ").forEach { assertNull(CategoryIcon.parse(it)) }
    }

    @Test fun reservesSpaceOnlyWhenAnOfferedRowHasAnIcon() {
        val icons = mapOf("dining" to "🍕")
        assertFalse(reservesCategoryIconSlot(emptyMap(), sequenceOf("dining")))
        assertFalse(reservesCategoryIconSlot(icons, sequenceOf("rent", null)))
        assertFalse(reservesCategoryIconSlot(icons, emptySequence()))
        assertTrue(reservesCategoryIconSlot(icons, sequenceOf("rent", "dining")))
    }

    @Test fun emojiKeysShowForEveryone() {
        assertEquals("🍕", displayedIconToken("emoji:🍕", isSupporter = false, lucideNames = emptySet()))
        assertEquals("🍕", displayedIconToken("emoji:🍕", isSupporter = true, lucideNames = emptySet()))
        assertNull(displayedIconToken(null, isSupporter = true, lucideNames = setOf("pizza")))
        assertNull(displayedIconToken("🍕", isSupporter = true, lucideNames = setOf("pizza")))
        assertNull(displayedIconToken("material:pizza", isSupporter = true, lucideNames = setOf("pizza")))
    }

    @Test fun lucideKeysShowOnlyForSupportersAndKnownNames() {
        val names = setOf("pizza", "wallet")
        assertEquals("lucide:pizza", displayedIconToken("lucide:pizza", isSupporter = true, lucideNames = names))
        // A lapsed supporter's stored key stays stored but shows nothing until the status returns.
        assertNull(displayedIconToken("lucide:pizza", isSupporter = false, lucideNames = names))
        // A name a later icon set drops falls back to no icon instead of failing.
        assertNull(displayedIconToken("lucide:rocket", isSupporter = true, lucideNames = names))
    }

    @Test fun symbolKeysShowAsTheirMappedLucideIcon() {
        val names = setOf("shopping-cart")
        assertEquals("lucide:shopping-cart", displayedIconToken("symbol:cart.fill", isSupporter = true, lucideNames = names))
        assertNull(displayedIconToken("symbol:cart.fill", isSupporter = false, lucideNames = names))
        assertNull(displayedIconToken("symbol:cart.fill", isSupporter = true, lucideNames = emptySet()))
        assertNull(displayedIconToken("symbol:not.a.symbol", isSupporter = true, lucideNames = names))
    }

    @Test fun everyActualiSymbolMapsToABundledLucideIcon() {
        val missing = symbolToLucide.values.toSet() - lucideIcons.map { it.name }.toSet()
        assertTrue("Unbundled Lucide icons: $missing", missing.isEmpty())
    }

    @Test fun aColorTravelsWithALucideTokenOnly() {
        val token = coloredIconToken("lucide:pizza", "teal")
        assertEquals("pizza", lucideIconName(token))
        assertEquals("teal", iconTokenColorKey(token))
        assertEquals("lucide:pizza", coloredIconToken("lucide:pizza", null))
        assertNull(iconTokenColorKey("lucide:pizza"))
        // A keycap emoji has a # of its own.
        assertEquals("#️⃣", coloredIconToken("#️⃣", "teal"))
        assertNull(iconTokenColorKey("#️⃣"))
        assertNull(iconTokenColorKey(null))
    }

    @Test fun lucideNamesComeOnlyFromLucideTokens() {
        assertEquals("pizza", lucideIconName("lucide:pizza"))
        assertNull(lucideIconName("🍕"))
        assertNull(lucideIconName(null))
        assertNull(lucideIconName("emoji:🍕"))
    }
}
