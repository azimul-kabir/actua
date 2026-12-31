package com.azimulkabir.actua.data.voice

import com.azimulkabir.actua.data.ai.foldedDraftName
import com.azimulkabir.actua.data.ai.singularDraftWord
import com.azimulkabir.actua.data.receipts.ReceiptTextParser
import com.azimulkabir.actua.ui.components.PastedAmount
import java.lang.Character.UnicodeScript
import java.text.Normalizer
import java.time.LocalDate

/** A name in the budget: [label] is what the form's picker shows, [name] what someone would say. */
internal data class SpokenName(val label: String, val name: String = label)

/** What a sentence said about one transaction. A null field was not said, or could mean more than one thing. */
internal data class SpokenTransaction(
    val amountCents: Long? = null,
    val date: LocalDate? = null,
    val account: String? = null,
    /** An account was named, but the name fits several, so the form must not fall back to its usual one. */
    val accountUnclear: Boolean = false,
    val category: String? = null,
    val payee: String? = null,
    val notes: String? = null,
)

/**
 * Reads a sentence such as "250 for lunch from bKash" (#2470). It runs on the phone with no AI.
 *
 * It looks for the budget's own names instead of parsing grammar, so it works in every app language. A name said
 * in full wins over part of a longer one, and a name that could mean two rows is left out rather than guessed.
 * Whatever is not recognized goes in the notes, so nothing that was said is lost.
 */
internal object SpokenTransactionReader {
    fun read(
        heard: String,
        today: LocalDate,
        accounts: List<SpokenName>,
        categories: List<SpokenName>,
        payees: List<SpokenName>,
        /** The app's language, for the few words and number formats that differ between languages. */
        language: String,
        decimalPlaces: Int,
    ): SpokenTransaction {
        val text = clean(heard)
        val words = wordsOf(text)
        val sentence = Sentence(text, words)

        val wholeAccount = sentence.wholeName(accounts)
        sentence.take(wholeAccount)
        // One word may name both a category and a payee, so both are looked up before either is taken.
        val wholeCategory = sentence.wholeName(categories)
        val wholePayee = sentence.wholeName(payees)
        sentence.take(wholeCategory)
        sentence.take(wholePayee)
        val account = wholeAccount ?: sentence.partOfName(accounts).also(sentence::take)

        val date = sentence.takeDate(today, language)
        val amountCents = sentence.takeAmount(language, decimalPlaces)

        val category = wholeCategory ?: sentence.partOfName(categories).also(sentence::take)
        val payee = wholePayee ?: sentence.partOfName(payees).also(sentence::take)
        return SpokenTransaction(
            amountCents = amountCents,
            date = date,
            account = account?.label,
            accountUnclear = account != null && account.label == null,
            category = category?.label,
            payee = payee?.label,
            notes = sentence.leftover(),
        )
    }

    /** Composed letters, 0-9 digits and straight apostrophes, all one character for one. */
    private fun clean(heard: String): String =
        ReceiptTextParser.normalizeDigits(Normalizer.normalize(heard.trim(), Normalizer.Form.NFC)).replace('’', '\'')

    /** A name found in the sentence. [label] is null when several names fit. */
    private class Found(val label: String?, val at: Set<Int>)
    private class Hit(val label: String, val at: IntRange)

    private class Sentence(private val text: String, private val words: List<Word>) {
        private val taken = BooleanArray(words.size)
        /** Words of an unclear account: they stay in the notes, but don't name anything else either. */
        private val unclear = BooleanArray(words.size)

        fun take(found: Found?) {
            found?.at?.forEach { if (found.label != null) taken[it] = true else unclear[it] = true }
        }

        private fun free(index: Int) = !taken[index] && !unclear[index]

        fun wholeName(names: List<SpokenName>): Found? = choose(names.flatMap { candidate ->
            val name = wordsOf(clean(candidate.name))
            if (!canBeSaid(name)) emptyList() else occurrences(name).map { Hit(candidate.label, it) }
        })

