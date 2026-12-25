package com.azimulkabir.actua.data.search

import java.text.Normalizer

/**
 * Text as search compares it: lower case in every alphabet, and without accents on Latin and Greek letters.
 * Marks that make a different letter in other scripts, such as voiced Japanese kana and Russian й, are kept.
 */
object SearchText {
    /** Letters that Unicode doesn't take apart, but that people type as the plain letter. */
    private val plainLetters = mapOf('ø' to 'o', 'ł' to 'l', 'đ' to 'd', 'ı' to 'i', 'ς' to 'σ', 'ё' to 'е')

    /** The alphabets with case or accents. Other characters are compared as they are. */
    private val foldedRanges = listOf('\u0080'..'\u24FF', '\u2C00'..'\u2DFF', '\uFF21'..'\uFF5A')

    /** Every character beyond ASCII that folds to another one. */
    private val folded: Map<Char, Char> by lazy {
        buildMap {
            for (range in foldedRanges) for (char in range) {
                if (!char.isLetter()) continue
                val plain = foldLetter(char)
                if (plain != char) put(char, plain)
            }
        }
    }

    /** The characters that fold to each letter, without the letter itself. */
    private val variants: Map<Char, String> by lazy {
        folded.entries.groupBy({ it.value }, { it.key }).mapValues { it.value.joinToString("") }
    }

    private fun foldLetter(char: Char): Char {
        val lower = char.lowercaseChar()
        plainLetters[lower]?.let { return it }
        val parts = Normalizer.normalize(lower.toString(), Normalizer.Form.NFD)
        val base = parts[0]
        val script = Character.UnicodeScript.of(base.code)
        val accented = parts.length > 1 && (script == Character.UnicodeScript.LATIN || script == Character.UnicodeScript.GREEK)
        return if (accented) plainLetters[base] ?: base else lower
    }

    /** [text] with every character folded in place, so an index into the result is also an index into [text]. */
    fun fold(text: String): String = String(
        CharArray(text.length) { index ->
            when (val char = text[index]) {
                in 'A'..'Z' -> char + 32
                in '\u0000'..'\u007F' -> char
                else -> folded[char] ?: char
            }
        },
    )

    /** A typed word, folded. Accents typed as separate marks are joined to their letter first. */
    fun foldWord(word: String): String = fold(Normalizer.normalize(word, Normalizer.Form.NFC))

    /**
     * A SQLite `GLOB` pattern for text that contains [word], by the same rules as [fold]. SQLite's own `LIKE`
     * ignores case only for ASCII letters, and custom SQL functions need API 30. Everything typed is literal.
     */
    fun containsPattern(word: String): String = buildString {
        append('*')
        for (char in foldWord(word)) {
            val others = variants[char].orEmpty() + if (char in 'a'..'z') (char - 32).toString() else ""
            when {
                others.isNotEmpty() -> append('[').append(char).append(others).append(']')
                char == '*' || char == '?' || char == '[' -> append('[').append(char).append(']')
                else -> append(char)
            }
        }
        append('*')
    }
}
