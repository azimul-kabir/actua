package com.azimulkabir.actua.data.budget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class TransactionSearchTermsTest {
    private val today = LocalDate.of(2026, 9, 15)

    private fun terms(search: String, format: String? = "dd/MM/yyyy") =
        TransactionSearchTerms.parse(search, format, today)

    @Test
    fun aDecimalAmountIsExactCents() {
        assertEquals(4250L..4250L, terms("42.50").amountRangeCents)
        assertEquals(4250L..4250L, terms("-42.5").amountRangeCents)
        assertEquals(4205L..4205L, terms("42,05").amountRangeCents)
        assertEquals(123450L..123450L, terms("1,234.50").amountRangeCents)
        assertEquals(123450L..123450L, terms("1.234,50").amountRangeCents)
    }

    @Test
    fun aWholeNumberSpansTheWholeUnit() {
        assertEquals(4200L..4299L, terms("42").amountRangeCents)
        assertEquals(0L..99L, terms("0").amountRangeCents)
    }

    @Test
    fun textAndOverPreciseNumbersAreNotAmounts() {
        assertNull(terms("coffee").amountRangeCents)
        assertNull(terms("42.505").amountRangeCents)
        assertNull(terms("1,234").amountRangeCents)
        assertNull(terms("").amountRangeCents)
    }

    @Test
    fun datesReadInTheBudgetsDateFormat() {
        assertEquals(listOf(20260305), terms("05/03/2026").dates)
        assertEquals(listOf(20260305), terms("5/3/2026").dates)
        assertEquals(listOf(20260503), terms("05/03/2026", "MM/dd/yyyy").dates)
        assertEquals(listOf(20260305), terms("2026-03-05", "yyyy-MM-dd").dates)
    }

    @Test
    fun shortYearAndDayMonthFormsAreRead() {
        assertEquals(listOf(20260305), terms("05/03/26").dates)
        assertEquals(listOf(20260305), terms("05/03").dates)
        assertEquals(listOf(20260503), terms("05/03", "MM/dd/yyyy").dates)
    }

    private fun words(search: String, locale: Locale = Locale.ENGLISH) =
        TransactionSearchTerms.parseWords(search, "dd/MM/yyyy", today, locale)

    @Test
    fun monthAndYearWordsAreOnlyDatesNextToOtherWords() {
        val coffee = words("coffee march 2026").words
        assertEquals(listOf(emptyList(), listOf(3), emptyList()), coffee.map { it.terms.months })
        assertEquals(listOf(null, null, 2026), coffee.map { it.terms.year })
        assertEquals(emptyList<Int>(), words("march").words.single().terms.months)
        assertNull(words("2026").words.single().terms.year)
    }

    @Test
    fun monthsAreReadInTheAppLanguageAndEnglishFromThreeLetters() {
        assertEquals(listOf(9), TransactionSearchTerms.parseMonths("Sept.", Locale.ENGLISH))
        assertEquals(emptyList<Int>(), TransactionSearchTerms.parseMonths("ma", Locale.ENGLISH))
        assertEquals(listOf(6, 7), TransactionSearchTerms.parseMonths("jui", Locale.FRENCH))
        assertEquals(listOf(3), TransactionSearchTerms.parseMonths("март", Locale.forLanguageTag("ru")))
        assertEquals(listOf(3), TransactionSearchTerms.parseMonths("march", Locale.GERMAN))
        assertEquals(listOf(2), TransactionSearchTerms.parseMonths("fevrier", Locale.FRENCH))
    }

    @Test
    fun eachWordIsReadOnItsOwnAndTheWholeTextAsAnAmount() {
        val search = words("rent 42.50 05/03/2026")
        assertEquals(4250L..4250L, search.words[1].terms.amountRangeCents)
        assertEquals(listOf(20260305), search.words[2].terms.dates)
        assertNull(search.wholeAmountRangeCents)
        assertEquals(123450L..123450L, words("1 234.50").wholeAmountRangeCents)
    }

    @Test
    fun invalidDatesAndOtherFormatsMatchNothing() {
        assertEquals(emptyList<Int>(), terms("31/02/2026").dates)
        assertEquals(emptyList<Int>(), terms("42.50").dates)
        assertEquals(emptyList<Int>(), terms("2026-03-05").dates)
        assertEquals(emptyList<Int>(), terms("5/3/20260").dates)
    }

    @Test
    fun anUnsetDateFormatDefaultsToActualsMonthFirstFormat() {
        assertEquals(listOf(20260503), terms("05/03/2026", null).dates)
    }

    @Test
    fun digitsInsideWordsAreNotReadAsAnAmount() {
        // Actual #9232: "XF 35mm" and "12kr34" searched as the amount 35 / 1234.
        listOf("XF 35mm", "12kr34", "35mm", "abc12").forEach { search ->
            assertEquals(search, null, terms(search).amountRangeCents)
        }
        assertEquals(3500L..3599L, terms("35").amountRangeCents)
    }
}