        /** A shorter form of a longer name, such as "visa" for "Visa Gold". */
        fun partOfName(names: List<SpokenName>): Found? = choose(names.flatMap { candidate ->
            val name = wordsOf(clean(candidate.name))
            if (name.size < 2) emptyList() else name.indices.flatMap { from ->
                words.indices.mapNotNull { at -> sharedRun(name, from, at)?.let { Hit(candidate.label, it) } }
            }
        })

        private fun sharedRun(name: List<Word>, from: Int, at: Int): IntRange? {
            if (!name[from].isTelling) return null
            var count = 0
            while (from + count < name.size && at + count < words.size && free(at + count) &&
                name[from + count].key == words[at + count].key
            ) count++
            while (count > 0 && !name[from + count - 1].isTelling && !name[from + count - 1].isNumber) count--
            if (count == 0) return null
            val said = name.subList(from, from + count).filter { it.isTelling }
            val enough = if (said.any { it.isUnspaced }) said.size >= 2 else said.sumOf { it.key.length } >= 3
            if (!enough || cutsWord(name, from, count) || cutsWord(words, at, count)) return null
            return at until at + count
        }

        private fun occurrences(name: List<Word>): List<IntRange> = (0..words.size - name.size).mapNotNull { at ->
            val matches = name.indices.all { free(at + it) && words[at + it].key == name[it].key }
            if (matches && !cutsWord(words, at, name.size)) at until at + name.size else null
        }

        /** Hits inside a longer one don't count; more than one name left is unclear. */
        private fun choose(hits: List<Hit>): Found? {
            val best = hits.filter { hit ->
                hits.none { it.at.count() > hit.at.count() && hit.at.first >= it.at.first && hit.at.last <= it.at.last }
            }
            if (best.isEmpty()) return null
            return Found(
                label = best.map { it.label }.distinct().singleOrNull(),
                at = best.flatMapTo(mutableSetOf()) { it.at },
            )
        }

        fun takeDate(today: LocalDate, language: String): LocalDate? {
            val saidToday = todayWords.flatMap(::occurrences)
            val saidYesterday = yesterdayWords
                // "hier" is yesterday in French and "here" in German.
                .filterNot { language == "de" && it.first().key == "hier" }
                .flatMap(::occurrences)
            if (saidToday.isEmpty() == saidYesterday.isEmpty()) return null
            // "The day before yesterday" is left for the notes.
            if (saidYesterday.any { said -> (said.first - 3..said.last + 2).any { words.getOrNull(it)?.key in dayBeforeWords } }) {
                return null
            }
            (saidToday + saidYesterday).forEach { said -> said.forEach { taken[it] = true } }
            return if (saidToday.isEmpty()) today.minusDays(1) else today
        }

        fun takeAmount(language: String, decimalPlaces: Int): Long? {
            val pattern = if (language in spaceGroupingLanguages) spacedNumber else number
            val numbers = pattern.findAll(text).map { match ->
                val inside = words.indices.filter { words[it].start <= match.range.last && words[it].end > match.range.first }
                SaidNumber(match.value, match.range, inside)
            }.filter { said -> said.inside.isNotEmpty() && said.inside.all(::free) && !isPartOfWord(said) }.toList()
            // With several numbers only the one with a currency is the amount, as in "2 coffees for 8 dollars".
            val said = numbers.singleOrNull() ?: numbers.singleOrNull { hasCurrency(it) } ?: return null
            // "1 500 taka" may be one number or two.
            if (numbers.any { it.range.last + 2 == said.range.first && text[it.range.last + 1] == ' ' }) return null
            val cents = PastedAmount.parseCents(said.value.filterNot { it.isWhitespace() || it in noBreakSpaces }, decimalPlaces)
                ?.takeIf { it > 0 } ?: return null
            said.inside.forEach { taken[it] = true }
            currencyWordsNear(said).forEach { taken[it] = true }
            return cents
        }

        /** "3rd" and "5G" are words; "250tk" and "250円" are amounts. */
        private fun isPartOfWord(said: SaidNumber): Boolean {
            if (text.getOrNull(said.range.last + 1) == '%') return true
            val next = words.getOrNull(said.inside.last() + 1)?.takeIf { it.start == said.range.last + 1 }
            val previous = words.getOrNull(said.inside.first() - 1)?.takeIf { it.end == said.range.first }
            return listOfNotNull(previous, next).any { !it.isUnspaced && it.key !in currencyWords }
        }

