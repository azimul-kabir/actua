package com.azimulkabir.actua.ui.search

import com.azimulkabir.actua.ui.components.PageBackHandler
import android.net.Uri
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import com.azimulkabir.actua.ui.components.ActuaFilterChip as FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.ActuaTextField as OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import androidx.compose.ui.res.stringResource
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.components.ActuaAlertDialog as AlertDialog
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.components.highlightMatches
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.PillShape
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import com.azimulkabir.actua.data.search.NameMatches
import com.azimulkabir.actua.data.search.SavedGlobalSearch
import com.azimulkabir.actua.data.search.SearchItem
import com.azimulkabir.actua.data.search.SearchKind
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.EmptyStateArt
import com.azimulkabir.actua.ui.transactions.TransactionDetailsSheet
import com.azimulkabir.actua.ui.transactions.TransactionRow
import com.azimulkabir.actua.ui.transactions.rememberClearedToggle

private enum class SearchFilter(@param:StringRes val label: Int) {
    ALL(R.string.transactions_filter_all),
    TRANSACTIONS(R.string.navigation_transactions),
    ACCOUNTS(R.string.search_section_accounts),
    PAYEES(R.string.search_section_payees),
    CATEGORIES(R.string.search_section_categories),
}

/** The title of the section listing this kind. */
private val SearchKind.section: Int
    @StringRes get() = when (this) {
        SearchKind.ACCOUNT -> R.string.search_section_accounts
        SearchKind.CATEGORY -> R.string.search_section_categories
        SearchKind.PAYEE -> R.string.search_section_payees
        SearchKind.SCHEDULE -> R.string.search_section_schedules
        SearchKind.TAG -> R.string.search_section_tags
        SearchKind.REPORT -> R.string.search_section_reports
        SearchKind.RULE -> R.string.search_section_rules
        SearchKind.PAGE -> R.string.settings_page_manage
    }

/** What one result of this kind is called, or null for a rule, which is never a top match. */
private val SearchKind.label: Int?
    @StringRes get() = when (this) {
        SearchKind.ACCOUNT -> R.string.search_kind_account
        SearchKind.CATEGORY -> R.string.search_kind_category
        SearchKind.PAYEE -> R.string.search_kind_payee
        SearchKind.SCHEDULE -> R.string.search_kind_schedule
        SearchKind.TAG -> R.string.search_kind_tag
        SearchKind.REPORT -> R.string.search_kind_report
        SearchKind.PAGE -> R.string.settings_page_manage
        SearchKind.RULE -> null
    }

/** The chips that show one kind. The other kinds are listed under All. */
private fun SearchFilter.shows(kind: SearchKind) = when (this) {
    SearchFilter.ALL -> true
    SearchFilter.TRANSACTIONS -> false
    SearchFilter.ACCOUNTS -> kind == SearchKind.ACCOUNT
    SearchFilter.PAYEES -> kind == SearchKind.PAYEE
    SearchFilter.CATEGORIES -> kind == SearchKind.CATEGORY
}

/** The searches used last, newest first, and what can be done with them. */
class RecentSearchActions(
    val searches: List<String> = emptyList(),
    val add: (String) -> Unit = {},
    val remove: (String) -> Unit = {},
    val clear: () -> Unit = {},
)

