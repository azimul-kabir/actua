package com.azimulkabir.actua.ui.receipts

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.notifications.ReceiptReminderScheduler
import com.azimulkabir.actua.data.receipts.ReceiptDates
import com.azimulkabir.actua.ui.components.ActuaAssistChip
import com.azimulkabir.actua.ui.components.ActuaDatePickerDialog
import com.azimulkabir.actua.ui.components.ActuaModalBottomSheet
import com.azimulkabir.actua.ui.components.ActuaSheetCard
import com.azimulkabir.actua.ui.components.ActuaSheetContent
import com.azimulkabir.actua.ui.components.ActuaSheetTitle
import com.azimulkabir.actua.ui.components.ActuaTextButton
import com.azimulkabir.actua.ui.components.ActuaToggleChip
import com.azimulkabir.actua.ui.components.formatDate
import com.azimulkabir.actua.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

internal val ReturnDays = listOf(14, 30)
internal val WarrantyYears = listOf(1, 2)

/** "Return by … · Warranty until …", with the dates that are set. */
@Composable
internal fun receiptDatesText(dates: ReceiptDates): String = listOfNotNull(
    dates.returnBy?.let { stringResource(R.string.receipt_dates_return_by, formatDate(it)) },
    dates.warrantyUntil?.let { stringResource(R.string.receipt_dates_warranty_until, formatDate(it)) },
).joinToString(" · ")

/** Sets the return and warranty dates of the receipt of a purchase made on [purchased]. Each choice is saved at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReceiptDatesSheet(
    purchased: LocalDate,
    dates: ReceiptDates,
    onChange: (ReceiptDates) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var remindersOn by rememberRemindersOn()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        remindersOn = ReceiptReminderScheduler.notificationsOn(context)
    }
    fun change(updated: ReceiptDates) {
        onChange(updated)
        if (!remindersOn && !updated.isEmpty && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    ActuaModalBottomSheet(onDismissRequest = onDismiss) {
        ActuaSheetContent {
            ActuaSheetTitle(stringResource(R.string.receipt_dates_sheet_title))
            DateChoice(
                title = stringResource(R.string.receipt_dates_return),
                date = dates.returnBy,
                choices = ReturnDays.map { pluralStringResource(R.plurals.receipt_dates_days, it, it) to purchased.plusDays(it.toLong()) },
                pickerStart = purchased.plusDays(ReturnDays.last().toLong()),
                onPick = { change(dates.copy(returnBy = it)) },
            )
            DateChoice(
                title = stringResource(R.string.receipt_dates_warranty),
                date = dates.warrantyUntil,
                choices = WarrantyYears.map { pluralStringResource(R.plurals.receipt_dates_years, it, it) to purchased.plusYears(it.toLong()) },
                pickerStart = purchased.plusYears(WarrantyYears.first().toLong()),
                onPick = { change(dates.copy(warrantyUntil = it)) },
            )
            Column(Modifier.padding(horizontal = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    stringResource(R.string.receipt_dates_about),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!remindersOn) RemindersOffNotice()
            }
        }
    }
}

/** Says that no reminders will come while Actua may not send notifications, with the way to allow them. */
@Composable
internal fun RemindersOffNotice(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.receipt_dates_reminders_off),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
        )
        ActuaTextButton(onClick = {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }) { Text(stringResource(R.string.receipt_dates_turn_on)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DateChoice(
    title: String,
    date: LocalDate?,
    choices: List<Pair<String, LocalDate>>,
    pickerStart: LocalDate,
    onPick: (LocalDate?) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    ActuaSheetCard {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            Text(
                date?.let(::formatDate) ?: stringResource(R.string.receipt_dates_not_set),
                style = MaterialTheme.typography.bodyLarge,
                color = if (date == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                choices.forEach { (label, choice) ->
                    ActuaToggleChip(
                        selected = date == choice,
                        onClick = { onPick(if (date == choice) null else choice) },
                        label = { Text(label) },
                    )
                }
                ActuaAssistChip(onClick = { picking = true }, label = { Text(stringResource(R.string.receipt_dates_choose)) })
                if (date != null) {
                    ActuaAssistChip(onClick = { onPick(null) }, label = { Text(stringResource(R.string.receipt_dates_remove)) })
                }
            }
        }
    }
    if (picking) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: pickerStart).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        ActuaDatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                ActuaTextButton(onClick = {
                    picking = false
                    picker.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { ActuaTextButton(onClick = { picking = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(state = picker) }
    }
}