        private fun hasCurrency(said: SaidNumber): Boolean =
            isCurrencySymbol(text.substring(0, said.range.first).trimEnd().lastOrNull()) ||
                isCurrencySymbol(text.substring(said.range.last + 1).trimStart().firstOrNull()) ||
                currencyWordsNear(said).isNotEmpty()

        private fun currencyWordsNear(said: SaidNumber): List<Int> {
            val previous = said.inside.first() - 1
            val next = said.inside.last() + 1
            return listOf(previous, next).filter { index ->
                val word = words.getOrNull(index) ?: return@filter false
                val between = if (index == previous) text.substring(word.end, said.range.first)
                    else text.substring(said.range.last + 1, word.start)
                free(index) && word.key in currencyWords && between.isBlank()
            }
        }

        /** The words nothing else used, without the small words that joined them to the rest. */
        fun leftover(): String? {
            val parts = mutableListOf<String>()
            var at = 0
            while (at < words.size) {
                if (taken[at]) { at++; continue }
                var first = at
                while (at < words.size && !taken[at]) at++
                val followsTaken = first > 0
                var last = at - 1
                while (first <= last && words[first].isFiller) first++
                while (last >= first && words[last].isFiller) last--
                if (first > last) continue
                var part = text.substring(words[first].start, words[last].end)
                if (part in joiningWords) continue
                if (followsTaken) part = joiningStarts.firstOrNull { part.startsWith(it) }?.let(part::removePrefix) ?: part
                part = joiningEnds.firstOrNull { part.endsWith(it) }?.let(part::removeSuffix) ?: part
                part.trim().takeIf { it.any(Char::isLetterOrDigit) }?.let(parts::add)
            }
            return parts.joinToString(" ").ifBlank { null }
        }
    }

    private class SaidNumber(val value: String, val range: IntRange, val inside: List<Int>)

    // --- Words ---------------------------------------------------------------------------------------------

    private enum class Kind { Letters, Number, Unspaced }

    /** One word, or one character in a script written without spaces, or one run of digits. */
    private class Word(val key: String, val start: Int, val end: Int, val kind: Kind) {
        val isNumber get() = kind == Kind.Number
        val isUnspaced get() = kind == Kind.Unspaced
        val isKatakana get() = isUnspaced && isKatakana(key[0])
        val isHan get() = isUnspaced && UnicodeScript.of(key[0].code) == UnicodeScript.HAN
        val isFiller get() = key in fillerWords
        /** Says something about a name on its own, unlike "the", a day, a currency or a number. */
        val isTelling get() = !isNumber && !isFiller && key !in currencyWords && key !in dayKeys
    }

    private val wordPattern = Regex("[\\p{L}\\p{M}\\p{N}]+")

    private fun wordsOf(text: String): List<Word> = buildList {
        wordPattern.findAll(text).forEach { match ->
            val end = match.range.last + 1
            var start = match.range.first
            while (start < end) {
                val kind = kindOf(text[start])
                var stop = start + 1
                if (kind != Kind.Unspaced) while (stop < end && kindOf(text[stop]) == kind) stop++
                add(Word(singularDraftWord(foldedDraftName(text.substring(start, stop))), start, stop, kind))
                start = stop
            }
        }
    }

    private fun kindOf(char: Char): Kind = when {
        char.isDigit() -> Kind.Number
        isKatakana(char) || UnicodeScript.of(char.code) in unspacedScripts -> Kind.Unspaced
        else -> Kind.Letters
    }

    private val unspacedScripts = setOf(
        UnicodeScript.HAN, UnicodeScript.HIRAGANA, UnicodeScript.THAI, UnicodeScript.LAO, UnicodeScript.KHMER, UnicodeScript.MYANMAR,
    )

    /** The long vowel mark belongs to katakana words but not to the script. */
    private fun isKatakana(char: Char) = char == 'ー' || UnicodeScript.of(char.code) == UnicodeScript.KATAKANA

    /** A name that is only small words or digits, or a single letter, would be found by accident. */
    private fun canBeSaid(name: List<Word>): Boolean =
        name.any { !it.isFiller && !it.isNumber } && (name.sumOf { it.key.length } >= 2 || name.single().isHan)

