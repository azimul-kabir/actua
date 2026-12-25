package com.azimulkabir.actua.data.search

/** How well a name matches a search, best first. */
enum class NameMatch { EXACT, STARTS_WITH, WORD_STARTS_WITH, CONTAINS }

/** Orders accounts, payees, categories and other named things by how well their name matches a search. */
object NameMatches {
    private val spaces = Regex("\\s+")
    private val wordBreaks = Regex("[^\\p{L}\\p{M}\\p{N}]+")

    /** How [name] matches [search], or null when it doesn't have every word. */
    fun of(name: String, search: String): NameMatch? {
        val words = SearchWords.of(search).map(SearchText::foldWord)
        val folded = SearchText.foldWord(name.trim())
        if (words.isEmpty() || words.any { it !in folded }) return null
        val whole = SearchText.foldWord(search.trim().replace(spaces, " "))
        val nameWords = folded.split(wordBreaks)
        return when {
            folded == whole -> NameMatch.EXACT
            folded.startsWith(whole) -> NameMatch.STARTS_WITH
            words.all { word -> nameWords.any { it.startsWith(word) } } -> NameMatch.WORD_STARTS_WITH
            else -> NameMatch.CONTAINS
        }
    }

    /**
     * The [items] whose [name] matches [search], best first. Equal matches keep their order. An item that only
     * matches with the help of its [detail] counts as a loose match.
     */
    fun <T> ranked(
        items: List<T>,
        search: String,
        detail: (T) -> String = { "" },
        name: (T) -> String,
    ): List<Pair<T, NameMatch>> = items.mapNotNull { item ->
        val match = of(name(item), search)
            ?: detail(item).takeIf(String::isNotBlank)?.let { of("${name(item)} $it", search) }?.let { NameMatch.CONTAINS }
        match?.let { item to it }
    }.sortedBy { it.second }

    /**
     * The first [limit] of several [ranked] lists together, best first, leaving out names that only contain the
     * text somewhere in a word. Equal matches keep the order of the lists.
     */
    fun <T> best(lists: List<List<Pair<T, NameMatch>>>, limit: Int): List<T> =
        lists.flatten().filter { it.second != NameMatch.CONTAINS }.sortedBy { it.second }.take(limit).map { it.first }
}
