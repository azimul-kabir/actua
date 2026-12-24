package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import com.azimulkabir.actua.ui.components.ActuaTextField as OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.azimulkabir.actua.R
import androidx.compose.runtime.saveable.rememberSaveable
import import com.azimulkabir.actua.ui.components.ActuaAlertDialog as AlertDialog

@Composable
fun RenameDialog(title: String, currentName: String, onDismiss: () -> Unit, onSave: (String) -> Unit, extraAction: (@Composable () -> Unit)? = null) {
    var value by rememberSaveable(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            val nameField = @Composable {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (extraAction == null) nameField() else Column {
                nameField()
                extraAction()
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
        confirmButton = { TextButton(enabled = value.trim().isNotEmpty(), onClick = { onSave(value.trim()) }) { Text(stringResource(R.string.action_save)) } },
    )
}
