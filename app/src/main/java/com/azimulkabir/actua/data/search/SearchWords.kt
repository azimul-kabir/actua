package com.azimulkabir.actua.data.search

/** The words of a search. A match contains every word, in any order, compared as [SearchText] folds them. */
object SearchWords {
    /** Keeps a pasted paragraph from building an unbounded query; what is left over is one last word. */
    private const val MAX_WORDS = 12
    private val spaces = Regex("\\s+")

    fun of(search: String): List<String> =
        search.trim().split(spaces, limit = MAX_WORDS).filter(String::isNotEmpty).distinct()

    fun matches(text: String, words: List<String>): Boolean =
        words.isNotEmpty() && SearchText.fold(text).let { folded -> words.all { SearchText.foldWord(it) in folded } }

    /** Where any of [words] occurs in [text], in order. Overlapping matches are joined. */
    fun ranges(text: String, words: List<String>): List<IntRange> {
        val folded = SearchText.fold(text)
        val found = words.map(SearchText::foldWord).flatMap { word ->
            generateSequence(folded.indexOf(word).takeIf { it >= 0 }) { last ->
                folded.indexOf(word, last + word.length).takeIf { it >= 0 }
            }.map { it until it + word.length }
        }.sortedBy { it.first }
        val joined = mutableListOf<IntRange>()
        for (range in found) {
            val last = joined.lastOrNull()
            if (last != null && range.first <= last.last) joined[joined.lastIndex] = last.first..maxOf(last.last, range.last)
            else joined += range
        }
        return joined
    }
}
