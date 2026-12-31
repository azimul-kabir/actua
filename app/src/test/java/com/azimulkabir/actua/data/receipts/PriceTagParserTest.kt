package com.azimulkabir.actua.data.receipts

import org.junit.Assert.assertEquals
import org.junit.Test

class PriceTagParserTest {
    private fun line(text: String, height: Int = 20) = RecognizedLine(text, 0, 0, 100, height)
    private fun prices(vararg lines: RecognizedLine, decimals: Int = 2) = PriceTagParser.prices(lines.toList(), decimals)

    @Test
    fun `reads dot and comma decimals with the currency on either side`() {
        assertEquals(listOf(1_999L), prices(line("$19.99")))
        assertEquals(listOf(1_999L), prices(line("19,99 €")))
        assertEquals(listOf(129_900L), prices(line("€ 1.299,00")))
        assertEquals(listOf(129_900L), prices(line("1,299.00 USD")))
        assertEquals(listOf(4_950L), prices(line("49.50")))
    }

    @Test
    fun `whole amounts need a currency or a line of their own`() {
        assertEquals(listOf(25_000L), prices(line("৳250")))
        assertEquals(listOf(25_000L), prices(line("Size 42"), line("250")))
        assertEquals(listOf(4_900L), prices(line("49,- €")))
        assertEquals(emptyList<Long>(), prices(line("Cotton shirt"), line("Size 42 blue")))
    }

    @Test
    fun `the tallest price comes first and repeats are dropped`() {
        assertEquals(
            listOf(2_499L, 3_999L),
            prices(line("Was $39.99", 18), line("$24.99", 90), line("Now 24.99", 20)),
        )
    }

    @Test
    fun `a price per kilo comes after the price`() {
        assertEquals(listOf(349L, 1_396L), prices(line("13,96 €/kg", 40), line("3,49 €", 30)))
    }

    @Test
    fun `barcodes, percentages and weights are not prices`() {
        assertEquals(listOf(999L), prices(line("5901234123457"), line("20.00% off", 80), line("1.50 kg", 60), line("$9.99")))
        assertEquals(emptyList<Long>(), prices(line("5901234123457")))
    }

    @Test
    fun `a currency without decimals reads whole amounts`() {
        assertEquals(listOf(150_000L), prices(line("¥1,500"), decimals = 0))
        assertEquals(listOf(150_000L), prices(line("1,500円"), decimals = 0))
    }

    @Test
    fun `no text gives no prices`() {
        assertEquals(emptyList<Long>(), prices())
        assertEquals(emptyList<Long>(), prices(line("SALE"), line("$0.00")))
    }
}
