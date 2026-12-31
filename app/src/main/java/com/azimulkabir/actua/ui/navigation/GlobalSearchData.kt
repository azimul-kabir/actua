package com.azimulkabir.actua.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.search.RecentGlobalSearches
import com.azimulkabir.actua.data.search.SavedGlobalSearch
import com.azimulkabir.actua.data.search.SearchItem
import com.azimulkabir.actua.data.search.SearchKind
import com.azimulkabir.actua.ui.search.RecentSearchActions
import com.azimulkabir.actua.ui.settings.SettingsPage
import com.azimulkabir.actua.ui.settings.ruleActionsText
import com.azimulkabir.actua.ui.settings.ruleConditionsText

/** The searches saved for the open budget, and what the Global Search screen can do with them. */
internal class SavedSearchActions(
    val searches: List<SavedGlobalSearch>,
    val save: ((name: String, query: String, scope: String) -> Unit)?,
    val rename: (SavedGlobalSearch, String) -> Unit,
    val delete: (SavedGlobalSearch) -> Unit,
    val recent: RecentSearchActions,
)

/** The recent searches of [budgetId], kept on this device. */
@Composable
internal fun rememberRecentSearches(budgetId: String?): RecentSearchActions {
    val context = LocalContext.current
    val store = remember(context) { RecentGlobalSearches(context) }
    var searches by remember(store, budgetId) { mutableStateOf(budgetId?.let(store::list).orEmpty()) }
    fun update(changed: List<String>) {
        if (budgetId == null) return
        store.save(budgetId, changed)
        searches = changed
    }
    return RecentSearchActions(
        searches = searches,
        add = { update(RecentGlobalSearches.added(searches, it)) },
        remove = { update(searches - it) },
        clear = { update(emptyList()) },
    )
}

/** Everything Global Search finds by name. A rule has no name, so its conditions stand in, in the app's language. */
@Composable
internal fun rememberSearchItems(repository: ActuaRepository, dataVersion: Int): List<SearchItem> {
    val items = rememberLoaded(repository, dataVersion, initial = emptyList()) { repository.searchItems() }
    val rules = rememberLoaded(repository, dataVersion, initial = RulesData.Initial) { RulesData.load(repository) }
    val names = rules.editorData.names
    return items + rules.rules.map { rule ->
        SearchItem(SearchKind.RULE, ruleConditionsText(rule, names), target = rule.id, detail = ruleActionsText(rule, names))
    } + ManagePage.entries.map { SearchItem(SearchKind.PAGE, stringResource(it.title), it.name, stringResource(it.description)) } +
        shownManageSettings().map { setting ->
            SearchItem(
                SearchKind.PAGE,
                stringResource(setting.title),
                setting.searchTarget,
                detail = setting.description?.let { stringResource(it) }.orEmpty(),
                place = setting.page?.let { stringResource(it.title) }.orEmpty(),
            )
        }
}

/** The pages listed in Manage: a screen of their own ([detail]), or a page inside Manage ([settings]). */
internal enum class ManagePage(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    val detail: DetailDestination = DetailDestination.Main,
    val settings: SettingsPage? = null,
) {
    Connection(R.string.settings_connection_data, R.string.settings_connection_data_description, DetailDestination.Connection),
    BankSync(R.string.settings_bank_sync, R.string.settings_bank_sync_description, DetailDestination.BankSync),
    CreditCardsLoans(R.string.settings_credit_cards_loans, R.string.settings_credit_cards_loans_description, settings = SettingsPage.CreditCardsLoans),
    BillsCalendar(R.string.settings_bills_calendar, R.string.settings_bills_calendar_description, DetailDestination.BillsCalendar),
    Subscriptions(R.string.subscription_title, R.string.subscription_description, DetailDestination.SubscriptionWatch),
    Schedules(R.string.settings_scheduled_transactions, R.string.settings_scheduled_transactions_description, DetailDestination.Schedules),
    Rules(R.string.settings_rules, R.string.settings_rules_description, DetailDestination.Rules),
    Assistant(R.string.receipt_ai_title, R.string.receipt_ai_settings_description, settings = SettingsPage.ReceiptAi),
    Payees(R.string.settings_payees, R.string.settings_payees_description, DetailDestination.ManagePayees),
    Tags(R.string.settings_tags, R.string.settings_tags_description, settings = SettingsPage.Tags),
    Import(R.string.settings_import_transactions, R.string.settings_import_transactions_description, DetailDestination.ImportTransactions),
    History(R.string.settings_history, R.string.settings_history_description, DetailDestination.TransactionHistory),
    Receipts(R.string.receipt_dates_title, R.string.receipt_dates_description, DetailDestination.Receipts),
    Appearance(R.string.settings_appearance, R.string.settings_appearance_description, settings = SettingsPage.Display),
    Language(R.string.settings_page_language_formats, R.string.settings_language_formats_description, settings = SettingsPage.LanguageFormats),
    Transactions(R.string.settings_page_transactions_accounts, R.string.settings_transactions_accounts_description, settings = SettingsPage.Transactions),
    Dates(R.string.settings_page_dates, R.string.settings_dates_description, settings = SettingsPage.Dates),
    Privacy(R.string.settings_page_privacy_security, R.string.settings_privacy_description, settings = SettingsPage.Privacy),
    About(R.string.settings_about_actua, R.string.settings_about_actua_description, settings = SettingsPage.About),
}