    /** Whether the words end in the middle of a katakana word, or are one character of a longer Han word. */
    private fun cutsWord(words: List<Word>, at: Int, count: Int): Boolean {
        fun joined(left: Word?, right: Word?): Boolean = left != null && right != null && left.end == right.start &&
            ((left.isKatakana && right.isKatakana) || (count == 1 && left.isHan && right.isHan))
        return joined(words.getOrNull(at - 1), words[at]) || joined(words[at + count - 1], words.getOrNull(at + count))
    }

    private fun keysOf(words: String): Set<String> = wordsOf(clean(words)).mapTo(mutableSetOf()) { it.key }

    // --- Numbers -------------------------------------------------------------------------------------------

    private const val noBreakSpaces = "\u00A0\u202F"
    private const val plainNumber = "[.,]\\d+|\\d(?:[\\d.,'\\u00A0\\u202F]*\\d)?"
    private val number = Regex(plainNumber)

    /** Also "1 500", which these languages write for one thousand five hundred. */
    private val spacedNumber = Regex("(?<!\\d)\\d{1,3}(?: \\d{3})+(?:[.,]\\d{1,2})?(?![\\d.,]*\\d)|$plainNumber")
    private val spaceGroupingLanguages = setOf("de", "es", "fr", "it", "pt", "ru")

    private fun isCurrencySymbol(char: Char?) = char != null && Character.getType(char) == Character.CURRENCY_SYMBOL.toInt()

    // --- Vocabulary ----------------------------------------------------------------------------------------
    // Spoken words in the app's languages and Bangla. These are matched, never shown, so they are not resources.

    private val currencyWords: Set<String> by lazy {
        keysOf("taka tk bdt dollar dollars bucks usd cad aud euro euros eur pound pounds quid gbp yen jpy yuan rmb cny ") +
            keysOf("rupee rupees rs inr franc francs franken chf peso pesos mxn real reais brl rub руб рубль рубля рублей টাকা") +
            setOf("円", "元", "块", "塊")
    }

    private val fillerWords: Set<String> by lazy {
        keysOf("for from at on in with by using via the a an to of and i my it was is paid spent bought") +
            keysOf("für von vom mit bei beim am im auf an aus per und der die das dem den ein eine einen ich habe bezahlt ausgegeben") +
            keysOf("por para de del con en desde la el los las un una y al mi pagué gasté compré") +
            keysOf("pour du des avec chez sur par le les une et au aux d l j ai mon ma à payé dépensé acheté") +
            keysOf("da dal dalla di della alla il lo e ho mio mia pagato speso comprato") +
            keysOf("do dos das com em no na pelo pela o um uma meu minha paguei gastei comprei") +
            keysOf("за на с со из в от по для и у я потратил потратила заплатил заплатила купил купила") +
            keysOf("থেকে জন্য দিয়ে আমি")
    }

    private fun phrases(vararg values: String): List<List<Word>> = values.map { wordsOf(clean(it)) }

    private val todayWords by lazy {
        phrases("today", "heute", "hoy", "aujourd'hui", "oggi", "今日", "hoje", "сегодня", "今天", "আজ", "আজকে")
    }
    private val yesterdayWords by lazy {
        phrases("yesterday", "gestern", "ayer", "hier", "ieri", "昨日", "ontem", "вчера", "昨天", "গতকাল")
    }
    private val dayKeys: Set<String> by lazy {
        (todayWords + yesterdayWords).filter { phrase -> phrase.none { it.isUnspaced } }.flatten().mapTo(mutableSetOf()) { it.key }
    }
    private val dayBeforeWords: Set<String> by lazy { keysOf("before avant antes altro") + "一" }

    /** Japanese and Chinese words that join a name to the rest, dropped where a leftover touches one. Longest first. */
    private val joiningEnds = listOf("から", "まで", "花了", "付了", "は", "が", "を", "に", "で", "と", "へ", "的", "了", "用", "在", "从")
    private val joiningStarts = joiningEnds + listOf("の", "も")
    private val joiningWords = setOf("买", "花", "付", "给", "払った", "使った")
}
