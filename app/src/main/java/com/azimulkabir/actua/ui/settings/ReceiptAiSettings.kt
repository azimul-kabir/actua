package com.azimulkabir.actua.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.receipts.ReceiptAiClient
import com.azimulkabir.actua.data.receipts.ReceiptAiConfig
import com.azimulkabir.actua.data.receipts.ReceiptAiCost
import com.azimulkabir.actua.data.receipts.ReceiptAiProvider
import com.azimulkabir.actua.data.security.CredentialStore
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var menu by remember { mutableStateOf(false) }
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

    Column(
        modifier = Modifier
            .padding(bottom = floatingBarClearance())
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(stringResource(R.string.receipt_ai_settings_summary))
        Text(stringResource(R.string.transaction_ai_draft_settings))
        Text(stringResource(R.string.spending_ai_settings))
        Text(stringResource(R.string.category_ai_settings))
        Text(stringResource(R.string.filter_ai_settings))
        Text(stringResource(R.string.rule_ai_settings))
        Text(stringResource(R.string.payee_ai_settings))
        Text(stringResource(if (enabled) R.string.receipt_ai_active else R.string.receipt_ai_inactive))
        Box {
            OutlinedButton(onClick = { menu = true }, enabled = canEdit) {
                Text(stringResource(R.string.receipt_ai_provider_value, provider.label))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                ReceiptAiProvider.entries.forEach { choice ->
                    DropdownMenuItem(
                        text = { Text(choice.label) },
                        onClick = {
                            if (provider != choice) {
                                choose(choice, saved?.takeIf { it.provider == choice }?.model ?: choice.defaultModel)
                            }
                            menu = false
                        },
                    )
                }
            }
        }
        if (custom) {
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it; status = null },
                label = { Text(stringResource(R.string.receipt_ai_base_url)) },
                supportingText = { Text(stringResource(R.string.receipt_ai_base_url_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                enabled = canEdit,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedTextField(
            value = model,
            onValueChange = { model = it; status = null },
            label = { Text(stringResource(R.string.receipt_ai_model)) },
            supportingText = {
                val price = ReceiptAiCost.priceFor(provider, model)
                Text(
                    if (price == null) stringResource(R.string.receipt_ai_cost_unknown)
                    else ReceiptAiCost.perScanMicroCents(price, textOnly).let {
                        stringResource(
                            R.string.receipt_ai_cost_estimate,
                            ReceiptAiCost.formatUsd(it, locale),
                            ReceiptAiCost.formatUsd(it * 100, locale),
                        )
                    },
                )
            },
            singleLine = true,
            enabled = canEdit,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; status = null },
            label = { Text(stringResource(if (custom) R.string.receipt_ai_key_optional else R.string.receipt_ai_key)) },
            supportingText = if (savedKey.isNotEmpty()) {
                { Text(stringResource(R.string.receipt_ai_key_saved)) }
            } else null,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = canEdit,
            modifier = Modifier.fillMaxWidth(),
        )
        val textOnlyLabel = stringResource(R.string.receipt_ai_text_only)
        ListItem(
            headlineContent = { Text(textOnlyLabel) },
            supportingContent = { Text(stringResource(R.string.receipt_ai_text_only_hint)) },
            trailingContent = {
                Switch(
                    checked = textOnly,
                    onCheckedChange = { textOnly = it; status = null },
                    enabled = canEdit,
                    modifier = Modifier.semantics { contentDescription = textOnlyLabel },
                )
            },
        )
        Text(stringResource(R.string.receipt_ai_cost_title), style = MaterialTheme.typography.titleSmall)
        Column {
            ReceiptAiCost.listed.forEach { price ->
                ListItem(
                    headlineContent = { Text(price.model) },
                    supportingContent = { Text(price.provider.label) },
                    trailingContent = {
                        Text(ReceiptAiCost.formatUsd(ReceiptAiCost.perScanMicroCents(price, textOnly), locale))
                    },
                    modifier = Modifier.clickable(enabled = canEdit) { choose(price.provider, price.model) },
                )
            }
        }
        Text(stringResource(R.string.receipt_ai_cost_note), style = MaterialTheme.typography.bodySmall)
        Button(enabled = canEdit, onClick = {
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
        }) { Text(stringResource(R.string.receipt_ai_save_enable)) }
        OutlinedButton(enabled = canEdit, onClick = {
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
        }) { Text(stringResource(R.string.receipt_ai_test)) }
        if (enabled) TextButton(enabled = canEdit, onClick = {
            store.disableReceiptAi()
            enabled = false
            status = null
        }) { Text(stringResource(R.string.receipt_ai_disable)) }
        if (saved != null || store.receiptAiEnabled) TextButton(enabled = canEdit, onClick = {
            store.removeReceiptAi()
            saved = null
            enabled = false
            apiKey = ""
            status = null
        }) { Text(stringResource(R.string.receipt_ai_remove)) }
        status?.let { Text(stringResource(it)) }
    }
}
