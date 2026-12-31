package com.azimulkabir.actua.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import com.azimulkabir.actua.ui.components.ActuaTextField as OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.components.listItemMotion
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.PayeeLocationSummary
import com.azimulkabir.actua.data.location.Coordinates
import com.azimulkabir.actua.data.location.LocationUtils
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.ActuaListRow
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.components.ActuaAlertDialog as AlertDialog
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import java.text.DateFormat
import java.util.Date

private sealed interface LocationDeletion {
    data class One(val location: PayeeLocationSummary) : LocationDeletion
    data class All(val payeeId: String, val payeeName: String) : LocationDeletion
}

@Composable
fun PayeeLocationsScreen(
    locations: List<PayeeLocationSummary>,
    writesSupported: Boolean,
    onBack: () -> Unit,
    onDelete: (String) -> Unit,
    onClearPayee: (String) -> Unit,
    onEdit: (String, Coordinates) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<PayeeLocationSummary?>(null) }
    var pendingDeletion by remember { mutableStateOf<LocationDeletion?>(null) }
    Column(modifier.fillMaxSize()) {
        ActuaScreenHeader(title = stringResource(R.string.payee_locations_title), onBack = onBack)
        Text(
            stringResource(R.string.payee_locations_privacy),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        )
        if (!writesSupported) {
            Text(
                stringResource(R.string.payee_locations_read_only),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
            )
        }
        if (locations.isEmpty()) {
            ActuaEmptyState(Icons.Outlined.LocationOn, stringResource(R.string.payee_locations_empty)) {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(Spacing.screenHorizontal),
                )
            }
        } else {
            Text(
                stringResource(R.string.payee_locations_copy_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
            )
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = floatingBarClearance() + Spacing.xl)) {
                locations.groupBy { it.payeeId to it.payeeName }.forEach { (payee, entries) ->
                    item(key = "heading-" + payee.first) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(
                                start = Spacing.screenHorizontal + Spacing.xs, end = Spacing.sm, top = Spacing.md,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                payee.second,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { pendingDeletion = LocationDeletion.All(payee.first, payee.second) },
                                enabled = writesSupported,
                            ) { Text(stringResource(R.string.clear_all)) }
                        }
                    }
                    itemsIndexed(entries, key = { _, location -> location.id }) { index, location ->
                        ActuaGroupedItem(GroupPosition.of(index, entries.size), listItemMotion(), dividerInset = Spacing.lg) {
                        ActuaListRow(
                            title = {
                                Text("%.5f, %.5f".format(location.latitude, location.longitude),
                                    style = MaterialTheme.typography.bodyLarge)
                            },
                            subtitle = {
                                Text(DateFormat.getDateTimeInstance().format(Date(location.createdAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailing = {
                                IconButton(onClick = { editing = location }, enabled = writesSupported) {
                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit_location))
                                }
                                IconButton(
                                    onClick = { pendingDeletion = LocationDeletion.One(location) },
                                    enabled = writesSupported,
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete_location))
                                }
                            },
                            onClick = { onCopy(LocationUtils.clipboardText(location.latitude, location.longitude)) },
                            onClickLabel = stringResource(R.string.payee_locations_copy_action),
                        )
                        }
                    }
                }
            }
        }
    }

    editing?.let { location ->
        EditLocationDialog(
            location = location,
            onDismiss = { editing = null },
            onSave = { coordinates ->
                onEdit(location.id, coordinates)
                editing = null
            },
        )
    }

    pendingDeletion?.let { deletion ->
        val description = when (deletion) {
            is LocationDeletion.One ->
                stringResource(R.string.delete_one_payee_location, deletion.location.payeeName)
            is LocationDeletion.All ->
                stringResource(R.string.delete_all_payee_locations, deletion.payeeName)
        }
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text(stringResource(R.string.delete_payee_location_title)) },
            text = { Text(description) },
            confirmButton = {
                TextButton(onClick = {
                    when (deletion) {
                        is LocationDeletion.One -> onDelete(deletion.location.id)
                        is LocationDeletion.All -> onClearPayee(deletion.payeeId)
                    }
                    pendingDeletion = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletion = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun EditLocationDialog(
    location: PayeeLocationSummary,
    onDismiss: () -> Unit,
    onSave: (Coordinates) -> Unit,
) {
    val saved = LocationUtils.clipboardText(location.latitude, location.longitude)
    var text by remember(location.id) { mutableStateOf(saved) }
    val coordinates = LocationUtils.parseCoordinates(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_location)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.payee_locations_coordinates)) },
                supportingText = { Text(stringResource(R.string.payee_locations_coordinates_help)) },
                isError = coordinates == null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            // The field shows fewer decimals than are saved, so untouched text must not be written back.
            TextButton(onClick = { coordinates?.let(onSave) }, enabled = coordinates != null && text.trim() != saved) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Android 13 and newer confirm a copy themselves, so only older versions need a message. */
internal fun copyPayeeCoordinates(context: Context, coordinates: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.payee_locations_title), coordinates))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, R.string.payee_locations_copied, Toast.LENGTH_SHORT).show()
    }
}
