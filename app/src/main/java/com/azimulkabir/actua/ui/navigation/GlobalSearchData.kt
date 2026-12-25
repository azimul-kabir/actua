package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.search.SavedGlobalSearch
import com.azimulkabir.actua.data.search.SearchItem
import com.azimulkabir.actua.data.search.SearchKind
import com.azimulkabir.actua.ui.settings.ruleActionsText
import com.azimulkabir.actua.ui.settings.ruleConditionsText

/** The searches saved for the open budget, and what the Global Search screen can do with them. */
internal class SavedSearchActions(
    val searches: List<SavedGlobalSearch>,
    val save: ((name: String, query: String, scope: String) -> Unit)?,
    val rename: (SavedGlobalSearch, String) -> Unit,
    val delete: (SavedGlobalSearch) -> Unit,
)

/** Everything Global Search finds by name. A rule has no name, so its conditions stand in, in the app's language. */
@Composable
internal fun rememberSearchItems(repository: ActuaRepository, dataVersion: Int): List<SearchItem> {
    val items = rememberLoaded(repository, dataVersion, initial = emptyList()) { repository.searchItems() }
    val rules = rememberLoaded(repository, dataVersion, initial = RulesData.Initial) { RulesData.load(repository) }
    val names = rules.editorData.names
    return items + rules.rules.map { rule ->
        SearchItem(SearchKind.RULE, ruleConditionsText(rule, names), target = rule.id, detail = ruleActionsText(rule, names))
    }
}