private const val TOP_MATCHES = 4
private const val SECTION_LIMIT = 20

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlobalSearchScreen(
    transactions: List<Transaction>,
    searchTransactions: suspend (String, Int, Int) -> List<Transaction>,
    /** Everything that can be found by its name. */
    items: List<SearchItem>,
    onOpenItem: (SearchItem) -> Unit,
    hideDecimalPlaces: Boolean,
    onBack: () -> Unit,
    onTransactionEdit: (Transaction) -> Unit,
    onTransactionDelete: (Transaction) -> Unit,
    onTransactionClearedChange: (Transaction, Boolean) -> Unit,
    onTransactionUnlock: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
    /** Writes every transaction matching the given search term (not just the loaded pages) as CSV to the chosen document. */
    onExportCsv: ((String, Uri) -> Unit)? = null,
    /** Saved searches shown as chips under the type chips; [onSaveSearch] null hides saving. */
    savedSearches: List<SavedGlobalSearch> = emptyList(),
    onSaveSearch: ((name: String, query: String, scope: String) -> Unit)? = null,
    onRenameSearch: (SavedGlobalSearch, String) -> Unit = { _, _ -> },
    onDeleteSearch: (SavedGlobalSearch) -> Unit = {},
    /** Listed until something is typed. A search is added when one of its results is opened or Search is pressed on the keyboard. */
    recent: RecentSearchActions = RecentSearchActions(),
) {
    val expressive = isExpressive()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(SearchFilter.ALL) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var savingSearch by remember { mutableStateOf(false) }
    var managingSearch by remember { mutableStateOf<SavedGlobalSearch?>(null) }
    var renamingSearch by remember { mutableStateOf<SavedGlobalSearch?>(null) }
    var searchName by remember { mutableStateOf("") }
    val toggleCleared = rememberClearedToggle(onTransactionClearedChange, onTransactionUnlock)
    val term = query.trim()
    var page by remember(term, transactions) { mutableStateOf(0) }
    var matchingTransactions by remember(term, transactions) { mutableStateOf(emptyList<Transaction>()) }
    var loading by remember(term, transactions) { mutableStateOf(term.isNotBlank()) }
    var hasMore by remember(term, transactions) { mutableStateOf(false) }
    var searchFailed by remember(term, transactions) { mutableStateOf(false) }
    LaunchedEffect(term, page, transactions, searchTransactions) {
        if (term.isBlank()) return@LaunchedEffect
        loading = true
        searchFailed = false
        try {
            if (page == 0) delay(200)
            val results = searchTransactions(term, 51, page * 50)
            matchingTransactions = (if (page == 0) results.take(50)
                else matchingTransactions + results.take(50)).distinctBy { it.id }
            hasMore = results.size > 50
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            searchFailed = true
        } finally {
            loading = false
        }
    }
    // In Expressive the last results stay until the new ones arrive, so rows move to their new place.
    val lastResults = remember { arrayOf(emptyList<Transaction>()) }
    val shownTransactions = if (expressive && loading && page == 0) lastResults[0] else matchingTransactions
    SideEffect { lastResults[0] = shownTransactions }
    val ranked = remember(term, items) {
        items.groupBy { it.kind }.toSortedMap()
            .mapValues { (_, ofKind) -> NameMatches.ranked(ofKind, term, detail = { it.detail }) { it.name } }
    }
    // Shown above the transactions, which would otherwise bury a name that is what was searched for.
    val topMatches = remember(ranked, filter) {
        if (filter != SearchFilter.ALL) emptyList()
        else NameMatches.best(ranked.filterKeys { it.label != null }.values.toList(), TOP_MATCHES)
    }
    val sections = remember(ranked, topMatches, filter) {
        ranked.filterKeys(filter::shows).mapValues { (_, matches) ->
            matches.map { it.first }.filterNot { item -> topMatches.any { it === item } }.take(SECTION_LIMIT)
        }
    }
    val sectionTitles = SearchKind.entries.associateWith { stringResource(it.section) }
    val topMatchesTitle = stringResource(R.string.search_top_matches)
    val transactionsTitle = stringResource(R.string.navigation_transactions)
    val showsTransactions = filter == SearchFilter.ALL || filter == SearchFilter.TRANSACTIONS
    val nothingFound = topMatches.isEmpty() && sections.values.all { it.isEmpty() } &&
        (!showsTransactions || (matchingTransactions.isEmpty() && !loading && !searchFailed && !hasMore))

    val openItem: (SearchItem) -> Unit = { recent.add(term); onOpenItem(it) }
    val openTransaction: (Transaction) -> Unit = { recent.add(term); selectedTransaction = it }
    val keyboard = LocalSoftwareKeyboardController.current

    PageBackHandler(leavesScreen = true, onBack = onBack)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCsv?.invoke(term, uri)
    }
    val exportFileName = stringResource(R.string.search_export_csv_filename)
    val fieldFocus = remember { FocusRequester() }
    if (expressive) LaunchedEffect(Unit) { if (query.isEmpty()) fieldFocus.requestFocus() }
    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).focusRequester(fieldFocus),
            placeholder = { Text(stringResource(R.string.common_search_actua)) },
            leadingIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back)) } },
            trailingIcon = {
                if (expressive) ClearButton(visible = query.isNotEmpty()) { query = "" }
                else Icon(Icons.Outlined.Search, null)
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { recent.add(term); keyboard?.hide() }),
            singleLine = true,
            shape = if (expressive) PillShape else MaterialTheme.shapes.extraLarge,
        )
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            items(SearchFilter.entries) { item ->
                FilterChip(selected = filter == item, onClick = { filter = item }, label = { Text(stringResource(item.label)) })
            }
        }
        if (onSaveSearch != null) {
            val currentSaved = savedSearches.any { it.query == term && it.scope == filter.name }
            if (savedSearches.isNotEmpty() || term.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    savedSearches.forEach { saved ->
                        val selected = saved.query == term && saved.scope == filter.name
                        Surface(
                            shape = if (expressive && selected) PillShape else MaterialTheme.shapes.small,
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.combinedClickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.transactions_saved_filter_apply),
                                onLongClickLabel = stringResource(R.string.transactions_saved_filter_manage),
                                onClick = {
                                    query = saved.query
                                    filter = SearchFilter.entries.firstOrNull { it.name == saved.scope } ?: SearchFilter.ALL
                                },
                                onLongClick = { managingSearch = saved },
                            ),
                        ) {
                            Text(
                                saved.name,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    if (term.isNotBlank() && !currentSaved) {
                        TextButton(onClick = { searchName = ""; savingSearch = true }) {
                            Text(stringResource(R.string.transactions_saved_filter_save))
                        }
                    }
                }
            }
        }
        if (term.isBlank() && recent.searches.isNotEmpty()) {
            RecentSearchList(recent, onSearch = { query = it })
        } else if (term.isBlank()) {
            if (expressive) SearchArt()
            Text(stringResource(R.string.search_prompt),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (expressive) TextAlign.Center else null,
                modifier = (if (expressive) Modifier.fillMaxWidth() else Modifier).padding(24.dp))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                if (nothingFound) item("no-results") {
                    ActuaEmptyState(Icons.Outlined.Search, stringResource(R.string.search_no_results, term)) {
                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp))
                    }
                }
                searchSection(topMatchesTitle, topMatches, expressive, { "${it.kind}-${it.name}" }) { item ->
                    SearchRow(item.name, term, itemDetail(item, item.kind.label?.let { stringResource(it) }), onClick = { openItem(item) })
                }
                if (showsTransactions) {
                    searchSection(transactionsTitle, shownTransactions, expressive, { it.id }) { transaction ->
                        TransactionRow(
                            transaction = transaction,
                            hideDecimalPlaces = hideDecimalPlaces,
                            showDate = true,
                            showAccount = true,
                            onClick = { openTransaction(transaction) },
                            onLongClick = { openTransaction(transaction) },
                            onClearedClick = { toggleCleared(transaction) },
                            showDivider = !expressive,
                            highlight = if (expressive) term else "",
                        )
                    }
                }
                if (showsTransactions) {
                    item("transaction-search-status") {
                        when {
                            loading -> Text(stringResource(R.string.search_searching), modifier = Modifier.padding(20.dp))
                            searchFailed -> Text(stringResource(R.string.search_failed), modifier = Modifier.padding(20.dp))
                            hasMore -> TextButton(onClick = { page += 1 }) { Text(stringResource(R.string.search_load_more)) }
                            matchingTransactions.isEmpty() && !nothingFound -> Text(stringResource(R.string.search_no_matching_transactions), modifier = Modifier.padding(20.dp))
                        }
                    }
                    if (onExportCsv != null && matchingTransactions.isNotEmpty() && !loading && !searchFailed) {
                        item("transaction-search-export") {
                            TextButton(onClick = { exportLauncher.launch(exportFileName) }) {
                                Text(stringResource(R.string.search_export_csv))
                            }
                        }
                    }
                }
                sections.forEach { (kind, found) ->
                    searchSection(sectionTitles.getValue(kind), found, expressive, { it.name }) { item ->
                        SearchRow(item.name, term, itemDetail(item), onClick = { openItem(item) })
                    }
                }
            }
        }
    }
    if (savingSearch && onSaveSearch != null) {
        SearchNameDialog(
            title = stringResource(R.string.transactions_saved_filter_save),
            name = searchName,
            onNameChange = { searchName = it },
            onConfirm = { onSaveSearch(searchName.trim(), term, filter.name); savingSearch = false },
            onDismiss = { savingSearch = false },
        )
    }
    managingSearch?.let { saved ->
        AlertDialog(
            onDismissRequest = { managingSearch = null },
            title = { Text(saved.name) },
            confirmButton = {
                TextButton(onClick = { searchName = saved.name; renamingSearch = saved; managingSearch = null }) {
                    Text(stringResource(R.string.transactions_saved_filter_rename))
                }
            },
            dismissButton = {
                TextButton(onClick = { onDeleteSearch(saved); managingSearch = null }) { Text(stringResource(R.string.action_delete)) }
            },
        )
    }
    renamingSearch?.let { saved ->
        SearchNameDialog(
            title = stringResource(R.string.transactions_saved_filter_rename),
            name = searchName,
            onNameChange = { searchName = it },
            onConfirm = { onRenameSearch(saved, searchName.trim()); renamingSearch = null },
            onDismiss = { renamingSearch = null },
        )
    }
    selectedTransaction?.let { transaction ->
        TransactionDetailsSheet(
            transaction = transaction,
            hideDecimalPlaces = hideDecimalPlaces,
            onDismiss = { selectedTransaction = null },
            onEdit = { selectedTransaction = null; onTransactionEdit(transaction) },
            onDelete = { selectedTransaction = null; onTransactionDelete(transaction) },
        )
    }
}

