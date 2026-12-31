package com.azimulkabir.actua.data.voice

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenTransactionReaderTest {
    private val today = LocalDate.of(2026, 12, 31)

    private fun read(
        heard: String,
        accounts: List<String> = listOf("bKash", "City Bank", "Cash Wallet"),
        categories: List<String> = listOf("Groceries", "Rent"),
        payees: List<String> = emptyList(),
        language: String = "en",
        decimalPlaces: Int = 2,
    ) = SpokenTransactionReader.read(
        heard, today, accounts.map { SpokenName(it) }, categories.map { SpokenName(it) }, payees.map { SpokenName(it) },
        language, decimalPlaces,
    )

    @Test fun `an unknown word goes in the notes`() {
        assertEquals(
            SpokenTransaction(amountCents = 25_000, account = "bKash", notes = "lunch"),
            read("250 for lunch from bKash"),
        )
    }

    @Test fun `a word that names a category and a payee fills in both`() {
        assertEquals(
            SpokenTransaction(amountCents = 25_000, account = "bKash", category = "Lunch", payee = "Lunch"),
            read("250 for lunch from bKash", categories = listOf("Lunch", "Rent"), payees = listOf("Lunch", "Landlord")),
        )
    }

    @Test fun `part of a longer name is enough`() {
        val read = read("I paid 12.50 for groceries at north market with cash", payees = listOf("North Market Dhaka"))
        assertEquals(SpokenTransaction(1_250, null, "Cash Wallet", false, "Groceries", "North Market Dhaka", null), read)
    }

    @Test fun `the longer name wins over one inside it`() {
        assertEquals("Eating Out", read("40 eating out", categories = listOf("Eating", "Eating Out")).category)
    }

    @Test fun `a name that fits several rows is left out and stays in the notes`() {
        val read = read("250 lunch from visa", accounts = listOf("Visa Gold", "Visa Blue"))
        assertNull(read.account)
        assertTrue(read.accountUnclear)
        assertEquals("lunch from visa", read.notes)

        val sameName = SpokenTransactionReader.read(
            "250 cash", today, listOf(SpokenName("Cash (1)", "Cash"), SpokenName("Cash (2)", "Cash")), emptyList(), emptyList(), "en", 2,
        )
        assertNull(sameName.account)
        assertTrue(sameName.accountUnclear)
        assertNull(read("80 rent and groceries").category)
    }

    @Test fun `an account that was not named is not unclear`() {
        assertFalse(read("250 lunch").accountUnclear)
    }

    @Test fun `days are read and default to nothing`() {
        assertEquals(today, read("80 taxi today").date)
        assertEquals(today.minusDays(1), read("80 taxi yesterday").date)
        assertNull(read("80 taxi").date)
        val earlier = read("80 taxi the day before yesterday")
        assertNull(earlier.date)
        assertEquals("taxi the day before yesterday", earlier.notes)
    }

    @Test fun `no amount leaves it empty`() {
        val read = read("groceries from bKash")
        assertNull(read.amountCents)
        assertEquals("Groceries", read.category)
        assertNull(read("").amountCents)
        assertNull(read("0 for lunch").amountCents)
    }

    @Test fun `with several numbers only one with a currency is the amount`() {
        assertEquals(800L, read("2 coffees for 8 dollars").amountCents)
        assertEquals("2 coffees", read("2 coffees for 8 dollars").notes)
        assertEquals(450L, read("2 teas \$4.50").amountCents)
        assertNull(read("2 coffees 8").amountCents)
        assertNull(read("1 500 taka").amountCents)
        assertNull(read("5G data").amountCents)
        assertNull(read("20% tip").amountCents)
        assertEquals(25_000L, read("250tk rickshaw").amountCents)
    }

    @Test fun `digits in a name are not the amount`() {
        val read = read("60 at 7-Eleven with visa 4321", accounts = listOf("Visa 4321", "Visa 8765"), payees = listOf("7-Eleven"))
        assertEquals(SpokenTransaction(6_000, null, "Visa 4321", false, null, "7-Eleven", null), read)
    }

    @Test fun `separators follow the budget`() {
        assertEquals(1_250L, read("12,50 lunch").amountCents)
        assertEquals(123_400L, read("1,234 rent").amountCents)
        assertEquals(123_456L, read("1.234,56 rent").amountCents)
        assertEquals(150_000L, read("¥1,500 lunch", decimalPlaces = 0).amountCents)
    }

    @Test fun `German`() {
        assertEquals(
            SpokenTransaction(1_250, today.minusDays(1), "Girokonto", false, "Lebensmittel", null, "Bäcker"),
            read("12,50 Euro gestern beim Bäcker für Lebensmittel vom Girokonto", listOf("Girokonto"), listOf("Lebensmittel"), language = "de"),
        )
        assertNull(read("5 Euro hier", language = "de").date)
    }

    @Test fun `French Spanish Italian and Portuguese`() {
        val french = read("1 500 € hier pour le déjeuner avec la carte bleue", listOf("Carte Bleue"), listOf("Dejeuner"), language = "fr")
        assertEquals(SpokenTransaction(150_000, today.minusDays(1), "Carte Bleue", false, "Dejeuner", null, null), french)
        val spanish = read("20 pesos ayer por el almuerzo con efectivo", listOf("Efectivo"), listOf("Almuerzo"), language = "es")
        assertEquals(SpokenTransaction(2_000, today.minusDays(1), "Efectivo", false, "Almuerzo", null, null), spanish)
        val italian = read("7,20 euro oggi per la spesa", listOf("Conto"), listOf("Spesa"), language = "it")
        assertEquals(SpokenTransaction(720, today, null, false, "Spesa", null, null), italian)
        val portuguese = read("paguei 35 reais no mercado ontem", listOf("Conta"), listOf("Mercado"), language = "pt")
        assertEquals(SpokenTransaction(3_500, today.minusDays(1), null, false, "Mercado", null, null), portuguese)
    }

    @Test fun `Russian and Bangla`() {
        val russian = read("1 500 рублей за продукты вчера", listOf("Карта"), listOf("Продукты"), language = "ru")
        assertEquals(SpokenTransaction(150_000, today.minusDays(1), null, false, "Продукты", null, null), russian)
        val bangla = read("আজ ২৫০ টাকা বাজার", listOf("bKash"), listOf("বাজার"))
        assertEquals(SpokenTransaction(25_000, today, null, false, "বাজার", null, null), bangla)
    }

    @Test fun `Japanese and Chinese have no spaces`() {
        val japanese = read("昨日ランチに1200円現金で", listOf("現金"), listOf("ランチ", "食費"), language = "ja")
        assertEquals(SpokenTransaction(120_000, today.minusDays(1), "現金", false, "ランチ", null, null), japanese)
        assertNull(read("バスタオル800円", listOf("現金"), listOf("バス"), language = "ja").category)
        val chinese = read("今天午饭用微信付了25块", listOf("微信"), listOf("午饭"), language = "zh")
        assertEquals(SpokenTransaction(2_500, today, "微信", false, "午饭", null, null), chinese)
    }
}
