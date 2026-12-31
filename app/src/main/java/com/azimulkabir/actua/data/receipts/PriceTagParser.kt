package com.azimulkabir.actua.data.receipts

import com.azimulkabir.actua.ui.components.PastedAmount

/**
 * Finds the prices on a photo of a price tag. Unlike a receipt, a tag has no "total": the price is normally the
 * largest number on it, so candidates are ordered by how tall their text is. Prices per kilo or litre come last.
 */
object PriceTagParser {
    private const val MAX_PRICES = 5
    /** Longer runs of digits are barcodes and article numbers. */
    private const val MAX_BARE_DIGITS = 6

    private const val CURRENCY =
        """(?:\p{Sc}|\b(?:US|CA|A|R)\$|\b(?:USD|EUR|GBP|CAD|AUD|BDT|INR|JPY|CNY|CHF|BRL|MXN|RUB|PLN|SEK|NOK|DKK|CZK|TK|RS|KR|ZŁ|RM)\b\.?|[元円])"""
    private const val NUMBER = """[.,]\d+|\d(?:[\d.,'’]*\d)?"""
    private val price = Regex("""($CURRENCY)?\s?(?<![\d.,/])($NUMBER)(?![\d/])(\s?[.,][-–—])?\s?($CURRENCY)?""", RegexOption.IGNORE_CASE)
    private val unitPrice = Regex(
        """/\s?(?:\d+\s?)?(?:kg|g|lb|oz|l|ml|m|pc|st|stk|un)\b|\bper\s+(?:kg|100|lb|oz|lit|unit)|\bpro\s+(?:kg|100|liter)|=""",
        RegexOption.IGNORE_CASE,
    )
    private val measure = Regex("""^\s?(?:%|(?:kg|g|mg|lb|lbs|oz|l|ml|cl|cm|mm|m|w|v|mah|gb|tb|hz|pcs|pack|x)\b)""", RegexOption.IGNORE_CASE)

    private data class Candidate(val cents: Long, val height: Int, val perUnit: Boolean)

    /** Distinct prices in minor units, the most likely first. Empty when nothing on the photo reads as a price. */
    fun prices(lines: List<RecognizedLine>, decimalPlaces: Int): List<Long> {
        val clean = lines.map { it.copy(text = ReceiptTextParser.normalizeDigits(it.text).trim()) }.filter { it.text.isNotEmpty() }
        val marked = clean.flatMap { line -> candidates(line, decimalPlaces) }
        // Some tags print only "250": take a line that is nothing but a short whole number.
        val found = marked.ifEmpty {
            clean.filter { line -> line.text.length <= MAX_BARE_DIGITS && line.text.all(Char::isDigit) }
                .mapNotNull { line -> cents(line.text, decimalPlaces)?.let { Candidate(it, line.bottom - line.top, false) } }
        }
        return found.sortedWith(compareBy<Candidate> { it.perUnit }.thenByDescending { it.height })
            .map { it.cents }.distinct().take(MAX_PRICES)
    }

    private fun candidates(line: RecognizedLine, decimalPlaces: Int): List<Candidate> {
        val perUnit = unitPrice.containsMatchIn(line.text)
        return price.findAll(line.text).mapNotNull { match ->
            val number = match.groupValues[2]
            val hasCurrency = match.groupValues[1].isNotEmpty() || match.groupValues[3].isNotEmpty() || match.groupValues[4].isNotEmpty()
            val hasDecimals = decimalPlaces > 0 && Regex("""[.,]\d{2}$""").containsMatchIn(number)
            if (!hasCurrency && !hasDecimals) return@mapNotNull null
            if (measure.containsMatchIn(line.text.substring(match.groups[2]!!.range.last + 1)) && !hasCurrency) return@mapNotNull null
            cents(number.replace('’', '\''), decimalPlaces)?.let { Candidate(it, line.bottom - line.top, perUnit) }
        }.toList()
    }

    private fun cents(number: String, decimalPlaces: Int): Long? =
        PastedAmount.parseCents(number, decimalPlaces)?.takeIf { it > 0 }
}
