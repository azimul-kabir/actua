package com.azimulkabir.actua.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.receipts.ReceiptAiClient
import com.azimulkabir.actua.data.receipts.ReceiptAiConfig
import com.azimulkabir.actua.data.receipts.ReceiptAiCost
import com.azimulkabir.actua.data.receipts.ReceiptAiModelPrice
import com.azimulkabir.actua.data.receipts.ReceiptAiProvider
import com.azimulkabir.actua.data.security.CredentialStore
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaFormRow
import com.azimulkabir.actua.ui.components.ActuaFormTextField
import com.azimulkabir.actua.ui.components.ActuaPrimaryActionBar
import com.azimulkabir.actua.ui.components.ActuaSecondaryButton
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Start of the text in an [ActuaFormRow]: its padding, its 24 dp icon and the gap after it. */
private val formRowTextStart = Spacing.lg + 24.dp + Spacing.lg

@Composable
internal fun ReceiptAiSettings() {
    val context = LocalContext.current
    val store = remember(context) { CredentialStore(context) }
    val scope = rememberCoroutineScope()
    val localNetwork = rememberLocalNetworkGate()
    var loading by remember { mutableStateOf(true) }
    var enabled by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf<ReceiptAiConfig?>(null) }
    var provider by remember { mutableStateOf(ReceiptAiProvider.ANTHROPIC) }
    var baseUrl by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(provider.defaultModel) }
    var apiKey by remember { mutableStateOf("") }
    var textOnly by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(store) {
        val config = withContext(Dispatchers.IO) { store.receiptAiConfig() }
        saved = config
        enabled = config != null && store.receiptAiEnabled
        if (config != null) {
            provider = config.provider
            baseUrl = config.baseUrl
            model = config.model
            textOnly = config.textOnly
        }
        loading = false
    }

    val custom = provider == ReceiptAiProvider.CUSTOM
    val savedKey = saved?.takeIf { it.provider == provider && (!custom || it.baseUrl == baseUrl.trim()) }
        ?.apiKey.orEmpty()
    val canEdit = !loading && !busy
    fun choose(choice: ReceiptAiProvider, choiceModel: String) {
        if (provider != choice) apiKey = ""
        provider = choice
        model = choiceModel
        status = null
    }
    val locale = LocalConfiguration.current.locales[0]
    fun draft() = ReceiptAiConfig(
        provider, if (custom) baseUrl.trim() else "", model.trim(), apiKey.trim().ifEmpty { savedKey }, textOnly,
    )

    Column(modifier = Modifier.padding(bottom = floatingBarClearance())) {
        StatusCard(enabled = enabled, config = saved)

        ActuaSectionHeader(stringResource(R.string.receipt_ai_connection_title))
        ActuaSectionCard {
            ProviderRow(provider, canEdit) { choice ->
                if (provider != choice) {
                    choose(choice, saved?.takeIf { it.provider == choice }?.model ?: choice.defaultModel)
                }
            }
            if (custom) {
                ActuaCardDivider()
                ActuaFormTextField(
                    icon = Icons.Outlined.Link,
                    label = stringResource(R.string.receipt_ai_base_url),
                    value = baseUrl,
                    onValueChange = { baseUrl = it; status = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    enabled = canEdit,
                )
                RowCaption(stringResource(R.string.receipt_ai_base_url_hint))
            }
            ActuaCardDivider()
            ActuaFormTextField(
                icon = Icons.Outlined.Memory,
                label = stringResource(R.string.receipt_ai_model),
                value = model,
                onValueChange = { model = it; status = null },
                enabled = canEdit,
            )
            val price = ReceiptAiCost.priceFor(provider, model)
            RowCaption(
                if (price == null) stringResource(R.string.receipt_ai_cost_unknown)
                else ReceiptAiCost.perScanMicroCents(price, textOnly).let {
                    stringResource(
                        R.string.receipt_ai_cost_estimate,
                        ReceiptAiCost.formatUsd(it, locale),
                        ReceiptAiCost.formatUsd(it * 100, locale),
                    )
                },
            )
            ActuaCardDivider()
            ActuaFormTextField(
                icon = Icons.Outlined.Key,
                label = stringResource(if (custom) R.string.receipt_ai_key_optional else R.string.receipt_ai_key),
                value = apiKey,
                onValueChange = { apiKey = it; status = null },
                placeholder = if (savedKey.isNotEmpty()) stringResource(R.string.receipt_ai_key_saved) else "",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                enabled = canEdit,
            )
            ActuaCardDivider()
            ActuaFormRow(
                icon = Icons.AutoMirrored.Outlined.TextSnippet,
                label = stringResource(R.string.receipt_ai_text_only),
                value = null,
                caption = stringResource(R.string.receipt_ai_text_only_hint),
                checked = textOnly,
                enabled = canEdit,
                onClick = { textOnly = !textOnly; status = null },
            )
        }

        ActuaSectionHeader(stringResource(R.string.receipt_ai_cost_title))
        ActuaSectionCard {
            val current = ReceiptAiCost.priceFor(provider, model)
            ReceiptAiCost.listed.forEachIndexed { index, listed ->
                if (index > 0) ActuaCardDivider(inset = formRowTextStart)
                CostRow(
                    price = listed,
                    perScan = ReceiptAiCost.formatUsd(ReceiptAiCost.perScanMicroCents(listed, textOnly), locale),
                    selected = listed == current,
                    enabled = canEdit,
                ) { choose(listed.provider, listed.model) }
            }
        }
        Footnote(stringResource(R.string.receipt_ai_cost_note))

        ActuaPrimaryActionBar(
            text = stringResource(R.string.receipt_ai_save_enable),
            icon = Icons.Outlined.CheckCircle,
            enabled = canEdit,
            modifier = Modifier.padding(top = Spacing.sm),
            onClick = {
                val config = draft()
                busy = true
                scope.launch {
                    val success = withContext(Dispatchers.IO) {
                        runCatching { store.enableReceiptAi(config) }.isSuccess
                    }
                    if (success) {
                        saved = config
                        enabled = true
                        apiKey = ""
                    }
                    status = if (success) R.string.receipt_ai_saved else R.string.receipt_ai_invalid
                    busy = false
                }
            },
        )
        ActuaSecondaryButton(
            text = stringResource(R.string.receipt_ai_test),
            icon = Icons.Outlined.NetworkCheck,
            enabled = canEdit,
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            onClick = {
                val config = draft()
                busy = true
                status = R.string.receipt_ai_testing
                fun test() {
                    scope.launch {
                        status = if (withContext(Dispatchers.IO) { ReceiptAiClient.test(config) }) {
                            R.string.receipt_ai_test_success
                        } else R.string.receipt_ai_test_failure
                        busy = false
                    }
                }
                val endpoint = runCatching { config.endpoint() }.getOrNull()
                when {
                    endpoint == null -> {
                        status = R.string.receipt_ai_invalid
                        busy = false
                    }
                    custom -> localNetwork.check(endpoint.toString(), ::test) {
                        status = R.string.receipt_ai_local_permission
                        busy = false
                    }
                    else -> test()
                }
            },
        )
        status?.let { StatusMessage(it) }

        ActuaSectionHeader(stringResource(R.string.receipt_ai_used_for))
        UsedForChips()

        val showRemove = saved != null || store.receiptAiEnabled
        if (enabled || showRemove) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
            ) {
                if (enabled) TextButton(enabled = canEdit, onClick = {
                    store.disableReceiptAi()
                    enabled = false
                    status = null
                }) {
                    Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.sm))
                    Text(stringResource(R.string.receipt_ai_disable))
                }
                if (showRemove) TextButton(enabled = canEdit, onClick = {
                    store.removeReceiptAi()
                    saved = null
                    enabled = false
                    apiKey = ""
                    status = null
                }) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(stringResource(R.string.receipt_ai_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/** Whether AI scanning is on, with which provider and model, and what Actua asks before sending. */
@Composable
private fun StatusCard(enabled: Boolean, config: ReceiptAiConfig?) {
    val colors = MaterialTheme.colorScheme
    val container = if (enabled) colors.primaryContainer else colors.surfaceContainerHigh
    Surface(
        color = container,
        contentColor = contentColorFor(container),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.md),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (enabled) colors.primary else colors.surfaceVariant, CircleShape),
                ) {
                    Icon(
                        if (enabled) Icons.Outlined.AutoAwesome else Icons.Outlined.PhoneAndroid,
                        contentDescription = null,
                        tint = if (enabled) colors.onPrimary else colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(Spacing.lg))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (enabled) R.string.receipt_ai_active else R.string.receipt_ai_inactive),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (enabled && config != null) {
                        Text(
                            "${config.provider.label} · ${config.model}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Text(stringResource(R.string.receipt_ai_settings_summary), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** The provider as a form row that opens a menu of every provider. */
@Composable
private fun ProviderRow(provider: ReceiptAiProvider, enabled: Boolean, onSelect: (ReceiptAiProvider) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ActuaFormRow(
            icon = Icons.Outlined.Cloud,
            label = stringResource(R.string.receipt_ai_provider),
            value = provider.label,
            enabled = enabled,
            trailing = {
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ReceiptAiProvider.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.label) },
                    trailingIcon = if (choice == provider) {
                        { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = { expanded = false; onSelect(choice) },
                )
            }
        }
    }
}

/** One listed model: a provider monogram (a check for the model in use), its name and a price pill. */
@Composable
private fun CostRow(price: ReceiptAiModelPrice, perScan: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(24.dp).background(colors.secondaryContainer, CircleShape),
            ) {
                Text(
                    price.provider.label.take(1).uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(Spacing.lg))
        Column(Modifier.weight(1f)) {
            Text(
                price.model,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) colors.primary else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(price.provider.label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Surface(
            shape = CircleShape,
            color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
            contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
            modifier = Modifier.padding(start = Spacing.sm),
        ) {
            Text(
                perScan,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
            )
        }
    }
}

/** A small muted line under a form row, lined up with the row's text. */
@Composable
private fun RowCaption(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = formRowTextStart, end = Spacing.lg, bottom = Spacing.md),
    )
}

