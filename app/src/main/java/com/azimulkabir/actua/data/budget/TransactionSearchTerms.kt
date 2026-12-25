package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.search.SearchText
import com.azimulkabir.actua.data.search.SearchWords
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * The amount and date readings of a transaction search string, after Actual's `transactionsSearch`
 * (`desktop-client/src/queries/index.ts`): a search that parses as a number matches rows whose absolute
 * amount equals it, and one that parses as a date in the budget's `dateFormat` matches that day.
 * Amounts stay integer cents; nothing here goes through floating point.
 */
data class TransactionSearchTerms(
    /** Inclusive absolute-amount range in cents, or null when the search is not a number. */
    val amountRangeCents: LongRange?,
    /** YYYYMMDD day integers the search reads as, or empty when it is not a date. */
    val dates: List<Int>,
    /** Month numbers (1 to 12) the search names, in any year. Only read next to other words. */
    val months: List<Int> = emptyList(),
    /** The four-digit year the search reads as. Only read next to other words. */
    val year: Int? = null,
) {
    companion object {
        const val DEFAULT_DATE_FORMAT = "MM/dd/yyyy"
        private val numberPattern = Regex("""\d+(?:[.,]\d{1,2})?""")

        fun parse(search: String, dateFormat: String?, today: LocalDate): TransactionSearchTerms {
            val text = search.trim()
            return TransactionSearchTerms(parseAmountRange(text), parseDates(text, dateFormat ?: DEFAULT_DATE_FORMAT, today))
        }

        /**
         * The readings of each word of [search], and of the whole text when that is an amount written with
         * spaces, such as `1 234.50`. A month name or a year is only a date next to other words, so that
         * searching for "may" or "2026" alone doesn't list every transaction of that month or year.
         */
        fun parseWords(
            search: String,
            dateFormat: String?,
            today: LocalDate,
            locale: Locale = Locale.getDefault(),
        ): TransactionSearchWords {
            val words = SearchWords.of(search)
            return TransactionSearchWords(
                words = words.map { word ->
                    val terms = parse(word, dateFormat, today)
                    TransactionSearchWords.Word(
                        word,
                        if (words.size == 1) terms else terms.copy(months = parseMonths(word, locale), year = parseYear(word)),
                    )
                },
                wholeAmountRangeCents = if (words.size > 1) parseAmountRange(search.trim()) else null,
            )
        }

        /** Months whose name in [locale] or English is [word], or starts with it once it has three letters. */
        internal fun parseMonths(word: String, locale: Locale): List<Int> {
            val typed = SearchText.foldWord(word.trimEnd('.', ','))
            if (typed.isEmpty() || typed.all(Char::isDigit)) return emptyList()
            return Month.entries.filter { month ->
                setOf(locale, Locale.ENGLISH).any { language ->
                    monthStyles.any { style ->
                        val name = SearchText.foldWord(month.getDisplayName(style, language).trimEnd('.'))
                        name == typed || (typed.length >= 3 && name.startsWith(typed))
                    }
                }
            }.map { it.value }
        }

        private val monthStyles =
            listOf(TextStyle.FULL, TextStyle.FULL_STANDALONE, TextStyle.SHORT, TextStyle.SHORT_STANDALONE)

        private fun parseYear(word: String): Int? =
            word.takeIf { it.length == 4 && it.all(Char::isDigit) }?.toInt()?.takeIf { it in 1900..2199 }

        /** `42.50` is exactly 4250 cents; a whole number such as `42` spans the whole unit, 4200..4299. */
        internal fun parseAmountRange(text: String): LongRange? {
            val unsigned = text.removePrefix("-").removePrefix("+").replace(" ", "")
            val normalized = normalizeSeparators(unsigned)
            if (!numberPattern.matches(normalized)) return null
            val separator = normalized.indexOfFirst { it == '.' || it == ',' }
            if (separator < 0) {
                val whole = normalized.toLongOrNull()?.times(100) ?: return null
                return whole..whole + 99
            }
            val fraction = normalized.substring(separator + 1).padEnd(2, '0')
            val cents = (normalized.substring(0, separator).toLongOrNull() ?: return null) * 100 + fraction.toLong()
            return cents..cents
        }

        private fun normalizeSeparators(text: String): String {
            val lastDot = text.lastIndexOf('.')
            val lastComma = text.lastIndexOf(',')
            return when {
                lastDot >= 0 && lastComma >= 0 ->
                    // Both present: the later one is the decimal mark, the other groups thousands.
                    if (lastDot > lastComma) text.replace(",", "") else text.replace(".", "").replace(',', '.')
                else -> text
            }
        }

        /** Reads [text] as the full format, its short-year form, and its day-month form (current year). */
        internal fun parseDates(text: String, dateFormat: String, today: LocalDate): List<Int> {
            val separator = dateFormat.firstOrNull { !it.isLetter() } ?: return emptyList()
            val order = dateFormat.split(separator).mapNotNull { part ->
                when (part.firstOrNull()?.lowercaseChar()) {
                    'd' -> 'd'
                    'm' -> 'm'
                    'y' -> 'y'
                    else -> null
                }
            }
            if (order.size != 3 || order.toSet().size != 3) return emptyList()
            val parts = text.split(separator)
            if (parts.any { it.isEmpty() || !it.all(Char::isDigit) || it.length > 4 }) return emptyList()
            val values = mutableMapOf<Char, Int>()
            when (parts.size) {
                3 -> order.forEachIndexed { index, token -> values[token] = parts[index].toInt() }
                2 -> {
                    val dayMonth = order.filter { it != 'y' }
                    dayMonth.forEachIndexed { index, token -> values[token] = parts[index].toInt() }
                    values['y'] = today.year
                }
                else -> return emptyList()
            }
            val yearText = if (parts.size == 3) parts[order.indexOf('y')] else null
            val year = when {
                yearText == null -> values.getValue('y')
                yearText.length == 4 -> values.getValue('y')
                yearText.length == 2 -> 2000 + values.getValue('y')
                else -> return emptyList()
            }
            val date = runCatching { LocalDate.of(year, values.getValue('m'), values.getValue('d')) }.getOrNull()
                ?: return emptyList()
            return listOf(date.year * 10000 + date.monthValue * 100 + date.dayOfMonth)
        }
    }
}

/** A transaction search split into words: a match has every word somewhere, or the amount the whole text reads as. */
data class TransactionSearchWords(val words: List<Word>, val wholeAmountRangeCents: LongRange?) {
    data class Word(val text: String, val terms: TransactionSearchTerms)
}