private fun <T> androidx.compose.foundation.lazy.LazyListScope.searchSection(
    title: String,
    values: List<T>,
    expressive: Boolean,
    id: (T) -> String,
    content: @Composable (T) -> Unit,
) {
    if (values.isEmpty()) return
    if (expressive) {
        item("header-$title") { ActuaSectionHeader(title, Modifier.sectionRowMotion(this)) }
        val keys = rowKeys(title, values.map(id))
        itemsIndexed(values, key = { index, _ -> keys[index] }) { index, value ->
            ActuaGroupedItem(GroupPosition.of(index, values.size), Modifier.sectionRowMotion(this)) { content(value) }
        }
        return
    }
    item("header-$title") {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
    }
    items(values) { value -> content(value) }
}

/** A key for each row of the section [title]. Two rows may share a name, so repeats are numbered. */
internal fun rowKeys(title: String, ids: List<String>): List<String> {
    val seen = mutableMapOf<String, Int>()
    return ids.map { id ->
        val count = seen.getOrDefault(id, 0)
        seen[id] = count + 1
        "$title-$count-$id"
    }
}

/** Rows fade in and out and spring to their new place as the results change. */
@Composable
private fun Modifier.sectionRowMotion(scope: LazyItemScope): Modifier {
    val motion = actuaMotion()
    return with(scope) { animateItem(motion.effects(0), motion.spatial(0), motion.effects(0)) }
}