/** A small muted note under a section card, lined up with the section header. */
@Composable
private fun Footnote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = Spacing.screenHorizontal + Spacing.xs,
            end = Spacing.screenHorizontal,
            top = Spacing.sm,
        ),
    )
}

/** The result of the last save or test: progress, success or a problem, each in its own colour. */
@Composable
private fun StatusMessage(@StringRes message: Int) {
    val colors = MaterialTheme.colorScheme
    val (container, icon) = when (message) {
        R.string.receipt_ai_testing -> colors.surfaceContainerHigh to null
        R.string.receipt_ai_saved, R.string.receipt_ai_test_success -> colors.secondaryContainer to Icons.Outlined.CheckCircle
        else -> colors.errorContainer to Icons.Outlined.ErrorOutline
    }
    Surface(
        color = container,
        contentColor = contentColorFor(container),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.md),
    ) {
        Row(Modifier.padding(Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            if (icon == null) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(Spacing.md))
            Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Another feature that uses the same provider, and how to find it: its hint and the labels the hint names. */
private class UsedFor(
    val icon: ImageVector,
    @StringRes val label: Int,
    @StringRes val where: Int,
    val whereArgs: List<Int>,
)

private val usedFor = listOf(
    UsedFor(
        Icons.Outlined.UploadFile, R.string.receipt_ai_use_statements, R.string.receipt_ai_where_statements,
        listOf(R.string.navigation_manage, R.string.import_transactions_title, R.string.import_ai_read),
    ),
    UsedFor(
        Icons.Outlined.EditNote, R.string.receipt_ai_use_drafts, R.string.receipt_ai_where_drafts,
        listOf(R.string.transaction_add, R.string.transaction_ai_draft_title),
    ),
    UsedFor(
        Icons.Outlined.Insights, R.string.receipt_ai_use_spending, R.string.receipt_ai_where_spending,
        listOf(R.string.navigation_reports, R.string.spending_ai_title),
    ),
    UsedFor(
        Icons.Outlined.Category, R.string.receipt_ai_use_categories, R.string.receipt_ai_where_categories,
        listOf(
            R.string.navigation_transactions, R.string.transactions_filter_uncategorized,
            R.string.transactions_more_actions, R.string.category_ai_title,
        ),
    ),
    UsedFor(
        Icons.Outlined.FilterList, R.string.receipt_ai_use_filters, R.string.receipt_ai_where_filters,
        listOf(R.string.navigation_transactions, R.string.filter_ai_action),
    ),
    UsedFor(
        Icons.AutoMirrored.Outlined.Rule, R.string.receipt_ai_use_rules, R.string.receipt_ai_where_rules,
        listOf(R.string.navigation_transactions, R.string.transactions_more_actions, R.string.rule_ai_action),
    ),
    UsedFor(
        Icons.Outlined.People, R.string.receipt_ai_use_payees, R.string.receipt_ai_where_payees,
        listOf(R.string.navigation_manage, R.string.settings_payees, R.string.payee_ai_more_actions, R.string.payee_ai_action),
    ),
)

/**
 * The other features that use this provider, as pills. Tapping one selects it and shows where to
 * find that feature; tapping it again hides the hint.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UsedForChips() {
    val colors = MaterialTheme.colorScheme
    var shown by rememberSaveable { mutableStateOf<Int?>(null) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal),
    ) {
        usedFor.forEach { item ->
            val selected = shown == item.label
            Surface(
                selected = selected,
                onClick = { shown = if (selected) null else item.label },
                shape = CircleShape,
                color = if (selected) colors.primary else colors.secondaryContainer,
                contentColor = if (selected) colors.onPrimary else colors.onSecondaryContainer,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .padding(start = Spacing.md, end = Spacing.md + Spacing.xs),
                ) {
                    Icon(item.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.sm))
                    Text(stringResource(item.label), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
    val item = usedFor.firstOrNull { it.label == shown }
    if (item == null) {
        Footnote(stringResource(R.string.receipt_ai_used_for_hint))
    } else {
        val args = item.whereArgs.map { stringResource(it) }.toTypedArray<Any>()
        Surface(
            color = colors.surfaceContainerHigh,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(top = Spacing.md),
        ) {
            Row(Modifier.padding(Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
                Icon(item.icon, contentDescription = null, tint = colors.primary)
                Spacer(Modifier.width(Spacing.md))
                Text(
                    stringResource(item.where, *args),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}
