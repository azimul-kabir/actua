package com.azimulkabir.actua.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.search.NameMatches
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import com.azimulkabir.actua.ui.components.ActuaIconButton
import com.azimulkabir.actua.ui.components.ActuaTextField
import com.azimulkabir.actua.ui.navigation.ManagePage
import com.azimulkabir.actua.ui.navigation.ManageSetting
import com.azimulkabir.actua.ui.navigation.shownManageSettings
import com.azimulkabir.actua.ui.theme.Spacing

/**
 * A row of Manage as its search finds it, or a setting on the page [place]. The place is shown but not searched. A null
 * [onOpen] is the vibration switch, which has no page.
 */
internal class ManageEntry(
    val title: String,
    val description: String,
    val icon: ImageVector?,
    val place: String = "",
    val onOpen: (() -> Unit)?,
) {
    /** The line under the title. */
    val detail: String get() = listOf(place, description).filter(String::isNotBlank).joinToString(" · ")
}

/** The search field at the top of Manage in the Expressive design. Back empties it before it leaves Manage. */
@Composable
internal fun ManageSearchField(search: String, onSearchChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    BackHandler(enabled = search.isNotEmpty()) { onSearchChange("") }
    ActuaTextField(
        value = search,
        onValueChange = onSearchChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screenHorizontal).testTag("manageSearch"),
        placeholder = { Text(stringResource(R.string.settings_search)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = if (search.isEmpty()) null else ({
            ActuaIconButton(onClick = { onSearchChange("") }) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.widget_clear_search))
            }
        }),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        singleLine = true,
        shape = CircleShape,
    )
}

/** The pages of Manage, as [ManageEntry]s that open them with [onOpen]. */
@Composable
internal fun managePageEntries(onOpen: (ManagePage) -> Unit): List<ManageEntry> = ManagePage.entries.map { page ->
    ManageEntry(stringResource(page.title), stringResource(page.description), page.icon) { onOpen(page) }
}

/** The single settings on the pages of Manage, as [ManageEntry]s that open them with [onOpen]. */
@Composable
internal fun manageSettingEntries(budgetOpen: Boolean, onOpen: (ManageSetting) -> Unit): List<ManageEntry> =
    shownManageSettings(budgetOpen).mapNotNull { setting ->
        // The vibration switch, the one setting without a page, is a row of Manage itself.
        val page = setting.page ?: return@mapNotNull null
        ManageEntry(
            title = stringResource(setting.title),
            description = setting.description?.let { stringResource(it) }.orEmpty(),
            icon = page.icon,
            place = stringResource(page.title),
        ) { onOpen(setting) }
    }

/** The [entries] with every word of [search] in their title or description, the best titles first. */
internal fun findManageEntries(entries: List<ManageEntry>, search: String): List<ManageEntry> =
    NameMatches.ranked(entries, search, detail = ManageEntry::description, name = ManageEntry::title).map { it.first }

@Composable
internal fun ManageNoResults(search: String) =
    ActuaEmptyState(Icons.Outlined.Search, stringResource(R.string.search_no_results, search.trim())) { Text(it) }

private val ManagePage.icon: ImageVector
    get() = when (this) {
        ManagePage.Connection -> Icons.Outlined.Sync
        ManagePage.BankSync -> Icons.Outlined.AccountBalance
        ManagePage.CreditCardsLoans -> Icons.Outlined.CreditCard
        ManagePage.BillsCalendar -> Icons.Outlined.CalendarMonth
        ManagePage.Subscriptions -> Icons.Outlined.Autorenew
        ManagePage.Schedules -> Icons.Outlined.Repeat
        ManagePage.Rules -> Icons.Outlined.AutoAwesome
        ManagePage.Assistant -> Icons.Outlined.Psychology
        ManagePage.Payees -> Icons.Outlined.Storefront
        ManagePage.Tags -> Icons.Outlined.Sell
        ManagePage.Import -> Icons.AutoMirrored.Outlined.ReceiptLong
        ManagePage.History -> Icons.Outlined.History
        ManagePage.Receipts -> Icons.Outlined.EventAvailable
        ManagePage.Appearance -> Icons.Outlined.Palette
        ManagePage.Language -> Icons.Outlined.Language
        ManagePage.Transactions -> Icons.Outlined.AccountBalanceWallet
        ManagePage.Dates -> Icons.Outlined.Event
        ManagePage.Privacy -> Icons.Outlined.Lock
        ManagePage.About -> Icons.Outlined.Info
    }