@Composable
private fun ClearButton(visible: Boolean, onClick: () -> Unit) {
    val motion = actuaMotion()
    AnimatedVisibility(
        visible,
        enter = scaleIn(motion.spatial(0, MotionSpeed.Fast)) + fadeIn(motion.effects(0, MotionSpeed.Fast)),
        exit = scaleOut(motion.effects(0, MotionSpeed.Fast)) + fadeOut(motion.effects(0, MotionSpeed.Fast)),
    ) {
        IconButton(onClick = onClick) { Icon(Icons.Outlined.Close, stringResource(R.string.widget_clear_search)) }
    }
}

/** Shown until something is typed. */
@Composable
private fun SearchArt() {
    Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
        EmptyStateArt(Icons.Outlined.Search)
    }
}

@Composable
private fun RecentSearchList(recent: RecentSearchActions, onSearch: (String) -> Unit) {
    val expressive = isExpressive()
    LazyColumn(Modifier.fillMaxSize()) {
        item("header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActuaSectionHeader(stringResource(R.string.search_recent), Modifier.weight(1f))
                TextButton(onClick = recent.clear, modifier = Modifier.padding(end = 12.dp)) { Text(stringResource(R.string.clear_all)) }
            }
        }
        itemsIndexed(recent.searches, key = { _, search -> "search-$search" }) { index, search ->
            if (expressive) {
                ActuaGroupedItem(GroupPosition.of(index, recent.searches.size), Modifier.sectionRowMotion(this)) {
                    RecentSearchRow(search, onClick = { onSearch(search) }, onRemove = { recent.remove(search) })
                }
            } else {
                RecentSearchRow(search, onClick = { onSearch(search) }, onRemove = { recent.remove(search) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        }
    }
}

@Composable
private fun RecentSearchRow(search: String, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            search,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
        )
        IconButton(onClick = onRemove) { Icon(Icons.Outlined.Close, stringResource(R.string.search_recent_remove, search)) }
    }
}

/** The line under a result: [label] when given, then where the item is, its own detail, and whether it is hidden. */
@Composable
private fun itemDetail(item: SearchItem, label: String? = null): String = listOfNotNull(
    label, item.place.takeIf(String::isNotBlank), item.detail.takeIf(String::isNotBlank), if (item.hidden) stringResource(R.string.search_hidden) else null,
).joinToString(" · ")

@Composable
private fun SearchRow(title: String, term: String, subtitle: String = "", trailing: String? = null, onClick: () -> Unit) {
    val expressive = isExpressive()
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(highlightMatches(title, if (expressive) term else ""), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.let { Text(it, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp)) }
    }
    if (!expressive) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
}

@Composable
private fun SearchNameDialog(title: String, name: String, onNameChange: (String) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.transactions_saved_filter_name)) },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = onConfirm) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
