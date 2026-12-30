package com.azimulkabir.actua.data.search

/** What a [SearchItem] is, in the order the sections and equally good top matches are listed. */
enum class SearchKind { ACCOUNT, CATEGORY, PAYEE, SCHEDULE, TAG, REPORT, RULE, PAGE }

/** Something in the budget, or a page of the app, that Global Search finds by its name. */
data class SearchItem(
    val kind: SearchKind,
    val name: String,
    /** What opens it: an id, or the name where the app opens it by name. */
    val target: String = name,
    /** Shown under the name. Its words are searched too, but rank below a match in the name. */
    val detail: String = "",
    val hidden: Boolean = false,
    /** Where it is, shown before [detail]. Not searched, or a page's name would find everything on it. */
    val place: String = "",
)
