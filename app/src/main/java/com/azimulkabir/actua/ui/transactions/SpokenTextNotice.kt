package com.azimulkabir.actua.ui.transactions

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.voice.SpokenName
import com.azimulkabir.actua.model.PickerChoices
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.layoutAwareShape

/** The names a sentence can use for the form's [labels]; only what the picker offers can be named. */
internal fun spokenNames(labels: List<String>, choices: PickerChoices): List<SpokenName> = labels.mapNotNull { label ->
    val choice = choices.choice(label)
    if (choice?.offered == false) null else SpokenName(label, choice?.name ?: label)
}

/** What the phone heard, above the form it was read into. */
@Composable
internal fun SpokenTextNotice(text: String, onDismiss: () -> Unit) {
    Surface(
        shape = layoutAwareShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Mic, contentDescription = null)
            Text(
                stringResource(R.string.voice_heard, text),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(Spacing.md),
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.voice_heard_dismiss))
            }
        }
    }
}
